package org.dromara.gis.control.reply;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * GIS控制回执规则执行器。
 *
 * <p>规则使用JSON Pointer定位载荷字段，仅支持有限操作符，不引入脚本执行：
 * EQ、IN、EXISTS、TRUE、FALSE。数值、布尔和字符串统一按稳定文本比较。
 * 规则解析或执行异常一律返回未明确判定（success为null），禁止把异常当作成功。</p>
 *
 * @author Liu Hao
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class GisControlReplyRuleEvaluator {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private static final Set<String> OPERATORS = Set.of("EQ", "IN", "EXISTS", "TRUE", "FALSE");

    /**
     * 按回执规则判定原始回执载荷。
     *
     * @param rule 回执规则JSON
     * @param payload 原始回执载荷
     * @return 判定结果，规则无法明确判定时success为null
     */
    public static GisControlReplyDecision evaluate(String rule, String payload) {
        if (StringUtils.isBlank(rule)) {
            return new GisControlReplyDecision(null, null, "未配置回执规则");
        }
        final JsonNode ruleNode;
        final JsonNode payloadNode;
        try {
            ruleNode = JSON_MAPPER.readTree(rule);
            payloadNode = JSON_MAPPER.readTree(StringUtils.isBlank(payload) ? "{}" : payload);
        } catch (RuntimeException ex) {
            return new GisControlReplyDecision(null, null, "回执规则或载荷JSON解析失败");
        }
        if (ruleNode == null || !ruleNode.isObject() || payloadNode == null) {
            return new GisControlReplyDecision(null, null, "回执规则必须是JSON对象");
        }
        JsonNode successNode = ruleNode.get("success");
        if (successNode == null || !successNode.isObject()) {
            return new GisControlReplyDecision(null, null, "回执规则缺少成功判定配置");
        }
        String operator = text(successNode.get("operator"));
        if (operator == null || !OPERATORS.contains(operator)) {
            return new GisControlReplyDecision(null, null, "回执规则操作符不合法: " + operator);
        }
        Boolean success = evaluateSuccess(successNode, operator, payloadNode);
        String responseCode = resolveText(ruleNode.get("responseCodePointer"), payloadNode);
        String reason = resolveText(ruleNode.get("reasonPointer"), payloadNode);
        return new GisControlReplyDecision(success, responseCode, reason);
    }

    /**
     * 校验回执规则结构是否合法，空规则视为合法（未配置）。
     *
     * @param rule 回执规则JSON
     * @return true表示结构合法
     */
    public static boolean validate(String rule) {
        if (StringUtils.isBlank(rule)) {
            return true;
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
        JsonNode successNode = ruleNode.get("success");
        if (successNode == null || !successNode.isObject()) {
            return false;
        }
        String operator = text(successNode.get("operator"));
        if (operator == null || !OPERATORS.contains(operator)) {
            return false;
        }
        if (("EQ".equals(operator) || "IN".equals(operator)) && !hasPointerAndValues(successNode)) {
            return false;
        }
        if ("EXISTS".equals(operator) && !hasPointer(successNode)) {
            return false;
        }
        for (String field : List.of("responseCodePointer", "reasonPointer")) {
            JsonNode node = ruleNode.get(field);
            if (node != null && !node.isNull() && text(node) == null) {
                return false;
            }
        }
        return true;
    }

    /**
     * 执行成功判定操作符。
     *
     * @param successNode 成功判定节点
     * @param operator 操作符
     * @param payload 回执载荷
     * @return 判定结果，null表示无法明确判定
     */
    private static Boolean evaluateSuccess(JsonNode successNode, String operator, JsonNode payload) {
        return switch (operator) {
            case "TRUE" -> Boolean.TRUE;
            case "FALSE" -> Boolean.FALSE;
            case "EXISTS" -> resolvePointer(text(successNode.get("pointer")), payload) != null;
            case "EQ", "IN" -> evaluateComparison(successNode, operator, payload);
            default -> null;
        };
    }

    /**
     * 执行EQ/IN比较判定。
     *
     * @param successNode 成功判定节点
     * @param operator 操作符
     * @param payload 回执载荷
     * @return 判定结果，指针值缺失或为空时返回null
     */
    private static Boolean evaluateComparison(JsonNode successNode, String operator, JsonNode payload) {
        JsonNode actual = resolvePointer(text(successNode.get("pointer")), payload);
        if (actual == null) {
            return false;
        }
        JsonNode valuesNode = successNode.get("values");
        if (valuesNode == null || !valuesNode.isArray() || valuesNode.isEmpty()) {
            return false;
        }
        Set<String> expected = new LinkedHashSet<>();
        for (JsonNode value : valuesNode) {
            if (value != null && !value.isNull()) {
                expected.add(value.asString());
            }
        }
        if (expected.isEmpty()) {
            return false;
        }
        String actualText = actual.asString();
        return "EQ".equals(operator) ? actualText.equals(valuesNode.get(0).asString()) : expected.contains(actualText);
    }

    /**
     * 按JSON Pointer解析载荷节点，缺失或JSON null返回null。
     *
     * @param pointer JSON Pointer
     * @param payload 回执载荷
     * @return 解析到的节点，不存在时返回null
     */
    private static JsonNode resolvePointer(String pointer, JsonNode payload) {
        if (StringUtils.isBlank(pointer) || payload == null) {
            return null;
        }
        JsonNode current = payload;
        String path = pointer.startsWith("/") ? pointer.substring(1) : pointer;
        if (path.isEmpty()) {
            return current.isMissingNode() || current.isNull() ? null : current;
        }
        for (String token : path.split("/")) {
            String decoded = token.replace("~1", "/").replace("~0", "~");
            if (current == null || current.isMissingNode() || current.isNull()) {
                return null;
            }
            if (current.isObject()) {
                current = current.get(decoded);
            } else if (current.isArray()) {
                try {
                    current = current.get(Integer.parseInt(decoded));
                } catch (NumberFormatException ex) {
                    return null;
                }
            } else {
                return null;
            }
        }
        return current == null || current.isMissingNode() || current.isNull() ? null : current;
    }

    /**
     * 解析回执规则中的指针字段并提取载荷文本值。
     *
     * @param pointerNode 指针配置节点
     * @param payload 回执载荷
     * @return 指针指向的文本值，不存在时返回null
     */
    private static String resolveText(JsonNode pointerNode, JsonNode payload) {
        String pointer = text(pointerNode);
        if (pointer == null) {
            return null;
        }
        JsonNode node = resolvePointer(pointer, payload);
        return node == null ? null : node.asString();
    }

    /**
     * 判断EQ/IN节点是否具备指针和非空值数组。
     *
     * @param successNode 成功判定节点
     * @return true表示结构完整
     */
    private static boolean hasPointerAndValues(JsonNode successNode) {
        if (!hasPointer(successNode)) {
            return false;
        }
        JsonNode valuesNode = successNode.get("values");
        return valuesNode != null && valuesNode.isArray() && !valuesNode.isEmpty();
    }

    /**
     * 判断成功判定节点是否具备指针。
     *
     * @param successNode 成功判定节点
     * @return true表示指针非空
     */
    private static boolean hasPointer(JsonNode successNode) {
        return text(successNode.get("pointer")) != null;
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
        return node.asString();
    }
}
