package org.dromara.gis.control.state;

import org.dromara.gis.control.state.GisStateConfirmationResult.GisStateConfirmationDecision;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;


import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS设备状态确认指标表达式规则执行器测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisStateConfirmationRuleEvaluatorTest {

    @Test
    void eqSatisfiedConfirmed() {
        String rule = rule("AND", "PUMP_STATUS", "EQ", "1");
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule, Map.of("PUMP_STATUS", "1")))
            .isEqualTo(GisStateConfirmationDecision.CONFIRMED);
    }

    @Test
    void eqNotSatisfiedRejected() {
        String rule = rule("AND", "PUMP_STATUS", "EQ", "1");
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule, Map.of("PUMP_STATUS", "0")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void neSatisfiedConfirmed() {
        String rule = rule("AND", "PUMP_STATUS", "NE", "1");
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule, Map.of("PUMP_STATUS", "0")))
            .isEqualTo(GisStateConfirmationDecision.CONFIRMED);
    }

    @Test
    void numericOperatorsCompareByValue() {
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(
            rule("AND", "FLOW", "GT", "10"), Map.of("FLOW", "12.5")))
            .isEqualTo(GisStateConfirmationDecision.CONFIRMED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(
            rule("AND", "FLOW", "LT", "10"), Map.of("FLOW", "12")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(
            rule("AND", "FLOW", "GTE", "10"), Map.of("FLOW", "10")))
            .isEqualTo(GisStateConfirmationDecision.CONFIRMED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(
            rule("AND", "FLOW", "LTE", "10"), Map.of("FLOW", "10.5")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void inSupportsArrayAndCommaSeparatedValues() {
        String arrayRule = """
            {"combine":"AND","conditions":[{"metric":"MODE","operator":"IN","value":["AUTO","MANUAL"]}]}
            """;
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(arrayRule, Map.of("MODE", "AUTO")))
            .isEqualTo(GisStateConfirmationDecision.CONFIRMED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(arrayRule, Map.of("MODE", "OFF")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);

        String commaRule = rule("AND", "MODE", "IN", "AUTO,MANUAL");
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(commaRule, Map.of("MODE", "MANUAL")))
            .isEqualTo(GisStateConfirmationDecision.CONFIRMED);
    }

    @Test
    void regexMatchesFullText() {
        String rule = rule("AND", "CODE", "REGEX", "OK-[0-9]+");
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule, Map.of("CODE", "OK-123")))
            .isEqualTo(GisStateConfirmationDecision.CONFIRMED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule, Map.of("CODE", "FAIL-1")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void andRequiresAllConditions() {
        String rule = """
            {"combine":"AND","conditions":[
              {"metric":"GATE_ASCENDING_STATE","operator":"EQ","value":"0"},
              {"metric":"GATE_DESCENDING_STATE","operator":"EQ","value":"0"}]}
            """;
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule,
            Map.of("GATE_ASCENDING_STATE", "0", "GATE_DESCENDING_STATE", "0")))
            .isEqualTo(GisStateConfirmationDecision.CONFIRMED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule,
            Map.of("GATE_ASCENDING_STATE", "0", "GATE_DESCENDING_STATE", "1")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void orAcceptsAnyCondition() {
        String rule = """
            {"combine":"OR","conditions":[
              {"metric":"ALARM_A","operator":"EQ","value":"1"},
              {"metric":"ALARM_B","operator":"EQ","value":"1"}]}
            """;
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule, Map.of("ALARM_A", "1")))
            .isEqualTo(GisStateConfirmationDecision.CONFIRMED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule,
            Map.of("ALARM_A", "0", "ALARM_B", "0")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void missingIndicatorKeepsPending() {
        String rule = rule("AND", "PUMP_STATUS", "EQ", "1");
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule, Map.of()))
            .isEqualTo(GisStateConfirmationDecision.PENDING);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule, Map.of("OTHER", "1")))
            .isEqualTo(GisStateConfirmationDecision.PENDING);
    }

    @Test
    void missingIndicatorInOrWithoutSatisfiedKeepsPending() {
        String rule = """
            {"combine":"OR","conditions":[
              {"metric":"ALARM_A","operator":"EQ","value":"1"},
              {"metric":"ALARM_B","operator":"EQ","value":"1"}]}
            """;
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(rule, Map.of("ALARM_A", "0")))
            .isEqualTo(GisStateConfirmationDecision.PENDING);
    }

    @Test
    void blankOrInvalidRuleIsRejected() {
        assertThat(GisStateConfirmationRuleEvaluator.evaluate("", Map.of("PUMP_STATUS", "1")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate("{not-json", Map.of("PUMP_STATUS", "1")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate("[]", Map.of("PUMP_STATUS", "1")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void structurallyIncompleteRuleIsRejected() {
        assertThat(GisStateConfirmationRuleEvaluator.evaluate("{}", Map.of("PUMP_STATUS", "1")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(
            "{\"combine\":\"AND\",\"conditions\":[]}", Map.of("PUMP_STATUS", "1")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
        assertThat(GisStateConfirmationRuleEvaluator.evaluate(
            rule("XOR", "PUMP_STATUS", "EQ", "1"), Map.of("PUMP_STATUS", "1")))
            .isEqualTo(GisStateConfirmationDecision.REJECTED);
    }

    @Test
    void validateAcceptsWellFormedRuleAndRejectsOthers() {
        assertThat(GisStateConfirmationRuleEvaluator.validate(
            rule("AND", "PUMP_STATUS", "EQ", "1"))).isTrue();
        assertThat(GisStateConfirmationRuleEvaluator.validate(
            rule("OR", "FLOW", "GT", "10"))).isTrue();
        assertThat(GisStateConfirmationRuleEvaluator.validate("")).isFalse();
        assertThat(GisStateConfirmationRuleEvaluator.validate("{}")).isFalse();
        assertThat(GisStateConfirmationRuleEvaluator.validate(
            "{\"combine\":\"AND\",\"conditions\":[{\"metric\":\"M\",\"operator\":\"BAD\",\"value\":\"1\"}]}"))
            .isFalse();
        assertThat(GisStateConfirmationRuleEvaluator.validate(
            "{\"combine\":\"AND\",\"conditions\":[{\"metric\":\"M\",\"operator\":\"EQ\"}]}"))
            .isFalse();
    }

    private String rule(String combine, String metric, String operator, String value) {
        return "{\"combine\":\"" + combine + "\",\"conditions\":[{\"metric\":\"" + metric
            + "\",\"operator\":\"" + operator + "\",\"value\":\"" + value + "\"}]}";
    }
}
