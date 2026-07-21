package org.dromara.gis.service.impl;

import cn.hutool.core.lang.Dict;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.enums.GisRawDataParseStatusEnum;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.IGisScjRtu01UploadService;
import org.dromara.gis.service.http.GisHttpDeviceUploadContext;
import org.dromara.gis.service.http.IGisHttpDeviceUploadAdapter;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * SCJ-RTU01设备上传Service业务层处理。
 *
 * @author Liu Hao
 */
@Slf4j
@Order(10)
@RequiredArgsConstructor
@Service
public class GisScjRtu01UploadServiceImpl implements IGisScjRtu01UploadService, IGisHttpDeviceUploadAdapter {

    private static final DateTimeFormatter DEVICE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceMetricConfigMapper metricConfigMapper;
    private final GisDeviceRawDataMapper rawDataMapper;
    private final IGisMonitorDataWriteService monitorDataWriteService;
    private final GisHttpDeviceAccessConfigResolver accessConfigResolver;

    /**
     * 处理设备上传原始JSON并返回设备协议响应。
     *
     * @param rawContent 原始JSON内容
     * @return 设备协议响应
     */
    @Override
    public Map<String, Object> handleUpload(String rawContent) {
        Dict payload = parsePayload(rawContent);
        return handle(new GisHttpDeviceUploadContext(rawContent, payload, LocalDateTime.now()));
    }

    /**
     * 判断是否支持SCJ-RTU01上传内容。
     *
     * @param context 上传上下文
     * @return true表示支持
     */
    @Override
    public boolean supports(GisHttpDeviceUploadContext context) {
        if (context == null || context.payload() == null) {
            return false;
        }
        return StringUtils.isNotBlank(context.valueAsText("ST"))
            && StringUtils.isNotBlank(context.valueAsText("SERIAL"))
            && (StringUtils.isNotBlank(context.valueAsText("FUN")) || StringUtils.isNotBlank(context.valueAsText("TYPE")));
    }

    /**
     * 处理SCJ-RTU01上传内容。
     *
     * @param context 上传上下文
     * @return 设备协议响应
     */
    @Override
    public Map<String, Object> handle(GisHttpDeviceUploadContext context) {
        Dict payload = context.payload();
        String rawContent = context.rawContent();
        Map<String, Object> ack = buildAck(payload);
        if (payload == null) {
            saveFailedRaw(null, rawContent, "JSON解析失败");
            return ack;
        }
        String stationCode = valueAsText(payload.get("ST"));
        if (StringUtils.isBlank(stationCode)) {
            saveFailedRaw(null, rawContent, "ST不能为空");
            return ack;
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectByDeviceCode(stationCode);
        if (device == null) {
            saveFailedRaw(null, rawContent, "设备不存在：" + stationCode);
            return ack;
        }
        writeConfiguredMetrics(device, payload, rawContent, resolveAccessConfigId());
        return ack;
    }

    /**
     * 解析设备上传JSON。
     *
     * @param rawContent 原始JSON内容
     * @return 解析后的字段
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
            log.warn("SCJ-RTU01设备上传JSON解析失败", e);
            return null;
        }
    }

    /**
     * 构建设备协议响应。
     *
     * @param payload 设备上传字段
     * @return 协议响应
     */
    private Map<String, Object> buildAck(Dict payload) {
        Map<String, Object> ack = new LinkedHashMap<>();
        ack.put("ST", payload == null ? null : valueAsText(payload.get("ST")));
        ack.put("TM", LocalDateTime.now().format(DEVICE_TIME_FORMATTER));
        ack.put("MARK", 1);
        ack.put("SERIAL", payload == null ? null : payload.get("SERIAL"));
        return ack;
    }

    /**
     * 写入已配置的监测指标。
     *
     * @param device 监测设备
     * @param payload 设备上传字段
     * @param rawContent 原始JSON内容
     * @param accessConfigId 接入配置ID
     */
    private void writeConfiguredMetrics(GisMonitorDeviceVo device, Dict payload, String rawContent, Long accessConfigId) {
        List<GisDeviceMetricConfigVo> metrics = Optional.ofNullable(
            metricConfigMapper.selectEnabledByDeviceType(device.getDeviceType())
        ).orElse(List.of());
        Map<String, GisDeviceMetricConfigVo> metricMap = metrics.stream()
            .filter(metric -> StringUtils.isNotBlank(metric.getSourceField()))
            .collect(Collectors.toMap(
                metric -> metric.getSourceField().toUpperCase(Locale.ROOT),
                metric -> metric,
                (left, right) -> left,
                LinkedHashMap::new
            ));
        LocalDateTime collectTime = parseCollectTime(payload);
        List<Map.Entry<String, GisDeviceMetricConfigVo>> writableMetrics = metricMap.entrySet().stream()
            .filter(entry -> {
                Object value = payload.get(entry.getKey());
                return value != null && StringUtils.isNotBlank(valueAsText(value));
            })
            .toList();
        if (writableMetrics.isEmpty()) {
            saveRaw(device, rawContent, GisRawDataParseStatusEnum.FAILED.getCode(), "未匹配到可写入指标", null, accessConfigId);
            return;
        }
        GisDeviceRawData raw = saveRaw(device, rawContent, GisRawDataParseStatusEnum.SUCCESS.getCode(), null, collectTime, accessConfigId);
        List<String> failures = new ArrayList<>();
        for (Map.Entry<String, GisDeviceMetricConfigVo> entry : writableMetrics) {
            Object value = payload.get(entry.getKey());
            try {
                monitorDataWriteService.write(buildWriteBo(device, entry.getValue(), value, collectTime, rawContent, payload, raw.getRawDataId()));
            } catch (ServiceException e) {
                failures.add(entry.getValue().getMetricCode() + ":" + e.getMessage());
            } catch (RuntimeException e) {
                failures.add(entry.getValue().getMetricCode() + ":" + e.getClass().getSimpleName());
            }
        }
        recordWriteOutcome(raw, failures);
    }

    /**
     * 构建统一监测写入对象。
     *
     * @param device 监测设备
     * @param metric 指标配置
     * @param value 原始指标值
     * @param collectTime 采集时间
     * @param rawContent 原始JSON内容
     * @param payload 设备上传字段
     * @return 监测写入对象
     */
    private GisMonitorDataWriteBo buildWriteBo(
        GisMonitorDeviceVo device,
        GisDeviceMetricConfigVo metric,
        Object value,
        LocalDateTime collectTime,
        String rawContent,
        Dict payload,
        Long rawDataId
    ) {
        GisMonitorDataWriteBo bo = new GisMonitorDataWriteBo();
        bo.setDeviceId(device.getDeviceId());
        bo.setMetricCode(metric.getMetricCode());
        bo.setMetricName(metric.getMetricName());
        bo.setMetricValue(valueAsText(value));
        bo.setMetricUnit(metric.getUnit());
        bo.setCollectTime(collectTime);
        bo.setSourceType(GisMonitorDataSourceTypeEnum.HTTP.getCode());
        bo.setRawDataId(rawDataId);
        bo.setRawContent(rawContent);
        bo.setRemark("SCJ-RTU01上传，SERIAL=" + valueAsText(payload.get("SERIAL")));
        return bo;
    }

    /**
     * 解析采集时间。
     *
     * @param payload 设备上传字段
     * @return 采集时间
     */
    private LocalDateTime parseCollectTime(Dict payload) {
        String collectTime = valueAsText(payload.get("TT"));
        if (StringUtils.isBlank(collectTime)) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTime.parse(collectTime, DEVICE_TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            log.warn("SCJ-RTU01设备采集时间格式错误：{}", collectTime);
            return LocalDateTime.now();
        }
    }

    /**
     * 记录写入结果。
     *
     * @param raw 原始数据
     * @param failures 失败原因
     */
    private void recordWriteOutcome(GisDeviceRawData raw, List<String> failures) {
        if (!failures.isEmpty()) {
            raw.setParseStatus(GisRawDataParseStatusEnum.PARTIAL_SUCCESS.getCode());
            raw.setErrorMessage(StringUtils.substring(String.join("；", failures), 0, 2000));
            rawDataMapper.updateById(raw);
        }
    }

    /**
     * 保存失败原始数据。
     *
     * @param device 监测设备
     * @param rawContent 原始JSON内容
     * @param errorMessage 错误信息
     */
    private void saveFailedRaw(GisMonitorDeviceVo device, String rawContent, String errorMessage) {
        saveRaw(device, rawContent, GisRawDataParseStatusEnum.FAILED.getCode(), errorMessage, null, resolveAccessConfigId());
    }

    /**
     * 保存原始数据解析记录。
     *
     * @param device 监测设备
     * @param rawContent 原始JSON内容
     * @param parseStatus 解析状态
     * @param errorMessage 错误信息
     * @param receiveTime 接收时间
     * @param accessConfigId 接入配置ID
     * @return 原始数据
     */
    private GisDeviceRawData saveRaw(
        GisMonitorDeviceVo device,
        String rawContent,
        String parseStatus,
        String errorMessage,
        LocalDateTime receiveTime,
        Long accessConfigId
    ) {
        GisDeviceRawData raw = new GisDeviceRawData();
        raw.setDeviceId(Optional.ofNullable(device).map(GisMonitorDeviceVo::getDeviceId).orElse(null));
        raw.setAccessConfigId(accessConfigId);
        raw.setProtocolType("HTTP");
        raw.setRawContent(rawContent);
        raw.setReceiveTime(receiveTime == null ? LocalDateTime.now() : receiveTime);
        raw.setParseStatus(parseStatus);
        raw.setErrorMessage(StringUtils.substring(errorMessage, 0, 2000));
        rawDataMapper.insert(raw);
        return raw;
    }

    /**
     * 将字段值转为字符串。
     *
     * @param value 字段值
     * @return 字符串
     */
    private String valueAsText(Object value) {
        return Objects.toString(value, null);
    }

    /**
     * 解析SCJ-RTU01接入配置ID。
     *
     * @return 接入配置ID
     */
    private Long resolveAccessConfigId() {
        return accessConfigResolver.resolveId("SCJ_RTU01_HTTP");
    }
}
