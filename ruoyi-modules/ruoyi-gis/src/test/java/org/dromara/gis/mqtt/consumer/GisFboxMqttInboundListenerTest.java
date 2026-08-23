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
    void routesDynamicTopicByConfiguredMessageType() {
        GisMqttRouteService routeService = mock(GisMqttRouteService.class);
        IGisMqttTelemetryService telemetryService = mock(IGisMqttTelemetryService.class);
        GisMqttCommandReplyConsumer replyConsumer = mock(GisMqttCommandReplyConsumer.class);
        GisMqttDeviceContext telemetryContext = new GisMqttDeviceContext("SN1787118957", "TELEMETRY", "FBOX_JSON",
            "device/SN1787118957/custom-osd");
        GisMqttDeviceContext replyContext = new GisMqttDeviceContext("SN1787118957", "SERVER_REPLY", "FBOX_JSON",
            "device/SN1787118957/custom-reply");
        when(routeService.resolve("device/SN1787118957/custom-osd"))
            .thenReturn(new GisMqttRouteService.ResolvedRoute(telemetryContext));
        when(routeService.resolve("device/SN1787118957/custom-reply"))
            .thenReturn(new GisMqttRouteService.ResolvedRoute(replyContext));
        GisFboxMqttInboundListener listener = new GisFboxMqttInboundListener(routeService, telemetryService, replyConsumer);

        listener.onMessage("device/SN1787118957/custom-osd", "{\"status\":1}".getBytes());
        verify(telemetryService).handle(eq(telemetryContext), eq("{\"status\":1}"));

        listener.onMessage("device/SN1787118957/custom-reply", "{}".getBytes());
        verify(replyConsumer).consume(isNull(), eq("FBOX_JSON"),
            eq("device/SN1787118957/custom-reply"), eq("{}"));
    }

    @Test
    void ignoresUnsupportedMessageTypeFailClosed() {
        GisMqttRouteService routeService = mock(GisMqttRouteService.class);
        IGisMqttTelemetryService telemetryService = mock(IGisMqttTelemetryService.class);
        GisMqttCommandReplyConsumer replyConsumer = mock(GisMqttCommandReplyConsumer.class);
        GisMqttDeviceContext context = new GisMqttDeviceContext("SN1787118957", "CUSTOM", "FBOX_JSON", "device/custom");
        when(routeService.resolve("device/custom")).thenReturn(new GisMqttRouteService.ResolvedRoute(context));
        GisFboxMqttInboundListener listener = new GisFboxMqttInboundListener(routeService, telemetryService, replyConsumer);

        listener.onMessage("device/custom", "{}".getBytes());

        verifyNoInteractions(telemetryService, replyConsumer);
    }
}
