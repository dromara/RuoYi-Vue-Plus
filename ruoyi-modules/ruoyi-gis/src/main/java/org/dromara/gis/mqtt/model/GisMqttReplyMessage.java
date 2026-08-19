package org.dromara.gis.mqtt.model;

/**
 * 统一后的MQTT控制回执。
 *
 * @param messageId 对应的控制指令ID
 * @param success 设备是否执行成功
 * @param reason 失败原因或设备说明
 * @author Liu Hao
 */
public record GisMqttReplyMessage(
    String messageId,
    boolean success,
    String reason) {
}
