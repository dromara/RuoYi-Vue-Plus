package org.dromara.gis.mqtt.model;

/**
 * MQTT Topic解析出的设备上下文。
 *
 * @param deviceCode 设备编号
 * @param messageType 消息类型
 * @param adapterCode 协议适配器编码
 * @param topic 原始Topic
 * @author Liu Hao
 */
public record GisMqttDeviceContext(
    String deviceCode,
    String messageType,
    String adapterCode,
    String topic) {
}
