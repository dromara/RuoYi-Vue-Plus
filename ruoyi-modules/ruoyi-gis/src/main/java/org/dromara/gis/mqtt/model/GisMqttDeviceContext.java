package org.dromara.gis.mqtt.model;

/**
 * MQTT Topic解析出的设备上下文。
 *
 * @author Liu Hao
 */
public record GisMqttDeviceContext(
    /** 设备编号。 */ String deviceCode,
    /** 消息类型。 */ String messageType,
    /** 协议适配器编码。 */ String adapterCode,
    /** 原始Topic。 */ String topic) {
}
