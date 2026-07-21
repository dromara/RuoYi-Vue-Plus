package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.bo.GisMonitorDataLatestBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataLatestVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataLatestService;
import org.springframework.stereotype.Service;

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
        GisMonitorDataLatestBo bo = new GisMonitorDataLatestBo();
        bo.setDeviceId(deviceId);
        bo.setMetricCode(metricCode);
        return queryList(bo);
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
