package org.dromara.gis.mqtt.command;

@FunctionalInterface
public interface GisMqttPublishPort {
    boolean publish(String topic, String payload, int qos);
}
