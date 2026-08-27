package org.dromara.gis.control.state;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * GIS设备状态确认上下文。
 *
 * @param deviceId 监测设备ID
 * @param actionCode 动作编码
 * @param actionParams 动作参数JSON
 * @param requestPayload 控制请求载荷
 * @param replyPayload 设备回执载荷
 * @param metrics 最新标准指标快照
 * @param collectTime 指标采集时间
 * @param confirmationStartedTime 状态确认开始时间
 * @param confirmationRule 状态确认规则表达式JSON快照
 * @author Liu Hao
 */
public record GisStateConfirmationContext(
    Long deviceId,
    String actionCode,
    String actionParams,
    String requestPayload,
    String replyPayload,
    Map<String, String> metrics,
    LocalDateTime collectTime,
    LocalDateTime confirmationStartedTime,
    String confirmationRule) {
}
