package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import cn.hutool.core.util.IdUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.GisMonitorDataHistory;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.taos.GisMonitorDataHistoryTaos;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceBriefVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.enums.GisMonitorDataStatusEnum;
import org.dromara.gis.enums.GisRawDataParseStatusEnum;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.IGisWarningEvaluateService;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.support.GisMetricValueConvertService;
import org.dromara.gis.service.support.GisMonitorTargetContext;
import org.dromara.gis.service.support.GisMonitorTargetResolveService;
import org.dromara.gis.service.support.GisReportLogPolicySupport;
import org.dromara.gis.service.support.GisWarningParticipationSupport;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * GIS监测数据统一写入Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisMonitorDataWriteServiceImpl implements IGisMonitorDataWriteService {

    private final GisDeviceRawDataMapper rawDataMapper;
    private final GisMonitorDataLatestMapper latestMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceAccessConfigMapper accessConfigMapper;
    private final GisDeviceMetricConfigMapper metricConfigMapper;
    private final GisDeviceMetricConfigCacheService metricConfigCacheService;
    private final IGisWarningEvaluateService warningEvaluateService;
    private final GisMonitorTargetResolveService targetResolveService;
    private final GisMetricValueConvertService metricValueConvertService;

    /** TDengine历史数据存储。 */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private GisTdengineMonitorDataHistoryStore tdengineStore;

    /**
     * 写入监测数据。
     *
     * @param bo 监测数据写入请求
     * @return 历史监测数据
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public GisMonitorDataHistoryVo write(GisMonitorDataWriteBo bo) {
        validWriteBo(bo);
        LocalDateTime collectTime = bo.getCollectTime() == null ? LocalDateTime.now() : bo.getCollectTime();
        GisMonitorDeviceVo device = requireDevice(bo.getDeviceId());
        GisDeviceMetricConfigVo metric = requireMetric(device, bo);
        applyMetricValueConversion(bo, metric);
        GisMonitorTargetContext target = targetResolveService.resolveByDeviceId(device.getDeviceId());
        boolean recordReportLog = shouldRecordReportLog(device);
        GisDeviceRawData raw = recordReportLog ? resolveRawData(bo, device, collectTime) : null;
        GisMonitorDataHistory history = buildHistory(bo, device, metric, raw == null ? null : raw.getRawDataId(), collectTime, target);
        if (history.getHistoryId() == null) {
            history.setHistoryId(IdUtil.getSnowflakeNextId());
        }
        if (!"1".equals(metric.getHistoryEnabled())) {
            writeHistory(history, device.getDeviceCode());
        }
        upsertLatest(history);
        updateDeviceLastCollectTime(device.getDeviceId(), collectTime);
        GisMonitorDataHistoryVo vo = MapstructUtils.convert(history, GisMonitorDataHistoryVo.class);
        fillWarningEvaluateContext(vo, device, target);
        if (GisWarningParticipationSupport.isEnabled(metric)) {
            warningEvaluateService.evaluateMonitorData(vo);
        }
        return vo;
    }

    /**
     * 按配置写入历史监测数据。
     *
     * @param history 历史数据
     * @param deviceCode 设备编号
     */
    private void writeHistory(GisMonitorDataHistory history, String deviceCode) {
        if (tdengineStore == null) {
            throw new ServiceException("TDengine历史数据存储不可用");
        }
        if (StringUtils.isBlank(deviceCode)) {
            throw new ServiceException("设备编号不能为空，无法写入TDengine历史数据");
        }
        try {
            tdengineStore.insertBatch(List.of(GisMonitorDataHistoryTaos.from(history, deviceCode)));
        } catch (RuntimeException e) {
            throw new ServiceException("TDengine历史数据写入失败", e);
        }
    }

    /**
     * 补齐预警评估需要的展示上下文。
     *
     * @param vo 历史数据视图对象
     * @param device 监测设备
     * @param target 业务归属
     */
    private void fillWarningEvaluateContext(GisMonitorDataHistoryVo vo, GisMonitorDeviceVo device, GisMonitorTargetContext target) {
        if (vo == null) {
            return;
        }
        vo.setDevice(GisMonitorDeviceBriefVo.from(device));
        vo.setTargetCode(target.targetCode());
        vo.setTargetName(target.targetName());
        if (target.enterpriseId() != null || StringUtils.isNotBlank(target.enterpriseName())) {
            GisEnterpriseVo enterprise = new GisEnterpriseVo();
            enterprise.setEnterpriseId(target.enterpriseId());
            enterprise.setEnterpriseName(target.enterpriseName());
            vo.setEnterprise(enterprise);
        }
    }

    /**
     * 校验写入请求。
     *
     * @param bo 监测数据写入请求
     */
    private void validWriteBo(GisMonitorDataWriteBo bo) {
        if (bo == null) {
            throw new ServiceException("监测数据不能为空");
        }
        if (bo.getDeviceId() == null) {
            throw new ServiceException("设备ID不能为空");
        }
        if (StringUtils.isBlank(bo.getMetricCode())) {
            throw new ServiceException("指标编码不能为空");
        }
        if (StringUtils.isBlank(bo.getMetricValue())) {
            throw new ServiceException("指标值不能为空");
        }
        if (!GisMonitorDataSourceTypeEnum.isValid(bo.getSourceType())) {
            throw new ServiceException("数据来源不合法");
        }
    }

    /**
     * 获取可写入监测数据的设备。
     *
     * @param deviceId 设备ID
     * @return 监测设备
     */
    private GisMonitorDeviceVo requireDevice(Long deviceId) {
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(deviceId);
        if (device == null) {
            throw new ServiceException("监测设备不存在");
        }
        if ("1".equals(device.getStatus())) {
            throw new ServiceException("禁用设备不允许写入监测数据");
        }
        return device;
    }

    /**
     * 获取启用的设备指标配置。
     *
     * @param device 监测设备
     * @param bo 监测数据写入请求
     * @return 设备指标配置
     */
    private GisDeviceMetricConfigVo requireMetric(GisMonitorDeviceVo device, GisMonitorDataWriteBo bo) {
        GisDeviceMetricConfigVo metric = bo.getMetricConfigId() == null
            ? metricConfigCacheService.selectEnabledByBrandModelAndMetricCode(device.getDeviceBrand(), device.getDeviceModel(), bo.getMetricCode())
            : metricConfigMapper.selectVoById(bo.getMetricConfigId());
        if (metric == null) {
            throw new ServiceException("设备指标配置不存在或未启用");
        }
        if ("1".equals(metric.getStatus())) {
            throw new ServiceException("设备指标配置不存在或未启用");
        }
        if (!Objects.equals(metric.getDeviceBrand(), device.getDeviceBrand())
            || !Objects.equals(metric.getDeviceModel(), device.getDeviceModel())
            || !Objects.equals(metric.getMetricCode(), bo.getMetricCode())) {
            throw new ServiceException("设备指标配置与写入指标不匹配");
        }
        return metric;
    }

    /**
     * 按指标配置的SpEL表达式换算原始指标值。
     *
     * @param bo     监测数据写入请求
     * @param metric 指标配置
     */
    private void applyMetricValueConversion(GisMonitorDataWriteBo bo, GisDeviceMetricConfigVo metric) {
        if (StringUtils.isBlank(metric.getConvertExpr())) {
            return;
        }
        try {
            bo.setMetricValue(metricValueConvertService.convert(bo.getMetricValue(), metric.getConvertExpr()));
        } catch (IllegalArgumentException ex) {
            throw new ServiceException("指标换算失败，指标编码：" + metric.getMetricCode() + "，" + ex.getMessage());
        }
    }

    /**
     * 解析原始数据记录。
     *
     * @param bo 监测数据写入请求
     * @param device 监测设备
     * @param collectTime 采集时间
     * @return 原始数据
     */
    private GisDeviceRawData resolveRawData(GisMonitorDataWriteBo bo, GisMonitorDeviceVo device, LocalDateTime collectTime) {
        if (bo.getRawDataId() != null) {
            GisDeviceRawData raw = new GisDeviceRawData();
            raw.setRawDataId(bo.getRawDataId());
            return raw;
        }
        return saveRawData(bo, device, collectTime);
    }

    /**
     * 保存原始数据。
     *
     * @param bo 监测数据写入请求
     * @param device 监测设备
     * @param collectTime 采集时间
     * @return 原始数据
     */
    private GisDeviceRawData saveRawData(GisMonitorDataWriteBo bo, GisMonitorDeviceVo device, LocalDateTime collectTime) {
        GisDeviceRawData raw = new GisDeviceRawData();
        raw.setDeviceId(device.getDeviceId());
        raw.setAccessConfigId(device.getAccessConfigId());
        raw.setProtocolType(device.getProtocolType());
        raw.setRawContent(StringUtils.defaultIfBlank(bo.getRawContent(), bo.getMetricValue()));
        raw.setReceiveTime(collectTime);
        raw.setParseStatus(GisRawDataParseStatusEnum.SUCCESS.getCode());
        raw.setRemark(bo.getRemark());
        rawDataMapper.insert(raw);
        return raw;
    }

    /**
     * 判断当前设备是否需要记录上报原始数据。
     *
     * @param device 监测设备
     * @return true 表示需要记录
     */
    private boolean shouldRecordReportLog(GisMonitorDeviceVo device) {
        if (device.getAccessConfigId() == null) {
            return GisReportLogPolicySupport.shouldRecord(device, null);
        }
        var accessConfig = accessConfigMapper.selectVoById(device.getAccessConfigId());
        return GisReportLogPolicySupport.shouldRecord(device, accessConfig);
    }

    /**
     * 构建历史监测数据。
     *
     * @param bo 监测数据写入请求
     * @param device 监测设备
     * @param metric 指标配置
     * @param rawDataId 原始数据ID
     * @param collectTime 采集时间
     * @return 历史监测数据
     */
    private GisMonitorDataHistory buildHistory(
        GisMonitorDataWriteBo bo,
        GisMonitorDeviceVo device,
        GisDeviceMetricConfigVo metric,
        Long rawDataId,
        LocalDateTime collectTime,
        GisMonitorTargetContext target
    ) {
        GisMonitorDataHistory history = new GisMonitorDataHistory();
        history.setDeviceId(device.getDeviceId());
        history.setDeptId(device.getDeptId());
        history.setEnterpriseId(target.enterpriseId());
        history.setTargetType(target.targetType());
        history.setTargetId(target.targetId());
        history.setMetricCode(bo.getMetricCode());
        history.setMetricName(StringUtils.defaultIfBlank(bo.getMetricName(), metric.getMetricName()));
        history.setMetricValue(bo.getMetricValue());
        history.setMetricUnit(StringUtils.defaultIfBlank(bo.getMetricUnit(), metric.getUnit()));
        history.setCollectTime(collectTime);
        history.setDataStatus(resolveDataStatus(bo.getMetricValue(), metric));
        history.setSourceType(bo.getSourceType());
        history.setRawDataId(rawDataId);
        history.setRemark(bo.getRemark());
        return history;
    }

    /**
     * 解析监测数据状态。
     *
     * @param metricValue 指标值
     * @param metric 指标配置
     * @return 数据状态
     */
    private String resolveDataStatus(String metricValue, GisDeviceMetricConfigVo metric) {
        if (metric.getMinValue() == null && metric.getMaxValue() == null) {
            return GisMonitorDataStatusEnum.NORMAL.getCode();
        }
        try {
            double value = Double.parseDouble(metricValue);
            if ((metric.getMinValue() != null && value < metric.getMinValue())
                || (metric.getMaxValue() != null && value > metric.getMaxValue())) {
                return GisMonitorDataStatusEnum.EXCEEDED.getCode();
            }
            return GisMonitorDataStatusEnum.NORMAL.getCode();
        } catch (NumberFormatException e) {
            return GisMonitorDataStatusEnum.ABNORMAL.getCode();
        }
    }

    /**
     * 新增或更新最新监测数据。
     *
     * @param history 历史监测数据
     */
    private void upsertLatest(GisMonitorDataHistory history) {
        GisMonitorDataLatest latest = latestMapper.selectByDeviceIdAndMetricCode(history.getDeviceId(), history.getMetricCode());
        GisMonitorDataLatest save = buildLatest(history);
        if (latest == null) {
            insertLatestOrUpdateAfterDuplicate(history, save);
            return;
        }
        if (isOlderThanLatest(history, latest)) {
            return;
        }
        save.setLatestId(latest.getLatestId());
        latestMapper.updateLatestByIdWithoutDataPermission(save);
    }

    /**
     * 插入最新数据，遇到并发唯一键冲突时重查后按采集时间更新。
     *
     * @param history 历史监测数据
     * @param save 待保存的最新监测数据
     */
    private void insertLatestOrUpdateAfterDuplicate(GisMonitorDataHistory history, GisMonitorDataLatest save) {
        try {
            latestMapper.insert(save);
        } catch (DuplicateKeyException e) {
            GisMonitorDataLatest latest = latestMapper.selectByDeviceIdAndMetricCode(history.getDeviceId(), history.getMetricCode());
            if (latest == null || isOlderThanLatest(history, latest)) {
                return;
            }
            save.setLatestId(latest.getLatestId());
            latestMapper.updateLatestByIdWithoutDataPermission(save);
        }
    }

    /**
     * 判断历史数据是否早于当前最新数据。
     *
     * @param history 历史监测数据
     * @param latest 当前最新监测数据
     * @return true 表示历史数据较旧
     */
    private boolean isOlderThanLatest(GisMonitorDataHistory history, GisMonitorDataLatest latest) {
        return latest.getCollectTime() != null && history.getCollectTime().isBefore(latest.getCollectTime());
    }

    /**
     * 构建最新监测数据。
     *
     * @param history 历史监测数据
     * @return 最新监测数据
     */
    private GisMonitorDataLatest buildLatest(GisMonitorDataHistory history) {
        GisMonitorDataLatest latest = new GisMonitorDataLatest();
        latest.setDeviceId(history.getDeviceId());
        latest.setDeptId(history.getDeptId());
        latest.setEnterpriseId(history.getEnterpriseId());
        latest.setTargetType(history.getTargetType());
        latest.setTargetId(history.getTargetId());
        latest.setMetricCode(history.getMetricCode());
        latest.setMetricName(history.getMetricName());
        latest.setMetricValue(history.getMetricValue());
        latest.setMetricUnit(history.getMetricUnit());
        latest.setCollectTime(history.getCollectTime());
        latest.setDataStatus(history.getDataStatus());
        latest.setSourceType(history.getSourceType());
        latest.setRawDataId(history.getRawDataId());
        latest.setRemark(history.getRemark());
        return latest;
    }

    /**
     * 更新设备最新采集时间。
     *
     * @param deviceId 设备ID
     * @param collectTime 采集时间
     */
    private void updateDeviceLastCollectTime(Long deviceId, LocalDateTime collectTime) {
        monitorDeviceMapper.updateLastCollectTimeIfNewer(deviceId, collectTime);
    }

}
