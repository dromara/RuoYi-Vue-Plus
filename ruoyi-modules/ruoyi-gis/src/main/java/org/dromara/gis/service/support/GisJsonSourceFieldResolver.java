package org.dromara.gis.service.support;

import tools.jackson.core.JsonPointer;
import tools.jackson.databind.JsonNode;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * JSON报文指标来源字段解析器，按配置的来源字段从报文中取值。
 *
 * <p>来源字段支持两种写法：以 {@code /} 开头时按标准 JSON Pointer 解析嵌套路径；
 * 否则视为根级字段名，自动补前缀并做 RFC 6901 转义。编译后的 JSON Pointer 按来源字段缓存复用。</p>
 *
 * @author Liu Hao
 */
public final class GisJsonSourceFieldResolver {

    /** 来源字段到已编译JSON Pointer的缓存。 */
    private static final Map<String, JsonPointer> POINTER_CACHE = new ConcurrentHashMap<>();

    private GisJsonSourceFieldResolver() {
    }

    /**
     * 从JSON报文根节点解析来源字段对应的文本值。
     *
     * @param root        JSON报文根节点
     * @param sourceField 指标来源字段
     * @return 字段文本值；来源字段为空或报文中不存在该字段时返回 {@code null}
     */
    public static String extract(JsonNode root, String sourceField) {
        if (root == null || sourceField == null || sourceField.isBlank()) {
            return null;
        }
        JsonNode value = root.at(POINTER_CACHE.computeIfAbsent(sourceField, GisJsonSourceFieldResolver::toPointer));
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        return value.asString();
    }

    /**
     * 将来源字段转为JSON Pointer表达式。
     *
     * @param sourceField 指标来源字段
     * @return 编译后的JSON Pointer
     */
    private static JsonPointer toPointer(String sourceField) {
        if (sourceField.startsWith("/")) {
            return JsonPointer.compile(sourceField);
        }
        return JsonPointer.compile("/" + sourceField.replace("~", "~0").replace("/", "~1"));
    }
}
