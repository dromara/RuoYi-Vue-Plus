package org.dromara.gis.service.http;

import cn.hutool.core.lang.Dict;

import java.time.LocalDateTime;

/**
 * HTTP设备上传上下文。
 *
 * @param rawContent 原始内容
 * @param payload 归一化上传字段
 * @param receivedAt 接收时间
 * @author Liu Hao
 */
public final class GisHttpDeviceUploadContext {

    private final String rawContent;
    private final Dict payload;
    private final LocalDateTime receivedAt;
    private GisHttpPayloadIndex payloadIndex;

    /**
     * 创建HTTP设备上传上下文。
     *
     * @param rawContent  原始内容
     * @param payload     归一化上传字段
     * @param receivedAt  接收时间
     */
    public GisHttpDeviceUploadContext(String rawContent, Dict payload, LocalDateTime receivedAt) {
        this.rawContent = rawContent;
        this.payload = payload;
        this.receivedAt = receivedAt;
    }

    /**
     * 获取原始内容。
     *
     * @return 原始内容
     */
    public String rawContent() {
        return rawContent;
    }

    /**
     * 获取归一化上传字段。
     *
     * @return 上传字段
     */
    public Dict payload() {
        return payload;
    }

    /**
     * 获取接收时间。
     *
     * @return 接收时间
     */
    public LocalDateTime receivedAt() {
        return receivedAt;
    }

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
        return payloadIndex().valueAsText(fieldName);
    }

    /**
     * 惰性构建并返回当前报文的归一化索引，同一上下文只构建一次。
     *
     * @return 归一化索引
     */
    GisHttpPayloadIndex payloadIndex() {
        if (payloadIndex == null) {
            payloadIndex = GisHttpPayloadIndex.from(payload);
        }
        return payloadIndex;
    }
}
