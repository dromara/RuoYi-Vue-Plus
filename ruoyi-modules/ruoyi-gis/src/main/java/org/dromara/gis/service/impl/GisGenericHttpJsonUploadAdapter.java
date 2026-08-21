package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.enums.GisRawDataParseStatusEnum;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.http.GisHttpDeviceUploadContext;
import org.dromara.gis.service.http.IGisHttpDeviceUploadAdapter;
import org.dromara.gis.service.support.GisReportLogPolicySupport;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;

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

/**
 * 通用HTTP JSON设备上传适配器。
 *
 * @author Liu Hao
 */
@Order(100)
@RequiredArgsConstructor
@Service
public class GisGenericHttpJsonUploadAdapter implements IGisHttpDeviceUploadAdapter {

    private static final DateTimeFormatter DEVICE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String[] DEVICE_CODE_FIELDS = {"ST"};

    private static final String[] COLLECT_TIME_FIELDS = {"TT"};

    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisDeviceMetricConfigCacheService metricConfigCacheService;
    private final GisDeviceRawDataMapper rawDataMapper;
    private final IGisMonitorDataWriteService monitorDataWriteService;
    private final GisHttpDeviceAccessConfigResolver accessConfigResolver;

    /**
     * 判断是否支持通用HTTP JSON上传内容。
     *
     * @param context 上传上下文
     * @return true表示支持
     */
    @Override
    public boolean supports(GisHttpDeviceUploadContext context) {
        return context != null && context.payload() != null && StringUtils.isNotBlank(resolveDeviceCode(context));
    }

    /**
     * 处理通用HTTP JSON上传内容。
     *
     * @param context 上传上下文
     * @return 协议响应
     */
    @Override
    public Map<String, Object> handle(GisHttpDeviceUploadContext context) {
        Map<String, Object> ack = buildAck(context);
        String deviceCode = resolveDeviceCode(context);
        GisDeviceAccessConfigVo accessConfig = resolveAccessConfig();
        if (StringUtils.isBlank(deviceCode)) {
            saveRaw(null, accessConfig, context.rawContent(), GisRawDataParseStatusEnum.FAILED.getCode(), "设备编号不能为空", context.receivedAt());
            return ack;
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectByDeviceCode(deviceCode);
        if (device == null) {
            saveRaw(null, accessConfig, context.rawContent(), GisRawDataParseStatusEnum.FAILED.getCode(), "设备不存在：" + deviceCode, context.receivedAt());
            return ack;
        }
        if (!"HTTP".equalsIgnoreCase(device.getProtocolType())) {
            saveRaw(device, accessConfig, context.rawContent(), GisRawDataParseStatusEnum.FAILED.getCode(), "设备协议不是HTTP：" + deviceCode, context.receivedAt());
            return ack;
        }
        writeConfiguredMetrics(device, context, accessConfig);
        return ack;
    }

    /**
     * 写入已配置的监测指标。
     *
     * @param device 监测设备
     * @param context 上传上下文
     * @param accessConfig 接入配置
     */
    private void writeConfiguredMetrics(GisMonitorDeviceVo device, GisHttpDeviceUploadContext context, GisDeviceAccessConfigVo accessConfig) {
        List<GisDeviceMetricConfigVo> metrics = Optional.ofNullable(
            metricConfigCacheService.selectEnabledByDeviceBrandModel(device).getItems()
        ).orElse(List.of());
        Map<String, GisDeviceMetricConfigVo> metricMap = selectBestMetricBySourceField(metrics);
        LocalDateTime collectTime = parseCollectTime(context);
        List<Map.Entry<String, GisDeviceMetricConfigVo>> writableMetrics = metricMap.entrySet().stream()
            .filter(entry -> StringUtils.isNotBlank(context.valueAsText(entry.getKey())))
            .toList();
        if (writableMetrics.isEmpty()) {
            saveRaw(device, accessConfig, context.rawContent(), GisRawDataParseStatusEnum.FAILED.getCode(), "未匹配到可写入指标", context.receivedAt());
            return;
        }
        GisDeviceRawData raw = saveRaw(device, accessConfig, context.rawContent(), GisRawDataParseStatusEnum.SUCCESS.getCode(), null, collectTime);
        Long rawDataId = raw == null ? null : raw.getRawDataId();
        List<String> failures = new ArrayList<>();
        for (Map.Entry<String, GisDeviceMetricConfigVo> entry : writableMetrics) {
            try {
                monitorDataWriteService.write(buildWriteBo(device, entry.getValue(), context.valueAsText(entry.getKey()), collectTime, context, rawDataId));
            } catch (ServiceException e) {
                failures.add(entry.getValue().getMetricCode() + ":" + e.getMessage());
            } catch (RuntimeException e) {
                failures.add(entry.getValue().getMetricCode() + ":" + e.getClass().getSimpleName());
            }
        }
        if (raw != null && !failures.isEmpty()) {
            raw.setParseStatus(GisRawDataParseStatusEnum.PARTIAL_SUCCESS.getCode());
            raw.setErrorMessage(StringUtils.substring(String.join("；", failures), 0, 2000));
            rawDataMapper.updateById(raw);
        }
    }

    /**
     * 按来源字段选择最具体的指标配置。
     *
     * @param metrics 指标配置
     * @return 来源字段到指标配置的映射
     */
    private Map<String, GisDeviceMetricConfigVo> selectBestMetricBySourceField(List<GisDeviceMetricConfigVo> metrics) {
        Map<String, GisDeviceMetricConfigVo> selected = new LinkedHashMap<>();
        metrics.stream()
            .filter(metric -> StringUtils.isNotBlank(metric.getSourceField()))
            .forEach(metric -> {
                String sourceField = metric.getSourceField().toUpperCase(Locale.ROOT);
                if (!selected.containsKey(sourceField)) {
                    selected.put(sourceField, metric);
                }
            });
        return selected;
    }

    /**
     * 构建统一监测写入对象。
     *
     * @param device 监测设备
     * @param metric 指标配置
     * @param value 指标值
     * @param collectTime 采集时间
     * @param context 上传上下文
     * @param rawDataId 原始数据ID
     * @return 监测写入对象
     */
    private GisMonitorDataWriteBo buildWriteBo(
        GisMonitorDeviceVo device,
        GisDeviceMetricConfigVo metric,
        String value,
        LocalDateTime collectTime,
        GisHttpDeviceUploadContext context,
        Long rawDataId
    ) {
        GisMonitorDataWriteBo bo = new GisMonitorDataWriteBo();
        bo.setDeviceId(device.getDeviceId());
        bo.setMetricCode(metric.getMetricCode());
        bo.setMetricConfigId(metric.getMetricConfigId());
        bo.setMetricName(metric.getMetricName());
        bo.setMetricValue(value);
        bo.setMetricUnit(metric.getUnit());
        bo.setCollectTime(collectTime);
        bo.setSourceType(GisMonitorDataSourceTypeEnum.HTTP.getCode());
        bo.setRawDataId(rawDataId);
        bo.setRawContent(context.rawContent());
        bo.setRemark("通用HTTP JSON上传，SERIAL=" + Objects.toString(context.payload().get("SERIAL"), null));
        return bo;
    }

    /**
     * 保存原始数据解析记录。
     *
     * @param device 监测设备
     * @param rawContent 原始内容
     * @param parseStatus 解析状态
     * @param errorMessage 错误信息
     * @param receiveTime 接收时间
     * @param accessConfig 接入配置
     * @return 原始数据
     */
    private GisDeviceRawData saveRaw(
        GisMonitorDeviceVo device,
        GisDeviceAccessConfigVo accessConfig,
        String rawContent,
        String parseStatus,
        String errorMessage,
        LocalDateTime receiveTime
    ) {
        if (!GisReportLogPolicySupport.shouldRecord(device, accessConfig)) {
            return null;
        }
        GisDeviceRawData raw = new GisDeviceRawData();
        raw.setDeviceId(Optional.ofNullable(device).map(GisMonitorDeviceVo::getDeviceId).orElse(null));
        raw.setAccessConfigId(accessConfig == null ? null : accessConfig.getConfigId());
        raw.setProtocolType("HTTP");
        raw.setRawContent(rawContent);
        raw.setReceiveTime(receiveTime);
        raw.setParseStatus(parseStatus);
        raw.setErrorMessage(StringUtils.substring(errorMessage, 0, 2000));
        rawDataMapper.insert(raw);
        return raw;
    }

    /**
     * 解析通用HTTP JSON接入配置ID。
     *
     * @return 接入配置ID
     */
    private GisDeviceAccessConfigVo resolveAccessConfig() {
        GisDeviceAccessConfigVo config = accessConfigResolver.resolveConfig("HTTP_GENERIC_JSON");
        if (config != null) {
            return config;
        }
        Long configId = accessConfigResolver.resolveId("HTTP_GENERIC_JSON");
        if (configId == null) {
            return null;
        }
        GisDeviceAccessConfigVo fallback = new GisDeviceAccessConfigVo();
        fallback.setConfigId(configId);
        return fallback;
    }

    /**
     * 解析设备编号。
     *
     * @param context 上传上下文
     * @return 设备编号
     */
    private String resolveDeviceCode(GisHttpDeviceUploadContext context) {
        return firstText(context, DEVICE_CODE_FIELDS);
    }

    /**
     * 解析采集时间。
     *
     * @param context 上传上下文
     * @return 采集时间
     */
    private LocalDateTime parseCollectTime(GisHttpDeviceUploadContext context) {
        String collectTime = firstText(context, COLLECT_TIME_FIELDS);
        if (StringUtils.isBlank(collectTime)) {
            return context.receivedAt();
        }
        try {
            return LocalDateTime.parse(collectTime, DEVICE_TIME_FORMATTER);
        } catch (DateTimeParseException e) {
            return context.receivedAt();
        }
    }

    /**
     * 构建协议响应。
     *
     * @param context 上传上下文
     * @return 协议响应
     */
    private Map<String, Object> buildAck(GisHttpDeviceUploadContext context) {
        Map<String, Object> ack = new LinkedHashMap<>();
        ack.put("ST", resolveDeviceCode(context));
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
