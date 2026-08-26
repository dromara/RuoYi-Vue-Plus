package org.dromara.gis.service.http;

import cn.hutool.core.lang.Dict;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * HTTP上传报文归一化索引，支持大小写不敏感的点路径取值。
 *
 * <p>每个报文构建一次，将各层 key 归一化为小写，之后按点路径分段 O(1) 命中。</p>
 *
 * @author Liu Hao
 */
final class GisHttpPayloadIndex {

    private final Map<String, Object> root;

    private GisHttpPayloadIndex(Map<String, Object> root) {
        this.root = root;
    }

    /**
     * 从上传字段构建归一化索引。
     *
     * @param payload 上传字段
     * @return 归一化索引
     */
    static GisHttpPayloadIndex from(Dict payload) {
        return new GisHttpPayloadIndex(normalize(payload));
    }

    /**
     * 按字段名或点路径读取上传值。
     *
     * @param fieldName 字段名或点路径
     * @return 字段值
     */
    String valueAsText(String fieldName) {
        Object current = root;
        for (String segment : fieldName.split("\\.")) {
            if (!(current instanceof Map<?, ?> map)) {
                return null;
            }
            current = map.get(segment.toLowerCase(Locale.ROOT));
            if (current == null) {
                return null;
            }
        }
        return Objects.toString(current, null);
    }

    /**
     * 递归归一化Map，key统一转小写。
     *
     * @param source 原始对象
     * @return 归一化后的Map
     */
    private static Map<String, Object> normalize(Object source) {
        if (!(source instanceof Map<?, ?> map)) {
            return Map.of();
        }
        Map<String, Object> normalized = new HashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            Object value = entry.getValue();
            if (value instanceof Map<?, ?>) {
                value = normalize(value);
            }
            normalized.put(String.valueOf(entry.getKey()).toLowerCase(Locale.ROOT), value);
        }
        return normalized;
    }
}
