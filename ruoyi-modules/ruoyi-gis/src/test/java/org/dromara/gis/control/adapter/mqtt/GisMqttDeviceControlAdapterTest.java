package org.dromara.gis.control.adapter.mqtt;

import org.dromara.gis.control.adapter.GisDeviceControlRequest;
import org.dromara.gis.control.adapter.GisDeviceControlResult;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mqtt.adapter.FboxJsonMqttProtocolAdapter;
import org.dromara.gis.mqtt.config.GisMqttProperties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS MQTT设备控制适配器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMqttDeviceControlAdapterTest {

    @Test
    void buildsFboxPayloadFromConfiguredTemplateWithoutStandardActionEnum() {
        GisMqttProperties properties = new GisMqttProperties();
        FboxJsonMqttProtocolAdapter fbox = new FboxJsonMqttProtocolAdapter(JsonMapper.builder().build(), properties);
        GisMqttDeviceControlAdapter adapter = new GisMqttDeviceControlAdapter(JsonMapper.builder().build(), fbox);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-1");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("现场自定义上升动作");
        action.setAdapterCode("FBOX_JSON");
        action.setEndpointTemplate("device/{deviceCode}/server");
        action.setRequestTemplate("{\"remote_ascent\":1}");
        GisDeviceControlRequest request = GisDeviceControlRequest.of(device, action, "{}", "m-1");

        GisDeviceControlRequest prepared = adapter.prepare(request);

        assertThat(prepared.endpoint()).isEqualTo("device/SN-1/server");
        assertThat(prepared.requestPayload()).isEqualTo("{\"remote_ascent\":1}");
        assertThat(adapter.send(prepared)).extracting(GisDeviceControlResult::accepted).isEqualTo(true);
    }

    @Test
    void acceptsArbitraryConfiguredFboxActionCodeAndPreservesConfiguredPayload() {
        GisMqttProperties properties = new GisMqttProperties();
        FboxJsonMqttProtocolAdapter fbox = new FboxJsonMqttProtocolAdapter(JsonMapper.builder().build(), properties);
        GisMqttDeviceControlAdapter adapter = new GisMqttDeviceControlAdapter(JsonMapper.builder().build(), fbox);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-2");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("现场自定义脉冲动作");
        action.setAdapterCode("FBOX_JSON");
        action.setEndpointTemplate("custom/{deviceCode}/command");
        action.setRequestTemplate("{\"remote_custom\":1}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action, "{}", "m-2"));

        assertThat(prepared.endpoint()).isEqualTo("custom/SN-2/command");
        assertThat(prepared.requestPayload()).isEqualTo("{\"remote_custom\":1}");
    }

    @Test
    void rendersNumericActionParameterAsBareJsonLiteral() {
        GisMqttDeviceControlAdapter adapter = adapter();
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-PUMP");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_SET_DELAYED_STOP");
        action.setAdapterCode("FBOX_JSON");
        action.setEndpointTemplate("device/{deviceCode}/server");
        action.setRequestTemplate("{\"delayed_pump_stop_time\":{param.delayed_pump_stop_time},"
            + "\"flexem_message_id\":\"{uuid}\",\"flexem_timestamp\":{timestamp}}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action,
            "{\"delayed_pump_stop_time\":5}", "m-param"));

        assertThat(prepared.requestPayload()).contains("\"delayed_pump_stop_time\":5");
        assertThat(prepared.requestPayload()).doesNotContain("\"5\"");
        assertThat(prepared.requestPayload()).isNotBlank();
    }

    @Test
    void rendersStringActionParameterWithQuotesAndEscaping() {
        GisMqttDeviceControlAdapter adapter = adapter();
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-TEXT");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("CUSTOM_TEXT");
        action.setAdapterCode("FBOX_JSON");
        action.setRequestTemplate("{\"label\":{param.label},\"remote_custom\":1}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action,
            "{\"label\":\"a\\\\b\\\"c\"}", "m-text"));

        // 渲染结果必须是合法JSON，且字符串值逐字保留
        Map<String, Object> body = JsonMapper.builder().build().readValue(prepared.requestPayload(), new TypeReference<>() { });
        assertThat(body).containsEntry("label", "a\\b\"c").containsEntry("remote_custom", 1);
    }

    @Test
    void actionParameterValueCannotEscapeJsonStructure() {
        GisMqttDeviceControlAdapter adapter = adapter();
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-INJECT");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("CUSTOM_INJECT");
        action.setAdapterCode("FBOX_JSON");
        action.setRequestTemplate("{\"name\":{param.name},\"remote_custom\":1}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action,
            "{\"name\":\"a\\\",\\\"admin\\\":true,\\\"x\\\":\\\"b\"}", "m-inject"));

        Map<String, Object> body = JsonMapper.builder().build().readValue(prepared.requestPayload(), new TypeReference<>() { });
        // 注入的 admin 不能成为独立字段
        assertThat(body).doesNotContainKey("admin");
        assertThat(body).containsEntry("remote_custom", 1);
        assertThat(String.valueOf(body.get("name"))).contains("admin");
    }

    @Test
    void rendersMissingActionParameterAsNull() {
        GisMqttDeviceControlAdapter adapter = adapter();
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-MISSING");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("CUSTOM_MISSING");
        action.setAdapterCode("FBOX_JSON");
        action.setRequestTemplate("{\"maybe\":{param.absent},\"remote_custom\":1}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action, "{}", "m-missing"));

        assertThat(prepared.requestPayload()).contains("\"maybe\":null");
    }

    @Test
    void keepsExistingTemplatesUnchangedWhenNoParameterPlaceholder() {
        GisMqttDeviceControlAdapter adapter = adapter();
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-PLAIN");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setAdapterCode("FBOX_JSON");
        action.setEndpointTemplate("device/{deviceCode}/server");
        action.setRequestTemplate("{\"remote_open\":1}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action, null, "m-plain"));

        assertThat(prepared.endpoint()).isEqualTo("device/SN-PLAIN/server");
        assertThat(prepared.requestPayload()).isEqualTo("{\"remote_open\":1}");
    }

    @Test
    void ignoresMalformedActionParamsWhenRenderingMissingParameter() {
        GisMqttDeviceControlAdapter adapter = adapter();
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-BAD");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("CUSTOM_BAD");
        action.setAdapterCode("FBOX_JSON");
        action.setRequestTemplate("{\"maybe\":{param.any},\"remote_custom\":1}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action, "not-json", "m-bad"));

        assertThat(prepared.requestPayload()).contains("\"maybe\":null");
    }

    @Test
    void rendersOptionalParamMemberOnSwitchActionWhenParameterPresent() {
        GisMqttDeviceControlAdapter adapter = adapter();
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-START-DELAY");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setAdapterCode("FBOX_JSON");
        action.setEndpointTemplate("device/{deviceCode}/server");
        action.setRequestTemplate("{\"remote_open\":1,{#param.delayed_pump_stop_time}"
            + "\"flexem_message_id\":\"{uuid}\",\"flexem_timestamp\":{timestamp}}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action,
            "{\"delayed_pump_stop_time\":30}", "m-start-delay"));

        Map<String, Object> body = JsonMapper.builder().build()
            .readValue(prepared.requestPayload(), new TypeReference<>() { });
        // 同一条报文既启泵又写延时，且 remote 开关校验仍然通过
        assertThat(body).containsEntry("remote_open", 1).containsEntry("delayed_pump_stop_time", 30);
        assertThat(prepared.requestPayload()).contains("\"remote_open\":1,\"delayed_pump_stop_time\":30,");
    }

    @Test
    void omitsOptionalParamMemberWhenParameterAbsent() {
        GisMqttDeviceControlAdapter adapter = adapter();
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-START-NODELAY");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setAdapterCode("FBOX_JSON");
        action.setEndpointTemplate("device/{deviceCode}/server");
        action.setRequestTemplate("{\"remote_open\":1,{#param.delayed_pump_stop_time}"
            + "\"flexem_message_id\":\"{uuid}\",\"flexem_timestamp\":{timestamp}}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action, null, "m-start"));

        Map<String, Object> body = JsonMapper.builder().build()
            .readValue(prepared.requestPayload(), new TypeReference<>() { });
        // 留空时整段省略：既不出现该字段，也不产生 null 占位
        assertThat(body).doesNotContainKey("delayed_pump_stop_time").containsEntry("remote_open", 1);
        assertThat(prepared.requestPayload()).doesNotContain("delayed_pump_stop_time").doesNotContain("null");
    }

    @Test
    void keepsZeroOptionalParamMemberInsteadOfTreatingItAsAbsent() {
        GisMqttDeviceControlAdapter adapter = adapter();
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-START-ZERO");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("PUMP_START");
        action.setAdapterCode("FBOX_JSON");
        action.setRequestTemplate("{\"remote_open\":1,{#param.delayed_pump_stop_time}"
            + "\"flexem_message_id\":\"{uuid}\"}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action,
            "{\"delayed_pump_stop_time\":0}", "m-zero"));

        // 0 是合法下限，不能被当成「未填写」省略
        Map<String, Object> body = JsonMapper.builder().build()
            .readValue(prepared.requestPayload(), new TypeReference<>() { });
        assertThat(body).containsEntry("delayed_pump_stop_time", 0);
    }

    @Test
    void optionalParamMemberValueCannotEscapeJsonStructure() {
        GisMqttDeviceControlAdapter adapter = adapter();
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-OPT-INJECT");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("CUSTOM_OPTIONAL");
        action.setAdapterCode("FBOX_JSON");
        action.setRequestTemplate("{\"remote_open\":1,{#param.note}\"flexem_message_id\":\"{uuid}\"}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action,
            "{\"note\":\"a\\\",\\\"admin\\\":true,\\\"x\\\":\\\"b\"}", "m-opt-inject"));

        Map<String, Object> body = JsonMapper.builder().build()
            .readValue(prepared.requestPayload(), new TypeReference<>() { });
        assertThat(body).doesNotContainKey("admin").containsEntry("remote_open", 1);
    }

    private GisMqttDeviceControlAdapter adapter() {
        GisMqttProperties properties = new GisMqttProperties();
        FboxJsonMqttProtocolAdapter fbox = new FboxJsonMqttProtocolAdapter(JsonMapper.builder().build(), properties);
        return new GisMqttDeviceControlAdapter(JsonMapper.builder().build(), fbox);
    }

    @Test
    void replacesUuidAndTimestampAcrossConfiguredTransportTemplates() {
        GisMqttProperties properties = new GisMqttProperties();
        FboxJsonMqttProtocolAdapter fbox = new FboxJsonMqttProtocolAdapter(JsonMapper.builder().build(), properties);
        GisMqttDeviceControlAdapter adapter = new GisMqttDeviceControlAdapter(JsonMapper.builder().build(), fbox);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN-3");
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("现场自定义动作");
        action.setAdapterCode("FBOX_JSON");
        action.setEndpointTemplate("device/{deviceCode}/{uuid}/{timestamp}");
        action.setRequestMeta("{\"uuid\":\"{uuid}\",\"timestamp\":{timestamp}}");
        action.setRequestTemplate("{\"remote_ascent\":1,\"flexem_message_id\":\"{uuid}\",\"flexem_timestamp\":{timestamp}}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action, "{}", "m-3"));

        assertThat(prepared.endpoint()).matches("device/SN-3/m-3/[0-9]{13}");
        assertThat(prepared.requestMeta()).matches("\\{\\\"uuid\\\":\\\"m-3\\\",\\\"timestamp\\\":[0-9]{13}\\}");
        String timestamp = prepared.endpoint().split("/")[3];
        assertThat(prepared.requestMeta()).contains("m-3", timestamp);
        assertThat(prepared.requestPayload()).contains("\"flexem_message_id\":\"m-3\"",
            "\"flexem_timestamp\":" + timestamp);
    }
}
