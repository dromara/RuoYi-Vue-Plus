package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisMonitorDataTimeTypeEnum;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataHistoryService;
import org.dromara.gis.service.support.GisMonitorDataTimeAggregationSupport;
import org.dromara.gis.service.support.GisMonitorHistoryTimeRangeSupport;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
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
        String deviceCode = resolveTdengineDeviceCode(bo);
        if (bo != null && bo.getDeviceId() != null && StringUtils.isBlank(deviceCode)) {
            return PageResult.build(List.of(), 0L);
        }
        int offset = pageQuery.getFirstNum();
        int limit = pageQuery.getPageSize() == null ? PageQuery.DEFAULT_PAGE_SIZE : pageQuery.getPageSize();
        List<GisMonitorDataHistoryVo> records = tdengineStore.queryHistory(bo, deviceCode, offset, limit);
        fillDevice(records);
        fillEnterprise(records);
        return PageResult.build(records, tdengineStore.countHistory(bo, deviceCode));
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
        String deviceCode = resolveTdengineDeviceCode(bo);
        if (bo != null && bo.getDeviceId() != null && StringUtils.isBlank(deviceCode)) {
            return List.of();
        }
        List<GisMonitorDataHistoryVo> records = tdengineStore.queryHistory(bo, deviceCode, 0, null);
        fillDevice(records);
        fillEnterprise(records);
        return records;
    }

    /**
     * 解析后台历史查询使用的设备编码。
     *
     * @param bo 查询条件
     * @return 设备编码，无设备条件或设备不存在时返回null
     */
    private String resolveTdengineDeviceCode(GisMonitorDataHistoryBo bo) {
        if (bo == null || bo.getDeviceId() == null) {
            return null;
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(bo.getDeviceId());
        return device == null ? null : device.getDeviceCode();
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
            return result;
        }
        int offset = pageQuery.getFirstNum();
        int limit = pageQuery.getPageSize() == null ? PageQuery.DEFAULT_PAGE_SIZE : pageQuery.getPageSize();
        List<GisMonitorDataHistoryVo> rows = tdengineStore.queryDeviceHistory(
            deviceCode, metricCode, timeType.name(), beginTime, endTime, offset, limit);
        normalizeMetricValues(rows);
        fillDevice(rows);
        fillEnterprise(rows);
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

}
