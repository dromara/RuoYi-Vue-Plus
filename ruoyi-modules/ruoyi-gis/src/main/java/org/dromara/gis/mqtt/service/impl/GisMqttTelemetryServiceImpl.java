package org.dromara.gis.mqtt.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.GisMqttMessageLog;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.enums.GisRawDataParseStatusEnum;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mqtt.adapter.GisMqttAdapterRegistry;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.model.GisMqttTelemetryMessage;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.dromara.gis.control.state.GisDeviceStateConfirmationService;
import org.dromara.gis.mqtt.service.IGisMqttMessageLogService;
import org.dromara.gis.mqtt.service.IGisMqttTelemetryService;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.service.support.GisReportLogPolicySupport;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * MQTT监测消息标准化处理。
 *
 * @author Liu Hao
 */
@Service
public class GisMqttTelemetryServiceImpl implements IGisMqttTelemetryService {
    private final GisMqttAdapterRegistry adapterRegistry;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final IGisMqttMessageLogService messageLogService;
    private final GisDeviceRawDataMapper rawDataMapper;
    private final IGisMonitorDataWriteService monitorDataWriteService;
    private final GisMqttMetrics metrics;
    private final GisDeviceMetricConfigCacheService metricConfigCacheService;
    private final GisDeviceAccessConfigMapper accessConfigMapper;
    private final GisDeviceStateConfirmationService stateConfirmationService;

    /**
     * 创建MQTT监测消息处理服务。
     *
     * @param adapterRegistry 协议适配器注册表
     * @param monitorDeviceMapper 监测设备Mapper
     * @param messageLogService MQTT消息日志服务
     * @param rawDataMapper 设备原始数据Mapper
     * @param monitorDataWriteService 统一监测数据写入服务
     */
    public GisMqttTelemetryServiceImpl(GisMqttAdapterRegistry adapterRegistry,
                                       GisMonitorDeviceMapper monitorDeviceMapper,
                                       IGisMqttMessageLogService messageLogService,
                                       GisDeviceRawDataMapper rawDataMapper,
                                       IGisMonitorDataWriteService monitorDataWriteService) {
        this(adapterRegistry, monitorDeviceMapper, messageLogService, rawDataMapper,
            monitorDataWriteService, new GisMqttMetrics(), null, null);
    }

    /**
     * 创建带运行计数器的MQTT监测消息处理服务。
     *
     * @param adapterRegistry 协议适配器注册表
     * @param monitorDeviceMapper 监测设备Mapper
     * @param messageLogService MQTT消息日志服务
     * @param rawDataMapper 设备原始数据Mapper
     * @param monitorDataWriteService 统一监测数据写入服务
     * @param metrics MQTT运行计数器
     */
    public GisMqttTelemetryServiceImpl(GisMqttAdapterRegistry adapterRegistry,
                                       GisMonitorDeviceMapper monitorDeviceMapper,
                                       IGisMqttMessageLogService messageLogService,
                                       GisDeviceRawDataMapper rawDataMapper,
                                       IGisMonitorDataWriteService monitorDataWriteService,
                                       GisMqttMetrics metrics) {
        this(adapterRegistry, monitorDeviceMapper, messageLogService, rawDataMapper,
            monitorDataWriteService, metrics, null, null);
    }

    /** 创建带指标配置缓存和接入配置映射的服务，兼容旧测试与扩展调用方。 */
    public GisMqttTelemetryServiceImpl(GisMqttAdapterRegistry adapterRegistry,
                                       GisMonitorDeviceMapper monitorDeviceMapper,
                                       IGisMqttMessageLogService messageLogService,
                                       GisDeviceRawDataMapper rawDataMapper,
                                       IGisMonitorDataWriteService monitorDataWriteService,
                                       GisMqttMetrics metrics,
                                       GisDeviceMetricConfigCacheService metricConfigCacheService,
                                       GisDeviceAccessConfigMapper accessConfigMapper) {
        this(adapterRegistry, monitorDeviceMapper, messageLogService, rawDataMapper,
            monitorDataWriteService, metrics, metricConfigCacheService, accessConfigMapper, null);
    }

    /** 创建带指标配置缓存、接入配置映射和状态确认服务的实现。 */
    @Autowired
    public GisMqttTelemetryServiceImpl(GisMqttAdapterRegistry adapterRegistry,
                                       GisMonitorDeviceMapper monitorDeviceMapper,
                                       IGisMqttMessageLogService messageLogService,
                                       GisDeviceRawDataMapper rawDataMapper,
                                       IGisMonitorDataWriteService monitorDataWriteService,
                                       GisMqttMetrics metrics,
                                       GisDeviceMetricConfigCacheService metricConfigCacheService,
                                       GisDeviceAccessConfigMapper accessConfigMapper,
                                       GisDeviceStateConfirmationService stateConfirmationService) {
        this.adapterRegistry = adapterRegistry;
        this.monitorDeviceMapper = monitorDeviceMapper;
        this.messageLogService = messageLogService;
        this.rawDataMapper = rawDataMapper;
        this.monitorDataWriteService = monitorDataWriteService;
        this.metrics = metrics;
        this.metricConfigCacheService = metricConfigCacheService;
        this.accessConfigMapper = accessConfigMapper;
        this.stateConfirmationService = stateConfirmationService;
    }

    /**
     * 兼容旧测试和扩展调用方的构造器。
     *
     * @param adapterRegistry 协议适配器注册表
     * @param monitorDeviceMapper 设备Mapper
     * @param messageLogService 消息日志Service
     * @param rawDataMapper 原始数据Mapper
     * @param monitorDataWriteService 统一监测写入Service
     * @param metrics 运行计数器
     * @param metricConfigCacheService 指标配置缓存Service
     */
    public GisMqttTelemetryServiceImpl(GisMqttAdapterRegistry adapterRegistry,
                                       GisMonitorDeviceMapper monitorDeviceMapper,
                                       IGisMqttMessageLogService messageLogService,
                                       GisDeviceRawDataMapper rawDataMapper,
                                       IGisMonitorDataWriteService monitorDataWriteService,
                                       GisMqttMetrics metrics,
                                       GisDeviceMetricConfigCacheService metricConfigCacheService) {
        this(adapterRegistry, monitorDeviceMapper, messageLogService, rawDataMapper,
            monitorDataWriteService, metrics, metricConfigCacheService, null);
    }

    /**
     * 处理入站消息。消息日志不加入事务，确保解析失败和未知设备也能留下审计记录。
     *
     * @param context     Topic解析出的设备上下文
     * @param payload     原始MQTT报文
     */
    @Override
    public void handle(GisMqttDeviceContext context, String payload) {
        if (context == null || payload == null) {
            return;
        }
        metrics.received();
        LocalDateTime receiveTime = LocalDateTime.now();
        GisMonitorDeviceVo device = monitorDeviceMapper.selectByDeviceCode(context.deviceCode());
        GisMqttTelemetryMessage telemetry = null;
        List<GisDeviceMetricConfigVo> metricConfigs = List.of();
        RuntimeException failure = null;
        if (device == null) {
            failure = new ServiceException("MQTT设备不存在: " + context.deviceCode());
        } else {
            try {
                metricConfigs = metricConfigCacheService == null
                    ? List.of() : Optional.ofNullable(metricConfigCacheService.selectEnabledByDeviceBrandModel(device))
                    .map(GisCacheListValue::getItems).orElse(List.of());
                telemetry = adapterRegistry.getRequired(context.adapterCode())
                    .parseTelemetry(context, payload, metricConfigs);
            } catch (RuntimeException ex) {
                failure = ex;
            }
        }

        String messageId = telemetry == null
            ? digest(context.deviceCode(), context.topic(), payload, receiveTime)
            : telemetry.messageId();
        GisMqttMessageLog log = new GisMqttMessageLog();
        log.setMessageLogId(System.nanoTime());
        log.setDeviceId(device == null ? null : device.getDeviceId());
        log.setMessageId(messageId);
        log.setTopic(context.topic());
        log.setMessageType(context.messageType());
        log.setPayload(payload);
        log.setPayloadSize(payload.getBytes(StandardCharsets.UTF_8).length);
        log.setReceiveTime(receiveTime);
        log.setProcessStatus(failure == null ? GisRawDataParseStatusEnum.SUCCESS.getCode()
            : GisRawDataParseStatusEnum.FAILED.getCode());
        if (failure != null) {
            log.setErrorMessage(trimError(failure));
        }
        try {
            messageLogService.save(log);
        } catch (DuplicateKeyException ex) {
            metrics.duplicate();
            return;
        }

        var accessConfig = device == null || device.getAccessConfigId() == null || accessConfigMapper == null
            ? null : accessConfigMapper.selectVoById(device.getAccessConfigId());
        boolean recordReportLog = GisReportLogPolicySupport.shouldRecord(device, accessConfig);
        GisDeviceRawData raw = new GisDeviceRawData();
        raw.setRawDataId(System.nanoTime());
        raw.setDeviceId(device == null ? null : device.getDeviceId());
        raw.setAccessConfigId(device == null ? null : device.getAccessConfigId());
        raw.setProtocolType(GisMonitorDataSourceTypeEnum.MQTT.getCode());
        raw.setRawContent(payload);
        raw.setReceiveTime(receiveTime);
        raw.setParseStatus(failure == null ? GisRawDataParseStatusEnum.SUCCESS.getCode()
            : GisRawDataParseStatusEnum.FAILED.getCode());
        if (failure != null) {
            raw.setErrorMessage(trimError(failure));
            if (recordReportLog) {
                rawDataMapper.insert(raw);
            }
        }

        if (failure != null) {
            metrics.rejected();
            messageLogService.updateStatus(log);
            return;
        }

        boolean rawInserted = false;
        try {
            if (recordReportLog) {
                rawDataMapper.insert(raw);
                rawInserted = true;
            }
            Map<String, GisDeviceMetricConfigVo> metricConfigMap = metricConfigs.stream()
                .collect(Collectors.toMap(GisDeviceMetricConfigVo::getMetricCode,
                    item -> item, (left, right) -> left));
            for (Map.Entry<String, String> entry : telemetry.metrics().entrySet()) {
                GisMonitorDataWriteBo write = new GisMonitorDataWriteBo();
                write.setDeviceId(device.getDeviceId());
                write.setMetricCode(entry.getKey());
                GisDeviceMetricConfigVo metric = metricConfigMap.get(entry.getKey());
                if (metric != null) {
                    write.setMetricConfigId(metric.getMetricConfigId());
                    write.setMetricName(metric.getMetricName());
                    write.setMetricUnit(metric.getUnit());
                }
                write.setMetricValue(entry.getValue());
                write.setCollectTime(telemetry.collectTime());
                write.setSourceType(GisMonitorDataSourceTypeEnum.MQTT.getCode());
                write.setRawDataId(recordReportLog ? raw.getRawDataId() : null);
                write.setRawContent(payload);
                monitorDataWriteService.write(write);
            }
            log.setProcessStatus(GisRawDataParseStatusEnum.SUCCESS.getCode());
            metrics.parsed();
            if (stateConfirmationService != null) {
                stateConfirmationService.confirm(device.getDeviceId(), telemetry.metrics(), telemetry.collectTime());
            }
        } catch (RuntimeException ex) {
            metrics.rejected();
            String errorMessage = trimError(ex);
            if (rawInserted) {
                raw.setParseStatus(GisRawDataParseStatusEnum.FAILED.getCode());
                raw.setErrorMessage(errorMessage);
                rawDataMapper.updateById(raw);
            }
            log.setProcessStatus(GisRawDataParseStatusEnum.FAILED.getCode());
            log.setErrorMessage(errorMessage);
        }
        messageLogService.updateStatus(log);
    }

    /**
     * 生成固定长度的消息幂等键，避免把完整载荷写入唯一键。
     */
    private String digest(String deviceCode, String topic, String payload, LocalDateTime receiveTime) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String source = String.valueOf(deviceCode) + '\n' + String.valueOf(topic) + '\n'
                + payload + '\n' + receiveTime;
            return HexFormat.of().formatHex(digest.digest(source.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("无法生成MQTT消息幂等键", ex);
        }
    }

    private String trimError(RuntimeException ex) {
        String message = ex.getMessage();
        return message == null ? ex.getClass().getSimpleName() : message.substring(0, Math.min(500, message.length()));
    }
}
