package org.dromara.gis.control.adapter.mqtt;

import org.dromara.gis.control.adapter.GisDeviceControlRequest;
import org.dromara.gis.control.adapter.GisDeviceControlResult;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mqtt.adapter.FboxJsonMqttProtocolAdapter;
import org.dromara.gis.mqtt.config.GisMqttProperties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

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
        assertThat(prepared.requestPayload()).contains("remote_ascent", "m-1", "flexem_timestamp");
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
        assertThat(prepared.requestPayload()).contains("remote_custom", "m-2", "flexem_timestamp");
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
        action.setRequestTemplate("{\"remote_ascent\":1,\"request_uuid\":\"{uuid}\",\"request_timestamp\":{timestamp}}");

        GisDeviceControlRequest prepared = adapter.prepare(GisDeviceControlRequest.of(device, action, "{}", "m-3"));

        assertThat(prepared.endpoint()).matches("device/SN-3/[0-9a-fA-F-]{36}/[0-9]{13}");
        assertThat(prepared.requestMeta()).matches("\\{\\\"uuid\\\":\\\"[0-9a-fA-F-]{36}\\\",\\\"timestamp\\\":[0-9]{13}\\}");
        String uuid = prepared.endpoint().split("/")[2];
        String timestamp = prepared.endpoint().split("/")[3];
        assertThat(prepared.requestMeta()).contains(uuid, timestamp);
        assertThat(prepared.requestPayload()).contains("\"request_uuid\":\"" + uuid + "\"",
            "\"request_timestamp\":" + timestamp);
        assertThatCode(() -> java.util.UUID.fromString(uuid)).doesNotThrowAnyException();
    }
}
