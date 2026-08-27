package org.dromara.gis.control.state;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.control.state.GisStateConfirmationResult.GisStateConfirmationDecision;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * GIS设备状态确认指标表达式规则执行器。
 *
 * <p>规则为JSON对象，按动作配置快照执行：{@code combine} 支持 AND/OR，
 * 每个条件包含标准指标编码、操作符与目标值。指标在最新指标快照中缺失或为空时
 * 返回PENDING继续等待；规则为空、JSON非法或结构不完整时返回REJECTED，禁止误判成功。
 * EQ/NE/IN 按稳定文本比较，GT/LT/GTE/LTE 优先数值比较，无法解析为数值时按字符串比较。</p>
 *
 * @author Liu Hao
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class GisStateConfirmationRuleEvaluator {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private static final String DEFAULT_COMBINE = "AND";

    private static final Set<String> COMBINES = Set.of("AND", "OR");

    private static final Set<String> OPERATORS = Set.of("EQ", "NE", "GT", "LT", "GTE", "LTE", "IN", "REGEX");

    /**
     * 依据最新标准指标快照执行状态确认规则。
     *
     * @param rule 状态确认规则JSON
     * @param metrics 最新标准指标快照
     * @return 确认决定，指标缺失时为PENDING，规则非法或未满足时为REJECTED
     */
    public static GisStateConfirmationDecision evaluate(String rule, java.util.Map<String, String> metrics) {
        if (StringUtils.isBlank(rule)) {
            return GisStateConfirmationDecision.REJECTED;
        }
        final JsonNode ruleNode;
        try {
            ruleNode = JSON_MAPPER.readTree(rule);
        } catch (RuntimeException ex) {
            return GisStateConfirmationDecision.REJECTED;
        }
        if (ruleNode == null || !ruleNode.isObject()) {
            return GisStateConfirmationDecision.REJECTED;
        }
        String combine = text(ruleNode.get("combine"));
        if (StringUtils.isBlank(combine)) {
            combine = DEFAULT_COMBINE;
        }
        if (!COMBINES.contains(combine)) {
            return GisStateConfirmationDecision.REJECTED;
        }
        JsonNode conditionsNode = ruleNode.get("conditions");
        if (conditionsNode == null || !conditionsNode.isArray() || conditionsNode.isEmpty()) {
            return GisStateConfirmationDecision.REJECTED;
        }
        boolean or = "OR".equals(combine);
        boolean missing = false;
        int conditionCount = 0;
        int satisfiedCount = 0;
        for (JsonNode condition : conditionsNode) {
            if (condition == null || !condition.isObject()) {
                return GisStateConfirmationDecision.REJECTED;
            }
            conditionCount++;
            String metric = text(condition.get("metric"));
            String operator = text(condition.get("operator"));
            if (metric == null || operator == null || !OPERATORS.contains(operator)) {
                return GisStateConfirmationDecision.REJECTED;
            }
            String actual = metrics == null ? null : metrics.get(metric);
            if (StringUtils.isBlank(actual)) {
                missing = true;
                continue;
            }
            boolean satisfied = matches(operator, actual, condition.get("value"));
            if (or && satisfied) {
                return GisStateConfirmationDecision.CONFIRMED;
            }
            if (!or && !satisfied) {
                return GisStateConfirmationDecision.REJECTED;
            }
            if (satisfied) {
                satisfiedCount++;
            }
        }
        if (missing) {
            return GisStateConfirmationDecision.PENDING;
        }
        if (or) {
            return GisStateConfirmationDecision.REJECTED;
        }
        return satisfiedCount == conditionCount
            ? GisStateConfirmationDecision.CONFIRMED
            : GisStateConfirmationDecision.REJECTED;
    }

    /**
     * 校验状态确认规则结构是否合法，空规则视为不合法（表达式适配器下必填）。
     *
     * @param rule 状态确认规则JSON
     * @return true表示结构合法
     */
    public static boolean validate(String rule) {
        if (StringUtils.isBlank(rule)) {
            return false;
        }
        final JsonNode ruleNode;
        try {
            ruleNode = JSON_MAPPER.readTree(rule);
        } catch (RuntimeException ex) {
            return false;
        }
        if (ruleNode == null || !ruleNode.isObject()) {
            return false;
        }
        String combine = text(ruleNode.get("combine"));
        if (combine != null && !COMBINES.contains(combine)) {
            return false;
        }
        JsonNode conditionsNode = ruleNode.get("conditions");
        if (conditionsNode == null || !conditionsNode.isArray() || conditionsNode.isEmpty()) {
            return false;
        }
        for (JsonNode condition : conditionsNode) {
            if (condition == null || !condition.isObject()) {
                return false;
            }
            String metric = text(condition.get("metric"));
            String operator = text(condition.get("operator"));
            if (metric == null || operator == null || !OPERATORS.contains(operator)) {
                return false;
            }
            if ("IN".equals(operator)) {
                JsonNode valueNode = condition.get("value");
                if (valueNode == null || valueNode.isMissingNode() || valueNode.isNull()) {
                    return false;
                }
            } else if (text(condition.get("value")) == null) {
                return false;
            }
        }
        return true;
    }

    /**
     * 执行单个条件的操作符比较。
     *
     * @param operator 操作符
     * @param actual 指标实际值
     * @param valueNode 目标值节点
     * @return 条件是否满足
     */
    private static boolean matches(String operator, String actual, JsonNode valueNode) {
        return switch (operator) {
            case "EQ" -> actual.trim().equals(expectedText(valueNode));
            case "NE" -> !actual.trim().equals(expectedText(valueNode));
            case "GT" -> compare(actual, expectedText(valueNode)) > 0;
            case "LT" -> compare(actual, expectedText(valueNode)) < 0;
            case "GTE" -> compare(actual, expectedText(valueNode)) >= 0;
            case "LTE" -> compare(actual, expectedText(valueNode)) <= 0;
            case "IN" -> contains(actual, valueNode);
            case "REGEX" -> regex(actual, valueNode);
            default -> false;
        };
    }

    /**
     * 执行IN操作符，支持数组或逗号分隔字符串。
     *
     * @param actual 指标实际值
     * @param valueNode 目标值节点
     * @return 实际值是否在目标集合内
     */
    private static boolean contains(String actual, JsonNode valueNode) {
        if (valueNode == null || valueNode.isMissingNode() || valueNode.isNull()) {
            return false;
        }
        String trimmed = actual.trim();
        if (valueNode.isArray()) {
            for (JsonNode item : valueNode) {
                if (item != null && !item.isNull() && trimmed.equals(item.asString().trim())) {
                    return true;
                }
            }
            return false;
        }
        for (String item : valueNode.asString().split(",")) {
            if (trimmed.equals(item.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 执行REGEX操作符，按完整匹配判定。
     *
     * @param actual 指标实际值
     * @param valueNode 目标值节点
     * @return 正则是否完整匹配
     */
    private static boolean regex(String actual, JsonNode valueNode) {
        String pattern = expectedText(valueNode);
        if (pattern == null) {
            return false;
        }
        try {
            return Pattern.compile(pattern).matcher(actual).matches();
        } catch (RuntimeException ex) {
            return false;
        }
    }

    /**
     * 数值优先比较，无法解析为数值时按字符串比较。
     *
     * @param actual 指标实际值
     * @param expected 目标值
     * @return 比较结果
     */
    private static int compare(String actual, String expected) {
        Double actualNumber = parseDouble(actual);
        Double expectedNumber = parseDouble(expected);
        if (actualNumber != null && expectedNumber != null) {
            return actualNumber.compareTo(expectedNumber);
        }
        return actual.trim().compareTo(expected);
    }

    /**
     * 尝试把文本解析为数值。
     *
     * @param value 文本值
     * @return 数值，无法解析时返回null
     */
    private static Double parseDouble(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 提取目标值的稳定文本。
     *
     * @param node 目标值节点
     * @return 文本值，缺失或复合节点返回null
     */
    private static String expectedText(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull() || !node.isValueNode()) {
            return null;
        }
        return node.asString();
    }

    /**
     * 提取节点的稳定文本值，缺失、null或复合节点返回null。
     *
     * @param node JSON节点
     * @return 文本值
     */
    private static String text(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull() || !node.isValueNode()) {
            return null;
        }
        String value = node.asString();
        return value == null ? null : value;
    }
}
