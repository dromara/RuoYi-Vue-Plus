package org.dromara.gis.control.adapter.mqtt;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.control.adapter.GisDeviceControlRequest;
import org.dromara.gis.control.adapter.GisDeviceControlResult;
import org.dromara.gis.control.adapter.IGisDeviceControlAdapter;
import org.dromara.gis.mqtt.adapter.FboxJsonMqttProtocolAdapter;
import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Map;

/**
 * GIS MQTT设备控制适配器。
 *
 * @author Liu Hao
 */
@Component
public class GisMqttDeviceControlAdapter implements IGisDeviceControlAdapter {

    private final JsonMapper jsonMapper;
    private final FboxJsonMqttProtocolAdapter fboxAdapter;

    /**
     * 创建MQTT设备控制适配器。
     *
     * @param jsonMapper JSON映射器
     * @param fboxAdapter FBOX JSON协议适配器
     */
    public GisMqttDeviceControlAdapter(JsonMapper jsonMapper, FboxJsonMqttProtocolAdapter fboxAdapter) {
        this.jsonMapper = jsonMapper;
        this.fboxAdapter = fboxAdapter;
    }

    @Override
    public String code() {
        return "FBOX_JSON";
    }

    @Override
    public GisDeviceControlRequest prepare(GisDeviceControlRequest request) {
        if (request == null || request.device() == null || StringUtils.isBlank(request.requestPayload())) {
            throw new ServiceException("MQTT控制请求模板不能为空");
        }
        String payload = request.requestPayload().replace("{deviceCode}", request.device().getDeviceCode());
        try {
            Map<String, Object> body = jsonMapper.readValue(payload, new TypeReference<>() { });
            String endpointTemplate = request.endpoint() == null ? null
                : request.endpoint().replace("{deviceCode}", request.device().getDeviceCode());
            String endpoint = endpointTemplate == null
                ? "device/" + request.device().getDeviceCode() + "/server" : endpointTemplate;
            GisMqttDeviceContext context = new GisMqttDeviceContext(request.device().getDeviceCode(), "COMMAND",
                "FBOX_JSON", endpoint);
            GisMqttCommandMessage command = fboxAdapter.buildCommand(context, request.correlationId(), body);
            return request.withTransport(command.topic(), request.requestMeta(), command.payload());
        } catch (RuntimeException ex) {
            throw new ServiceException("MQTT控制请求模板解析失败", ex);
        }
    }

    @Override
    public GisDeviceControlResult send(GisDeviceControlRequest request) {
        return GisDeviceControlResult.accepted(request.correlationId());
    }
}
