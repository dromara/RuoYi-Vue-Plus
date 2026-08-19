package org.dromara.gis.mqtt.command;

/**
 * MQTT消息发布端口。
 *
 * @author Liu Hao
 */
@FunctionalInterface
public interface GisMqttPublishPort {

    /**
     * 发布MQTT消息。
     *
     * @param topic 消息Topic
     * @param payload 消息载荷
     * @param qos MQTT服务质量等级
     * @return 是否已被客户端接受
     */
    boolean publish(String topic, String payload, int qos);
}
