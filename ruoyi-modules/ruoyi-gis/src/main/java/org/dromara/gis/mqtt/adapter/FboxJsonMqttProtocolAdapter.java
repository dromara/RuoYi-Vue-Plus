package org.dromara.gis.mqtt.adapter;

import org.dromara.gis.mqtt.config.GisMqttProperties;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.model.GisMqttReplyMessage;
import org.dromara.gis.mqtt.model.GisMqttTelemetryMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * FBOX水泵、闸门和电柜JSON MQTT协议适配器。
 *
 * @author Liu Hao
 */
@Component
public class FboxJsonMqttProtocolAdapter implements GisMqttProtocolAdapter {
    private static final Set<String> SCALED_FIELDS = Set.of(
        "A_voltage", "B_voltage", "C_voltage", "A_current", "B_current", "C_current", "electricity");
    private final JsonMapper jsonMapper;
    private final int maxPayloadBytes;
    private final Set<String> successErrorCodes;

    /**
     * 创建FBOX适配器。
     *
     * @param jsonMapper JSON映射器
     * @param properties MQTT运行配置
     */
    @Autowired
    public FboxJsonMqttProtocolAdapter(JsonMapper jsonMapper, GisMqttProperties properties) {
        this.jsonMapper = jsonMapper;
        this.maxPayloadBytes = properties.getMaxPayloadBytes();
        this.successErrorCodes = Set.copyOf(properties.getFboxSuccessErrorCodes());
    }

    /**
     * 创建指定配置的FBOX适配器。
     *
     * @param jsonMapper JSON映射器
     * @param properties MQTT运行配置
     */
    public FboxJsonMqttProtocolAdapter(JsonMapper jsonMapper, GisMqttProperties properties, boolean ignored) {
        this(jsonMapper, properties);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String code() {
        return "FBOX_JSON";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public GisMqttTelemetryMessage parseTelemetry(GisMqttDeviceContext context, String payload,
                                                  List<GisDeviceMetricConfigVo> metricConfigs) {
        validatePayload(payload);
        try {
            JsonNode root = jsonMapper.readTree(payload);
            Map<String, String> metrics = new LinkedHashMap<>();
            for (GisDeviceMetricConfigVo metric : metricConfigs) {
                if (metric.getSourceField() == null || metric.getSourceField().isBlank()) continue;
                JsonNode value = root.at(toPointer(metric.getSourceField()));
                if (!value.isMissingNode() && !value.isNull()) {
                    metrics.put(metric.getMetricCode(), normalize(metric.getSourceField(), value));
                }
            }
            if (metrics.isEmpty()) {
                throw new GisMqttProtocolException("未匹配到FBOX MQTT监测指标");
            }
            LocalDateTime collectTime = resolveCollectTime(root);
            return new GisMqttTelemetryMessage(context.deviceCode(), collectTime, metrics,
                digest(context.deviceCode(), context.topic(), payload, collectTime));
        } catch (GisMqttProtocolException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new GisMqttProtocolException("FBOX MQTT JSON报文解析失败", ex);
        }
    }

    private String toPointer(String sourceField) {
        if (sourceField.startsWith("/")) return sourceField;
        return "/" + sourceField.replace("~", "~0").replace("/", "~1");
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public GisMqttCommandMessage buildCommand(GisMqttDeviceContext context, String messageId,
                                              Map<String, Object> command) {
        long actionCount = command == null ? 0 : command.entrySet().stream()
            .filter(entry -> entry.getKey().startsWith("remote_")
                && entry.getValue() instanceof Number number && number.intValue() == 1)
            .count();
        boolean invalidRemoteField = command != null && command.entrySet().stream()
            .anyMatch(entry -> entry.getKey().startsWith("remote_")
                && (!(entry.getValue() instanceof Number number) || number.intValue() != 1));
        if (messageId == null || messageId.isBlank() || command == null || actionCount != 1 || invalidRemoteField) {
            throw new IllegalArgumentException("FBOX控制报文必须包含且仅包含一个值为1的remote动作字段");
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>(command);
            body.put("flexem_message_id", messageId);
            body.put("flexem_timestamp", System.currentTimeMillis());
            return new GisMqttCommandMessage(messageId, context.topic(),
                jsonMapper.writeValueAsString(body));
        } catch (Exception ex) {
            throw new IllegalArgumentException("FBOX MQTT控制报文构建失败", ex);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public GisMqttReplyMessage parseReply(String payload) {
        validatePayload(payload);
        try {
            JsonNode root = jsonMapper.readTree(payload);
            String messageId = text(root, "flexem_message_id");
            if (messageId == null) {
                throw new GisMqttProtocolException("FBOX回执缺少flexem_message_id");
            }
            JsonNode codeNode = root.path("flexem_error_code");
            String errorCode = codeNode.isMissingNode() || codeNode.isNull() ? null : codeNode.asText();
            Boolean success = successErrorCodes.isEmpty() || errorCode == null
                ? null : successErrorCodes.contains(errorCode);
            Long timestamp = root.path("flexem_timestamp").isNumber()
                ? root.path("flexem_timestamp").longValue() : null;
            return new GisMqttReplyMessage(messageId, success, true,
                root.path("flexem_message").asText(null), errorCode, timestamp);
        } catch (GisMqttProtocolException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new GisMqttProtocolException("FBOX MQTT回执解析失败", ex);
        }
    }

    private String normalize(String pointer, JsonNode value) {
        String field = pointer.substring(pointer.lastIndexOf('/') + 1);
        if (SCALED_FIELDS.contains(field)) {
            return value.decimalValue().movePointLeft(2).stripTrailingZeros().toPlainString();
        }
        return value.asText();
    }

    private LocalDateTime resolveCollectTime(JsonNode root) {
        int hour = root.path("hour").asInt(-1);
        int minute = root.path("minute").asInt(-1);
        int second = root.path("second").asInt(-1);
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59 || second < 0 || second > 59) {
            return LocalDateTime.now();
        }
        LocalDateTime now = LocalDateTime.now();
        LocalTime time = LocalTime.of(hour, minute, second);
        List<LocalDateTime> candidates = new ArrayList<>();
        candidates.add(LocalDateTime.of(now.toLocalDate().minusDays(1), time));
        candidates.add(LocalDateTime.of(now.toLocalDate(), time));
        candidates.add(LocalDateTime.of(now.toLocalDate().plusDays(1), time));
        return candidates.stream().min((left, right) -> Long.compare(
            Math.abs(ChronoUnit.SECONDS.between(now, left)), Math.abs(ChronoUnit.SECONDS.between(now, right)))).orElse(now);
    }

    private String digest(String deviceCode, String topic, String payload, LocalDateTime collectTime) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String source = deviceCode + '\n' + topic + '\n' + payload + '\n' + collectTime.truncatedTo(ChronoUnit.SECONDS);
            return HexFormat.of().formatHex(digest.digest(source.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("无法生成FBOX消息幂等键", ex);
        }
    }

    private String text(JsonNode root, String field) {
        JsonNode value = root.path(field);
        return value.isTextual() && !value.asText().isBlank() ? value.asText() : null;
    }

    private void validatePayload(String payload) {
        if (payload == null || payload.isBlank()) {
            throw new GisMqttProtocolException("FBOX MQTT载荷不能为空");
        }
        if (payload.getBytes(StandardCharsets.UTF_8).length > maxPayloadBytes) {
            throw new GisMqttProtocolException("FBOX MQTT载荷超过允许大小");
        }
    }
}
