package org.dromara.gis.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.domain.vo.GisPipelineVo;
import org.dromara.gis.enums.GisInspectionBizTypeEnum;
import org.dromara.gis.enums.GisMapBizTypeEnum;
import org.dromara.gis.enums.GisPipelineTypeEnum;
import org.dromara.gis.mapper.GisPipelineMapper;
import org.dromara.gis.mapper.GisPipelineNodeMapper;
import org.dromara.gis.service.IGisInspectionRecordService;
import org.dromara.gis.service.IGisPipelineService;
import org.dromara.system.api.BusinessCodeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 管网基础信息Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class GisPipelineServiceImpl implements IGisPipelineService {

    private static final int IMPORT_BATCH_SIZE = 500;

    /**
     * 入库进度日志输出间隔（条）。
     */
    private static final int IMPORT_PROGRESS_INTERVAL = 5_000;
    private static final double EARTH_RADIUS_METERS = 6371008.8D;

    private final GisPipelineMapper pipelineMapper;
    private final GisPipelineNodeMapper pipelineNodeMapper;
    private final BusinessCodeService businessCodeService;
    private final IGisInspectionRecordService inspectionRecordService;
    private final GisParkDeptResolver parkDeptResolver;

    /**
     * 查询管网基础信息。
     *
     * @param pipelineId 管网ID
     * @return 管网基础信息
     */
    @Override
    public GisPipelineVo queryById(Long pipelineId) {
        GisPipelineVo vo = pipelineMapper.selectVoById(pipelineId);
        enrichEndpointNodes(vo == null ? List.of() : List.of(vo));
        return vo;
    }

    /**
     * 分页查询管网基础信息列表。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 管网基础信息分页列表
     */
    @Override
    public PageResult<GisPipelineVo> queryPageList(GisPipelineBo bo, PageQuery pageQuery) {
        Page<GisPipelineVo> result = pipelineMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        enrichEndpointNodes(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询管网基础信息列表。
     *
     * @param bo 查询条件
     * @return 管网基础信息列表
     */
    @Override
    public List<GisPipelineVo> queryList(GisPipelineBo bo) {
        List<GisPipelineVo> records = pipelineMapper.selectVoList(buildQueryWrapper(bo));
        enrichEndpointNodes(records);
        return records;
    }

    /**
     * 补全管网起点和终点节点。
     *
     * @param records 管网响应列表
     */
    private void enrichEndpointNodes(List<GisPipelineVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<String> nodeCodes = new ArrayList<>();
        records.forEach(item -> {
            if (item != null && StringUtils.isNotBlank(item.getStartNodeId())) {
                nodeCodes.add(item.getStartNodeId());
            }
            if (item != null && StringUtils.isNotBlank(item.getEndNodeId())) {
                nodeCodes.add(item.getEndNodeId());
            }
        });
        if (nodeCodes.isEmpty()) {
            return;
        }
        Map<String, GisPipelineNodeVo> nodeMap = pipelineNodeMapper.selectVoMapByNodeCodes(nodeCodes);
        records.forEach(item -> fillEndpointNode(item, nodeMap));
    }

    /**
     * 填充单条管网的起点和终点节点。
     *
     * @param pipeline 管网响应
     * @param nodeMap  节点映射
     */
    private static void fillEndpointNode(GisPipelineVo pipeline, Map<String, GisPipelineNodeVo> nodeMap) {
        if (pipeline == null) {
            return;
        }
        GisPipelineNodeVo startNode = StringUtils.isBlank(pipeline.getStartNodeId()) || nodeMap == null
            ? null
            : nodeMap.get(pipeline.getStartNodeId());
        pipeline.setStartNode(startNode);
        pipeline.setStartNodeName(startNode == null ? null : startNode.getPipelineNodeName());
        GisPipelineNodeVo endNode = StringUtils.isBlank(pipeline.getEndNodeId()) || nodeMap == null
            ? null
            : nodeMap.get(pipeline.getEndNodeId());
        pipeline.setEndNode(endNode);
        pipeline.setEndNodeName(endNode == null ? null : endNode.getPipelineNodeName());
    }

    /**
     * 构建管网查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisPipeline> buildQueryWrapper(GisPipelineBo bo) {
        GisPipelineBo query = bo == null ? new GisPipelineBo() : bo;
        return Wrappers.lambdaQuery(GisPipeline.class)
            .like(StringUtils.isNotBlank(query.getPipelineName()), GisPipeline::getPipelineName, query.getPipelineName())
            .eq(StringUtils.isNotBlank(query.getPipelineCode()), GisPipeline::getPipelineCode, query.getPipelineCode())
            .eq(StringUtils.isNotBlank(query.getPipelineType()), GisPipeline::getPipelineType, query.getPipelineType())
            .eq(StringUtils.isNotBlank(query.getStartNodeId()), GisPipeline::getStartNodeId, query.getStartNodeId())
            .eq(StringUtils.isNotBlank(query.getEndNodeId()), GisPipeline::getEndNodeId, query.getEndNodeId())
            .eq(query.getDeptId() != null, GisPipeline::getDeptId, query.getDeptId())
            .eq(StringUtils.isNotBlank(query.getStatus()), GisPipeline::getStatus, query.getStatus())
            .orderByAsc(GisPipeline::getPipelineId);
    }

    /**
     * 新增管网基础信息。
     *
     * @param bo 管网基础信息
     * @return 是否新增成功
     */
    @Override
    public Boolean insertByBo(GisPipelineBo bo) {
        GisPipeline add = MapstructUtils.convert(bo, GisPipeline.class);
        if (add != null) {
            add.setPipelineCode(GisBusinessCodeSupport.generateWhenBlank(add.getPipelineCode(), businessCodeService,
                GisMapBizTypeEnum.PIPELINE, code -> pipelineMapper.existsByPipelineCode(code, null)));
        }
        validEntityBeforeSave(add);
        boolean flag = pipelineMapper.insert(add) > 0;
        if (flag) {
            bo.setPipelineId(add.getPipelineId());
        }
        return flag;
    }

    /**
     * 修改管网基础信息。
     *
     * @param bo 管网基础信息
     * @return 是否修改成功
     */
    @Override
    public Boolean updateByBo(GisPipelineBo bo) {
        GisPipeline update = MapstructUtils.convert(bo, GisPipeline.class);
        validEntityBeforeSave(update);
        return pipelineMapper.updateById(update) > 0;
    }

    /**
     * 修改管网状态。
     *
     * @param pipelineId 管网ID
     * @param status     状态
     * @return 是否修改成功
     */
    @Override
    public Boolean updateStatus(Long pipelineId, String status) {
        GisValidationSupport.validStatus(status);
        GisPipeline update = new GisPipeline();
        update.setPipelineId(pipelineId);
        update.setStatus(status);
        return pipelineMapper.updateById(update) > 0;
    }

    /**
     * 保存前校验管网基础信息。
     *
     * @param entity 管网基础信息
     */
    private void validEntityBeforeSave(GisPipeline entity) {
        if (entity == null) {
            throw new ServiceException("管网信息不能为空");
        }
        if (StringUtils.isBlank(entity.getPipelineName())) {
            throw new ServiceException("管网名称不能为空");
        }
        if (StringUtils.isNotBlank(entity.getPipelineCode())
            && pipelineMapper.existsByPipelineCode(entity.getPipelineCode(), entity.getPipelineId())) {
            throw new ServiceException("管网编号已存在");
        }
        if (StringUtils.isNotBlank(entity.getPipelineType()) && !GisPipelineTypeEnum.isValid(entity.getPipelineType())) {
            throw new ServiceException("管网类型不合法");
        }
        GisValidationSupport.validStatus(entity.getStatus());
        GisValidationSupport.validNonNegative(entity.getTotalLength(), "管网长度");
        GisValidationSupport.validNonNegative(entity.getPipeDiameter(), "管径");
        GisValidationSupport.validNonNegative(entity.getStartBurialDepth(), "起点埋深");
        GisValidationSupport.validNonNegative(entity.getEndBurialDepth(), "终点埋深");
        validEndpointNodes(entity);
    }

    /**
     * 校验管网起点和终点节点。
     *
     * @param entity 管网基础信息
     */
    private void validEndpointNodes(GisPipeline entity) {
        if (StringUtils.isBlank(entity.getStartNodeId())) {
            throw new ServiceException("起点节点不能为空");
        }
        if (StringUtils.isBlank(entity.getEndNodeId())) {
            throw new ServiceException("终点节点不能为空");
        }
        if (Objects.equals(entity.getStartNodeId(), entity.getEndNodeId())) {
            throw new ServiceException("起点节点和终点节点不能相同");
        }
        validEndpointNode(entity, entity.getStartNodeId(), "起点节点");
        validEndpointNode(entity, entity.getEndNodeId(), "终点节点");
    }

    /**
     * 校验单个管网端点节点。
     *
     * @param pipeline 管网基础信息
     * @param nodeCode 节点编号
     * @param label    节点标签
     */
    private void validEndpointNode(GisPipeline pipeline, String nodeCode, String label) {
        GisPipelineNodeVo node = pipelineNodeMapper.selectVoByNodeCode(nodeCode);
        if (node == null) {
            throw new ServiceException(label + "不存在");
        }
        if (pipeline.getDeptId() != null && node.getDeptId() != null && !Objects.equals(pipeline.getDeptId(), node.getDeptId())) {
            throw new ServiceException(label + "所属园区与管网不一致");
        }
    }

    /**
     * 校验并批量删除管网基础信息。
     *
     * @param ids     管网ID集合
     * @param isValid 是否进行有效性校验
     * @return 是否删除成功
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        List<GisPipeline> records = pipelineMapper.selectByIds(ids);
        boolean result = pipelineMapper.deleteByIds(records.stream().map(GisPipeline::getPipelineId).toList()) > 0;
        if (result) {
            inspectionRecordService.deleteByBiz(GisInspectionBizTypeEnum.PIPELINE.getCode(),
                records.stream().map(GisPipeline::getPipelineId).toList());
            GisBusinessCodeSupport.recycleDeletedCodes(records, GisPipeline::getPipelineCode, businessCodeService,
                GisMapBizTypeEnum.PIPELINE);
        }
        return result;
    }

    @Override
    public GisPipelineVo getInfo(GisPipelineBo gisPipelineBo) {
        GisPipelineBo query = gisPipelineBo == null ? new GisPipelineBo() : gisPipelineBo;
        if (query.getPipelineId() == null
            && StringUtils.isBlank(query.getStartNodeId())
            && StringUtils.isBlank(query.getEndNodeId())) {
            throw new ServiceException("查询条件不能为空");
        }
        LambdaQueryWrapper<GisPipeline> wrapper = new LambdaQueryWrapper<>();
        if (query.getPipelineId() != null) {
            wrapper.eq(GisPipeline::getPipelineId, query.getPipelineId());
        }
        if (StringUtils.isNotEmpty(query.getStartNodeId())) {
            wrapper.eq(GisPipeline::getStartNodeId, query.getStartNodeId());
        }
        if (StringUtils.isNotEmpty(query.getEndNodeId())) {
            wrapper.eq(GisPipeline::getEndNodeId, query.getEndNodeId());
        }
        GisPipelineVo vo = pipelineMapper.selectVoOne(wrapper);
        enrichEndpointNodes(vo == null ? List.of() : List.of(vo));
        return vo;
    }

    @Override
    public Boolean importExcelRows(List<GisPipelineBo> rows) {
        if (rows == null || rows.isEmpty()) {
            return true;
        }
        Map<String, GisPipelineNodeVo> endpointNodeMap = loadImportEndpointNodes(rows);
        List<GisPipeline> pipelines = rows.stream()
            .map(bo -> buildImportedPipeline(bo, endpointNodeMap))
            .toList();
        for (int fromIndex = 0; fromIndex < pipelines.size(); fromIndex += IMPORT_BATCH_SIZE) {
            int toIndex = Math.min(fromIndex + IMPORT_BATCH_SIZE, pipelines.size());
            saveImportedPipelinesByCode(pipelines.subList(fromIndex, toIndex));
        }
        return true;
    }

    /**
     * SHP 导入管线批量入库：编码已存在跳过，批内编码去重（首条胜出），分批插入。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importShpPipelines(List<GisPipeline> pipelines) {
        if (CollUtil.isEmpty(pipelines)) {
            return 0;
        }
        Map<String, GisPipeline> uniquePipelines = new LinkedHashMap<>();
        pipelines.forEach(pipeline -> uniquePipelines.putIfAbsent(pipeline.getPipelineCode(), pipeline));
        List<GisPipeline> uniqueList = new ArrayList<>(uniquePipelines.values());
        Long deptId = parkDeptResolver.resolveCurrentParkDeptId();
        long importStart = System.currentTimeMillis();
        int inserted = 0;
        int lastLogged = 0;
        int total = uniqueList.size();
        log.info("【importShpPipelines】管线入库开始: 共 {} 条（批内去重后）", total);
        for (int fromIndex = 0; fromIndex < total; fromIndex += IMPORT_BATCH_SIZE) {
            int toIndex = Math.min(fromIndex + IMPORT_BATCH_SIZE, total);
            List<GisPipeline> batch = uniqueList.subList(fromIndex, toIndex);
            batch.forEach(pipeline -> {
                pipeline.setDeptId(deptId);
                pipeline.setStatus(SystemConstants.NORMAL);
            });
            Set<String> batchCodes = batch.stream()
                .map(GisPipeline::getPipelineCode)
                .collect(Collectors.toSet());
            Set<String> existingCodes = pipelineMapper.selectList(Wrappers.lambdaQuery(GisPipeline.class)
                    .in(GisPipeline::getPipelineCode, batchCodes))
                .stream()
                .map(GisPipeline::getPipelineCode)
                .collect(Collectors.toSet());
            List<GisPipeline> toInsert = batch.stream()
                .filter(pipeline -> !existingCodes.contains(pipeline.getPipelineCode()))
                .toList();
            if (!toInsert.isEmpty()) {
                pipelineMapper.insertBatch(toInsert, IMPORT_BATCH_SIZE);
                inserted += toInsert.size();
            }
            if (toIndex - lastLogged >= IMPORT_PROGRESS_INTERVAL || toIndex >= total) {
                log.info("【importShpPipelines】管线入库进度: {}/{} (已插入 {})", toIndex, total, inserted);
                lastLogged = toIndex;
            }
        }
        log.info("【importShpPipelines】管线入库完成: 插入 {}, 跳过重复 {}, 耗时 {}ms",
            inserted, total - inserted, System.currentTimeMillis() - importStart);
        return inserted;
    }

    /**
     * 构建导入管网实体。
     *
     * @param bo     管线Excel行
     * @param endpointNodeMap 起终点节点映射
     * @return 管网实体
     */
    private GisPipeline buildImportedPipeline(GisPipelineBo bo, Map<String, GisPipelineNodeVo> endpointNodeMap) {
        GisPipeline pipeline = new GisPipeline();
        pipeline.setPipelineId(IdUtil.getSnowflakeNextId());
        pipeline.setDeptId(bo.getDeptId());
        pipeline.setPipelineCode(bo.getStartNodeId() + "_" + bo.getEndNodeId());
        pipeline.setPipelineName(bo.getPipelineName());
        pipeline.setPipelineType(bo.getPipelineType());
        pipeline.setRegionName(bo.getRegionName());
        pipeline.setStartNodeId(bo.getStartNodeId());
        pipeline.setEndNodeId(bo.getEndNodeId());
        pipeline.setTotalLength(resolveImportedLength(bo, endpointNodeMap));
        pipeline.setPipeDiameter(bo.getPipeDiameter());
        pipeline.setPipeMaterial(bo.getPipeMaterial());
        pipeline.setStartBurialDepth(bo.getStartBurialDepth());
        pipeline.setEndBurialDepth(bo.getEndBurialDepth());
        pipeline.setFlowDirection(bo.getFlowDirection());
        pipeline.setStatus(SystemConstants.NORMAL);
        return pipeline;
    }

    /**
     * 加载需要补算长度的导入端点节点。
     *
     * @param rows Excel导入行
     * @return 节点编号到节点视图对象的映射
     */
    private Map<String, GisPipelineNodeVo> loadImportEndpointNodes(List<GisPipelineBo> rows) {
        List<String> nodeCodes = new ArrayList<>();
        rows.forEach(item -> {
            if (item != null && item.getTotalLength() == null) {
                if (StringUtils.isNotBlank(item.getStartNodeId())) {
                    nodeCodes.add(item.getStartNodeId());
                }
                if (StringUtils.isNotBlank(item.getEndNodeId())) {
                    nodeCodes.add(item.getEndNodeId());
                }
            }
        });
        if (nodeCodes.isEmpty()) {
            return Map.of();
        }
        Map<String, GisPipelineNodeVo> nodeMap = pipelineNodeMapper.selectVoMapByNodeCodes(nodeCodes);
        return nodeMap == null ? Map.of() : nodeMap;
    }

    /**
     * 解析导入管网长度，优先使用Excel长度，空值时按起终点坐标补算。
     *
     * @param bo              管线Excel行
     * @param endpointNodeMap 起终点节点映射
     * @return 管网长度，单位米
     */
    private Double resolveImportedLength(GisPipelineBo bo, Map<String, GisPipelineNodeVo> endpointNodeMap) {
        if (bo.getTotalLength() != null) {
            return bo.getTotalLength();
        }
        if (endpointNodeMap == null || endpointNodeMap.isEmpty()) {
            return null;
        }
        GisPipelineNodeVo startNode = endpointNodeMap.get(bo.getStartNodeId());
        GisPipelineNodeVo endNode = endpointNodeMap.get(bo.getEndNodeId());
        if (!hasCoordinate(startNode) || !hasCoordinate(endNode)) {
            return null;
        }
        double distanceMeters = distanceMeters(startNode.getLongitude(), startNode.getLatitude(),
            endNode.getLongitude(), endNode.getLatitude());
        return Math.round(distanceMeters * 10D) / 10D;
    }

    /**
     * 判断节点是否有合法经纬度。
     *
     * @param node 管网节点
     * @return true 表示经纬度完整且在合法范围内
     */
    private static boolean hasCoordinate(GisPipelineNodeVo node) {
        return node != null
            && isValidLongitude(node.getLongitude())
            && isValidLatitude(node.getLatitude());
    }

    /**
     * 判断经度是否合法。
     *
     * @param longitude 经度
     * @return true 表示经度在[-180, 180]范围内
     */
    private static boolean isValidLongitude(Double longitude) {
        return longitude != null && Double.isFinite(longitude) && longitude >= -180D && longitude <= 180D;
    }

    /**
     * 判断纬度是否合法。
     *
     * @param latitude 纬度
     * @return true 表示纬度在[-90, 90]范围内
     */
    private static boolean isValidLatitude(Double latitude) {
        return latitude != null && Double.isFinite(latitude) && latitude >= -90D && latitude <= 90D;
    }

    /**
     * 按经纬度计算球面距离。
     *
     * @param longitude1 起点经度
     * @param latitude1  起点纬度
     * @param longitude2 终点经度
     * @param latitude2  终点纬度
     * @return 距离，单位米
     */
    private static double distanceMeters(Double longitude1, Double latitude1, Double longitude2, Double latitude2) {
        double lat1 = Math.toRadians(latitude1);
        double lat2 = Math.toRadians(latitude2);
        double deltaLat = Math.toRadians(latitude2 - latitude1);
        double deltaLon = Math.toRadians(longitude2 - longitude1);
        double a = Math.sin(deltaLat / 2D) * Math.sin(deltaLat / 2D)
            + Math.cos(lat1) * Math.cos(lat2) * Math.sin(deltaLon / 2D) * Math.sin(deltaLon / 2D);
        double c = 2D * Math.atan2(Math.sqrt(a), Math.sqrt(1D - a));
        return EARTH_RADIUS_METERS * c;
    }

    /**
     * 按管网编号批量保存导入管网。
     *
     * @param pipelines 导入管网列表
     */
    private void saveImportedPipelinesByCode(List<GisPipeline> pipelines) {
        Map<String, GisPipeline> importingMap = new LinkedHashMap<>();
        pipelines.forEach(pipeline -> importingMap.put(pipeline.getPipelineCode(), pipeline));
        if (importingMap.isEmpty()) {
            return;
        }
        List<GisPipeline> existingRecords = pipelineMapper.selectList(Wrappers.lambdaQuery(GisPipeline.class)
            .in(GisPipeline::getPipelineCode, importingMap.keySet()));
        Map<String, GisPipeline> existingMap = new HashMap<>();
        if (existingRecords != null) {
            existingRecords.forEach(item -> existingMap.put(item.getPipelineCode(), item));
        }
        List<GisPipeline> insertRecords = new ArrayList<>();
        List<GisPipeline> updateRecords = new ArrayList<>();
        importingMap.forEach((pipelineCode, pipeline) -> {
            GisPipeline existing = existingMap.get(pipelineCode);
            if (existing == null) {
                insertRecords.add(pipeline);
                return;
            }
            pipeline.setPipelineId(existing.getPipelineId());
            updateRecords.add(pipeline);
        });
        if (!insertRecords.isEmpty()) {
            pipelineMapper.insertBatch(insertRecords, IMPORT_BATCH_SIZE);
        }
        if (!updateRecords.isEmpty()) {
            pipelineMapper.updateBatchById(updateRecords, IMPORT_BATCH_SIZE);
        }
    }

}
