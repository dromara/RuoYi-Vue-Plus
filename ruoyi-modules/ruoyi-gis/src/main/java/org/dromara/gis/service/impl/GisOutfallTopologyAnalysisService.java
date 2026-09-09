package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.helper.DataPermissionHelper;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.gis.domain.GisOutfall;
import org.dromara.gis.domain.GisOutfallTopologyResult;
import org.dromara.gis.domain.bo.GisOutfallTopologyResultBo;
import org.dromara.gis.domain.vo.GisEnterpriseBriefVo;
import org.dromara.gis.domain.vo.GisOutfallDrainageUserAnalysisVo;
import org.dromara.gis.domain.vo.GisOutfallTopologyResultVo;
import org.dromara.gis.domain.vo.GisOutfallVo;
import org.dromara.gis.domain.vo.GisPipelineFlowLineVo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.enums.GisCommonStatusEnum;
import org.dromara.gis.enums.GisTopologyAnalyzeStatusEnum;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisOutfallMapper;
import org.dromara.gis.mapper.GisOutfallTopologyResultMapper;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 排口拓扑分析结果固化服务。
 * <p>拓扑分析结果固化到 gis_outfall_topology_result，点击查询优先读取固化结果；
 * 未固化或失败的排口兜底实时计算并回填；支持后台手动触发全量/单排口重算，
 * 重算期间该排口查询提示"正在分析中"。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class GisOutfallTopologyAnalysisService {

    /**
     * 全量重算Redis标记键。
     */
    private static final String RECOMPUTE_LOCK_KEY = "gis:outfall:topology:recompute:lock";

    /**
     * 全量重算标记键TTL兜底时长（进程崩溃未释放时最长自动失效时间），运行期间由续期线程保持。
     */
    private static final Duration RECOMPUTE_LOCK_TTL = Duration.ofSeconds(10);

    /**
     * 全量重算运行期间标记键续期间隔。
     */
    private static final Duration RECOMPUTE_LOCK_RENEW_INTERVAL = Duration.ofSeconds(5);

    /**
     * 分析中记录视为陈旧的时长阈值：行状态为分析中但超过该时长未推进，视为进程崩溃遗留，按无固化结果兜底。
     */
    private static final Duration ANALYZING_STALE_THRESHOLD = Duration.ofMinutes(30);

    /**
     * 失败原因最大保存长度。
     */
    private static final int ERROR_MSG_MAX_LENGTH = 1000;

    /**
     * 全量重算并行工作线程数，多个排口同时分析提升效率。
     */
    private static final int PARALLEL_WORKERS = 4;

    private final GisOutfallTopologyResultMapper resultMapper;
    private final GisOutfallMapper outfallMapper;
    private final GisPipelineMapper pipelineMapper;
    private final GisEnterpriseMapper enterpriseMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final GisRelationResponseAssembler relationResponseAssembler;

    /**
     * 后台重算任务分发单线程执行器，全量与单排口重算任务串行入队，避免任务间交错。
     */
    private final ExecutorService recomputeExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "gis-outfall-topology-recompute");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * 全量重算并行工作线程池，多个排口的分析任务并发执行。
     */
    private final ExecutorService recomputeWorkerExecutor = Executors.newFixedThreadPool(PARALLEL_WORKERS, runnable -> {
        Thread thread = new Thread(runnable, "gis-outfall-topology-recompute-worker");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * 关闭后台重算执行器。
     */
    @PreDestroy
    public void shutdownRecomputeExecutor() {
        recomputeExecutor.shutdown();
        recomputeWorkerExecutor.shutdown();
    }

    /**
     * 查询排口上游排水户拓扑分析结果（固化优先，无固化结果兜底实时计算并回填）。
     *
     * @param outfallId   排口ID
     * @param outfallCode 排口编号
     * @return 排口上游排水户拓扑分析结果
     */
    public GisOutfallDrainageUserAnalysisVo analyze(Long outfallId, String outfallCode) {
        GisOutfallVo source = resolveSourceOutfall(outfallId, outfallCode);
        GisOutfallTopologyResult result = resultMapper.selectByOutfallId(source.getOutfallId());
        if (result != null) {
            if (GisTopologyAnalyzeStatusEnum.ANALYZING.getCode().equals(result.getAnalyzeStatus())) {
                if (isAnalyzingStale(result)) {
                    // 进程崩溃遗留的分析中记录，按无固化结果兜底实时计算并覆盖
                    log.warn("排口拓扑分析中记录已陈旧，走兜底实时计算，outfallId：{}", result.getOutfallId());
                } else {
                    throw new ServiceException("该排口拓扑分析正在重新计算中，请稍后再试");
                }
            } else if (GisTopologyAnalyzeStatusEnum.COMPLETED.getCode().equals(result.getAnalyzeStatus())) {
                GisOutfallDrainageUserAnalysisVo cached = parseCachedResult(result);
                if (cached != null) {
                    return cached;
                }
            }
        }
        GisOutfallDrainageUserAnalysisVo analysis = computeAnalysis(source);
        saveResult(source.getOutfallId(), source.getOutfallCode(), GisTopologyAnalyzeStatusEnum.COMPLETED,
            JsonUtils.toJsonString(analysis), null);
        return analysis;
    }

    /**
     * 判断分析中记录是否陈旧（分析开始时间超过阈值未推进，视为进程崩溃遗留）。
     *
     * @param result 结果固化记录
     * @return true 表示陈旧
     */
    private boolean isAnalyzingStale(GisOutfallTopologyResult result) {
        LocalDateTime analyzingSince = result.getAnalyzeTime();
        if (analyzingSince == null) {
            return true;
        }
        return analyzingSince.isBefore(LocalDateTime.now().minus(ANALYZING_STALE_THRESHOLD));
    }

    /**
     * 分页查询排口拓扑分析结果列表，以排口为主体左连固化结果，未分析的排口状态为空。
     *
     * @param bo        查询条件（排口ID、编号/名称关键词、分析状态，状态 NONE 表示未分析）
     * @param pageQuery 分页参数
     * @return 排口拓扑分析结果分页列表
     */
    public PageResult<GisOutfallTopologyResultVo> queryResultPage(GisOutfallTopologyResultBo bo, PageQuery pageQuery) {
        GisOutfallTopologyResultBo condition = bo == null ? new GisOutfallTopologyResultBo() : bo;
        String keyword = StringUtils.trim(condition.getKeyword());
        LambdaQueryWrapper<GisOutfall> wrapper = Wrappers.lambdaQuery(GisOutfall.class)
            .eq(condition.getOutfallId() != null, GisOutfall::getOutfallId, condition.getOutfallId())
            .and(StringUtils.isNotBlank(keyword), w -> w
                .like(GisOutfall::getOutfallCode, keyword)
                .or()
                .like(GisOutfall::getOutfallName, keyword))
            .orderByAsc(GisOutfall::getOutfallId);
        applyAnalyzeStatusFilter(wrapper, StringUtils.trim(condition.getAnalyzeStatus()));
        Page<GisOutfallVo> page = outfallMapper.selectVoPage(pageQuery.build(), wrapper);
        List<GisOutfallVo> outfalls = page.getRecords();
        if (outfalls.isEmpty()) {
            return PageResult.build(List.of(), page.getTotal());
        }
        Map<Long, GisOutfallTopologyResult> resultMap = resultMapper.selectList(Wrappers.lambdaQuery(GisOutfallTopologyResult.class)
                .in(GisOutfallTopologyResult::getOutfallId,
                    outfalls.stream().map(GisOutfallVo::getOutfallId).toList()))
            .stream()
            .collect(Collectors.toMap(GisOutfallTopologyResult::getOutfallId, result -> result, (a, b) -> a));
        List<GisOutfallTopologyResultVo> records = outfalls.stream().map(outfall -> {
            GisOutfallTopologyResultVo vo = new GisOutfallTopologyResultVo();
            vo.setOutfallId(outfall.getOutfallId());
            vo.setOutfallCode(outfall.getOutfallCode());
            vo.setOutfallName(outfall.getOutfallName());
            GisOutfallTopologyResult result = resultMap.get(outfall.getOutfallId());
            if (result != null) {
                vo.setAnalyzeStatus(result.getAnalyzeStatus());
                vo.setAnalyzeTime(result.getAnalyzeTime());
                vo.setErrorMsg(result.getErrorMsg());
            }
            return vo;
        }).toList();
        return PageResult.build(records, page.getTotal());
    }

    /**
     * 按分析状态过滤排口：具体状态匹配有固化记录且状态一致的排口，NONE 匹配无固化记录的排口。
     *
     * @param wrapper 排口查询包装器
     * @param status  分析状态编码或 NONE
     */
    private void applyAnalyzeStatusFilter(LambdaQueryWrapper<GisOutfall> wrapper, String status) {
        if (StringUtils.isBlank(status)) {
            return;
        }
        if ("NONE".equals(status)) {
            List<Long> analyzedIds = resultMapper.selectList(Wrappers.lambdaQuery(GisOutfallTopologyResult.class)
                    .select(GisOutfallTopologyResult::getOutfallId))
                .stream()
                .map(GisOutfallTopologyResult::getOutfallId)
                .toList();
            wrapper.notIn(!analyzedIds.isEmpty(), GisOutfall::getOutfallId, analyzedIds);
            return;
        }
        List<Long> statusIds = selectOutfallIdsByStatus(status);
        wrapper.in(GisOutfall::getOutfallId, statusIds.isEmpty() ? List.of(-1L) : statusIds);
    }

    /**
     * 触发全量排口拓扑重算，后台异步执行，接口立即返回。
     * <p>标记键TTL为短时长，运行期间由本方法的续期线程保持；进程非正常退出后标记键最长TTL内自动失效，不会长期阻塞。</p>
     *
     * @param force 是否对已分析成功的排口重新分析：true 全部重算，false 跳过已成功的排口
     */
    public void triggerRecomputeAll(boolean force) {
        if (!RedisUtils.setObjectIfAbsent(RECOMPUTE_LOCK_KEY, "running", RECOMPUTE_LOCK_TTL)) {
            throw new ServiceException("全量排口拓扑重算正在进行中，请勿重复触发");
        }
        recomputeExecutor.execute(() -> {
            ScheduledExecutorService renewExecutor = Executors.newSingleThreadScheduledExecutor(runnable -> {
                Thread thread = new Thread(runnable, "gis-outfall-topology-recompute-lock-renew");
                thread.setDaemon(true);
                return thread;
            });
            try {
                // 运行期间定期续期标记键，进程存活时锁不会过期，非正常退出后按TTL自动失效
                renewExecutor.scheduleAtFixedRate(() -> {
                    try {
                        RedisUtils.expire(RECOMPUTE_LOCK_KEY, RECOMPUTE_LOCK_TTL);
                    } catch (Exception e) {
                        log.warn("全量排口拓扑重算标记键续期失败", e);
                    }
                }, RECOMPUTE_LOCK_RENEW_INTERVAL.toSeconds(), RECOMPUTE_LOCK_RENEW_INTERVAL.toSeconds(), TimeUnit.SECONDS);
                // 后台线程无登录上下文，数据权限拦截器会报上下文缺失，重算口径为全量分析、忽略数据权限
                DataPermissionHelper.ignore(() -> recomputeAll(force));
            } catch (Exception e) {
                log.error("全量排口拓扑重算执行异常", e);
            } finally {
                renewExecutor.shutdownNow();
                RedisUtils.deleteObject(RECOMPUTE_LOCK_KEY);
            }
        });
    }

    /**
     * 触发单排口拓扑重算，后台异步执行，接口立即返回。
     *
     * @param outfallId 排口ID
     */
    public void triggerRecomputeOne(Long outfallId) {
        if (outfallId == null) {
            throw new ServiceException("排口ID不能为空");
        }
        GisOutfall outfall = outfallMapper.selectById(outfallId);
        if (outfall == null) {
            throw new ServiceException("排口不存在");
        }
        if (RedisUtils.isExistsObject(RECOMPUTE_LOCK_KEY)) {
            throw new ServiceException("全量排口拓扑重算正在进行中，请稍后再试");
        }
        GisOutfallTopologyResult existing = resultMapper.selectByOutfallId(outfallId);
        if (existing != null && GisTopologyAnalyzeStatusEnum.ANALYZING.getCode().equals(existing.getAnalyzeStatus())) {
            throw new ServiceException("该排口拓扑分析正在重新计算中，请稍后再试");
        }
        recomputeExecutor.execute(() ->
            // 后台线程无登录上下文，数据权限拦截器会报上下文缺失，重算口径为全量分析、忽略数据权限
            DataPermissionHelper.ignore(() -> recomputeSingle(outfallId)));
    }

    /**
     * 全量重算所有启用排口的拓扑分析结果，多个排口并行分析，单个失败不中断整体。
     *
     * @param force 是否对已分析成功的排口重新分析：true 全部重算，false 跳过已成功的排口
     */
    void recomputeAll(boolean force) {
        resetStaleAnalyzing();
        List<GisOutfall> outfalls = outfallMapper.selectList(Wrappers.lambdaQuery(GisOutfall.class)
            .eq(GisOutfall::getStatus, GisCommonStatusEnum.ENABLED.getCode())
            .orderByAsc(GisOutfall::getOutfallId));
        if (!force) {
            // 跳过已分析成功的排口，只重算未分析和失败的
            List<Long> completedIds = selectOutfallIdsByStatus(GisTopologyAnalyzeStatusEnum.COMPLETED.getCode());
            outfalls = outfalls.stream()
                .filter(outfall -> !completedIds.contains(outfall.getOutfallId()))
                .toList();
            log.info("全量排口拓扑重算跳过已分析成功排口数量：{}", completedIds.size());
        }
        log.info("全量排口拓扑重算开始，待分析排口数量：{}，并行线程数：{}", outfalls.size(), PARALLEL_WORKERS);
        List<Future<?>> futures = new ArrayList<>();
        for (GisOutfall outfall : outfalls) {
            futures.add(recomputeWorkerExecutor.submit(() ->
                // worker线程无登录上下文，数据权限拦截器会报上下文缺失，重算口径为全量分析、忽略数据权限
                DataPermissionHelper.ignore(() -> recomputeSingle(outfall.getOutfallId()))));
        }
        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("全量排口拓扑重算等待被中断");
                break;
            } catch (ExecutionException e) {
                log.error("全量排口拓扑重算工作任务异常", e.getCause());
            }
        }
        log.info("全量排口拓扑重算结束");
    }

    /**
     * 查询指定分析状态的排口ID集合。
     *
     * @param status 分析状态编码
     * @return 排口ID集合
     */
    private List<Long> selectOutfallIdsByStatus(String status) {
        return resultMapper.selectList(Wrappers.lambdaQuery(GisOutfallTopologyResult.class)
                .select(GisOutfallTopologyResult::getOutfallId)
                .eq(GisOutfallTopologyResult::getAnalyzeStatus, status))
            .stream()
            .map(GisOutfallTopologyResult::getOutfallId)
            .toList();
    }

    /**
     * 重算单个排口的拓扑分析结果，先标记分析中，成功写结果，失败记原因。
     *
     * @param outfallId 排口ID
     */
    void recomputeSingle(Long outfallId) {
        GisOutfallVo source = outfallMapper.selectVoById(outfallId);
        if (source == null) {
            log.warn("排口拓扑重算跳过不存在的排口，outfallId：{}", outfallId);
            return;
        }
        relationResponseAssembler.enrichOutfalls(List.of(source));
        saveResult(outfallId, source.getOutfallCode(), GisTopologyAnalyzeStatusEnum.ANALYZING, null, null);
        try {
            GisOutfallDrainageUserAnalysisVo analysis = computeAnalysis(source);
            saveResult(outfallId, source.getOutfallCode(), GisTopologyAnalyzeStatusEnum.COMPLETED,
                JsonUtils.toJsonString(analysis), null);
        } catch (Exception e) {
            log.error("排口拓扑重算失败，outfallId：{}", outfallId, e);
            saveResult(outfallId, source.getOutfallCode(), GisTopologyAnalyzeStatusEnum.FAILED,
                null, truncateErrorMsg(e.getMessage()));
        }
    }

    /**
     * 解析分析起点排口，ID 优先，编号仅在未传 ID 时兜底。
     *
     * @param outfallId   排口ID
     * @param outfallCode 排口编号
     * @return 分析起点排口
     */
    private GisOutfallVo resolveSourceOutfall(Long outfallId, String outfallCode) {
        GisOutfallVo source;
        if (outfallId != null) {
            source = outfallMapper.selectVoById(outfallId);
        } else if (StringUtils.isNotBlank(StringUtils.trim(outfallCode))) {
            source = outfallMapper.selectVoByOutfallCode(StringUtils.trim(outfallCode));
        } else {
            throw new ServiceException("排口ID或排口编号至少传入一个");
        }
        if (source == null) {
            throw new ServiceException("排口不存在");
        }
        relationResponseAssembler.enrichOutfalls(List.of(source));
        return source;
    }

    /**
     * 实时计算排口上游排水户拓扑分析结果（沿启用管网按终点节点→起点节点BFS追溯）。
     *
     * @param source 分析起点排口
     * @return 拓扑分析结果
     */
    private GisOutfallDrainageUserAnalysisVo computeAnalysis(GisOutfallVo source) {
        String rootNode = requireNodeCode(source);
        LinkedHashSet<String> nodeCodes = new LinkedHashSet<>();
        nodeCodes.add(rootNode);
        List<GisPipelineVo> traversedPipelines = new ArrayList<>();
        List<String> frontier = List.of(rootNode);
        while (!frontier.isEmpty()) {
            List<GisPipelineVo> pipelines = pipelineMapper.selectEnabledByEndNodeCodes(frontier);
            traversedPipelines.addAll(pipelines);
            List<String> candidates = new ArrayList<>();
            for (GisPipelineVo pipeline : pipelines) {
                String startNode = StringUtils.trim(pipeline.getStartNodeId());
                if (StringUtils.isNotBlank(startNode) && !nodeCodes.contains(startNode)
                    && !candidates.contains(startNode)) {
                    candidates.add(startNode);
                }
            }
            frontier = expandExistingNodes(candidates, nodeCodes);
        }
        List<GisOutfallVo> linkedOutfalls = outfallMapper.selectEnabledDrainageUsersByNodeCodes(nodeCodes);
        LinkedHashSet<Long> enterpriseIds = linkedOutfalls.stream()
            .map(GisOutfallVo::getTargetId)
            .filter(Objects::nonNull)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        List<GisEnterpriseBriefVo> drainageUsers = enterpriseMapper.selectEnterpriseVoByIds(enterpriseIds).stream()
            .map(GisEnterpriseBriefVo::from)
            .toList();
        List<GisPipelineFlowLineVo> flowLines = buildFlowLines(traversedPipelines);
        GisOutfallDrainageUserAnalysisVo result = new GisOutfallDrainageUserAnalysisVo();
        result.setOutfall(source);
        result.setNodeCodes(new ArrayList<>(nodeCodes));
        result.setDrainageUsers(drainageUsers == null ? new ArrayList<>() : drainageUsers);
        result.setFlowLines(flowLines == null ? new ArrayList<>() : flowLines);
        result.setTotal((long) result.getDrainageUsers().size());
        result.setAnalyzeTime(LocalDateTime.now());
        return result;
    }

    /**
     * 校验候选节点真实存在后才纳入追溯，拦截节点表中不存在的幽灵编号
     * （如导入产生的占位符"&lt;空&gt;"），避免沿无效编号扩散到无关管网。
     *
     * @param candidates 本层收集的上游候选节点编号
     * @param nodeCodes  已确认的可达节点编号集合（去重）
     * @return 真实存在且新发现的节点编号，作为下一层追溯边界
     */
    private List<String> expandExistingNodes(List<String> candidates, LinkedHashSet<String> nodeCodes) {
        if (candidates.isEmpty()) {
            return List.of();
        }
        Set<String> existing = pipelineNodeMapper.selectExistingNodeCodes(candidates);
        List<String> next = new ArrayList<>();
        for (String candidate : candidates) {
            if (existing.contains(candidate) && nodeCodes.add(candidate)) {
                next.add(candidate);
            }
        }
        return next;
    }

    /**
     * 校验并返回排口节点编号。
     *
     * @param source 分析起点排口
     * @return 节点编号
     */
    private String requireNodeCode(GisOutfallVo source) {
        String nodeCode = StringUtils.trim(source.getOutfallNodeCode());
        if (StringUtils.isBlank(nodeCode)) {
            throw new ServiceException("排口未配置节点编号");
        }
        return nodeCode;
    }

    /**
     * 组装拓扑路径涉及的管网流向线，缺少起点或终点坐标的线段跳过。
     *
     * @param pipelines 遍历到的启用管网列表
     * @return 管网流向线列表
     */
    private List<GisPipelineFlowLineVo> buildFlowLines(List<GisPipelineVo> pipelines) {
        if (pipelines == null || pipelines.isEmpty()) {
            return List.of();
        }
        Set<String> nodeCodes = pipelines.stream()
            .flatMap(pipeline -> Stream.of(pipeline.getStartNodeId(), pipeline.getEndNodeId()))
            .filter(StringUtils::isNotBlank)
            .collect(Collectors.toSet());
        Map<String, GisPipelineNodeVo> nodeMap = pipelineNodeMapper.selectVoMapByNodeCodes(nodeCodes);
        if (nodeMap == null) {
            nodeMap = Map.of();
        }
        List<GisPipelineFlowLineVo> flowLines = new ArrayList<>();
        for (GisPipelineVo pipeline : pipelines) {
            String startNodeCode = StringUtils.trim(pipeline.getStartNodeId());
            String endNodeCode = StringUtils.trim(pipeline.getEndNodeId());
            GisPipelineNodeVo startNode = StringUtils.isBlank(startNodeCode) ? null : nodeMap.get(startNodeCode);
            GisPipelineNodeVo endNode = StringUtils.isBlank(endNodeCode) ? null : nodeMap.get(endNodeCode);
            if (startNode == null || endNode == null
                || startNode.getLongitude() == null || startNode.getLatitude() == null
                || endNode.getLongitude() == null || endNode.getLatitude() == null) {
                continue;
            }
            GisPipelineFlowLineVo line = new GisPipelineFlowLineVo();
            line.setPipelineId(pipeline.getPipelineId());
            line.setPipelineCode(pipeline.getPipelineCode());
            line.setTotalLength(pipeline.getTotalLength());
            line.setPipeMaterial(pipeline.getPipeMaterial());
            line.setStartBurialDepth(pipeline.getStartBurialDepth());
            line.setEndBurialDepth(pipeline.getEndBurialDepth());
            line.setStartLongitude(startNode.getLongitude());
            line.setStartLatitude(startNode.getLatitude());
            line.setEndLongitude(endNode.getLongitude());
            line.setEndLatitude(endNode.getLatitude());
            line.setFlowDirection(pipeline.getFlowDirection());
            flowLines.add(line);
        }
        return flowLines;
    }

    /**
     * 查询指定排口的固化分析结果详情（不触发计算，仅读取固化数据）。
     *
     * @param outfallId 排口ID
     * @return 排口上游排水户拓扑分析结果
     */
    public GisOutfallDrainageUserAnalysisVo queryResultDetail(Long outfallId) {
        if (outfallId == null) {
            throw new ServiceException("排口ID不能为空");
        }
        GisOutfallTopologyResult result = resultMapper.selectByOutfallId(outfallId);
        if (result == null) {
            throw new ServiceException("该排口尚未进行拓扑分析");
        }
        GisOutfallDrainageUserAnalysisVo analysis = parseCachedResult(result);
        if (analysis == null) {
            throw new ServiceException("该排口拓扑分析结果不可用，请重新分析");
        }
        analysis.setAnalyzeTime(result.getAnalyzeTime());
        return analysis;
    }

    /**
     * 反序列化固化结果，异常时返回 {@code null} 走兜底实时计算。
     *
     * @param result 结果固化记录
     * @return 拓扑分析结果，JSON缺失或解析失败时返回 {@code null}
     */
    private GisOutfallDrainageUserAnalysisVo parseCachedResult(GisOutfallTopologyResult result) {
        if (StringUtils.isBlank(result.getResultJson())) {
            return null;
        }
        try {
            GisOutfallDrainageUserAnalysisVo analysis = JsonUtils.parseObject(result.getResultJson(),
                GisOutfallDrainageUserAnalysisVo.class);
            if (analysis == null) {
                return null;
            }
            analysis.setAnalyzeTime(result.getAnalyzeTime());
            return analysis;
        } catch (Exception e) {
            log.warn("排口拓扑固化结果解析失败，走兜底实时计算，outfallId：{}", result.getOutfallId(), e);
            return null;
        }
    }

    /**
     * 保存排口拓扑分析结果，无记录时新增，有记录时按排口ID覆盖更新。
     *
     * @param outfallId   排口ID
     * @param outfallCode 排口编号
     * @param status      分析状态
     * @param resultJson  分析结果JSON，非完成状态可传 {@code null}（分析中不覆盖已有结果）
     * @param errorMsg    失败原因
     */
    private void saveResult(Long outfallId, String outfallCode, GisTopologyAnalyzeStatusEnum status,
                            String resultJson, String errorMsg) {
        GisOutfallTopologyResult existing = resultMapper.selectByOutfallId(outfallId);
        if (existing == null) {
            GisOutfallTopologyResult entity = new GisOutfallTopologyResult();
            entity.setOutfallId(outfallId);
            entity.setOutfallCode(outfallCode);
            entity.setAnalyzeStatus(status.getCode());
            entity.setResultJson(resultJson);
            entity.setErrorMsg(errorMsg);
            entity.setAnalyzeTime(LocalDateTime.now());
            resultMapper.insert(entity);
            return;
        }
        resultMapper.update(null, Wrappers.lambdaUpdate(GisOutfallTopologyResult.class)
            .eq(GisOutfallTopologyResult::getOutfallId, outfallId)
            .set(GisOutfallTopologyResult::getOutfallCode, outfallCode)
            .set(GisOutfallTopologyResult::getAnalyzeStatus, status.getCode())
            .set(resultJson != null, GisOutfallTopologyResult::getResultJson, resultJson)
            .set(GisOutfallTopologyResult::getErrorMsg, errorMsg)
            .set(GisOutfallTopologyResult::getAnalyzeTime, LocalDateTime.now()));
    }

    /**
     * 重置遗留的分析中记录，避免服务重启后排口永久卡"分析中"。
     */
    private void resetStaleAnalyzing() {
        resultMapper.update(null, Wrappers.lambdaUpdate(GisOutfallTopologyResult.class)
            .eq(GisOutfallTopologyResult::getAnalyzeStatus, GisTopologyAnalyzeStatusEnum.ANALYZING.getCode())
            .set(GisOutfallTopologyResult::getAnalyzeStatus, GisTopologyAnalyzeStatusEnum.FAILED.getCode())
            .set(GisOutfallTopologyResult::getErrorMsg, "上次分析被中断，已由全量重算重置"));
    }

    /**
     * 截断失败原因到数据库字段允许长度。
     *
     * @param errorMsg 原始失败原因
     * @return 截断后的失败原因
     */
    private String truncateErrorMsg(String errorMsg) {
        String message = StringUtils.isBlank(errorMsg) ? "未知异常" : errorMsg;
        return message.length() <= ERROR_MSG_MAX_LENGTH ? message : message.substring(0, ERROR_MSG_MAX_LENGTH);
    }
}
