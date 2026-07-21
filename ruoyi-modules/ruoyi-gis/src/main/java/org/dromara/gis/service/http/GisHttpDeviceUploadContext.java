package org.dromara.gis.service.http;

import cn.hutool.core.lang.Dict;

import java.time.LocalDateTime;
import java.util.Locale;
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
        return Objects.toString(payload.get(fieldName.toUpperCase(Locale.ROOT)), null);
    }
}
