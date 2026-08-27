package org.dromara.gis.control.state;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS设备状态确认指标表达式适配器测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class MetricExpressionStateConfirmationAdapterTest {

    private final MetricExpressionStateConfirmationAdapter adapter = new MetricExpressionStateConfirmationAdapter();

    @Test
    void codeNameAndRemarkAreExposed() {
        assertThat(adapter.code()).isEqualTo("METRIC_EXPRESSION_CONFIRM");
        assertThat(adapter.name()).contains("指标表达式");
        assertThat(adapter.remark()).contains("PUMP_STATUS");
    }

    @Test
    void expressionSatisfiedIsConfirmed() {
        GisStateConfirmationContext context = context(rule("PUMP_STATUS", "EQ", "1"), Map.of("PUMP_STATUS", "1"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.CONFIRMED);
    }

    @Test
    void expressionNotSatisfiedIsRejected() {
        GisStateConfirmationContext context = context(rule("PUMP_STATUS", "EQ", "1"), Map.of("PUMP_STATUS", "0"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void missingIndicatorKeepsPending() {
        GisStateConfirmationContext context = context(rule("PUMP_STATUS", "EQ", "1"), Map.of());
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.PENDING);
    }

    @Test
    void blankRuleIsRejected() {
        GisStateConfirmationContext context = context(null, Map.of("PUMP_STATUS", "1"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void invalidRuleIsRejected() {
        GisStateConfirmationContext context = context("{not-json", Map.of("PUMP_STATUS", "1"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void multiConditionAndRuleIsSupported() {
        String rule = """
            {"combine":"AND","conditions":[
              {"metric":"GATE_ASCENDING_STATE","operator":"EQ","value":"0"},
              {"metric":"GATE_DESCENDING_STATE","operator":"EQ","value":"0"}]}
            """;
        GisStateConfirmationContext context = context(rule,
            Map.of("GATE_ASCENDING_STATE", "0", "GATE_DESCENDING_STATE", "0"));
        assertThat(adapter.confirm(context).decision())
            .isEqualTo(GisStateConfirmationResult.GisStateConfirmationDecision.CONFIRMED);
    }

    private GisStateConfirmationContext context(String rule, Map<String, String> metrics) {
        return new GisStateConfirmationContext(1L, "PUMP_START", "{}", "{\"remote_open\":1}", "{}",
            metrics, LocalDateTime.now(), LocalDateTime.now(), rule);
    }

    private String rule(String metric, String operator, String value) {
        return "{\"combine\":\"AND\",\"conditions\":[{\"metric\":\"" + metric
            + "\",\"operator\":\"" + operator + "\",\"value\":\"" + value + "\"}]}";
    }
}
