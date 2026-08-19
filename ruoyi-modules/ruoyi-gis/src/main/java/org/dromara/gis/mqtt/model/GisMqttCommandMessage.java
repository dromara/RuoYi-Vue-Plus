package org.dromara.gis.mqtt.model;

/**
 * 统一后的MQTT控制报文。
 *
 * @author Liu Hao
 */
public record GisMqttCommandMessage(
    /** 控制指令唯一标识。 */ String messageId,
    /** 指令发布Topic。 */ String topic,
    /** 序列化后的指令载荷。 */ String payload) {
}
