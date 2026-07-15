package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.GisNotificationLog;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.enums.GisNotificationChannelEnum;
import org.dromara.gis.enums.GisNotificationSendStatusEnum;
import org.dromara.gis.enums.GisWarningConditionTypeEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.dromara.gis.mapper.GisNotificationLogMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.mapper.GisWarningRuleMapper;
import org.dromara.gis.service.IGisWarningEvaluateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * GIS预警规则计算Service业务层处理。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisWarningEvaluateServiceImpl implements IGisWarningEvaluateService {

    private final GisWarningRuleMapper ruleMapper;
    private final GisWarningRecordMapper recordMapper;
    private final GisNotificationLogMapper notificationLogMapper;
    private final GisMonitorDeviceMapper monitorDeviceMapper;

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
        GisMonitorDeviceVo device = monitorDeviceMapper.selectVoById(history.getDeviceId());
        String deviceType = device == null ? null : device.getDeviceType();
        List<GisWarningRuleVo> rules = ruleMapper.selectEnabledRules(deviceType, history.getDeviceId(), history.getMetricCode());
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
        record.setTriggerTime(triggerTime);
        record.setLatestTriggerTime(triggerTime);
        record.setTriggerCount(1);
        record.setWarningStatus(GisWarningStatusEnum.PENDING.getCode());
        recordMapper.insert(record);

        GisNotificationLog log = new GisNotificationLog();
        log.setBizType("WARNING");
        log.setBizId(record.getWarningId());
        log.setNotifyChannel(GisNotificationChannelEnum.SYSTEM.getCode());
        log.setContent(record.getWarningTitle());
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
}
