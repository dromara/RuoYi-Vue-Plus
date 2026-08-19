package org.dromara.gis.mqtt.model;

/**
 * 统一后的MQTT控制回执。
 *
 * @author Liu Hao
 */
public record GisMqttReplyMessage(
    /** 对应的控制指令ID。 */ String messageId,
    /** 设备是否执行成功。 */ boolean success,
    /** 失败原因或设备说明。 */ String reason) {
}
