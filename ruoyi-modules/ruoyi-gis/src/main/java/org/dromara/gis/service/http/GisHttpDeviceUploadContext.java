package org.dromara.gis.service.http;

import cn.hutool.core.lang.Dict;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * HTTP设备上传上下文。
 *
 * @param rawContent 原始内容
 * @param payload 归一化上传字段
 * @param receivedAt 接收时间
 * @author Liu Hao
 */
public record GisHttpDeviceUploadContext(String rawContent, Dict payload, LocalDateTime receivedAt) {

    /**
     * 获取字段文本值。
     *
     * @param fieldName 字段名
     * @return 字段文本值
     */
    public String valueAsText(String fieldName) {
        if (payload == null || fieldName == null) {
            return null;
        }
        Object value = resolveValue(payload, fieldName);
        return Objects.toString(value, null);
    }

    /**
     * 按字段名或点路径读取上传值。
     *
     * @param source 当前对象
     * @param fieldName 字段名或点路径
     * @return 字段值
     */
    private Object resolveValue(Map<?, ?> source, String fieldName) {
        Object current = source;
        for (String segment : fieldName.split("\\.")) {
            if (!(current instanceof Map<?, ?> map)) {
                return null;
            }
            current = getIgnoreCase(map, segment);
            if (current == null) {
                return null;
            }
        }
        return current;
    }

    /**
     * 大小写兼容读取Map字段。
     *
     * @param map 数据Map
     * @param key 字段名
     * @return 字段值
     */
    private Object getIgnoreCase(Map<?, ?> map, String key) {
        Object value = map.get(key);
        if (value != null) {
            return value;
        }
        value = map.get(key.toUpperCase(Locale.ROOT));
        if (value != null) {
            return value;
        }
        value = map.get(key.toLowerCase(Locale.ROOT));
        if (value != null) {
            return value;
        }
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (entry.getKey() instanceof String name && name.equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
