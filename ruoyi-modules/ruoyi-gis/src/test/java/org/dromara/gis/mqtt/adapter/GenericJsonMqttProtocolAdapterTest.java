package org.dromara.gis.mqtt.adapter;

import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.dromara.gis.mqtt.model.GisMqttReplyMessage;
import org.dromara.gis.mqtt.model.GisMqttTelemetryMessage;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 通用JSON MQTT协议适配器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GenericJsonMqttProtocolAdapterTest {
    private final GenericJsonMqttProtocolAdapter adapter = new GenericJsonMqttProtocolAdapter(JsonMapper.builder().build());
    private final GisMqttDeviceContext context = new GisMqttDeviceContext("dev-001", "TELEMETRY", "GENERIC_JSON", "factory/dev-001/telemetry");

    @Test
    void mapsJsonPointerMetricsAndMessageId() {
        GisMqttTelemetryMessage message = adapter.parseTelemetry(context,
            "{\"messageId\":\"m-1\",\"collectTime\":\"2026-08-18T20:00:00\",\"data\":{\"pressure\":12.5}}",
            List.of(metric("pressure", "/data/pressure")));
        assertThat(message.deviceCode()).isEqualTo("dev-001");
        assertThat(message.metrics()).containsEntry("pressure", "12.5");
        assertThat(message.messageId()).isEqualTo("m-1");
    }

    @Test
    void parsesReplyCorrelation() {
        GisMqttReplyMessage reply = adapter.parseReply("{\"messageId\":\"m-1\",\"success\":true}");
        assertThat(reply.messageId()).isEqualTo("m-1");
        assertThat(reply.success()).isTrue();
        assertThat(reply.stateConfirmationRequired()).isFalse();
    }

    @Test
    void parsesReplyCodeIntoErrorCode() {
        GisMqttReplyMessage reply = adapter.parseReply("{\"messageId\":\"m-1\",\"code\":0,\"reason\":\"ok\"}");
        assertThat(reply.errorCode()).isEqualTo("0");
    }

    @Test
    void rejectsPayloadWithoutMappedMetric() {
        assertThatThrownBy(() -> adapter.parseTelemetry(context, "{\"x\":1}", List.of(metric("pressure", "/pressure"))))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void supportsSecondVendorPayloadShapeWithoutChangingUnifiedModel() {
        GisMqttDeviceContext vendorB = new GisMqttDeviceContext("dev-002", "TELEMETRY", "GENERIC_JSON",
            "factory-b/dev-002/data");

        GisMqttTelemetryMessage message = adapter.parseTelemetry(vendorB,
            "{\"id\":\"b-1\",\"ts\":\"2026-08-18T20:01:00\",\"values\":{\"ph\":7.2}}",
            List.of(metric("ph", "/values/ph")));

        assertThat(message.deviceCode()).isEqualTo("dev-002");
        assertThat(message.metrics()).containsEntry("ph", "7.2");
        assertThat(message.messageId()).isEqualTo("b-1");
    }

    @Test
    void rejectsInvalidJsonAndMissingMessageId() {
        assertThatThrownBy(() -> adapter.parseTelemetry(context, "{bad", List.of(metric("pressure", "/pressure"))))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> adapter.parseTelemetry(context, "{\"pressure\":1}", List.of(metric("pressure", "/pressure"))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("messageId");
    }

    @Test
    void rejectsOversizedPayload() {
        GenericJsonMqttProtocolAdapter limited = new GenericJsonMqttProtocolAdapter(JsonMapper.builder().build(), 10);

        assertThatThrownBy(() -> limited.parseTelemetry(context, "{\"pressure\":12.5}", List.of(metric("pressure", "/pressure"))))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("载荷");
    }

    @Test
    void rejectsDuplicateAdapterCodesAndUnknownAdapterCodes() {
        GisMqttProtocolAdapter duplicate = new GisMqttProtocolAdapter() {
            @Override public String code() { return "GENERIC_JSON"; }
            @Override public GisMqttTelemetryMessage parseTelemetry(GisMqttDeviceContext c, String p, List<GisDeviceMetricConfigVo> m) { return null; }
            @Override public GisMqttCommandMessage buildCommand(GisMqttDeviceContext c, String id, Map<String, Object> command) { return null; }
            @Override public GisMqttReplyMessage parseReply(String p) { return null; }
        };

        assertThatThrownBy(() -> new GisMqttAdapterRegistry(java.util.List.of(adapter, duplicate)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("编码重复");
        assertThatThrownBy(() -> new GisMqttAdapterRegistry(java.util.List.of(adapter)).getRequired("UNKNOWN"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("未注册");
    }

    private GisDeviceMetricConfigVo metric(String code, String sourceField) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricCode(code);
        metric.setSourceField(sourceField);
        return metric;
    }
}
