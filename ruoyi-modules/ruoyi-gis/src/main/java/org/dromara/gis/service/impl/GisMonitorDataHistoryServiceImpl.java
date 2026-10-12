package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisWaterQualityThreshold;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisMonitorDataTimeTypeEnum;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisWaterQualityThresholdMapper;
import org.dromara.gis.service.IGisMonitorDataHistoryService;
import org.dromara.gis.service.support.GisMonitorDataTimeAggregationSupport;
import org.dromara.gis.service.support.GisMonitorHistoryTimeRangeSupport;
import org.dromara.gis.service.support.GisWaterQualityThresholdCalculator;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * GIS历史监测数据Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMonitorDataHistoryServiceImpl implements IGisMonitorDataHistoryService {

    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisEnterpriseMapper enterpriseMapper;
    private final GisTdengineMonitorDataHistoryStore tdengineStore;
    private final GisWaterQualityThresholdMapper thresholdMapper;

    /**
     * 分页查询历史监测数据。
     *
     * <p>采集时间必须指定，未指定时按今年整年兜底。</p>
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 历史监测数据分页列表
     */
    @Override
    public PageResult<GisMonitorDataHistoryVo> queryPageList(GisMonitorDataHistoryBo bo, PageQuery pageQuery) {
        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(bo);
        List<String> deviceCodes = resolveDeviceCodes(bo);
        if (deviceCodes != null && deviceCodes.isEmpty()) {
            return PageResult.build(List.of(), 0L);
        }
        int offset = pageQuery.getFirstNum();
        int limit = pageQuery.getPageSize() == null ? PageQuery.DEFAULT_PAGE_SIZE : pageQuery.getPageSize();
        List<GisMonitorDataHistoryVo> records = tdengineStore.queryHistory(bo, deviceCodes, offset, limit);
        fillDevice(records);
        fillEnterprise(records);
        fillSecondaryThreshold(records);
        return PageResult.build(records, tdengineStore.countHistory(bo, deviceCodes));
    }

    /**
     * 查询历史监测数据列表（导出用）。
     *
     * <p>采集时间必须指定，未指定时按今年整年兜底。</p>
     *
     * @param bo 查询条件
     * @return 历史监测数据列表
     */
    @Override
    public List<GisMonitorDataHistoryVo> queryList(GisMonitorDataHistoryBo bo) {
        GisMonitorHistoryTimeRangeSupport.applyDefaultYearRange(bo);
        List<String> deviceCodes = resolveDeviceCodes(bo);
        if (deviceCodes != null && deviceCodes.isEmpty()) {
            return List.of();
        }
        List<GisMonitorDataHistoryVo> records = tdengineStore.queryHistory(bo, deviceCodes, 0, null);
        fillDevice(records);
        fillEnterprise(records);
        fillSecondaryThreshold(records);
        return records;
    }

    /**
     * 解析历史查询的设备编号范围。
     *
     * <p>历史数据存放在 TDengine，不能与主库的 {@code gis_monitor_device} 关联过滤，
     * 因此这里先在主库把条件解析成设备编号列表：指定 {@code deviceId} 时收窄到该设备，
     * 否则指定 {@code deviceType} 时取该类型下的全部设备。两者都没有则返回 {@code null}，
     * 表示不限制设备。</p>
     *
     * <p>返回空列表与返回 {@code null} 语义不同：空列表表示「条件成立但没有任何匹配设备」，
     * 调用方必须直接返回空结果；若把它当成不限制设备，会静默返回全部设备的全量历史，
     * 这类错误在页面上看不出异常。</p>
     *
     * @param bo 查询条件
     * @return 设备编号列表；{@code null} 表示不限制设备
     */
    private List<String> resolveDeviceCodes(GisMonitorDataHistoryBo bo) {
        if (bo == null) {
            return null;
        }
        if (bo.getDeviceId() != null) {
            GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(bo.getDeviceId());
            if (device == null || StringUtils.isBlank(device.getDeviceCode())
                || !matchesDeviceType(device, bo.getDeviceType())) {
                return List.of();
            }
            return List.of(device.getDeviceCode());
        }
        if (StringUtils.isNotBlank(bo.getDeviceType())) {
            List<String> codes = monitorDeviceMapper.selectDeviceCodesByDeviceType(bo.getDeviceType().trim());
            return codes == null ? List.of() : codes.stream()
                .filter(StringUtils::isNotBlank)
                .distinct()
                .toList();
        }
        return null;
    }

    /**
     * 判断设备是否属于指定类型。
     *
     * @param device     监测设备
     * @param deviceType 查询的设备类型，为空时视为不过滤
     * @return true 表示匹配
     */
    private boolean matchesDeviceType(GisMonitorDeviceVo device, String deviceType) {
        if (StringUtils.isBlank(deviceType) || device == null || StringUtils.isBlank(device.getDeviceType())) {
            return true;
        }
        String target = deviceType.trim();
        return Arrays.stream(device.getDeviceType().split(","))
            .map(String::trim)
            .anyMatch(target::equals);
    }

    /**
     * 分页查询某台设备历史指标数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param type       时间粒度，可选值：MINUTE（分钟值，默认，返回原始历史数据）、HOUR（小时值，按小时聚合平均值）、
     *                   DAY（日均值，按天聚合平均值）；为空或未知值时按 MINUTE 处理
     * @param beginTime  采集开始时间
     * @param endTime    采集结束时间
     * @param pageQuery  分页参数
     * @return 历史指标数据分页列表
     */
    @Override
    public PageResult<GisMonitorDataHistoryVo> queryDeviceHistory(
        Long deviceId,
        String metricCode,
        String type,
        LocalDateTime beginTime,
        LocalDateTime endTime,
        PageQuery pageQuery) {
        GisMonitorDataTimeTypeEnum timeType = GisMonitorDataTimeTypeEnum.parse(type);
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(deviceId);
        if (device == null || StringUtils.isBlank(device.getDeviceCode())) {
            return PageResult.build(List.of(), 0L);
        }
        String deviceCode = device.getDeviceCode();
        if (timeType != GisMonitorDataTimeTypeEnum.MINUTE) {
            List<GisMonitorDataHistoryVo> averages = tdengineStore.queryDeviceAverage(
                deviceCode, metricCode, timeType.name(), beginTime, endTime);
            normalizeMetricValues(averages);
            PageResult<GisMonitorDataHistoryVo> result = GisMonitorDataTimeAggregationSupport.page(averages, pageQuery);
            fillEnterprise(result.getRows().stream().toList());
            fillSecondaryThreshold(result.getRows().stream().toList());
            return result;
        }
        int offset = pageQuery.getFirstNum();
        int limit = pageQuery.getPageSize() == null ? PageQuery.DEFAULT_PAGE_SIZE : pageQuery.getPageSize();
        List<GisMonitorDataHistoryVo> rows = tdengineStore.queryDeviceHistory(
            deviceCode, metricCode, timeType.name(), beginTime, endTime, offset, limit);
        normalizeMetricValues(rows);
        fillDevice(rows);
        fillEnterprise(rows);
        fillSecondaryThreshold(rows);
        return PageResult.build(rows, tdengineStore.countDeviceHistory(deviceCode, metricCode, beginTime, endTime));
    }

    /**
     * 规整监测数据指标值为最多保留两位小数。
     *
     * @param records 历史监测数据列表
     */
    private void normalizeMetricValues(List<GisMonitorDataHistoryVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        records.forEach(item -> {
            if (item != null) {
                item.setMetricValue(GisMonitorDataTimeAggregationSupport.formatMetricValue(item.getMetricValue()));
            }
        });
    }

    /**
     * 补齐监测设备对象。
     *
     * @param records 历史监测数据列表
     */
    private void fillDevice(List<GisMonitorDataHistoryVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> deviceIds = records.stream()
            .map(GisMonitorDataHistoryVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (deviceIds.isEmpty()) {
            return;
        }
        List<GisMonitorDeviceVo> devices = monitorDeviceMapper.selectVoByIds(deviceIds);
        if (devices == null || devices.isEmpty()) {
            return;
        }
        Map<Long, GisMonitorDeviceBriefVo> deviceMap = devices.stream()
            .collect(Collectors.toMap(GisMonitorDeviceVo::getDeviceId, GisMonitorDeviceBriefVo::from, (left, right) -> left));
        records.forEach(item -> {
            item.setDevice(deviceMap.get(item.getDeviceId()));
            GisMonitorDeviceBriefVo device = deviceMap.get(item.getDeviceId());
            if (device != null) {
                item.setDeviceCode(device.getDeviceCode());
                item.setDeviceName(device.getDeviceName());
            }
        });
    }

    /**
     * 补齐所属企业对象。
     *
     * @param records 历史监测数据列表
     */
    private void fillEnterprise(List<GisMonitorDataHistoryVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> enterpriseIds = records.stream()
            .map(GisMonitorDataHistoryVo::getEnterpriseId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        if (enterpriseIds.isEmpty()) {
            return;
        }
        List<GisEnterpriseVo> enterprises = enterpriseMapper.selectVoByIds(enterpriseIds);
        if (enterprises == null || enterprises.isEmpty()) {
            return;
        }
        Map<Long, GisEnterpriseVo> enterpriseMap = enterprises.stream()
            .collect(Collectors.toMap(GisEnterpriseVo::getEnterpriseId, Function.identity(), (left, right) -> left));
        records.forEach(item -> {
            item.setEnterprise(enterpriseMap.get(item.getEnterpriseId()));
            GisEnterpriseVo enterprise = enterpriseMap.get(item.getEnterpriseId());
            if (enterprise != null) {
                item.setEnterpriseName(enterprise.getEnterpriseName());
            }
        });
    }

    /**
     * 批量回填阈值核查的二级阈值 T2。
     *
     * <p>T2 不在历史数据（TDengine）里，只能按「设备ID + 指标编码」去主库
     * {@code gis_water_quality_threshold} 对齐。这里一次性取回命中记录后在内存里按组合索引，
     * 避免逐行查询造成 N+1。</p>
     *
     * <p>以下情形保持 {@code null}，表示「不存在可用 T2」，而不是 0：
     * 该设备该指标没有阈值记录、阈值未产出 T2、或历史行缺少设备ID/指标编码。
     * 同一组合出现多条异常数据时取第一条，与唯一键约定的语义保持一致。</p>
     *
     * @param records 历史监测数据列表
     */
    private void fillSecondaryThreshold(List<GisMonitorDataHistoryVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> deviceIds = records.stream()
            .map(GisMonitorDataHistoryVo::getDeviceId)
            .filter(Objects::nonNull)
            .distinct()
            .toList();
        List<String> metricCodes = records.stream()
            .map(GisMonitorDataHistoryVo::getMetricCode)
            .filter(StringUtils::isNotBlank)
            .distinct()
            .toList();
        if (deviceIds.isEmpty() || metricCodes.isEmpty()) {
            return;
        }
        List<GisWaterQualityThreshold> thresholds =
            thresholdMapper.selectT2ByDeviceMetricPairs(deviceIds, metricCodes);
        if (thresholds == null || thresholds.isEmpty()) {
            return;
        }
        Map<DeviceMetricKey, Double> t2Map = new HashMap<>();
        thresholds.forEach(threshold -> {
            if (threshold == null || threshold.getT2() == null) {
                return;
            }
            t2Map.putIfAbsent(new DeviceMetricKey(threshold.getDeviceId(), threshold.getMetricCode()),
                roundToThresholdScale(threshold.getT2()));
        });
        if (t2Map.isEmpty()) {
            return;
        }
        records.forEach(item -> {
            if (item != null) {
                item.setT2(t2Map.get(new DeviceMetricKey(item.getDeviceId(), item.getMetricCode())));
            }
        });
    }

    /**
     * 按阈值派生口径把 T2 规整为两位小数。
     *
     * <p>复用 {@link GisWaterQualityThresholdCalculator#roundToThresholdScale(double)}，
     * 让历史数据接口与阈值核查页的小数位口径保持单一来源。</p>
     *
     * @param value 原始数值
     * @return 规整为两位小数的数值
     */
    private Double roundToThresholdScale(Double value) {
        return value == null ? null : GisWaterQualityThresholdCalculator.roundToThresholdScale(value);
    }

    /**
     * 「设备ID + 指标编码」组合键，用于在内存中对齐历史行与阈值行。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     */
    private record DeviceMetricKey(Long deviceId, String metricCode) {
    }

}
