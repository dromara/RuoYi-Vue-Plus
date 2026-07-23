package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisNotificationLog;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.enums.GisNotificationChannelEnum;
import org.dromara.gis.enums.GisNotificationSendStatusEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisNotificationLogMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.mapper.GisWarningRuleMapper;
import org.dromara.gis.service.IGisDeviceStatusWarningEvaluateService;
import org.dromara.gis.service.support.GisMonitorTargetContext;
import org.dromara.gis.service.support.GisMonitorTargetResolveService;
import org.dromara.gis.service.support.GisWarningContentTemplateRenderer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * GIS设备状态预警评估Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceStatusWarningEvaluateServiceImpl implements IGisDeviceStatusWarningEvaluateService {

    /**
     * 设备离线预警类型。
     */
    private static final String DEVICE_OFFLINE_WARNING_TYPE = "DEVICE_OFFLINE";

    /**
     * 设备离线状态值。
     */
    private static final String OFFLINE_STATUS = "OFFLINE";

    /**
     * 预警内容时间格式。
     */
    private static final DateTimeFormatter WARNING_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final GisWarningRuleMapper ruleMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisWarningRecordMapper recordMapper;
    private final GisNotificationLogMapper notificationLogMapper;
    private final GisMonitorTargetResolveService targetResolveService;
    private final GisWarningContentTemplateRenderer templateRenderer;

    /**
     * 评估设备离线预警规则。
     *
     * @param now 当前时间
     * @return 新增或更新的预警数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int evaluateOfflineRules(LocalDateTime now) {
        LocalDateTime evaluateTime = now == null ? LocalDateTime.now() : now;
        int affectedCount = 0;
        List<GisWarningRuleVo> rules = Optional.ofNullable(ruleMapper.selectEnabledDeviceStatusRules(OFFLINE_STATUS)).orElse(List.of());
        for (GisWarningRuleVo rule : rules) {
            int durationMinutes = rule.getDurationMinutes() == null ? 0 : rule.getDurationMinutes();
            LocalDateTime thresholdTime = evaluateTime.minusMinutes(durationMinutes);
            List<GisMonitorDeviceVo> devices = Optional.ofNullable(monitorDeviceMapper.selectDevicesLastCollectBefore(thresholdTime)).orElse(List.of());
            for (GisMonitorDeviceVo device : devices) {
                affectedCount += evaluateDevice(rule, device, evaluateTime);
            }
        }
        return affectedCount;
    }

    /**
     * 设备恢复在线后关闭未闭环离线预警。
     *
     * @param deviceId 设备ID
     * @param recoverTime 恢复时间
     * @return 关闭数量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int handleDeviceOnline(Long deviceId, LocalDateTime recoverTime) {
        if (deviceId == null) {
            return 0;
        }
        LocalDateTime closeTime = recoverTime == null ? LocalDateTime.now() : recoverTime;
        int closedCount = 0;
        List<GisWarningRecord> openWarnings = Optional.ofNullable(recordMapper.selectOpenOfflineWarningsByDeviceId(deviceId)).orElse(List.of());
        for (GisWarningRecord open : openWarnings) {
            GisWarningRecord update = new GisWarningRecord();
            update.setWarningId(open.getWarningId());
            update.setWarningStatus(GisWarningStatusEnum.CLOSED.getCode());
            update.setCloseTime(closeTime);
            update.setLatestTriggerTime(closeTime);
            update.setRemark("设备恢复在线自动关闭");
            if (recordMapper.updateById(update) > 0) {
                closedCount++;
            }
        }
        return closedCount;
    }

    /**
     * 评估单台设备离线预警。
     *
     * @param rule 预警规则
     * @param device 监测设备
     * @param triggerTime 触发时间
     * @return 新增或更新数量
     */
    private int evaluateDevice(GisWarningRuleVo rule, GisMonitorDeviceVo device, LocalDateTime triggerTime) {
        if (device == null || device.getDeviceId() == null) {
            return 0;
        }
        GisMonitorTargetContext target = targetResolveService.resolveByDeviceId(device.getDeviceId());
        GisWarningRecord open = recordMapper.selectOpenDeviceStatusWarning(
            rule.getRuleId(), device.getDeviceId(), DEVICE_OFFLINE_WARNING_TYPE, target.targetType(), target.targetId());
        if (open == null) {
            return createWarning(rule, device, target, triggerTime);
        }
        return updateOpenWarning(open, triggerTime);
    }

    /**
     * 创建设备离线预警记录和待发送通知。
     *
     * @param rule 预警规则
     * @param device 监测设备
     * @param target 业务归属
     * @param triggerTime 触发时间
     * @return 新增数量
     */
    private int createWarning(GisWarningRuleVo rule, GisMonitorDeviceVo device, GisMonitorTargetContext target, LocalDateTime triggerTime) {
        GisWarningRecord record = new GisWarningRecord();
        record.setWarningCode("WRN-" + System.currentTimeMillis());
        record.setWarningTitle(rule.getRuleName());
        record.setWarningLevel(rule.getWarningLevel());
        record.setWarningType(DEVICE_OFFLINE_WARNING_TYPE);
        record.setRuleId(rule.getRuleId());
        record.setDeviceId(device.getDeviceId());
        record.setTargetType(target.targetType());
        record.setTargetId(target.targetId());
        record.setDeptId(device.getDeptId());
        record.setEnterpriseId(target.enterpriseId());
        record.setMetricValue(OFFLINE_STATUS);
        record.setThresholdDesc(thresholdDesc(rule));
        record.setWarningContent(warningContent(rule, device, target, triggerTime));
        record.setTriggerTime(triggerTime);
        record.setLatestTriggerTime(triggerTime);
        record.setTriggerCount(1);
        record.setWarningStatus(GisWarningStatusEnum.PENDING.getCode());
        int inserted = recordMapper.insert(record);
        if (inserted > 0) {
            insertNotification(record);
            return 1;
        }
        return 0;
    }

    /**
     * 更新开放设备离线预警。
     *
     * @param open 开放预警
     * @param triggerTime 触发时间
     * @return 更新数量
     */
    private int updateOpenWarning(GisWarningRecord open, LocalDateTime triggerTime) {
        GisWarningRecord update = new GisWarningRecord();
        update.setWarningId(open.getWarningId());
        update.setMetricValue(OFFLINE_STATUS);
        update.setLatestTriggerTime(triggerTime);
        update.setTriggerCount(open.getTriggerCount() == null ? 1 : open.getTriggerCount() + 1);
        return recordMapper.updateById(update) > 0 ? 1 : 0;
    }

    /**
     * 写入待发送通知日志。
     *
     * @param record 预警记录
     */
    private void insertNotification(GisWarningRecord record) {
        GisNotificationLog log = new GisNotificationLog();
        log.setBizType("WARNING");
        log.setBizId(record.getWarningId());
        log.setNotifyChannel(GisNotificationChannelEnum.SYSTEM.getCode());
        log.setContent(StringUtils.blankToDefault(record.getWarningContent(), record.getWarningTitle()));
        log.setSendStatus(GisNotificationSendStatusEnum.PENDING.getCode());
        notificationLogMapper.insert(log);
    }

    /**
     * 构建设备离线阈值说明。
     *
     * @param rule 预警规则
     * @return 阈值说明
     */
    private String thresholdDesc(GisWarningRuleVo rule) {
        return "持续超过" + (rule.getDurationMinutes() == null ? 0 : rule.getDurationMinutes()) + "分钟未上报";
    }

    /**
     * 渲染设备离线预警内容。
     *
     * @param rule 预警规则
     * @param device 监测设备
     * @param target 业务归属
     * @param triggerTime 触发时间
     * @return 预警内容
     */
    private String warningContent(GisWarningRuleVo rule, GisMonitorDeviceVo device, GisMonitorTargetContext target, LocalDateTime triggerTime) {
        String template = StringUtils.blankToDefault(rule.getContentTemplate(),
            "{enterpriseName}-{targetName}（{targetCode}）设备({deviceCode})于{triggerTime}离线，最近上报时间：{lastCollectTime}");
        return templateRenderer.render(template, warningVariables(rule, device, target, triggerTime));
    }

    /**
     * 构建设备离线预警模板变量。
     *
     * @param rule 预警规则
     * @param device 监测设备
     * @param target 业务归属
     * @param triggerTime 触发时间
     * @return 模板变量
     */
    private Map<String, Object> warningVariables(GisWarningRuleVo rule, GisMonitorDeviceVo device, GisMonitorTargetContext target, LocalDateTime triggerTime) {
        return Map.ofEntries(
            Map.entry("ruleName", value(rule.getRuleName())),
            Map.entry("warningLevel", value(rule.getWarningLevel())),
            Map.entry("warningType", DEVICE_OFFLINE_WARNING_TYPE),
            Map.entry("triggerTime", WARNING_TIME_FORMATTER.format(triggerTime)),
            Map.entry("enterpriseName", value(target.enterpriseName())),
            Map.entry("targetType", value(target.targetType())),
            Map.entry("targetName", value(target.targetName())),
            Map.entry("targetCode", value(target.targetCode())),
            Map.entry("deviceName", value(device.getDeviceName())),
            Map.entry("deviceCode", value(device.getDeviceCode())),
            Map.entry("healthStatus", OFFLINE_STATUS),
            Map.entry("lastCollectTime", device.getLastCollectTime() == null ? "" : WARNING_TIME_FORMATTER.format(device.getLastCollectTime())),
            Map.entry("durationMinutes", value(rule.getDurationMinutes())),
            Map.entry("thresholdDesc", thresholdDesc(rule))
        );
    }

    /**
     * 转换变量值。
     *
     * @param value 变量值
     * @return 字符串值
     */
    private String value(Object value) {
        return value == null ? "" : String.valueOf(value);
    }
}
