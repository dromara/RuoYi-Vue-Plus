package org.dromara.gis.control.adapter.mqtt;

import lombok.RequiredArgsConstructor;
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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * GIS MQTT设备控制适配器。
 *
 * @author Liu Hao
 */
@Component
@RequiredArgsConstructor
public class GisMqttDeviceControlAdapter implements IGisDeviceControlAdapter {

    /**
     * 动作参数占位符模式，两种形态：
     *
     * <p>{@code {param.<参数名>}} 按JSON字面量替换；{@code {#param.<参数名>}} 为可选JSON成员，
     * 参数存在时展开为 {@code "参数名":<JSON字面量>,}，缺失时整段省略（连分隔逗号一起省略）。
     * 可选成员用于「参数可选、不填就不下发该字段」的动作，例如启动水泵时可选携带延迟关闭时间。</p>
     */
    private static final Pattern PARAM_PLACEHOLDER = Pattern.compile(
        "\\{#param\\.([A-Za-z0-9_]+)}|\\{param\\.([A-Za-z0-9_]+)}");

    private final JsonMapper jsonMapper;
    private final FboxJsonMqttProtocolAdapter fboxAdapter;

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
        Map<String, Object> actionParams = parseActionParams(request.actionParams());
        String payload = renderTemplate(request.requestPayload(), request.device().getDeviceCode(), correlationId,
            timestamp, actionParams);
        try {
            Map<String, Object> body = jsonMapper.readValue(payload, new TypeReference<>() { });
            String endpointTemplate = request.endpoint() == null ? null
                : renderTemplate(request.endpoint(), request.device().getDeviceCode(), correlationId, timestamp,
                    actionParams);
            String endpoint = endpointTemplate == null
                ? "device/" + request.device().getDeviceCode() + "/server" : endpointTemplate;
            String requestMeta = request.requestMeta() == null ? null
                : renderTemplate(request.requestMeta(), request.device().getDeviceCode(), correlationId, timestamp,
                    actionParams);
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
     * <p>先替换既有的设备编号、UUID与时间戳占位符，再按JSON字面量语义渲染动作参数占位符：
     * {@code {param.<参数名>}} 中字符串带引号并转义、数值与布尔原样输出、对象与数组序列化、
     * 缺失参数输出{@code null}；{@code {#param.<参数名>}} 为可选JSON成员，参数缺失时整段省略，
     * 使「不填就不下发该字段」成为可能。因此模板中的参数占位符不得再手工加引号，否则会产出双重引号。</p>
     *
     * @param value 模板内容
     * @param deviceCode 设备编号
     * @param uuid 本次请求UUID
     * @param timestamp 本次请求毫秒时间戳
     * @param actionParams 动作参数键值集合
     * @return 替换后的模板内容
     */
    private String renderTemplate(String value, String deviceCode, String uuid, String timestamp,
                                  Map<String, Object> actionParams) {
        String replaced = value.replace("{deviceCode}", deviceCode == null ? "" : deviceCode)
            .replace("{uuid}", uuid)
            .replace("{timestamp}", timestamp);
        if (!replaced.contains("{param.") && !replaced.contains("{#param.")) {
            return replaced;
        }
        Matcher matcher = PARAM_PLACEHOLDER.matcher(replaced);
        StringBuilder builder = new StringBuilder();
        while (matcher.find()) {
            String optionalName = matcher.group(1);
            String rendered;
            if (optionalName == null) {
                rendered = renderJsonLiteral(actionParams.get(matcher.group(2)));
            } else {
                Object paramValue = actionParams.get(optionalName);
                // 可选成员必须放在对象内其他成员之前：缺失时连同分隔逗号一起省略
                rendered = paramValue == null ? ""
                    : "\"" + optionalName + "\":" + renderJsonLiteral(paramValue) + ",";
            }
            matcher.appendReplacement(builder, Matcher.quoteReplacement(rendered));
        }
        matcher.appendTail(builder);
        return builder.toString();
    }

    /**
     * 把动作参数值渲染为JSON字面量。
     *
     * @param value 动作参数值
     * @return JSON字面量文本，值为空时返回null字面量
     */
    private String renderJsonLiteral(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return String.valueOf(value);
        }
        try {
            return jsonMapper.writeValueAsString(value);
        } catch (RuntimeException ex) {
            throw new ServiceException("MQTT控制请求动作参数渲染失败", ex);
        }
    }

    /**
     * 解析动作参数JSON；为空或非法时按空参数集合处理，保持无参数动作的既有行为。
     *
     * @param actionParams 动作参数JSON
     * @return 动作参数键值集合
     */
    private Map<String, Object> parseActionParams(String actionParams) {
        if (StringUtils.isBlank(actionParams)) {
            return Map.of();
        }
        try {
            Map<String, Object> parsed = jsonMapper.readValue(actionParams, new TypeReference<>() { });
            return parsed == null ? Map.of() : new LinkedHashMap<>(parsed);
        } catch (RuntimeException ex) {
            // 动作参数本身由参数校验器负责拦截非法输入；此处仅避免模板渲染阶段因解析失败而中断
            return Map.of();
        }
    }
}
