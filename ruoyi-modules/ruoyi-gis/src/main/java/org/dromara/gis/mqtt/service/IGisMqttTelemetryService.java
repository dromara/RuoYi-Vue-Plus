package org.dromara.gis.mqtt.service;

import org.dromara.gis.mqtt.model.GisMqttDeviceContext;


/**
 * MQTT监测消息处理服务。
 *
 * @author Liu Hao
 */
public interface IGisMqttTelemetryService {
    /**
     * 处理一条MQTT监测消息。
     *
     * @param context     Topic解析出的设备上下文
     * @param payload     原始报文
     */
    void handle(GisMqttDeviceContext context, String payload);
}
