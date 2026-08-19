package org.dromara.gis.mqtt.model;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 统一后的MQTT监测消息。
 *
 * @param deviceCode 设备编号
 * @param collectTime 设备采集时间
 * @param metrics 指标编码到指标值的映射
 * @param messageId 设备消息ID，用于入站幂等
 * @author Liu Hao
 */
public record GisMqttTelemetryMessage(
    String deviceCode,
    LocalDateTime collectTime,
    Map<String, String> metrics,
    String messageId) {
}
