package org.dromara.gis.mqtt.consumer;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.router.GisMqttTopicMatcher;
import org.dromara.gis.mqtt.service.IGisMqttTelemetryService;

import java.util.Map;

/**
 * MQTT上报消费入口，具体规则由调用方从数据库加载后传入。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
public class GisMqttTelemetryConsumer {
    private final GisMqttTopicMatcher topicMatcher;
    private final IGisMqttTelemetryService telemetryService;

    /**
     * 消费一条MQTT监测消息。
     *
     * @param topic       消息Topic
     * @param payload     消息载荷
     * @param metricPaths 指标编码到JSON路径的映射
     * @return 是否匹配并完成处理
     */
    public boolean consume(String topic, String payload, Map<String, String> metricPaths) {
        if (topic == null || payload == null) {
            return false;
        }
        GisMqttDeviceContext context = topicMatcher.match(topic);
        if (context == null || !"TELEMETRY".equalsIgnoreCase(context.messageType())) {
            return false;
        }
        telemetryService.handle(context, payload, metricPaths);
        return true;
    }
}
