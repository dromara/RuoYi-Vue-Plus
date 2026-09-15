package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.bo.GisMonitorDeviceLatestQueryBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceLatestGroupVo;
import org.dromara.gis.enums.GisMonitorDataTimeTypeEnum;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataLatestService;
import org.dromara.gis.service.support.GisMonitorDataTimeAggregationSupport;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * GIS最新监测数据Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMonitorDataLatestServiceImpl implements IGisMonitorDataLatestService {

    private final GisMonitorDataLatestMapper latestMapper;
    private final GisDeviceMetricConfigMapper metricConfigMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisEnterpriseMapper enterpriseMapper;

    private final GisTdengineMonitorDataHistoryStore tdengineStore;

    /**
     * 分页查询最新监测数据。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 最新监测数据分页列表
     */
    @Override
    public PageResult<GisMonitorDataLatestVo> queryPageList(GisMonitorDataLatestBo bo, PageQuery pageQuery) {
        Page<GisMonitorDataLatestVo> result = latestMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        fillDevice(result.getRecords());
        fillEnterprise(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询最新监测数据列表。
     *
     * @param bo 查询条件
     * @return 最新监测数据列表
     */
    @Override
    public List<GisMonitorDataLatestVo> queryList(GisMonitorDataLatestBo bo) {
        List<GisMonitorDataLatestVo> records = latestMapper.selectVoList(buildQueryWrapper(bo));
        fillDevice(records);
        fillEnterprise(records);
        return records;
    }

    /**
     * 查询某台设备最新指标数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param type       时间粒度，可选值：MINUTE（分钟值，默认，返回设备最新原始值）、HOUR（小时值，返回最近小时聚合平均值）、
     *                   DAY（日均值，返回最近日期聚合平均值）；为空或未知值时按 MINUTE 处理
     * @return 最新指标数据列表
     */
    @Override
    public List<GisMonitorDataLatestVo> queryDeviceLatest(Long deviceId, String metricCode, String type) {
        if (deviceId == null) {
            return List.of();
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(deviceId);
        if (device == null) {
            return List.of();
        }
        return queryDeviceLatest(device, metricCode, type);
    }

    /**
     * 查询多个设备的最新指标数据。
     *
     * @param bo 批量设备查询条件
     * @return 按设备分组的最新指标数据
     */
    @Override
    public List<GisMonitorDeviceLatestGroupVo> queryDevicesLatest(GisMonitorDeviceLatestQueryBo bo) {
        List<Long> ids = bo == null || bo.getDeviceIds() == null ? List.of() : bo.getDeviceIds().stream()
            .filter(Objects::nonNull)
            .toList();
        List<String> codes = bo == null || bo.getDeviceCodes() == null ? List.of() : bo.getDeviceCodes().stream()
            .filter(StringUtils::isNotBlank)
            .map(String::trim)
            .distinct()
            .toList();
        if (ids.isEmpty() && codes.isEmpty()) {
            throw new ServiceException("设备查询条件不能为空");
        }
        LinkedHashSet<Long> requestedIds = new LinkedHashSet<>();
        ids.forEach(requestedIds::add);
        List<GisMonitorDeviceVo> byIds = requestedIds.isEmpty() ? List.of() : monitorDeviceMapper.selectVoByIds(requestedIds);
        LinkedHashMap<Long, GisMonitorDeviceVo> devices = new LinkedHashMap<>();
        if (byIds != null) {
            Map<Long, GisMonitorDeviceVo> byIdMap = byIds.stream().filter(item -> item.getDeviceId() != null)
                .collect(Collectors.toMap(GisMonitorDeviceVo::getDeviceId, Function.identity(), (left, right) -> left));
            requestedIds.forEach(id -> {
                GisMonitorDeviceVo device = byIdMap.get(id);
                if (device != null) {
                    devices.put(id, device);
                }
            });
        }
        if (!codes.isEmpty()) {
            List<GisMonitorDeviceVo> byCodes = monitorDeviceMapper.selectByDeviceCodes(codes);
            if (byCodes != null) {
                byCodes.stream().filter(item -> item.getDeviceId() != null)
                    .sorted(java.util.Comparator.comparing(GisMonitorDeviceVo::getDeviceId))
                    .forEach(item -> devices.putIfAbsent(item.getDeviceId(), item));
            }
        }
        if (devices.isEmpty()) {
            throw new ServiceException("设备不存在");
        }
        return devices.values().stream().map(device -> {
            GisMonitorDeviceLatestGroupVo group = new GisMonitorDeviceLatestGroupVo();
            group.setDeviceId(device.getDeviceId());
            group.setDeviceCode(device.getDeviceCode());
            group.setDevice(GisMonitorDeviceBriefVo.from(device));
            group.setMetrics(queryDeviceLatest(device, bo.getMetricCode(), bo.getType()));
            return group;
        }).toList();
    }

    /**
     * 使用已加载设备查询最新指标数据。
     *
     * @param device 监测设备
     * @param metricCode 指标编码
     * @param type 时间粒度
     * @return 最新指标列表
     */
    private List<GisMonitorDataLatestVo> queryDeviceLatest(GisMonitorDeviceVo device, String metricCode, String type) {
        List<GisDeviceMetricConfigVo> metrics = selectDeviceMetrics(device, metricCode);
        if (metrics.isEmpty()) {
            return List.of();
        }
        GisMonitorDataTimeTypeEnum timeType = GisMonitorDataTimeTypeEnum.parse(type);
        if (timeType != GisMonitorDataTimeTypeEnum.MINUTE) {
            return queryDeviceLatestAverage(device, metrics, timeType);
        }
        GisMonitorDataLatestBo bo = new GisMonitorDataLatestBo();
        bo.setDeviceId(device.getDeviceId());
        bo.setMetricCode(metricCode);
        List<GisMonitorDataLatestVo> latestRecords = latestMapper.selectVoList(buildQueryWrapper(bo));
        fillEnterprise(latestRecords);
        Map<String, GisMonitorDataLatestVo> latestMap = latestRecords.stream()
            .filter(item -> StringUtils.isNotBlank(item.getMetricCode()))
            .collect(Collectors.toMap(GisMonitorDataLatestVo::getMetricCode, Function.identity(), (left, right) -> left));
        List<GisMonitorDataLatestVo> items = metrics.stream()
            .map(metric -> buildDeviceLatest(device, metric, latestMap.get(metric.getMetricCode())))
            .toList();
        normalizeMetricValues(items);
        return items;
    }

    /**
     * 规整监测数据指标值为最多保留两位小数。
     *
     * @param records 最新监测数据列表
     */
    private void normalizeMetricValues(List<GisMonitorDataLatestVo> records) {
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
     * 查询设备最新小时或日均指标。
     *
     * @param device     监测设备
     * @param metrics    指标配置列表
     * @param type       时间粒度，可选值：HOUR（小时值，返回最近小时聚合平均值）、DAY（日均值，返回最近日期聚合平均值）
     * @return 最新聚合指标数据列表
     */
    private List<GisMonitorDataLatestVo> queryDeviceLatestAverage(
        GisMonitorDeviceVo device,
        List<GisDeviceMetricConfigVo> metrics,
        GisMonitorDataTimeTypeEnum type) {
        List<GisMonitorDataLatestVo> rows = metrics.stream()
            .map(metric -> buildDeviceAverageLatest(device, metric, queryLatestMetricAverage(device.getDeviceId(), metric.getMetricCode(), type)))
            .toList();
        fillEnterprise(rows);
        return rows;
    }

    /**
     * 查询指定指标最近时间桶聚合监测数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param type       时间粒度
     * @return 聚合监测数据
     */
    private GisMonitorDataHistoryVo queryLatestMetricAverage(Long deviceId, String metricCode, GisMonitorDataTimeTypeEnum type) {
        GisMonitorDataLatestVo latest = queryLatestMetricRecord(deviceId, metricCode);
        if (latest == null || latest.getCollectTime() == null) {
            return null;
        }
        LocalDateTime beginTime = bucketBeginTime(latest.getCollectTime(), type);
        LocalDateTime endTime = bucketEndTime(beginTime, type);
        List<GisMonitorDataHistoryVo> averages = GisMonitorDataTimeAggregationSupport.aggregate(
            queryMetricBucketRecords(deviceId, metricCode, beginTime, endTime), type);
        return averages.isEmpty() ? null : averages.getFirst();
    }

    /**
     * 查询指定指标最新监测快照。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @return 最新监测快照
     */
    private GisMonitorDataLatestVo queryLatestMetricRecord(Long deviceId, String metricCode) {
        List<GisMonitorDataLatestVo> records = latestMapper.selectVoList(Wrappers.lambdaQuery(GisMonitorDataLatest.class)
            .eq(GisMonitorDataLatest::getDeviceId, deviceId)
            .eq(GisMonitorDataLatest::getMetricCode, metricCode)
            .orderByDesc(GisMonitorDataLatest::getCollectTime)
            .orderByDesc(GisMonitorDataLatest::getLatestId));
        if (records == null || records.isEmpty()) {
            return null;
        }
        return records.stream()
            .filter(item -> GisMonitorDataTimeAggregationSupport.isNumericMetricValue(item.getMetricValue()))
            .findFirst()
            .orElse(null);
    }

    /**
     * 查询指定指标时间桶内历史监测数据。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param beginTime  开始时间，包含
     * @param endTime    结束时间，不包含
     * @return 时间桶内历史监测数据列表
     */
    private List<GisMonitorDataHistoryVo> queryMetricBucketRecords(
        Long deviceId,
        String metricCode,
        LocalDateTime beginTime,
        LocalDateTime endTime) {
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(deviceId);
        if (device == null || StringUtils.isBlank(device.getDeviceCode())) {
            return List.of();
        }
        return tdengineStore.queryBucket(device.getDeviceCode(), metricCode, beginTime, endTime);
    }

    /**
     * 计算时间桶开始时间。
     *
     * @param collectTime 采集时间
     * @param type        时间粒度
     * @return 时间桶开始时间
     */
    private LocalDateTime bucketBeginTime(LocalDateTime collectTime, GisMonitorDataTimeTypeEnum type) {
        if (type == GisMonitorDataTimeTypeEnum.DAY) {
            return collectTime.toLocalDate().atStartOfDay();
        }
        return collectTime.truncatedTo(ChronoUnit.HOURS);
    }

    /**
     * 计算时间桶结束时间。
     *
     * @param beginTime 时间桶开始时间
     * @param type      时间粒度
     * @return 时间桶结束时间
     */
    private LocalDateTime bucketEndTime(LocalDateTime beginTime, GisMonitorDataTimeTypeEnum type) {
        if (type == GisMonitorDataTimeTypeEnum.DAY) {
            return beginTime.plusDays(1);
        }
        return beginTime.plusHours(1);
    }

    /**
     * 查询设备启用指标配置。
     *
     * @param device 监测设备
     * @param metricCode 指标编码
     * @return 设备启用指标配置列表
     */
    private List<GisDeviceMetricConfigVo> selectDeviceMetrics(GisMonitorDeviceVo device, String metricCode) {
        if (StringUtils.isBlank(device.getDeviceBrand()) || StringUtils.isBlank(device.getDeviceModel())) {
            return List.of();
        }
        List<GisDeviceMetricConfigVo> metrics = metricConfigMapper.selectEnabledByDeviceBrandModel(device);
        if (metrics == null || metrics.isEmpty()) {
            return List.of();
        }
        return metrics.stream()
            .filter(metric -> StringUtils.isNotBlank(metric.getMetricCode()))
            .filter(metric -> StringUtils.isBlank(metricCode) || metricCode.equals(metric.getMetricCode()))
            .toList();
    }

    /**
     * 构建设备最新指标响应。
     *
     * @param device 监测设备
     * @param metric 指标配置
     * @param latest 最新采集数据
     * @return 最新指标响应对象
     */
    private GisMonitorDataLatestVo buildDeviceLatest(
        GisMonitorDeviceVo device,
        GisDeviceMetricConfigVo metric,
        GisMonitorDataLatestVo latest) {
        GisMonitorDataLatestVo item = latest == null ? new GisMonitorDataLatestVo() : latest;
        item.setDeviceId(device.getDeviceId());
        if (item.getDeptId() == null) {
            item.setDeptId(device.getDeptId());
        }
        item.setMetricCode(metric.getMetricCode());
        if (StringUtils.isBlank(item.getMetricName())) {
            item.setMetricName(metric.getMetricName());
        }
        if (StringUtils.isBlank(item.getMetricUnit())) {
            item.setMetricUnit(metric.getUnit());
        }
        return item;
    }

    /**
     * 构建设备聚合指标响应。
     *
     * @param device  监测设备
     * @param metric  指标配置
     * @param average 聚合监测数据
     * @return 聚合指标响应对象
     */
    private GisMonitorDataLatestVo buildDeviceAverageLatest(
        GisMonitorDeviceVo device,
        GisDeviceMetricConfigVo metric,
        GisMonitorDataHistoryVo average) {
        GisMonitorDataLatestVo item = new GisMonitorDataLatestVo();
        item.setDeviceId(device.getDeviceId());
        item.setDeptId(average == null || average.getDeptId() == null ? device.getDeptId() : average.getDeptId());
        item.setEnterpriseId(average == null ? null : average.getEnterpriseId());
        item.setTargetType(average == null ? null : average.getTargetType());
        item.setTargetId(average == null ? null : average.getTargetId());
        item.setMetricCode(metric.getMetricCode());
        item.setMetricName(average == null || StringUtils.isBlank(average.getMetricName()) ? metric.getMetricName() : average.getMetricName());
        item.setMetricValue(average == null ? null : average.getMetricValue());
        item.setMetricUnit(average == null || StringUtils.isBlank(average.getMetricUnit()) ? metric.getUnit() : average.getMetricUnit());
        item.setCollectTime(average == null ? null : average.getCollectTime());
        item.setDataStatus(average == null ? null : average.getDataStatus());
        item.setSourceType(average == null ? null : average.getSourceType());
        item.setRemark(average == null ? null : average.getRemark());
        return item;
    }

    /**
     * 补齐监测设备对象。
     *
     * @param records 最新监测数据列表
     */
    private void fillDevice(List<GisMonitorDataLatestVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> deviceIds = records.stream()
            .map(GisMonitorDataLatestVo::getDeviceId)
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
        records.forEach(item -> item.setDevice(deviceMap.get(item.getDeviceId())));
    }

    /**
     * 补齐所属企业对象。
     *
     * @param records 最新监测数据列表
     */
    private void fillEnterprise(List<GisMonitorDataLatestVo> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<Long> enterpriseIds = records.stream()
            .map(GisMonitorDataLatestVo::getEnterpriseId)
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
        records.forEach(item -> item.setEnterprise(enterpriseMap.get(item.getEnterpriseId())));
    }

    /**
     * 构建最新监测数据查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMonitorDataLatest> buildQueryWrapper(GisMonitorDataLatestBo bo) {
        GisMonitorDataLatestBo query = bo == null ? new GisMonitorDataLatestBo() : bo;
        Map<String, Object> params = query.getParams() == null ? Map.of() : query.getParams();
        Object beginTime = params.get("beginTime");
        Object endTime = params.get("endTime");
        String deviceType = StringUtils.isBlank(query.getDeviceType()) ? null : query.getDeviceType().trim();
        return Wrappers.lambdaQuery(GisMonitorDataLatest.class)
            .eq(query.getDeviceId() != null, GisMonitorDataLatest::getDeviceId, query.getDeviceId())
            // 设备类型是逗号分隔的多值列，用 find_in_set 匹配包含关系；
            // {0} 由 MyBatis-Plus 换成绑定参数占位符，不能在这里拼字符串。
            .apply(deviceType != null,
                "device_id in (select d.device_id from gis_monitor_device d"
                    + " where d.del_flag = '0' and find_in_set({0}, d.device_type))",
                deviceType)
            .eq(query.getDeptId() != null, GisMonitorDataLatest::getDeptId, query.getDeptId())
            .eq(query.getEnterpriseId() != null, GisMonitorDataLatest::getEnterpriseId, query.getEnterpriseId())
            .eq(StringUtils.isNotBlank(query.getTargetType()), GisMonitorDataLatest::getTargetType, query.getTargetType())
            .eq(query.getTargetId() != null, GisMonitorDataLatest::getTargetId, query.getTargetId())
            .eq(StringUtils.isNotBlank(query.getMetricCode()), GisMonitorDataLatest::getMetricCode, query.getMetricCode())
            .eq(StringUtils.isNotBlank(query.getDataStatus()), GisMonitorDataLatest::getDataStatus, query.getDataStatus())
            .ge(beginTime != null, GisMonitorDataLatest::getCollectTime, beginTime)
            .le(endTime != null, GisMonitorDataLatest::getCollectTime, endTime)
            .orderByDesc(GisMonitorDataLatest::getCollectTime)
            .orderByDesc(GisMonitorDataLatest::getLatestId);
    }
}
