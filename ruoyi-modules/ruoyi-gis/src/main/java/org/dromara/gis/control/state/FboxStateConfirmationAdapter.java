package org.dromara.gis.control.state;

import org.dromara.common.core.utils.StringUtils;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Set;

/**
 * FBOX设备状态确认适配器。
 *
 * <p>依据控制请求载荷识别远端动作，使用标准指标编码判断目标状态：
 * 水泵启动/停止匹配PUMP_STATUS，闸门上升/停止/下降匹配GATE_ASCENDING_STATE、
 * GATE_DESCENDING_STATE，不直接依赖协议原始字段名。</p>
 *
 * @author Liu Hao
 */
@Component
public class FboxStateConfirmationAdapter implements IGisDeviceStateConfirmationAdapter {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private static final String PUMP_STATUS = "PUMP_STATUS";
    private static final String GATE_ASCENDING_STATE = "GATE_ASCENDING_STATE";
    private static final String GATE_DESCENDING_STATE = "GATE_DESCENDING_STATE";

    /** {@inheritDoc} */
    @Override
    public String code() {
        return "FBOX_STATE_CONFIRM";
    }

    /** {@inheritDoc} */
    @Override
    public String name() {
        return "FBOX状态确认适配器";
    }

    /** {@inheritDoc} */
    @Override
    public String remark() {
        return "FBOX水泵/闸门动作按标准指标判断目标状态，指标未出现时继续等待。";
    }

    /** {@inheritDoc} */
    @Override
    public GisStateConfirmationResult confirm(GisStateConfirmationContext context) {
        if (context == null || StringUtils.isBlank(context.actionCode()) || context.metrics() == null) {
            return GisStateConfirmationResult.rejected("状态确认上下文不完整");
        }
        RemoteAction remoteAction = identifyRemoteAction(context.requestPayload());
        if (remoteAction == null) {
            return GisStateConfirmationResult.rejected("无法识别控制动作");
        }
        if (!remoteAction.compatibleActions.contains(context.actionCode())) {
            return GisStateConfirmationResult.rejected("动作编码与请求载荷不一致");
        }
        List<MetricTarget> targets = targets(context.actionCode());
        if (targets == null) {
            return GisStateConfirmationResult.rejected("不支持的状态确认动作: " + context.actionCode());
        }
        for (MetricTarget target : targets) {
            String value = context.metrics().get(target.metric());
            if (StringUtils.isBlank(value)) {
                return GisStateConfirmationResult.pending("指标尚未出现: " + target.metric());
            }
            if (!"0".equals(value) && !"1".equals(value)) {
                return GisStateConfirmationResult.rejected("指标值非法: " + target.metric() + "=" + value);
            }
            if (!target.value().equals(value)) {
                return GisStateConfirmationResult.rejected("未达到目标状态: " + target.metric() + "=" + value);
            }
        }
        return GisStateConfirmationResult.confirmed("设备状态确认成功");
    }

    /**
     * 从请求载荷识别远端动作。
     *
     * @param requestPayload 控制请求载荷
     * @return 远端动作，无法识别时返回null
     */
    private RemoteAction identifyRemoteAction(String requestPayload) {
        if (StringUtils.isBlank(requestPayload)) {
            return null;
        }
        final JsonNode node;
        try {
            node = JSON_MAPPER.readTree(requestPayload);
        } catch (RuntimeException ex) {
            return null;
        }
        if (node == null || !node.isObject()) {
            return null;
        }
        for (RemoteAction remoteAction : RemoteAction.values()) {
            JsonNode value = node.get(remoteAction.payloadKey);
            if (value != null && !value.isMissingNode() && !value.isNull()) {
                return remoteAction;
            }
        }
        return null;
    }

    /**
     * 按动作编码解析目标指标列表。
     *
     * @param actionCode 动作编码
     * @return 目标指标列表，不支持时返回null
     */
    private List<MetricTarget> targets(String actionCode) {
        return switch (actionCode) {
            case "PUMP_START" -> List.of(new MetricTarget(PUMP_STATUS, "1"));
            case "PUMP_STOP" -> List.of(new MetricTarget(PUMP_STATUS, "0"));
            case "GATE_ASCENT" -> List.of(new MetricTarget(GATE_ASCENDING_STATE, "1"));
            case "GATE_STOP" -> List.of(
                new MetricTarget(GATE_ASCENDING_STATE, "0"),
                new MetricTarget(GATE_DESCENDING_STATE, "0"));
            case "GATE_DESCENT" -> List.of(new MetricTarget(GATE_DESCENDING_STATE, "1"));
            default -> null;
        };
    }

    /**
     * FBOX远端动作枚举。
     */
    private enum RemoteAction {
        REMOTE_OPEN("remote_open", Set.of("PUMP_START")),
        REMOTE_STOP("remote_stop", Set.of("PUMP_STOP", "GATE_STOP")),
        REMOTE_ASCENT("remote_ascent", Set.of("GATE_ASCENT")),
        REMOTE_DESCENT("remote_descent", Set.of("GATE_DESCENT"));

        private final String payloadKey;
        private final Set<String> compatibleActions;

        RemoteAction(String payloadKey, Set<String> compatibleActions) {
            this.payloadKey = payloadKey;
            this.compatibleActions = compatibleActions;
        }
    }

    /**
     * 目标指标定义。
     *
     * @param metric 标准指标编码
     * @param value 目标值
     */
    private record MetricTarget(String metric, String value) {
    }
}
