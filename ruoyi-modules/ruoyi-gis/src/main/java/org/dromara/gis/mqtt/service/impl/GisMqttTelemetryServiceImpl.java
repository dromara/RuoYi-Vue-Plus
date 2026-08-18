package org.dromara.gis.mqtt.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.GisMqttMessageLog;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.enums.GisMonitorDataSourceTypeEnum;
import org.dromara.gis.enums.GisRawDataParseStatusEnum;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisMqttMessageLogMapper;
import org.dromara.gis.mqtt.adapter.GisMqttAdapterRegistry;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.mqtt.model.GisMqttTelemetryMessage;
import org.dromara.gis.mqtt.service.IGisMqttTelemetryService;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/** MQTT监测消息标准化处理。 */
@Service
@RequiredArgsConstructor
public class GisMqttTelemetryServiceImpl implements IGisMqttTelemetryService {
    private final GisMqttAdapterRegistry adapterRegistry;
    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final GisMqttMessageLogMapper messageLogMapper;
    private final GisDeviceRawDataMapper rawDataMapper;
    private final IGisMonitorDataWriteService monitorDataWriteService;

    /**
     * 保存入站消息并将解析后的指标写入统一监测数据链路。
     *
     * @param context Topic解析出的设备上下文
     * @param payload 原始MQTT报文
     * @param metricPaths 指标编码到JSON路径的映射
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handle(GisMqttDeviceContext context, String payload, Map<String, String> metricPaths) {
        if (context == null || payload == null) {
            throw new ServiceException("MQTT消息不能为空");
        }
        GisMonitorDeviceVo device = monitorDeviceMapper.selectByDeviceCode(context.deviceCode());
        String messageId = UUID.nameUUIDFromBytes((context.topic() + "\n" + payload).getBytes(StandardCharsets.UTF_8)).toString();
        GisMqttMessageLog duplicate = messageLogMapper.selectOne(Wrappers.lambdaQuery(GisMqttMessageLog.class)
            .eq(GisMqttMessageLog::getDeviceId, device == null ? null : device.getDeviceId())
            .eq(GisMqttMessageLog::getMessageId, messageId)
            .last("limit 1"));
        if (duplicate != null) {
            return;
        }
        GisMqttMessageLog log = new GisMqttMessageLog();
        log.setMessageLogId(System.nanoTime());
        log.setDeviceId(device == null ? null : device.getDeviceId());
        log.setMessageId(messageId);
        log.setTopic(context.topic());
        log.setMessageType(context.messageType());
        log.setPayload(payload);
        log.setPayloadSize(payload.getBytes(StandardCharsets.UTF_8).length);
        log.setReceiveTime(LocalDateTime.now());
        try {
            messageLogMapper.insert(log);
        } catch (DuplicateKeyException ex) {
            return;
        }
        try {
            if (device == null) {
                throw new ServiceException("MQTT设备不存在: " + context.deviceCode());
            }
            GisMqttTelemetryMessage telemetry = adapterRegistry.getRequired(context.adapterCode())
                .parseTelemetry(context, payload, metricPaths == null ? Map.of() : metricPaths);
            GisDeviceRawData raw = new GisDeviceRawData();
            raw.setRawDataId(System.nanoTime());
            raw.setDeviceId(device.getDeviceId());
            raw.setProtocolType(GisMonitorDataSourceTypeEnum.MQTT.getCode());
            raw.setRawContent(payload);
            raw.setReceiveTime(log.getReceiveTime());
            raw.setParseStatus(GisRawDataParseStatusEnum.SUCCESS.getCode());
            rawDataMapper.insert(raw);
            for (Map.Entry<String, String> entry : telemetry.metrics().entrySet()) {
                GisMonitorDataWriteBo write = new GisMonitorDataWriteBo();
                write.setDeviceId(device.getDeviceId());
                write.setMetricCode(entry.getKey());
                write.setMetricValue(entry.getValue());
                write.setCollectTime(telemetry.collectTime());
                write.setSourceType(GisMonitorDataSourceTypeEnum.MQTT.getCode());
                write.setRawDataId(raw.getRawDataId());
                write.setRawContent(payload);
                monitorDataWriteService.write(write);
            }
            log.setProcessStatus(GisRawDataParseStatusEnum.SUCCESS.getCode());
        } catch (RuntimeException ex) {
            log.setProcessStatus(GisRawDataParseStatusEnum.FAILED.getCode());
            log.setErrorMessage(trimError(ex));
            throw ex;
        } finally {
            messageLogMapper.updateById(log);
        }
    }

    /**
     * 截断异常信息，避免错误字段超过数据库长度限制。
     *
     * @param ex 处理异常
     * @return 最大500字符的错误描述
     */
    private String trimError(RuntimeException ex) {
        String message = ex.getMessage();
        return message == null ? ex.getClass().getSimpleName() : message.substring(0, Math.min(500, message.length()));
    }
}
