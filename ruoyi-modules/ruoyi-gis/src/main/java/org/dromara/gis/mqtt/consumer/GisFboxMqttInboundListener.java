package org.dromara.gis.mqtt.consumer;

import org.dromara.gis.mqtt.command.GisMqttCommandReplyConsumer;
import org.dromara.gis.mqtt.router.GisMqttRouteService;
import org.dromara.gis.mqtt.service.IGisMqttTelemetryService;
import org.dromara.mica.mqtt.codec.MqttQoS;
import org.dromara.mica.mqtt.core.annotation.MqttClientSubscribe;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * FBOX MQTT共享订阅入口。
 *
 * @author Liu Hao
 */
@Component
@ConditionalOnProperty(prefix = "gis.mqtt", name = "enabled", havingValue = "true")
public class GisFboxMqttInboundListener {
    private final GisMqttRouteService routeService;
    private final IGisMqttTelemetryService telemetryService;
    private final GisMqttCommandReplyConsumer replyConsumer;

    /**
     * 创建FBOX MQTT订阅入口。
     *
     * @param routeService MQTT规则路由服务
     * @param telemetryService MQTT遥测服务
     * @param replyConsumer MQTT回执消费者
     */
    public GisFboxMqttInboundListener(GisMqttRouteService routeService,
                                      IGisMqttTelemetryService telemetryService,
                                      GisMqttCommandReplyConsumer replyConsumer) {
        this.routeService = routeService;
        this.telemetryService = telemetryService;
        this.replyConsumer = replyConsumer;
    }

    /** 接收FBOX遥测上报。 */
    @MqttClientSubscribe(value = "$share/${GIS_MQTT_SHARED_GROUP:gis-access}/device/+/osd", qos = MqttQoS.QOS1)
    public void onTelemetry(String topic, byte[] payload) {
        GisMqttRouteService.ResolvedRoute route = routeService.resolve(topic);
        if (route != null && payload != null) {
            telemetryService.handle(route.context(), new String(payload, StandardCharsets.UTF_8), route.metricPaths());
        }
    }

    /** 接收FBOX控制回执。 */
    @MqttClientSubscribe(value = "$share/${GIS_MQTT_SHARED_GROUP:gis-access}/device/+/server_reply", qos = MqttQoS.QOS1)
    public void onReply(String topic, byte[] payload) {
        GisMqttRouteService.ResolvedRoute route = routeService.resolve(topic);
        if (route != null && payload != null) {
            replyConsumer.consume(null, route.context().adapterCode(), topic,
                new String(payload, StandardCharsets.UTF_8));
        }
    }
}
