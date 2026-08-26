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

    /**
     * {@inheritDoc}
     */
    @Override
    public String name() {
        return "FBOX JSON控制适配器";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String remark() {
        return "面向FBOX水泵、闸门、电柜等设备的MQTT控制适配器，内部复用FBOX JSON协议适配器构建与解析报文。";
    }

    @Override
    public GisDeviceControlRequest prepare(GisDeviceControlRequest request) {
        if (request == null || request.device() == null || StringUtils.isBlank(request.requestPayload())) {
            throw new ServiceException("MQTT控制请求模板不能为空");
        }
        String correlationId = request.correlationId() == null ? "" : request.correlationId();
        String timestamp = String.valueOf(System.currentTimeMillis());
        String payload = replaceVariables(request.requestPayload(), request.device().getDeviceCode(), correlationId, timestamp);
        try {
            Map<String, Object> body = jsonMapper.readValue(payload, new TypeReference<>() { });
            String endpointTemplate = request.endpoint() == null ? null
                : replaceVariables(request.endpoint(), request.device().getDeviceCode(), correlationId, timestamp);
            String endpoint = endpointTemplate == null
                ? "device/" + request.device().getDeviceCode() + "/server" : endpointTemplate;
            String requestMeta = request.requestMeta() == null ? null
                : replaceVariables(request.requestMeta(), request.device().getDeviceCode(), correlationId, timestamp);
            GisMqttDeviceContext context = new GisMqttDeviceContext(request.device().getDeviceCode(), "COMMAND",
                "FBOX_JSON", endpoint);
            GisMqttCommandMessage command = fboxAdapter.buildCommand(context, request.correlationId(), body);
            return request.withTransport(command.topic(), requestMeta, command.payload());
        } catch (RuntimeException ex) {
            throw new ServiceException("MQTT控制请求模板解析失败", ex);
        }
    }

    @Override
    public GisDeviceControlResult send(GisDeviceControlRequest request) {
        return GisDeviceControlResult.accepted(request.correlationId());
    }

    /**
     * 替换单次控制请求的动态模板变量。
     *
     * @param value 模板内容
     * @param deviceCode 设备编号
     * @param uuid 本次请求UUID
     * @param timestamp 本次请求毫秒时间戳
     * @return 替换后的模板内容
     */
    private String replaceVariables(String value, String deviceCode, String uuid, String timestamp) {
        return value.replace("{deviceCode}", deviceCode == null ? "" : deviceCode)
            .replace("{uuid}", uuid)
            .replace("{timestamp}", timestamp);
    }
}
