package org.dromara.gis.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.bo.GisMonitorDataHistoryBo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisMonitorDataTimeTypeEnum;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisMonitorDataHistoryMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataHistoryService;
import org.dromara.gis.service.support.GisMonitorDataTimeAggregationSupport;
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

    private final GisMonitorDataHistoryMapper historyMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisEnterpriseMapper enterpriseMapper;

    /** TDengine历史数据存储。 */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private GisTdengineMonitorDataHistoryStore tdengineStore;

    /**
     * 分页查询历史监测数据。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @return 历史监测数据分页列表
     */
    @Override
    public PageResult<GisMonitorDataHistoryVo> queryPageList(GisMonitorDataHistoryBo bo, PageQuery pageQuery) {
        String deviceCode = resolveTdengineDeviceCode(bo);
        if (shouldReadTdengine(bo, deviceCode)) {
            int offset = pageQuery.getFirstNum();
            int limit = pageQuery.getPageSize() == null ? PageQuery.DEFAULT_PAGE_SIZE : pageQuery.getPageSize();
            List<GisMonitorDataHistoryVo> records = tdengineStore.queryHistory(bo, deviceCode, offset, limit);
            fillDevice(records);
            fillEnterprise(records);
            return PageResult.build(records, tdengineStore.countHistory(bo, deviceCode));
        }
        return queryPageList(bo, pageQuery, true);
    }

    /**
     * 分页查询历史监测数据并按场景控制设备信息回填。
     *
     * @param bo 查询条件
     * @param pageQuery 分页参数
     * @param includeDevice 是否回填精简设备对象
     * @return 历史监测数据分页列表
     */
    private PageResult<GisMonitorDataHistoryVo> queryPageList(
        GisMonitorDataHistoryBo bo,
        PageQuery pageQuery,
        boolean includeDevice) {
        Page<GisMonitorDataHistoryVo> result = historyMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
        if (includeDevice) {
            fillDevice(result.getRecords());
        }
        fillEnterprise(result.getRecords());
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * 查询历史监测数据列表。
     *
     * @param bo 查询条件
     * @return 历史监测数据列表
     */
    @Override
    public List<GisMonitorDataHistoryVo> queryList(GisMonitorDataHistoryBo bo) {
        String deviceCode = resolveTdengineDeviceCode(bo);
        if (shouldReadTdengine(bo, deviceCode)) {
            List<GisMonitorDataHistoryVo> records = tdengineStore.queryHistory(bo, deviceCode, 0, null);
            fillDevice(records);
            fillEnterprise(records);
            return records;
        }
        List<GisMonitorDataHistoryVo> records = historyMapper.selectVoList(buildQueryWrapper(bo));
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
     * 判断后台历史查询是否使用TDengine。
     *
     * @param bo 查询条件
     * @param deviceCode 已解析设备编码
     * @return true使用TDengine
     */
    private boolean shouldReadTdengine(GisMonitorDataHistoryBo bo, String deviceCode) {
        if (tdengineStore == null || !tdengineStore.readEnabled()) {
            return false;
        }
        return bo == null || bo.getDeviceId() == null || StringUtils.isNotBlank(deviceCode);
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
        if (tdengineStore != null && tdengineStore.readEnabled() && device != null
            && StringUtils.isNotBlank(device.getDeviceCode())) {
            String deviceCode = device.getDeviceCode();
            if (timeType != GisMonitorDataTimeTypeEnum.MINUTE) {
                List<GisMonitorDataHistoryVo> averages = tdengineStore.queryDeviceAverage(
                    deviceCode, metricCode, timeType.name(), beginTime, endTime);
                PageResult<GisMonitorDataHistoryVo> result = GisMonitorDataTimeAggregationSupport.page(averages, pageQuery);
                fillEnterprise(result.getRows().stream().toList());
                return result;
            }
            int offset = pageQuery.getFirstNum();
            int limit = pageQuery.getPageSize() == null ? PageQuery.DEFAULT_PAGE_SIZE : pageQuery.getPageSize();
            List<GisMonitorDataHistoryVo> rows = tdengineStore.queryDeviceHistory(
                deviceCode, metricCode, timeType.name(), beginTime, endTime, offset, limit);
            fillDevice(rows);
            fillEnterprise(rows);
            return PageResult.build(rows, tdengineStore.countDeviceHistory(deviceCode, metricCode, beginTime, endTime));
        }
        if (timeType != GisMonitorDataTimeTypeEnum.MINUTE) {
            List<GisMonitorDataHistoryVo> averages = queryDeviceAverageList(deviceId, metricCode, timeType, beginTime, endTime);
            PageResult<GisMonitorDataHistoryVo> result = GisMonitorDataTimeAggregationSupport.page(averages, pageQuery);
            List<GisMonitorDataHistoryVo> rows = result.getRows().stream().toList();
            fillEnterprise(rows);
            return result;
        }
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(deviceId);
        bo.setMetricCode(metricCode);
        if (beginTime != null) {
            bo.getParams().put("beginTime", beginTime);
        }
        if (endTime != null) {
            bo.getParams().put("endTime", endTime);
        }
        return queryPageList(bo, pageQuery, false);
    }

    /**
     * 查询设备小时或日均聚合监测数据列表。
     *
     * @param deviceId   设备ID
     * @param metricCode 指标编码
     * @param timeType   时间粒度
     * @param beginTime  采集开始时间
     * @param endTime    采集结束时间
     * @return 聚合监测数据列表
     */
    public List<GisMonitorDataHistoryVo> queryDeviceAverageList(
        Long deviceId,
        String metricCode,
        GisMonitorDataTimeTypeEnum timeType,
        LocalDateTime beginTime,
        LocalDateTime endTime) {
        GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
        bo.setDeviceId(deviceId);
        bo.setMetricCode(metricCode);
        if (beginTime != null) {
            bo.getParams().put("beginTime", beginTime);
        }
        if (endTime != null) {
            bo.getParams().put("endTime", endTime);
        }
        return GisMonitorDataTimeAggregationSupport.aggregate(historyMapper.selectVoList(buildQueryWrapper(bo)), timeType);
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
        records.forEach(item -> item.setDevice(deviceMap.get(item.getDeviceId())));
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
        records.forEach(item -> item.setEnterprise(enterpriseMap.get(item.getEnterpriseId())));
    }

    /**
     * 构建历史监测数据查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<GisMonitorDataHistory> buildQueryWrapper(GisMonitorDataHistoryBo bo) {
        GisMonitorDataHistoryBo query = bo == null ? new GisMonitorDataHistoryBo() : bo;
        Map<String, Object> params = query.getParams() == null ? Map.of() : query.getParams();
        Object beginTime = params.get("beginTime");
        Object endTime = params.get("endTime");
        return Wrappers.lambdaQuery(GisMonitorDataHistory.class)
            .eq(query.getDeviceId() != null, GisMonitorDataHistory::getDeviceId, query.getDeviceId())
            .eq(query.getDeptId() != null, GisMonitorDataHistory::getDeptId, query.getDeptId())
            .eq(query.getEnterpriseId() != null, GisMonitorDataHistory::getEnterpriseId, query.getEnterpriseId())
            .eq(StringUtils.isNotBlank(query.getTargetType()), GisMonitorDataHistory::getTargetType, query.getTargetType())
            .eq(query.getTargetId() != null, GisMonitorDataHistory::getTargetId, query.getTargetId())
            .eq(StringUtils.isNotBlank(query.getMetricCode()), GisMonitorDataHistory::getMetricCode, query.getMetricCode())
            .eq(StringUtils.isNotBlank(query.getDataStatus()), GisMonitorDataHistory::getDataStatus, query.getDataStatus())
            .eq(StringUtils.isNotBlank(query.getSourceType()), GisMonitorDataHistory::getSourceType, query.getSourceType())
            .ge(beginTime != null, GisMonitorDataHistory::getCollectTime, beginTime)
            .le(endTime != null, GisMonitorDataHistory::getCollectTime, endTime)
            .orderByDesc(GisMonitorDataHistory::getCollectTime)
            .orderByDesc(GisMonitorDataHistory::getHistoryId);
    }
}
