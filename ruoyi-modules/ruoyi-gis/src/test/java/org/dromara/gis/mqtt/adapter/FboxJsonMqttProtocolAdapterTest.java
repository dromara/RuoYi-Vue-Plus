package org.dromara.gis.mqtt.adapter;

import org.dromara.gis.mqtt.config.GisMqttProperties;
import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.model.GisMqttReplyMessage;
import org.dromara.gis.mqtt.model.GisMqttTelemetryMessage;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * FBOX JSON MQTT协议适配器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class FboxJsonMqttProtocolAdapterTest {

    private final GisMqttProperties properties = new GisMqttProperties();
    private final FboxJsonMqttProtocolAdapter adapter = new FboxJsonMqttProtocolAdapter(
        JsonMapper.builder().build(), properties);
    private final GisMqttDeviceContext cabinetContext = new GisMqttDeviceContext(
        "SN1787123482", "TELEMETRY", "FBOX_JSON", "device/SN1787123482/osd");
    private final GisMqttDeviceContext pumpContext = new GisMqttDeviceContext(
        "SN1787118957", "TELEMETRY", "FBOX_JSON", "device/SN1787118957/osd");
    private final GisMqttDeviceContext gateContext = new GisMqttDeviceContext(
        "SN1787116630", "COMMAND", "FBOX_JSON", "device/SN1787116630/server");

    @Test
    void returnsRawValuesAndPreservesBinaryStates() {
        GisMqttTelemetryMessage cabinet = adapter.parseTelemetry(cabinetContext,
            "{\"A_voltage\":23717,\"A_current\":1234,\"electricity\":1111,\"hour\":15,\"minute\":32,\"second\":27}",
            List.of(metric("A_VOLTAGE", "A_voltage"), metric("A_CURRENT", "A_current"),
                metric("ELECTRICITY", "electricity")));
        assertThat(cabinet.metrics()).containsEntry("A_VOLTAGE", "23717")
            .containsEntry("A_CURRENT", "1234")
            .containsEntry("ELECTRICITY", "1111");

        GisMqttTelemetryMessage pump = adapter.parseTelemetry(pumpContext,
            "{\"mode\":0,\"status\":1,\"hour\":15,\"minute\":31,\"second\":58}",
            List.of(metric("PUMP_MODE", "mode"), metric("PUMP_STATUS", "status")));
        assertThat(pump.metrics()).containsEntry("PUMP_MODE", "0").containsEntry("PUMP_STATUS", "1");
        assertThat(pump.messageId()).isNotBlank();
    }

    @Test
    void preservesConfiguredControlFieldsWithoutInjectingFlexemFields() {
        GisMqttCommandMessage command = adapter.buildCommand(gateContext,
            "550e8400-e29b-41d4-a716-446655440000", Map.of("remote_ascent", 1));
        assertThat(command.topic()).isEqualTo("device/SN1787116630/server");
        assertThat(command.payload()).isEqualTo("{\"remote_ascent\":1}");

        GisMqttCommandMessage configured = adapter.buildCommand(gateContext,
            "550e8400-e29b-41d4-a716-446655440000", Map.of(
                "remote_ascent", 1,
                "flexem_message_id", "configured-message",
                "flexem_timestamp", 1787112345678L));
        assertThat(configured.payload()).contains(
            "\"remote_ascent\":1",
            "\"flexem_message_id\":\"configured-message\"",
            "\"flexem_timestamp\":1787112345678");

    }

    @Test
    void acceptsValueWritingCommandWithoutRemoteField() {
        GisMqttCommandMessage command = adapter.buildCommand(pumpContext,
            "550e8400-e29b-41d4-a716-446655440000",
            Map.of("delayed_pump_stop_time", 5,
                "flexem_message_id", "m-delay",
                "flexem_timestamp", 1787112345678L));

        assertThat(command.payload()).contains("\"delayed_pump_stop_time\":5",
            "\"flexem_message_id\":\"m-delay\"",
            "\"flexem_timestamp\":1787112345678");
    }

    @Test
    void rejectsMultipleRemoteFieldsEvenWhenValuesAreOne() {
        assertThatThrownBy(() -> adapter.buildCommand(gateContext,
            "550e8400-e29b-41d4-a716-446655440000",
            Map.of("remote_open", 1, "remote_descent", 1)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("remote");
    }

    @Test
    void rejectsNonOneRemoteValue() {
        assertThatThrownBy(() -> adapter.buildCommand(gateContext,
            "550e8400-e29b-41d4-a716-446655440000", Map.of("remote_open", 0)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("remote");
    }

    @Test
    void stillAcceptsSingleRemoteActionField() {
        GisMqttCommandMessage command = adapter.buildCommand(gateContext,
            "550e8400-e29b-41d4-a716-446655440000", Map.of("remote_ascent", 1));

        assertThat(command.payload()).isEqualTo("{\"remote_ascent\":1}");
    }

    @Test
    void parsesUnknownReplyCode() {

        GisMqttReplyMessage reply = adapter.parseReply(
            "{\"remote_ascent\":1,\"flexem_message_id\":\"550e8400-e29b-41d4-a716-446655440000\","
                + "\"flexem_error_code\":7,\"flexem_message\":\"已处理\",\"flexem_timestamp\":1787112345678}");
        assertThat(reply.success()).isNull();
        assertThat(reply.stateConfirmationRequired()).isTrue();
        assertThat(reply.errorCode()).isEqualTo("7");
        assertThat(reply.deviceTimestamp()).isEqualTo(1787112345678L);
    }

    @Test
    void configuredSuccessCodeIsRecognized() {
        properties.setFboxSuccessErrorCodes(java.util.List.of("0"));
        FboxJsonMqttProtocolAdapter configured = new FboxJsonMqttProtocolAdapter(
            JsonMapper.builder().build(), properties);

        GisMqttReplyMessage reply = configured.parseReply(
            "{\"flexem_message_id\":\"m-1\",\"flexem_error_code\":\"0\","
                + "\"flexem_message\":\"已处理\",\"flexem_timestamp\":1787112345678}");

        assertThat(reply.success()).isTrue();
    }

    private GisDeviceMetricConfigVo metric(String code, String sourceField) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricCode(code);
        metric.setSourceField(sourceField);
        return metric;
    }
}
