package org.dromara.gis.mqtt.model;

/**
 * MQTT Topic解析出的设备上下文。
 * <p>
 * deviceCode：设备编号。
 * messageType：消息类型。
 * adapterCode：协议适配器编码。
 * topic：原始Topic
 * </p>
 *
 * @author Liu Hao
 */
public record GisMqttDeviceContext(
    String deviceCode,
    String messageType,
    String adapterCode,
    String topic) {
}
