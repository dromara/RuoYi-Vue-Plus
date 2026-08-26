package org.dromara.gis.mqtt.adapter;

import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.model.GisMqttReplyMessage;
import org.dromara.gis.mqtt.model.GisMqttTelemetryMessage;
import org.dromara.gis.mqtt.config.GisMqttProperties;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.service.support.GisJsonSourceFieldResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;

/**
 * 通用JSON MQTT适配器，厂商差异通过JSON Pointer映射隔离。
 *
 * @author Liu Hao
 */
@Component
public class GenericJsonMqttProtocolAdapter implements GisMqttProtocolAdapter {
    /** JSON序列化和反序列化组件。 */
    private final JsonMapper jsonMapper;
    /** 单条载荷最大字节数。 */
    private final int maxPayloadBytes;

    /**
     * 创建默认大小限制的JSON适配器。
     *
     * @param jsonMapper JSON映射器
     */
    public GenericJsonMqttProtocolAdapter(JsonMapper jsonMapper) {
        this(jsonMapper, 1024 * 1024);
    }

    /**
     * 使用GIS MQTT运行配置创建JSON适配器。
     *
     * @param jsonMapper JSON映射器
     * @param properties MQTT运行配置
     */
    @Autowired
    public GenericJsonMqttProtocolAdapter(JsonMapper jsonMapper, GisMqttProperties properties) {
        this(jsonMapper, properties.getMaxPayloadBytes());
    }

    /**
     * 创建JSON适配器。
     *
     * @param jsonMapper      JSON映射器
     * @param maxPayloadBytes 最大载荷字节数
     */
    public GenericJsonMqttProtocolAdapter(JsonMapper jsonMapper, int maxPayloadBytes) {
        if (maxPayloadBytes <= 0) {
            throw new IllegalArgumentException("MQTT载荷上限必须大于0");
        }
        this.jsonMapper = jsonMapper;
        this.maxPayloadBytes = maxPayloadBytes;
    }

    /** {@inheritDoc} */
    @Override
    public String code() {
        return "GENERIC_JSON";
    }

    /** {@inheritDoc} */
    @Override
    public String name() {
        return "通用JSON适配器";
    }

    /** {@inheritDoc} */
    @Override
    public String remark() {
        return "通过JSON Pointer映射隔离厂商差异，适用于自定义JSON报文的通用设备。";
    }

    /** {@inheritDoc} */
    @Override
    public GisMqttTelemetryMessage parseTelemetry(GisMqttDeviceContext context, String payload,
                                                  List<GisDeviceMetricConfigVo> metricConfigs) {
        validatePayload(payload);
        try {
            JsonNode root = jsonMapper.readTree(payload);
            String messageId = firstText(root, "messageId", "id");
            if (messageId == null || messageId.isBlank()) {
                throw new GisMqttProtocolException("MQTT监测报文缺少messageId");
            }
            Map<String, String> metrics = new LinkedHashMap<>();
            for (GisDeviceMetricConfigVo metric : metricConfigs) {
                if (metric.getSourceField() == null || metric.getSourceField().isBlank()) {
                    continue;
                }
                String value = GisJsonSourceFieldResolver.extract(root, metric.getSourceField());
                if (value != null) {
                    metrics.put(metric.getMetricCode(), value);
                }
            }
            if (metrics.isEmpty()) {
                throw new IllegalArgumentException("未匹配到MQTT监测指标");
            }
            String collectTime = firstText(root, "collectTime", "ts");
            LocalDateTime time = collectTime == null ? LocalDateTime.now() : LocalDateTime.parse(collectTime);
            return new GisMqttTelemetryMessage(context.deviceCode(), time, metrics,
                messageId);
        } catch (GisMqttProtocolException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new GisMqttProtocolException("MQTT JSON报文解析失败", ex);
        }
    }

    /** {@inheritDoc} */
    @Override
    public GisMqttCommandMessage buildCommand(GisMqttDeviceContext context, String messageId, Map<String, Object> command) {
        try {
            Map<String, Object> body = new LinkedHashMap<>(command);
            body.put("messageId", messageId);
            return new GisMqttCommandMessage(messageId, context.topic(), jsonMapper.writeValueAsString(body));
        } catch (Exception ex) {
            throw new IllegalArgumentException("MQTT控制报文构建失败", ex);
        }
    }

    /** {@inheritDoc} */
    @Override
    public GisMqttReplyMessage parseReply(String payload) {
        validatePayload(payload);
        try {
            JsonNode root = jsonMapper.readTree(payload);
            String messageId = firstText(root, "messageId", "id");
            if (messageId == null || messageId.isBlank()) {
                throw new GisMqttProtocolException("MQTT回执缺少messageId");
            }
            boolean success = root.path("success").asBoolean(root.path("code").asInt(-1) == 0);
            return new GisMqttReplyMessage(messageId, success, false, root.path("reason").asString(null),
                root.path("code").asText(null), null);
        } catch (GisMqttProtocolException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new GisMqttProtocolException("MQTT回执解析失败", ex);
        }
    }

    /** 校验载荷是否为空或超过配置上限。 */
    private void validatePayload(String payload) {
        if (payload == null || payload.isBlank()) {
            throw new GisMqttProtocolException("MQTT载荷不能为空");
        }
        if (payload.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > maxPayloadBytes) {
            throw new GisMqttProtocolException("MQTT载荷超过允许大小");
        }
    }

    /** 按候选字段顺序读取首个非空文本。 */
    private String firstText(JsonNode root, String... names) {
        for (String name : names) {
            JsonNode value = root.path(name);
            if (value.isString() && !value.asString().isBlank()) {
                return value.asString();
            }
        }
        return null;
    }
}
