package org.dromara.gis.mqtt.model;

/**
 * 统一后的MQTT控制报文。
 * <p>
 * messageId：控制指令唯一标识
 * topic:：指令发布Topic
 * payload:：序列化后的指令载荷
 * </p>
 *
 * @author Liu Hao
 */
public record GisMqttCommandMessage(
    String messageId,
    String topic,
    String payload) {
}
