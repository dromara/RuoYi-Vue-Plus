package org.dromara.gis.mqtt.adapter;

import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.model.GisMqttReplyMessage;
import org.dromara.gis.mqtt.model.GisMqttTelemetryMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("local")
@Tag("dev")
class GenericJsonMqttProtocolAdapterTest {
    private final GenericJsonMqttProtocolAdapter adapter = new GenericJsonMqttProtocolAdapter(JsonMapper.builder().build());
    private final GisMqttDeviceContext context = new GisMqttDeviceContext("dev-001", "TELEMETRY", "GENERIC_JSON", "factory/dev-001/telemetry");

    @Test
    void mapsJsonPointerMetricsAndMessageId() {
        GisMqttTelemetryMessage message = adapter.parseTelemetry(context,
            "{\"messageId\":\"m-1\",\"collectTime\":\"2026-08-18T20:00:00\",\"data\":{\"pressure\":12.5}}",
            Map.of("pressure", "/data/pressure"));
        assertThat(message.deviceCode()).isEqualTo("dev-001");
        assertThat(message.metrics()).containsEntry("pressure", "12.5");
        assertThat(message.messageId()).isEqualTo("m-1");
    }

    @Test
    void parsesReplyCorrelation() {
        GisMqttReplyMessage reply = adapter.parseReply("{\"messageId\":\"m-1\",\"success\":true}");
        assertThat(reply.messageId()).isEqualTo("m-1");
        assertThat(reply.success()).isTrue();
    }

    @Test
    void rejectsPayloadWithoutMappedMetric() {
        assertThatThrownBy(() -> adapter.parseTelemetry(context, "{\"x\":1}", Map.of("pressure", "/pressure")))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
