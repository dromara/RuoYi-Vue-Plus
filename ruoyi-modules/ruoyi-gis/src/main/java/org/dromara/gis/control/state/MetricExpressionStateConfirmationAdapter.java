package org.dromara.gis.control.state;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.control.state.GisStateConfirmationResult.GisStateConfirmationDecision;
import org.springframework.stereotype.Component;

/**
 * GIS设备状态确认指标表达式适配器。
 *
 * <p>按动作配置快照中的指标表达式规则，在设备最新标准指标快照上判定目标状态：
 * 指标未出现时继续等待，表达式满足时确认成功，明确不满足或规则异常时拒绝。</p>
 *
 * @author Liu Hao
 */
@Component
public class MetricExpressionStateConfirmationAdapter implements IGisDeviceStateConfirmationAdapter {

    /** 适配器编码。 */
    public static final String CODE = "METRIC_EXPRESSION_CONFIRM";

    /** {@inheritDoc} */
    @Override
    public String code() {
        return CODE;
    }

    /** {@inheritDoc} */
    @Override
    public String name() {
        return "指标表达式状态确认适配器";
    }

    /** {@inheritDoc} */
    @Override
    public String remark() {
        return "按动作配置的指标表达式（如 PUMP_STATUS 等于 1）在设备最新标准指标上判定目标状态，指标未出现时继续等待。";
    }

    /** {@inheritDoc} */
    @Override
    public GisStateConfirmationResult confirm(GisStateConfirmationContext context) {
        if (context == null || StringUtils.isBlank(context.confirmationRule())) {
            return GisStateConfirmationResult.rejected("状态确认规则未配置");
        }
        GisStateConfirmationDecision decision =
            GisStateConfirmationRuleEvaluator.evaluate(context.confirmationRule(), context.metrics());
        return switch (decision) {
            case CONFIRMED -> GisStateConfirmationResult.confirmed("设备状态确认成功");
            case PENDING -> GisStateConfirmationResult.pending("指标尚未出现，继续等待");
            case REJECTED -> GisStateConfirmationResult.rejected("未达到目标状态");
        };
    }
}
