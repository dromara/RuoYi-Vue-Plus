package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataLatestService;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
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
     * @return 最新指标数据列表
     */
    @Override
    public List<GisMonitorDataLatestVo> queryDeviceLatest(Long deviceId, String metricCode) {
        if (deviceId == null) {
            return List.of();
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(deviceId);
        if (device == null) {
            return List.of();
        }
        List<GisDeviceMetricConfigVo> metrics = selectDeviceMetrics(device, metricCode);
        if (metrics.isEmpty()) {
            return List.of();
        }
        GisMonitorDataLatestBo bo = new GisMonitorDataLatestBo();
        bo.setDeviceId(deviceId);
        bo.setMetricCode(metricCode);
        List<GisMonitorDataLatestVo> latestRecords = latestMapper.selectVoList(buildQueryWrapper(bo));
        fillEnterprise(latestRecords);
        Map<String, GisMonitorDataLatestVo> latestMap = latestRecords.stream()
            .filter(item -> StringUtils.isNotBlank(item.getMetricCode()))
            .collect(Collectors.toMap(GisMonitorDataLatestVo::getMetricCode, Function.identity(), (left, right) -> left));
        return metrics.stream()
            .map(metric -> buildDeviceLatest(device, metric, latestMap.get(metric.getMetricCode())))
            .toList();
    }

    /**
     * 查询设备启用指标配置。
     *
     * @param device 监测设备
     * @param metricCode 指标编码
     * @return 设备启用指标配置列表
     */
    private List<GisDeviceMetricConfigVo> selectDeviceMetrics(GisMonitorDeviceVo device, String metricCode) {
        if (StringUtils.isBlank(device.getDeviceType())) {
            return List.of();
        }
        List<GisDeviceMetricConfigVo> metrics = metricConfigMapper.selectVoList(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceType, device.getDeviceType())
            .and(wrapper -> {
                wrapper.isNull(GisDeviceMetricConfig::getDeviceId);
                if (device.getDeviceId() != null) {
                    wrapper.or().eq(GisDeviceMetricConfig::getDeviceId, device.getDeviceId());
                }
            })
            .and(wrapper -> {
                wrapper.isNull(GisDeviceMetricConfig::getDeviceBrand);
                if (StringUtils.isNotBlank(device.getDeviceBrand())) {
                    wrapper.or().eq(GisDeviceMetricConfig::getDeviceBrand, device.getDeviceBrand());
                }
            })
            .and(wrapper -> {
                wrapper.isNull(GisDeviceMetricConfig::getDeviceModel);
                if (StringUtils.isNotBlank(device.getDeviceModel())) {
                    wrapper.or().eq(GisDeviceMetricConfig::getDeviceModel, device.getDeviceModel());
                }
            })
            .eq(GisDeviceMetricConfig::getStatus, "0")
            .orderByAsc(GisDeviceMetricConfig::getDisplayOrder)
            .orderByAsc(GisDeviceMetricConfig::getMetricConfigId));
        if (metrics == null || metrics.isEmpty()) {
            return List.of();
        }
        return metrics.stream()
            .filter(metric -> StringUtils.isNotBlank(metric.getMetricCode()))
            .filter(metric -> StringUtils.isBlank(metricCode) || metricCode.equals(metric.getMetricCode()))
            .collect(Collectors.toMap(
                GisDeviceMetricConfigVo::getMetricCode,
                Function.identity(),
                (left, right) -> metricScopeScore(right, device) > metricScopeScore(left, device) ? right : left,
                LinkedHashMap::new))
            .values()
            .stream()
            .toList();
    }

    /**
     * 计算指标配置与设备的作用域匹配分值。
     *
     * @param metric 指标配置
     * @param device 监测设备
     * @return 匹配分值，分值越高优先级越高
     */
    private int metricScopeScore(GisDeviceMetricConfigVo metric, GisMonitorDeviceVo device) {
        if (metric.getDeviceId() != null && Objects.equals(metric.getDeviceId(), device.getDeviceId())) {
            return 300;
        }
        if (matchesBrandAndModel(metric, device)) {
            return 200;
        }
        if (matchesBrandOrModel(metric, device)) {
            return 150;
        }
        return 100;
    }

    /**
     * 判断指标配置是否同时匹配设备品牌和型号。
     *
     * @param metric 指标配置
     * @param device 监测设备
     * @return true表示同时匹配品牌和型号
     */
    private boolean matchesBrandAndModel(GisDeviceMetricConfigVo metric, GisMonitorDeviceVo device) {
        return StringUtils.isNotBlank(metric.getDeviceBrand())
            && StringUtils.isNotBlank(metric.getDeviceModel())
            && Objects.equals(metric.getDeviceBrand(), device.getDeviceBrand())
            && Objects.equals(metric.getDeviceModel(), device.getDeviceModel());
    }

    /**
     * 判断指标配置是否匹配设备品牌或型号。
     *
     * @param metric 指标配置
     * @param device 监测设备
     * @return true表示匹配品牌或型号
     */
    private boolean matchesBrandOrModel(GisDeviceMetricConfigVo metric, GisMonitorDeviceVo device) {
        return StringUtils.isNotBlank(metric.getDeviceBrand()) && Objects.equals(metric.getDeviceBrand(), device.getDeviceBrand())
            || StringUtils.isNotBlank(metric.getDeviceModel()) && Objects.equals(metric.getDeviceModel(), device.getDeviceModel());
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
        item.setDevice(device);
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
        Map<Long, GisMonitorDeviceVo> deviceMap = devices.stream()
            .collect(Collectors.toMap(GisMonitorDeviceVo::getDeviceId, Function.identity(), (left, right) -> left));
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
        return Wrappers.lambdaQuery(GisMonitorDataLatest.class)
            .eq(query.getDeviceId() != null, GisMonitorDataLatest::getDeviceId, query.getDeviceId())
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
