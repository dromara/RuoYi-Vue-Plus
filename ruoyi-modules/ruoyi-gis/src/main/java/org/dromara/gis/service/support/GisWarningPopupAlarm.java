package org.dromara.gis.service.support;

import java.time.LocalDateTime;

/**
 * 一条进入提示窗判定的一/二/三级风险报警。
 *
 * @param warningId 触发本条判定的预警记录ID
 * @param warningLevel 报警级别，取 {@code GisWarningLevelEnum}
 * @param conditionType 条件类型，取 {@code GisWarningConditionTypeEnum}
 * @param warningName 报警名称
 * @param metricCode 指标编码
 * @param metricName 指标名称
 * @param metricValue 触发读数
 * @param triggerTime 触发时刻
 * @author Liu Hao
 */
public record GisWarningPopupAlarm(
    Long warningId,
    String warningLevel,
    String conditionType,
    String warningName,
    String metricCode,
    String metricName,
    String metricValue,
    LocalDateTime triggerTime
) {
}
