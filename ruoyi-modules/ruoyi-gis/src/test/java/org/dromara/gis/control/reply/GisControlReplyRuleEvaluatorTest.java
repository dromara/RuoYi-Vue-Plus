package org.dromara.gis.control.reply;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS控制回执规则执行器测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisControlReplyRuleEvaluatorTest {

    private static final String FBOX_RULE = """
        {
          "success": {"pointer": "/flexem_error_code", "operator": "IN", "values": ["200"]},
          "responseCodePointer": "/flexem_error_code",
          "reasonPointer": "/flexem_message"
        }
        """;

    @Test
    void inOperatorHitReturnsSuccessWithResponseCodeAndReason() {
        GisControlReplyDecision decision = GisControlReplyRuleEvaluator.evaluate(
            FBOX_RULE, "{\"flexem_error_code\":200,\"flexem_message\":\"设备已受理\"}");

        assertThat(decision.success()).isTrue();
        assertThat(decision.responseCode()).isEqualTo("200");
        assertThat(decision.reason()).isEqualTo("设备已受理");
    }

    @Test
    void inOperatorMissReturnsFailure() {
        GisControlReplyDecision decision = GisControlReplyRuleEvaluator.evaluate(
            FBOX_RULE, "{\"flexem_error_code\":500,\"flexem_message\":\"设备拒绝\"}");

        assertThat(decision.success()).isFalse();
        assertThat(decision.responseCode()).isEqualTo("500");
        assertThat(decision.reason()).isEqualTo("设备拒绝");
    }

    @Test
    void inOperatorSupportsArrayValues() {
        String rule = """
            {"success": {"pointer": "/code", "operator": "IN", "values": ["200", "201"]}}
            """;
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{\"code\":201}").success()).isTrue();
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{\"code\":202}").success()).isFalse();
    }

    @Test
    void eqOperatorComparesStableText() {
        String rule = """
            {"success": {"pointer": "/status", "operator": "EQ", "values": ["true"]}}
            """;
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{\"status\":true}").success()).isTrue();
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{\"status\":\"true\"}").success()).isTrue();
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{\"status\":false}").success()).isFalse();
    }

    @Test
    void trueOperatorAlwaysSucceeds() {
        String rule = "{\"success\": {\"operator\": \"TRUE\"}}";
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{}").success()).isTrue();
    }

    @Test
    void falseOperatorAlwaysFails() {
        String rule = "{\"success\": {\"operator\": \"FALSE\"}}";
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{}").success()).isFalse();
    }

    @Test
    void existsOperatorDistinguishesMissingValue() {
        String rule = "{\"success\": {\"pointer\": \"/flag\", \"operator\": \"EXISTS\"}}";
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{\"flag\":1}").success()).isTrue();
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{\"flag\":null}").success()).isFalse();
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{}").success()).isFalse();
    }

    @Test
    void nestedPointerResolvesObjectAndArray() {
        String rule = """
            {"success": {"pointer": "/result/items/0/ok", "operator": "EQ", "values": ["1"]}}
            """;
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule,
            "{\"result\":{\"items\":[{\"ok\":1}]}}").success()).isTrue();
    }

    @Test
    void invalidRuleJsonReturnsUndecidedWithoutException() {
        GisControlReplyDecision decision = GisControlReplyRuleEvaluator.evaluate("{not-json", "{}");

        assertThat(decision.success()).isNull();
        assertThat(decision.reason()).isNotBlank();
    }

    @Test
    void missingSuccessRuleReturnsUndecided() {
        GisControlReplyDecision decision = GisControlReplyRuleEvaluator.evaluate(
            "{\"responseCodePointer\":\"/code\"}", "{\"code\":200}");

        assertThat(decision.success()).isNull();
    }

    @Test
    void missingPointerValueReturnsUndecidedForComparisonOperators() {
        String rule = "{\"success\": {\"pointer\": \"/code\", \"operator\": \"EQ\", \"values\": [\"200\"]}}";
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{}").success()).isNull();
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{\"code\":null}").success()).isNull();
    }

    @Test
    void unknownOperatorReturnsUndecided() {
        String rule = "{\"success\": {\"pointer\": \"/code\", \"operator\": \"LIKE\", \"values\": [\"200\"]}}";
        assertThat(GisControlReplyRuleEvaluator.evaluate(rule, "{\"code\":200}").success()).isNull();
    }

    @Test
    void validateAcceptsWellFormedRuleAndRejectsBrokenRule() {
        assertThat(GisControlReplyRuleEvaluator.validate(FBOX_RULE)).isTrue();
        assertThat(GisControlReplyRuleEvaluator.validate("{\"success\":{\"operator\":\"IN\"}}")).isFalse();
        assertThat(GisControlReplyRuleEvaluator.validate("{bad")).isFalse();
        assertThat(GisControlReplyRuleEvaluator.validate("")).isTrue();
        assertThat(GisControlReplyRuleEvaluator.validate(null)).isTrue();
    }
}
