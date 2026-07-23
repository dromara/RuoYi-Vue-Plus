package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisNotificationLog;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.enums.GisNotificationChannelEnum;
import org.dromara.gis.enums.GisNotificationSendStatusEnum;
import org.dromara.gis.enums.GisWarningConditionTypeEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.dromara.gis.mapper.GisNotificationLogMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.mapper.GisWarningRuleMapper;
import org.dromara.gis.service.IGisWarningEvaluateService;
import org.dromara.gis.service.support.GisWarningContentTemplateRenderer;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/**
 * GIS预警规则计算Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisWarningEvaluateServiceImpl implements IGisWarningEvaluateService {

    private static final DateTimeFormatter WARNING_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final GisWarningRuleMapper ruleMapper;
    private final GisWarningRecordMapper recordMapper;
    private final GisNotificationLogMapper notificationLogMapper;
    private final GisWarningContentTemplateRenderer templateRenderer;

    /**
     * 根据监测数据计算预警。
     *
     * @param history 历史监测数据
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void evaluateMonitorData(GisMonitorDataHistoryVo history) {
        if (history == null || history.getDeviceId() == null || history.getMetricCode() == null) {
            return;
        }
        List<GisWarningRuleVo> rules = ruleMapper.selectEnabledMetricRules(history.getMetricCode());
        for (GisWarningRuleVo rule : rules) {
            if (!matches(rule, history)) {
                continue;
            }
            GisWarningRecord open = recordMapper.selectOpenByRuleAndDeviceMetric(
                rule.getRuleId(), history.getDeviceId(), history.getMetricCode(), history.getTargetType(), history.getTargetId());
            if (open == null) {
                createWarning(rule, history);
            } else {
                updateOpenWarning(open, history);
            }
        }
    }

    /**
     * 判断规则是否命中。
     *
     * @param rule 预警规则
     * @param history 历史监测数据
     * @return true 表示命中
     */
    private boolean matches(GisWarningRuleVo rule, GisMonitorDataHistoryVo history) {
        if (GisWarningConditionTypeEnum.DATA_ABNORMAL.getCode().equals(rule.getConditionType())
            && !"NORMAL".equals(history.getDataStatus())) {
            return true;
        }
        double value;
        try {
            value = Double.parseDouble(history.getMetricValue());
        } catch (NumberFormatException e) {
            return false;
        }
        return switch (rule.getConditionType()) {
            case "GT" -> rule.getThresholdValue() != null && value > rule.getThresholdValue();
            case "LT" -> rule.getThresholdValue() != null && value < rule.getThresholdValue();
            case "OUT_OF_RANGE" -> (rule.getThresholdMin() != null && value < rule.getThresholdMin())
                || (rule.getThresholdMax() != null && value > rule.getThresholdMax());
            default -> false;
        };
    }

    /**
     * 创建预警记录和待发送通知。
     *
     * @param rule 预警规则
     * @param history 历史监测数据
     */
    private void createWarning(GisWarningRuleVo rule, GisMonitorDataHistoryVo history) {
        LocalDateTime triggerTime = history.getCollectTime() == null ? LocalDateTime.now() : history.getCollectTime();
        GisWarningRecord record = new GisWarningRecord();
        record.setWarningCode("WRN-" + System.currentTimeMillis());
        record.setWarningTitle(rule.getRuleName());
        record.setWarningLevel(rule.getWarningLevel());
        record.setWarningType(rule.getWarningType());
        record.setRuleId(rule.getRuleId());
        record.setDeviceId(history.getDeviceId());
        record.setTargetType(history.getTargetType());
        record.setTargetId(history.getTargetId());
        record.setDeptId(history.getDeptId());
        record.setEnterpriseId(history.getEnterpriseId());
        record.setMetricCode(history.getMetricCode());
        record.setMetricValue(history.getMetricValue());
        record.setThresholdDesc(thresholdDesc(rule));
        record.setWarningContent(warningContent(rule, history, triggerTime));
        record.setTriggerTime(triggerTime);
        record.setLatestTriggerTime(triggerTime);
        record.setTriggerCount(1);
        record.setWarningStatus(GisWarningStatusEnum.PENDING.getCode());
        recordMapper.insert(record);

        GisNotificationLog log = new GisNotificationLog();
        log.setBizType("WARNING");
        log.setBizId(record.getWarningId());
        log.setNotifyChannel(GisNotificationChannelEnum.SYSTEM.getCode());
        log.setContent(StringUtils.blankToDefault(record.getWarningContent(), record.getWarningTitle()));
        log.setSendStatus(GisNotificationSendStatusEnum.PENDING.getCode());
        notificationLogMapper.insert(log);
    }

    /**
     * 更新开放预警。
     *
     * @param open 开放预警
     * @param history 历史监测数据
     */
    private void updateOpenWarning(GisWarningRecord open, GisMonitorDataHistoryVo history) {
        GisWarningRecord update = new GisWarningRecord();
        update.setWarningId(open.getWarningId());
        update.setMetricValue(history.getMetricValue());
        update.setLatestTriggerTime(history.getCollectTime() == null ? LocalDateTime.now() : history.getCollectTime());
        update.setTriggerCount(open.getTriggerCount() == null ? 1 : open.getTriggerCount() + 1);
        recordMapper.updateById(update);
    }

    /**
     * 构建阈值说明。
     *
     * @param rule 预警规则
     * @return 阈值说明
     */
    private String thresholdDesc(GisWarningRuleVo rule) {
        return switch (rule.getConditionType()) {
            case "GT" -> ">" + rule.getThresholdValue();
            case "LT" -> "<" + rule.getThresholdValue();
            case "OUT_OF_RANGE" -> rule.getThresholdMin() + "~" + rule.getThresholdMax();
            default -> rule.getConditionType();
        };
    }

    /**
     * 渲染指标预警内容。
     *
     * @param rule 预警规则
     * @param history 历史监测数据
     * @param triggerTime 触发时间
     * @return 预警内容
     */
    private String warningContent(GisWarningRuleVo rule, GisMonitorDataHistoryVo history, LocalDateTime triggerTime) {
        String template = StringUtils.blankToDefault(rule.getContentTemplate(),
            "{targetName}({deviceCode})【{metricName}】于{triggerTime}数值异常，监测值：{metricValue}{conditionText}{thresholdDesc}");
        return templateRenderer.render(template, warningVariables(rule, history, triggerTime));
    }

    /**
     * 构建指标预警模板变量。
     *
     * @param rule 预警规则
     * @param history 历史监测数据
     * @param triggerTime 触发时间
     * @return 模板变量
     */
    private Map<String, Object> warningVariables(GisWarningRuleVo rule, GisMonitorDataHistoryVo history, LocalDateTime triggerTime) {
        return Map.ofEntries(
            Map.entry("ruleName", value(rule.getRuleName())),
            Map.entry("warningLevel", value(rule.getWarningLevel())),
            Map.entry("warningType", value(rule.getWarningType())),
            Map.entry("triggerTime", WARNING_TIME_FORMATTER.format(triggerTime)),
            Map.entry("enterpriseName", history.getEnterprise() == null ? "" : value(history.getEnterprise().getEnterpriseName())),
            Map.entry("targetType", value(history.getTargetType())),
            Map.entry("targetName", ""),
            Map.entry("targetCode", ""),
            Map.entry("deviceName", history.getDevice() == null ? "" : value(history.getDevice().getDeviceName())),
            Map.entry("deviceCode", history.getDevice() == null ? "" : value(history.getDevice().getDeviceCode())),
            Map.entry("metricName", value(history.getMetricName())),
            Map.entry("metricCode", value(history.getMetricCode())),
            Map.entry("metricValue", value(history.getMetricValue())),
            Map.entry("thresholdValue", value(rule.getThresholdValue())),
            Map.entry("thresholdMin", value(rule.getThresholdMin())),
            Map.entry("thresholdMax", value(rule.getThresholdMax())),
            Map.entry("thresholdDesc", thresholdDesc(rule)),
            Map.entry("conditionText", conditionText(rule.getConditionType()))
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

    /**
     * 条件类型展示文本。
     *
     * @param conditionType 条件类型
     * @return 展示文本
     */
    private String conditionText(String conditionType) {
        return switch (conditionType) {
            case "GT" -> "大于";
            case "LT" -> "小于";
            case "OUT_OF_RANGE" -> "区间外";
            case "DATA_ABNORMAL" -> "数据异常";
            default -> StringUtils.blankToDefault(conditionType, "");
        };
    }
}
