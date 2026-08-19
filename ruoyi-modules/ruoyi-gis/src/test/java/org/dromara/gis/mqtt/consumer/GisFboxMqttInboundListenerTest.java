package org.dromara.gis.mqtt.consumer;

import org.dromara.gis.mqtt.command.GisMqttCommandReplyConsumer;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.router.GisMqttRouteService;
import org.dromara.gis.mqtt.service.IGisMqttTelemetryService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;

import java.util.Map;

import static org.mockito.Mockito.*;

/**
 * FBOX MQTT共享订阅入口测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisFboxMqttInboundListenerTest {
    @Test
    void delegatesOsdAndReplyToDifferentConsumers() {
        GisMqttRouteService routeService = mock(GisMqttRouteService.class);
        IGisMqttTelemetryService telemetryService = mock(IGisMqttTelemetryService.class);
        GisMqttCommandReplyConsumer replyConsumer = mock(GisMqttCommandReplyConsumer.class);
        GisMqttDeviceContext context = new GisMqttDeviceContext("SN1787118957", "TELEMETRY", "FBOX_JSON",
            "device/SN1787118957/osd");
        when(routeService.resolve(anyString())).thenReturn(new GisMqttRouteService.ResolvedRoute(context,
            Map.of("PUMP_STATUS", "/status")));
        GisFboxMqttInboundListener listener = new GisFboxMqttInboundListener(routeService, telemetryService, replyConsumer);

        listener.onTelemetry("device/SN1787118957/osd", "{\"status\":1}".getBytes());
        verify(telemetryService).handle(eq(context), eq("{\"status\":1}"), ArgumentMatchers.anyMap());

        listener.onReply("device/SN1787118957/server_reply", "{}".getBytes());
        verify(replyConsumer).consume(isNull(), eq("FBOX_JSON"),
            eq("device/SN1787118957/server_reply"), eq("{}"));
    }
}
