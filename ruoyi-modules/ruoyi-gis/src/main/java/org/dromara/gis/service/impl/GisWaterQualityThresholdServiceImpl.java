package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.constant.GisWaterQualityWarningConstants;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisWaterQualityThreshold;
import org.dromara.gis.domain.GisWaterQualityThresholdSample;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdBo;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdManualCalcBo;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdSampleBo;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.param.GisWaterQualitySampleDetail;
import org.dromara.gis.domain.param.GisWaterQualitySamplePoint;
import org.dromara.gis.domain.param.GisWaterQualityThresholdResult;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdManualCalcResultVo;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdSampleVo;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdVo;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.dromara.gis.enums.GisWaterQualitySampleExcludeReasonEnum;
import org.dromara.gis.enums.GisWaterQualityThresholdCalcModeEnum;
import org.dromara.gis.enums.GisWaterQualityThresholdStatusEnum;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisWaterQualityThresholdMapper;
import org.dromara.gis.mapper.GisWaterQualityThresholdSampleMapper;
import org.dromara.gis.service.IGisWaterQualityThresholdService;
import org.dromara.gis.service.IGisWaterQualityWarningParamService;
import org.dromara.gis.service.support.GisWaterQualityPointDedup;
import org.dromara.gis.service.support.GisWaterQualityThresholdCalculator;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 水质自适应阈值Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class GisWaterQualityThresholdServiceImpl implements IGisWaterQualityThresholdService {

    /** 失败摘要最多保留的条数。 */
    private static final int MAX_FAILURE_DETAIL = 20;

    private final GisWaterQualityThresholdMapper thresholdMapper;
    private final GisWaterQualityThresholdSampleMapper sampleMapper;
    private final GisMonitorDataLatestMapper latestMapper;
    private final GisMonitorDeviceMapper deviceMapper;
    private final GisTdengineMonitorDataHistoryStore historyStore;
    private final IGisWaterQualityWarningParamService paramService;

    @Override
    public GisWaterQualityThreshold getUsableThreshold(Long deviceId, String metricCode) {
        if (deviceId == null || !GisWaterQualityMetricEnum.isSupported(metricCode)) {
            return null;
        }
        GisWaterQualityThreshold current = thresholdMapper.selectByDeviceAndMetric(deviceId, metricCode);
        if (current == null || current.getT2() == null) {
            return null;
        }
        if (!GisWaterQualityThresholdStatusEnum.OK.getCode().equals(current.getCalcStatus())) {
            return null;
        }
        return current;
    }

    @Override
    public int refreshDueThresholds(LocalDateTime now, int limit) {
        LocalDateTime moment = now == null ? LocalDateTime.now() : now;
        Map<Long, GisMonitorDevice> devices = loadCandidateDevices();
        if (devices.isEmpty()) {
            return 0;
        }
        int refreshed = 0;
        for (Map.Entry<Long, GisMonitorDevice> entry : devices.entrySet()) {
            if (refreshed >= limit) {
                break;
            }
            GisMonitorDevice device = entry.getValue();
            for (GisWaterQualityMetricEnum metric : GisWaterQualityMetricEnum.values()) {
                if (refreshed >= limit) {
                    break;
                }
                if (!thresholdMapper.isDue(device.getDeviceId(), metric.getCode(), moment)) {
                    continue;
                }
                if (refreshOne(device, metric, moment)) {
                    refreshed++;
                }
            }
        }
        return refreshed;
    }

    @Override
    public GisWaterQualityThresholdVo queryById(Long thresholdId) {
        if (thresholdId == null) {
            return null;
        }
        GisWaterQualityThresholdVo vo = thresholdMapper.selectVoById(thresholdId);
        enrichDisplayNames(vo == null ? List.of() : List.of(vo));
        return vo;
    }

    @Override
    public PageResult<GisWaterQualityThresholdVo> queryPageList(GisWaterQualityThresholdBo bo,
                                                               PageQuery pageQuery) {
        IPage<GisWaterQualityThresholdVo> page = thresholdMapper.selectVoPage(pageQuery.build(), buildWrapper(bo));
        enrichDisplayNames(page.getRecords());
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public List<GisWaterQualityThresholdVo> queryList(GisWaterQualityThresholdBo bo) {
        List<GisWaterQualityThresholdVo> records = thresholdMapper.selectVoList(buildWrapper(bo));
        enrichDisplayNames(records);
        return records;
    }

    @Override
    public GisWaterQualityThresholdManualCalcResultVo manualCalculate(GisWaterQualityThresholdManualCalcBo bo) {
        if (bo == null || bo.getBeginTime() == null || bo.getEndTime() == null) {
            throw new ServiceException("手动计算必须指定开始时间与结束时间");
        }
        LocalDateTime beginTime = bo.getBeginTime();
        LocalDateTime endTime = bo.getEndTime();
        if (!beginTime.isBefore(endTime)) {
            throw new ServiceException("手动计算的开始时间必须早于结束时间");
        }
        // 容量上限走算法参数表（与其它算法口径一致），可在参数页动态调整，无需重启
        GisWaterQualityAlgorithmParams params = paramService.effectiveParams();
        long spanDays = ChronoUnit.DAYS.between(beginTime, endTime);
        if (spanDays > params.manualCalcMaxWindowDays()) {
            throw new ServiceException("手动计算的时间跨度不能超过 " + params.manualCalcMaxWindowDays() + " 天");
        }
        List<GisWaterQualityMetricEnum> metrics = resolveMetrics(bo.getMetricCode());
        Map<Long, GisMonitorDevice> devices = resolveDevices(bo.getDeviceIds());
        if (devices.isEmpty()) {
            throw new ServiceException("未找到符合条件的水质监测设备");
        }
        if (devices.size() > params.manualCalcMaxDevices()) {
            throw new ServiceException("单次手动计算的设备数不能超过 " + params.manualCalcMaxDevices() + " 台");
        }
        LocalDateTime calcTime = LocalDateTime.now();
        int successCount = 0;
        int failureCount = 0;
        List<String> failures = new ArrayList<>();
        for (GisMonitorDevice device : devices.values()) {
            if (StringUtils.isBlank(device.getDeviceCode())) {
                failureCount += metrics.size();
                appendFailure(failures, device, null, "设备缺少设备编码");
                continue;
            }
            for (GisWaterQualityMetricEnum metric : metrics) {
                if (calculateAndPersist(device, metric, beginTime, endTime, calcTime,
                    GisWaterQualityThresholdCalcModeEnum.MANUAL)) {
                    successCount++;
                } else {
                    failureCount++;
                    appendFailure(failures, device, metric, "计算失败或无有效结果");
                }
            }
        }
        return GisWaterQualityThresholdManualCalcResultVo.builder()
            .deviceCount(devices.size())
            .combinationCount(devices.size() * metrics.size())
            .successCount(successCount)
            .failureCount(failureCount)
            .calcTime(calcTime)
            .failures(failures)
            .build();
    }

    @Override
    public PageResult<GisWaterQualityThresholdSampleVo> querySamplePageList(GisWaterQualityThresholdSampleBo bo,
                                                                            PageQuery pageQuery) {
        if (bo == null || bo.getThresholdId() == null) {
            return PageResult.build(List.of(), 0L);
        }
        // 先按部门数据权限校验阈值可见性：不可见的阈值不得返回任何样本
        GisWaterQualityThresholdVo threshold = thresholdMapper.selectVoById(bo.getThresholdId());
        if (threshold == null) {
            return PageResult.build(List.of(), 0L);
        }
        IPage<GisWaterQualityThresholdSampleVo> page = sampleMapper
            .selectVoPage(pageQuery.build(), buildSampleWrapper(bo));
        enrichSampleDisplayNames(page.getRecords(), threshold);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    /**
     * 记录手动计算的失败摘要，超过上限后不再追加。
     *
     * @param failures 失败摘要列表
     * @param device 设备
     * @param metric 指标，可为null
     * @param reason 失败原因
     */
    private void appendFailure(List<String> failures, GisMonitorDevice device,
                               GisWaterQualityMetricEnum metric, String reason) {
        if (failures.size() >= MAX_FAILURE_DETAIL) {
            return;
        }
        String metricPart = metric == null ? "" : " 指标=" + metric.getInfo();
        failures.add("设备=" + StringUtils.blankToDefault(device.getDeviceCode(), "-") + metricPart + "：" + reason);
    }

    /**
     * 解析手动计算的指标范围。
     *
     * @param metricCode 指标编码，可为空
     * @return 指标列表
     */
    private List<GisWaterQualityMetricEnum> resolveMetrics(String metricCode) {
        if (StringUtils.isBlank(metricCode)) {
            return List.of(GisWaterQualityMetricEnum.values());
        }
        GisWaterQualityMetricEnum metric = GisWaterQualityMetricEnum.of(metricCode);
        if (metric == null) {
            throw new ServiceException("不支持的指标编码：" + metricCode);
        }
        return List.of(metric);
    }

    /**
     * 解析手动计算的设备范围。
     *
     * @param deviceIds 设备ID集合，为空表示全部候选设备
     * @return 设备ID到设备的映射
     */
    private Map<Long, GisMonitorDevice> resolveDevices(List<Long> deviceIds) {
        if (deviceIds == null || deviceIds.isEmpty()) {
            return loadCandidateDevices();
        }
        List<Long> ids = deviceIds.stream()
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, GisMonitorDevice> devices = new LinkedHashMap<>();
        for (GisMonitorDevice device : deviceMapper.selectMonitorDevicesByIds(ids)) {
            if (device != null && device.getDeviceId() != null && StringUtils.isNotBlank(device.getDeviceCode())) {
                devices.put(device.getDeviceId(), device);
            }
        }
        return devices;
    }

    /**
     * 构建样本明细查询条件。
     *
     * @param bo 查询条件
     * @return 查询条件
     */
    private LambdaQueryWrapper<GisWaterQualityThresholdSample> buildSampleWrapper(GisWaterQualityThresholdSampleBo bo) {
        return Wrappers.lambdaQuery(GisWaterQualityThresholdSample.class)
            .eq(GisWaterQualityThresholdSample::getThresholdId, bo.getThresholdId())
            .eq(StringUtils.isNotBlank(bo.getMetricCode()),
                GisWaterQualityThresholdSample::getMetricCode, bo.getMetricCode())
            .eq(bo.getParticipable() != null,
                GisWaterQualityThresholdSample::getParticipable, bo.getParticipable())
            .orderByAsc(GisWaterQualityThresholdSample::getSampleTime)
            .orderByAsc(GisWaterQualityThresholdSample::getSampleId);
    }

    /**
     * 补全样本明细的展示字段。
     *
     * @param records 样本明细列表
     * @param threshold 所属阈值记录
     */
    private void enrichSampleDisplayNames(List<GisWaterQualityThresholdSampleVo> records,
                                          GisWaterQualityThresholdVo threshold) {
        if (records == null || records.isEmpty()) {
            return;
        }
        for (GisWaterQualityThresholdSampleVo record : records) {
            record.setDeviceName(threshold.getDeviceName());
            GisWaterQualityMetricEnum metric = GisWaterQualityMetricEnum.of(record.getMetricCode());
            record.setMetricName(metric == null ? null : metric.getInfo());
            GisWaterQualityThresholdCalcModeEnum mode = GisWaterQualityThresholdCalcModeEnum.of(record.getCalcMode());
            record.setCalcModeInfo(mode == null ? null : mode.getInfo());
            GisWaterQualitySampleExcludeReasonEnum reason =
                GisWaterQualitySampleExcludeReasonEnum.of(record.getExcludeReason());
            record.setExcludeReasonInfo(reason == null ? null : reason.getInfo());
        }
    }

    /**
     * 批量补全阈值列表的展示名。
     *
     * <p>{@code deviceName} 与 {@code metricName} 都不是 {@code gis_water_quality_threshold}
     * 的表字段：设备名按 {@code deviceId} 批量回填（避免逐行查询设备表），
     * 指标名由指标枚举直接给出。</p>
     *
     * @param records 阈值列表
     */
    private void enrichDisplayNames(List<GisWaterQualityThresholdVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> deviceIds = records.stream()
            .map(GisWaterQualityThresholdVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (!deviceIds.isEmpty()) {
            List<GisMonitorDeviceVo> devices = deviceMapper.selectVoByIds(deviceIds);
            if (devices != null && !devices.isEmpty()) {
                Map<Long, GisMonitorDeviceVo> deviceMap = devices.stream()
                    .filter(device -> device != null && device.getDeviceId() != null)
                    .collect(Collectors.toMap(GisMonitorDeviceVo::getDeviceId, device -> device, (left, right) -> left));
                for (GisWaterQualityThresholdVo record : records) {
                    GisMonitorDeviceVo device = deviceMap.get(record.getDeviceId());
                    if (device == null) {
                        continue;
                    }
                    record.setDeviceName(StringUtils.blankToDefault(device.getDeviceName(), ""));
                    // 阈值表里的 device_code 是冗余快照，设备改码后可能过期，以设备表为准
                    record.setDeviceCode(StringUtils.blankToDefault(device.getDeviceCode(), ""));
                }
            }
        }
        for (GisWaterQualityThresholdVo record : records) {
            GisWaterQualityMetricEnum metric = GisWaterQualityMetricEnum.of(record.getMetricCode());
            record.setMetricName(metric == null ? null : metric.getInfo());
            GisWaterQualityThresholdCalcModeEnum mode = GisWaterQualityThresholdCalcModeEnum.of(record.getCalcMode());
            record.setCalcModeInfo(mode == null ? null : mode.getInfo());
        }
    }

    /**
     * 重算单个 (设备, 指标) 的阈值并落库。
     *
     * <p>逐个组合独立处理并各自兜异常：一个设备的 TDengine 读取失败不应该中断整轮重算，
     * 否则一台异常设备会把后面所有设备的阈值都拖住。</p>
     *
     * @param device 设备
     * @param metric 指标
     * @param now 当前时刻
     * @return true 表示完成了一次重算（无论产出还是判定为样本不足）
     */
    private boolean refreshOne(GisMonitorDevice device, GisWaterQualityMetricEnum metric, LocalDateTime now) {
        GisWaterQualityAlgorithmParams params = paramService.effectiveParams();
        LocalDateTime windowStart = now.minusDays(params.thresholdSampleWindowDays());
        return calculateAndPersist(device, metric, windowStart, now, now,
            GisWaterQualityThresholdCalcModeEnum.AUTOMATIC);
    }

    /**
     * 统一的计算与落库链路，自动与手动计算共用。
     *
     * <p>逐个 (设备, 指标) 组合独立处理并各自兜异常：一个设备的 TDengine 读取失败不应该中断整轮计算，
     * 否则一台异常设备会把后面所有设备的阈值都拖住。</p>
     *
     * @param device 设备
     * @param metric 指标
     * @param windowStart 取样窗口开始
     * @param windowEnd 取样窗口结束
     * @param calcTime 计算时刻
     * @param calcMode 计算方式
     * @return true 表示完成了一次计算（无论产出还是判定为样本不足）
     */
    private boolean calculateAndPersist(GisMonitorDevice device, GisWaterQualityMetricEnum metric,
                                        LocalDateTime windowStart, LocalDateTime windowEnd,
                                        LocalDateTime calcTime,
                                        GisWaterQualityThresholdCalcModeEnum calcMode) {
        try {
            GisWaterQualityAlgorithmParams params = paramService.effectiveParams();
            List<GisWaterQualitySamplePoint> points = loadWindow(
                device.getDeviceCode(), metric.getCode(), windowStart, windowEnd);
            GisWaterQualityThresholdResult computed = GisWaterQualityThresholdCalculator
                .calculateWithSamples(metric.getCode(), points, params);
            if (computed == null) {
                return false;
            }
            persist(device, metric, windowStart, windowEnd, calcTime, calcMode, computed, params);
            return true;
        } catch (Exception e) {
            log.warn("水质阈值计算失败，设备={} 指标={}", device.getDeviceCode(), metric.getCode(), e);
            return false;
        }
    }

    /**
     * 读取阈值计算窗口内的采样点。
     *
     * <p>必须经 {@link GisTdengineMonitorDataHistoryStore} 访问 TDengine：该类上有
     * {@code @DS("tdengine")} 与 {@code @Transactional(NOT_SUPPORTED)}，
     * 直接注入 TDengine Mapper 会在事务内把 SQL 发给 MySQL
     * （表现为 {@code Unknown database 'gis'}），并被
     * {@code GisTdengineMapperAccessPolicyTest} 拦下。</p>
     *
     * @param deviceCode 设备编码
     * @param metricCode 指标编码
     * @param beginTime 窗口开始
     * @param endTime 窗口结束
     * @return 去重并升序排列的采样点
     */
    private List<GisWaterQualitySamplePoint> loadWindow(String deviceCode, String metricCode,
                                                        LocalDateTime beginTime, LocalDateTime endTime) {
        if (StringUtils.isBlank(deviceCode)) {
            return List.of();
        }
        List<GisMonitorDataHistoryVo> history = historyStore.queryDeviceHistory(
            deviceCode, metricCode, null, beginTime, endTime, 0,
            GisWaterQualityWarningConstants.THRESHOLD_WINDOW_MAX_POINTS);
        List<GisWaterQualitySamplePoint> points = new ArrayList<>(history.size());
        for (GisMonitorDataHistoryVo item : history) {
            GisWaterQualitySamplePoint point = GisWaterQualitySamplePoint.of(item, metricCode);
            if (point != null) {
                points.add(point);
            }
        }
        return GisWaterQualityPointDedup.dedup(points);
    }

    /**
     * 写入或更新阈值记录。
     *
     * @param device 设备
     * @param metric 指标
     * @param windowStart 计算窗口开始
     * @param now 计算时刻
     * @param computed 派生结果
     */
    private void persist(GisMonitorDevice device, GisWaterQualityMetricEnum metric,
                         LocalDateTime windowStart, LocalDateTime windowEnd,
                         LocalDateTime calcTime,
                         GisWaterQualityThresholdCalcModeEnum calcMode,
                         GisWaterQualityThresholdResult computed,
                         GisWaterQualityAlgorithmParams params) {
        GisWaterQualityThreshold existing = thresholdMapper
            .selectByDeviceAndMetric(device.getDeviceId(), metric.getCode());
        GisWaterQualityThreshold entity = existing == null ? new GisWaterQualityThreshold() : existing;
        entity.setDeviceId(device.getDeviceId());
        entity.setDeviceCode(device.getDeviceCode());
        entity.setMetricCode(metric.getCode());
        entity.setWindowStart(windowStart);
        entity.setWindowEnd(windowEnd);
        entity.setSampleCount(computed.getSampleCount());
        entity.setCalcTime(calcTime);
        entity.setNextCalcTime(calcTime.plusDays(params.thresholdRefreshPeriodDays()));
        entity.setCalcStatus(computed.getStatus().getCode());
        entity.setCalcMode(calcMode.getCode());
        entity.setLowerMode(computed.getLowerMode());
        entity.setUpperMode(computed.getUpperMode());
        entity.setEpsilon(computed.getEpsilon());
        entity.setUpperNormal(computed.getUpperNormal());
        entity.setUpperAbnormal(computed.getUpperAbnormal());
        entity.setMedianValue(computed.getMedianValue());
        entity.setMadValue(computed.getMadValue());
        entity.setSigmaValue(computed.getSigmaValue());
        entity.setP95Value(computed.getP95Value());
        entity.setT2(computed.getT2());
        entity.setRemark(computed.getRemark());
        if (existing == null) {
            thresholdMapper.insert(entity);
        } else {
            thresholdMapper.updateById(entity);
        }
        replaceSampleDetails(entity, windowStart, windowEnd, calcTime, calcMode, computed);
    }

    /**
     * 覆盖写入阈值记录的样本明细。
     *
     * <p>先物理删除该阈值下的旧明细再批量写入：明细只服务当前有效阈值，
     * 重算即替换，不保留历史版本。</p>
     *
     * @param threshold 已落库的阈值记录
     * @param windowStart 取样窗口开始
     * @param windowEnd 取样窗口结束
     * @param calcTime 计算时刻
     * @param calcMode 计算方式
     * @param computed 派生结果
     */
    private void replaceSampleDetails(GisWaterQualityThreshold threshold,
                                      LocalDateTime windowStart, LocalDateTime windowEnd,
                                      LocalDateTime calcTime,
                                      GisWaterQualityThresholdCalcModeEnum calcMode,
                                      GisWaterQualityThresholdResult computed) {
        Long thresholdId = threshold.getThresholdId();
        if (thresholdId == null) {
            return;
        }
        sampleMapper.deleteByThresholdId(thresholdId);
        List<GisWaterQualitySampleDetail> details = computed.getSampleDetails();
        if (details == null || details.isEmpty()) {
            return;
        }
        List<GisWaterQualityThresholdSample> rows = new ArrayList<>(details.size());
        for (GisWaterQualitySampleDetail detail : details) {
            GisWaterQualityThresholdSample row = new GisWaterQualityThresholdSample();
            row.setThresholdId(thresholdId);
            row.setDeviceId(threshold.getDeviceId());
            row.setDeviceCode(threshold.getDeviceCode());
            row.setMetricCode(threshold.getMetricCode());
            row.setCalcMode(calcMode.getCode());
            row.setWindowStart(windowStart);
            row.setWindowEnd(windowEnd);
            row.setSampleTime(detail.sampleTime());
            row.setSampleValue(detail.value());
            row.setParticipable(detail.participable());
            row.setExcludeReason(detail.excludeReason() == null ? null : detail.excludeReason().getCode());
            row.setCalcTime(calcTime);
            rows.add(row);
        }
        sampleMapper.insertBatch(rows);
    }

    /**
     * 加载候选设备：存在水质指标最新数据的设备。
     *
     * @return 设备ID到设备的映射
     */
    private Map<Long, GisMonitorDevice> loadCandidateDevices() {
        List<String> metricCodes = new ArrayList<>();
        for (GisWaterQualityMetricEnum metric : GisWaterQualityMetricEnum.values()) {
            metricCodes.add(metric.getCode());
        }
        List<GisMonitorDataLatest> pairs = latestMapper.selectMetricPairs(metricCodes);
        if (pairs.isEmpty()) {
            return Map.of();
        }
        Collection<Long> deviceIds = pairs.stream()
            .map(GisMonitorDataLatest::getDeviceId)
            .filter(java.util.Objects::nonNull)
            .distinct()
            .toList();
        if (deviceIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, GisMonitorDevice> devices = new LinkedHashMap<>();
        for (GisMonitorDevice device : deviceMapper.selectMonitorDevicesByIds(deviceIds)) {
            if (StringUtils.isNotBlank(device.getDeviceCode())) {
                devices.put(device.getDeviceId(), device);
            }
        }
        return devices;
    }

    /**
     * 构建阈值查询条件。
     *
     * @param bo 查询条件
     * @return 查询条件
     */
    private LambdaQueryWrapper<GisWaterQualityThreshold> buildWrapper(GisWaterQualityThresholdBo bo) {
        GisWaterQualityThresholdBo query = bo == null ? new GisWaterQualityThresholdBo() : bo;
        Map<String, Object> params = query.getParams() == null ? new HashMap<>() : query.getParams();
        LocalDateTime beginTime = parseTime(params.get("beginTime"));
        LocalDateTime endTime = parseTime(params.get("endTime"));
        LambdaQueryWrapper<GisWaterQualityThreshold> wrapper = Wrappers
            .lambdaQuery(GisWaterQualityThreshold.class)
            .eq(query.getDeviceId() != null, GisWaterQualityThreshold::getDeviceId, query.getDeviceId())
            .eq(StringUtils.isNotBlank(query.getMetricCode()),
                GisWaterQualityThreshold::getMetricCode, query.getMetricCode())
            .eq(StringUtils.isNotBlank(query.getCalcStatus()),
                GisWaterQualityThreshold::getCalcStatus, query.getCalcStatus())
            .ge(beginTime != null, GisWaterQualityThreshold::getCalcTime, beginTime)
            .le(endTime != null, GisWaterQualityThreshold::getCalcTime, endTime);
        applyDeviceNameFilter(wrapper, query);
        return wrapper
            .orderByAsc(GisWaterQualityThreshold::getDeviceId)
            .orderByAsc(GisWaterQualityThreshold::getMetricCode);
    }

    /**
     * 把「设备名称 / 设备编码」这两个非表字段的筛选条件翻译成设备ID集合。
     *
     * <p>名称与编码都不是 {@code gis_water_quality_threshold} 的列，只能先在设备表里解析。
     * 解析结果为空时必须落一个恒不成立的条件：若因为「查不到设备」就跳过过滤，
     * 筛选会静默失效并返回全量数据——这比返回空列表危险得多，
     * 运维会把「没筛出来」误读成「设备都正常」。</p>
     *
     * @param wrapper 查询条件
     * @param query 查询对象
     */
    private void applyDeviceNameFilter(LambdaQueryWrapper<GisWaterQualityThreshold> wrapper,
                                       GisWaterQualityThresholdBo query) {
        boolean byName = StringUtils.isNotBlank(query.getDeviceName());
        boolean byCode = StringUtils.isNotBlank(query.getDeviceCode());
        if (!byName && !byCode) {
            return;
        }
        List<GisMonitorDeviceVo> devices = deviceMapper
            .selectByDeviceNameOrCode(query.getDeviceName(), query.getDeviceCode());
        List<Long> deviceIds = devices == null ? List.of() : devices.stream()
            .map(GisMonitorDeviceVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (deviceIds.isEmpty()) {
            wrapper.eq(GisWaterQualityThreshold::getDeviceId, -1L);
            return;
        }
        wrapper.in(GisWaterQualityThreshold::getDeviceId, deviceIds);
    }

    /**
     * 解析时间参数。
     *
     * @param value 时间参数，可能是 LocalDateTime 或 {@code yyyy-MM-dd HH:mm:ss} 字符串
     * @return 时间，无法解析时返回null
     */
    private LocalDateTime parseTime(Object value) {
        if (value instanceof LocalDateTime time) {
            return time;
        }
        if (value instanceof String text && StringUtils.isNotBlank(text)) {
            try {
                return LocalDateTime.parse(text.trim(),
                    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
            } catch (Exception e) {
                return null;
            }
        }
        return null;
    }
}
