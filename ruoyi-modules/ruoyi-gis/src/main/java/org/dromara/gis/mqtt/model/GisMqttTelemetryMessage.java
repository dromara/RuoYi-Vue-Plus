package org.dromara.gis.mqtt.model;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 统一后的MQTT监测消息。
 * <p>
 * deviceCode：设备编号。
 * collectTime：设备采集时间。
 * metrics：指标编码到指标值的映射。
 * messageId：设备消息ID，可用于入站幂等。
 * </p>
 *
 * @author Liu Hao
 */
public record GisMqttTelemetryMessage(
    String deviceCode,
    LocalDateTime collectTime,
    Map<String, String> metrics,
    String messageId) {
}
