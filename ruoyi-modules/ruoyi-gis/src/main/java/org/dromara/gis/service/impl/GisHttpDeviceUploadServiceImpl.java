package org.dromara.gis.service.impl;

import cn.hutool.core.lang.Dict;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.service.IGisHttpDeviceUploadService;
import org.dromara.gis.service.http.GisHttpDeviceUploadContext;
import org.dromara.gis.service.http.IGisHttpDeviceUploadAdapter;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * HTTP设备上传Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class GisHttpDeviceUploadServiceImpl implements IGisHttpDeviceUploadService {

    private static final DateTimeFormatter DEVICE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private final List<IGisHttpDeviceUploadAdapter> adapters;

    /**
     * 处理HTTP设备上传原始内容并返回协议响应。
     *
     * @param rawContent 原始内容
     * @return 协议响应
     */
    @Override
    public Map<String, Object> handleUpload(String rawContent) {
        LocalDateTime receivedAt = LocalDateTime.now();
        Dict payload = parsePayload(rawContent);
        GisHttpDeviceUploadContext context = new GisHttpDeviceUploadContext(rawContent, payload, receivedAt);
        if (payload == null) {
            return buildFallbackAck(context);
        }
        for (IGisHttpDeviceUploadAdapter adapter : adapters) {
            if (adapter.supports(context)) {
                return adapter.handle(context);
            }
        }
        return buildFallbackAck(context);
    }

    /**
     * 解析上传JSON。
     *
     * @param rawContent 原始内容
     * @return 归一化字段
     */
    private Dict parsePayload(String rawContent) {
        try {
            Map<String, Object> parsed = JSON_MAPPER.readValue(rawContent, new TypeReference<>() {
            });
            if (parsed == null) {
                return null;
            }
            Dict upper = Dict.create();
            parsed.forEach((key, value) -> upper.set(String.valueOf(key).toUpperCase(Locale.ROOT), value));
            return upper;
        } catch (RuntimeException e) {
            log.warn("HTTP设备上传JSON解析失败", e);
            return null;
        }
    }

    /**
     * 构建保底协议响应。
     *
     * @param context 上传上下文
     * @return 协议响应
     */
    private Map<String, Object> buildFallbackAck(GisHttpDeviceUploadContext context) {
        Map<String, Object> ack = new LinkedHashMap<>();
        String stationCode = firstText(context, "ST", "DEVICECODE", "DEVICE_CODE", "MN", "STATIONCODE");
        ack.put("ST", stationCode);
        ack.put("TM", context.receivedAt().format(DEVICE_TIME_FORMATTER));
        ack.put("MARK", 1);
        ack.put("SERIAL", context.payload() == null ? null : context.payload().get("SERIAL"));
        return ack;
    }

    /**
     * 返回第一个非空文本。
     *
     * @param context 上传上下文
     * @param fieldNames 字段名
     * @return 文本值
     */
    private String firstText(GisHttpDeviceUploadContext context, String... fieldNames) {
        for (String fieldName : fieldNames) {
            String value = context.valueAsText(fieldName);
            if (StringUtils.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }
}
