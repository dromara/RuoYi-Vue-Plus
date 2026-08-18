package org.dromara.gis.mqtt.adapter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.model.GisMqttReplyMessage;
import org.dromara.gis.mqtt.model.GisMqttTelemetryMessage;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/** 通用JSON MQTT适配器，厂商差异通过JSON Pointer映射隔离。 */
@Component
@RequiredArgsConstructor
public class GenericJsonMqttProtocolAdapter implements GisMqttProtocolAdapter {
    /** JSON序列化和反序列化组件。 */
    private final ObjectMapper objectMapper;

    /** {@inheritDoc} */
    @Override
    public String code() {
        return "GENERIC_JSON";
    }

    /** {@inheritDoc} */
    @Override
    public GisMqttTelemetryMessage parseTelemetry(GisMqttDeviceContext context, String payload, Map<String, String> metricPaths) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            Map<String, String> metrics = new LinkedHashMap<>();
            for (Map.Entry<String, String> entry : metricPaths.entrySet()) {
                JsonNode value = root.at(entry.getValue());
                if (!value.isMissingNode() && !value.isNull()) {
                    metrics.put(entry.getKey(), value.asText());
                }
            }
            if (metrics.isEmpty()) {
                throw new IllegalArgumentException("未匹配到MQTT监测指标");
            }
            LocalDateTime time = root.path("collectTime").isTextual()
                ? LocalDateTime.parse(root.path("collectTime").asText()) : LocalDateTime.now();
            return new GisMqttTelemetryMessage(context.deviceCode(), time, metrics,
                root.path("messageId").asText(null));
        } catch (Exception ex) {
            throw new IllegalArgumentException("MQTT JSON报文解析失败", ex);
        }
    }

    /** {@inheritDoc} */
    @Override
    public GisMqttCommandMessage buildCommand(GisMqttDeviceContext context, String messageId, Map<String, Object> command) {
        try {
            Map<String, Object> body = new LinkedHashMap<>(command);
            body.put("messageId", messageId);
            return new GisMqttCommandMessage(messageId, context.topic(), objectMapper.writeValueAsString(body));
        } catch (Exception ex) {
            throw new IllegalArgumentException("MQTT控制报文构建失败", ex);
        }
    }

    /** {@inheritDoc} */
    @Override
    public GisMqttReplyMessage parseReply(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            String messageId = root.path("messageId").asText(null);
            boolean success = root.path("success").asBoolean(root.path("code").asInt(-1) == 0);
            return new GisMqttReplyMessage(messageId, success, root.path("reason").asText(null));
        } catch (Exception ex) {
            throw new IllegalArgumentException("MQTT回执解析失败", ex);
        }
    }
}
