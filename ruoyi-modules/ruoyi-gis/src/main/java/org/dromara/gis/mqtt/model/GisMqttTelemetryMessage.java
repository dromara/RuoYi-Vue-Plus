package org.dromara.gis.mqtt.model;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 统一后的MQTT监测消息。
 *
 * @author Liu Hao
 */
public record GisMqttTelemetryMessage(
    /** 设备编号。 */ String deviceCode,
    /** 设备采集时间。 */ LocalDateTime collectTime,
    /** 指标编码到指标值的映射。 */ Map<String, String> metrics,
    /** 设备消息ID，可用于入站幂等。 */ String messageId) {
}
