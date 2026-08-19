package org.dromara.gis.mqtt.service;

import org.dromara.gis.mqtt.model.GisMqttDeviceContext;

import java.util.Map;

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
     * @param metricPaths 指标编码到JSON路径的映射
     */
    void handle(GisMqttDeviceContext context, String payload, Map<String, String> metricPaths);
}
