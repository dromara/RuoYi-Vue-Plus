package org.dromara.gis.mqtt.service;

import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.GisMqttMessageLog;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mqtt.adapter.GisMqttAdapterRegistry;
import org.dromara.gis.mqtt.adapter.GenericJsonMqttProtocolAdapter;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.mqtt.observability.GisMqttMetrics;
import org.dromara.gis.control.state.GisDeviceStateConfirmationService;
import org.dromara.gis.mqtt.service.impl.GisMqttTelemetryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * MQTT监测消息处理服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@ExtendWith(MockitoExtension.class)
class GisMqttTelemetryServiceImplTest {
    @Mock private GisMonitorDeviceMapper monitorDeviceMapper;
    @Mock private IGisMqttMessageLogService messageLogService;
    @Mock private GisDeviceRawDataMapper rawDataMapper;
    @Mock private IGisMonitorDataWriteService monitorDataWriteService;
    @Mock private GisDeviceMetricConfigCacheService metricConfigCacheService;
    @Mock private GisDeviceStateConfirmationService stateConfirmationService;

    private GisMqttTelemetryServiceImpl service;
    private final GisMqttDeviceContext context = new GisMqttDeviceContext(
        "dev-001", "TELEMETRY", "GENERIC_JSON", "factory/dev-001/telemetry");

    @BeforeEach
    void setUp() {
        service = new GisMqttTelemetryServiceImpl(
            new GisMqttAdapterRegistry(List.of(new GenericJsonMqttProtocolAdapter(JsonMapper.builder().build()))),
            monitorDeviceMapper, messageLogService, rawDataMapper, monitorDataWriteService,
            new GisMqttMetrics(), metricConfigCacheService, null, stateConfirmationService);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(10L);
        device.setDeviceCode("dev-001");
        device.setProtocolType("MQTT");
        device.setDeviceBrand("TEST");
        device.setDeviceModel("MODEL");
        device.setAccessConfigId(20L);
        lenient().when(monitorDeviceMapper.selectByDeviceCode("dev-001")).thenReturn(device);
        GisDeviceMetricConfigVo pressure = new GisDeviceMetricConfigVo();
        pressure.setMetricConfigId(30L);
        pressure.setMetricCode("pressure");
        pressure.setMetricName("压力");
        pressure.setSourceField("/data/pressure");
        pressure.setUnit("kPa");
        lenient().when(metricConfigCacheService.selectEnabledByDeviceBrandModel(any()))
            .thenReturn(GisCacheListValue.of(List.of(pressure)));
        lenient().when(messageLogService.save(any(GisMqttMessageLog.class))).thenAnswer(invocation -> invocation.getArgument(0));
        lenient().doNothing().when(messageLogService).updateStatus(any(GisMqttMessageLog.class));
        lenient().when(rawDataMapper.insert(any(GisDeviceRawData.class))).thenAnswer(invocation -> {
            invocation.<GisDeviceRawData>getArgument(0).setRawDataId(100L);
            return 1;
        });
    }

    @Test
    void successLogsRawMessageAndWritesStandardMetricOnce() {
        service.handle(context, "{\"messageId\":\"m-1\",\"collectTime\":\"2026-08-18T20:00:00\",\"data\":{\"pressure\":12.5}}");

        verify(monitorDataWriteService).write(any());
        verify(messageLogService).save(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log -> "m-1".equals(log.getMessageId())));
        verify(messageLogService).updateStatus(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log -> "SUCCESS".equals(log.getProcessStatus())));
        verify(rawDataMapper).insert(org.mockito.ArgumentMatchers.<GisDeviceRawData>argThat(raw -> "SUCCESS".equals(raw.getParseStatus())
            && Long.valueOf(20L).equals(raw.getAccessConfigId())));
    }

    @Test
    void successfulTelemetryTriggersStateConfirmation() {
        service.handle(context, "{\"messageId\":\"m-1\",\"collectTime\":\"2026-08-18T20:00:00\",\"data\":{\"pressure\":12.5}}");

        verify(stateConfirmationService).confirm(eq(10L),
            argThat(metrics -> "12.5".equals(metrics.get("pressure"))), any(LocalDateTime.class));
    }

    @Test
    void parseFailureDoesNotTriggerStateConfirmation() {
        service.handle(context, "{bad");

        verify(stateConfirmationService, never()).confirm(any(), any(), any());
    }

    @Test
    void invalidJsonLogsFailedAndDoesNotWriteMonitorData() {
        service.handle(context, "{bad");

        verify(monitorDataWriteService, never()).write(any());
        verify(messageLogService).updateStatus(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log -> "FAILED".equals(log.getProcessStatus())
            && log.getErrorMessage() != null && !log.getErrorMessage().isBlank()));
        verify(rawDataMapper).insert(org.mockito.ArgumentMatchers.<GisDeviceRawData>argThat(raw -> "FAILED".equals(raw.getParseStatus())
            && raw.getErrorMessage() != null && !raw.getErrorMessage().isBlank()
            && "{bad".equals(raw.getRawContent())));
    }

    @Test
    void unknownDeviceLogsFailedAndDoesNotWriteMonitorData() {
        when(monitorDeviceMapper.selectByDeviceCode("dev-001")).thenReturn(null);

        service.handle(context, "{\"messageId\":\"m-2\",\"data\":{\"pressure\":1}}");

        verify(monitorDataWriteService, never()).write(any());
        verify(messageLogService).updateStatus(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log -> "FAILED".equals(log.getProcessStatus())));
        verify(rawDataMapper).insert(org.mockito.ArgumentMatchers.<GisDeviceRawData>argThat(raw -> raw.getDeviceId() == null
            && "FAILED".equals(raw.getParseStatus())
            && raw.getErrorMessage() != null && raw.getErrorMessage().contains("设备不存在")));
    }

    @Test
    void unknownAdapterLogsFailedAndDoesNotWriteMonitorData() {
        GisMqttDeviceContext unknown = new GisMqttDeviceContext(
            "dev-001", "TELEMETRY", "UNKNOWN", context.topic());

        service.handle(unknown, "{\"messageId\":\"m-3\",\"data\":{\"pressure\":1}}");

        verify(monitorDataWriteService, never()).write(any());
        verify(messageLogService).updateStatus(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log -> "FAILED".equals(log.getProcessStatus())));
    }

    @Test
    void duplicateMessageDoesNotWriteAgain() {
        doThrow(new org.springframework.dao.DuplicateKeyException("duplicate"))
            .when(messageLogService).save(any(GisMqttMessageLog.class));

        service.handle(context, "{\"messageId\":\"m-4\",\"data\":{\"pressure\":1}}");

        verify(monitorDataWriteService, never()).write(any());
    }

    @Test
    void missingMetricMappingLogsFailedAndDoesNotWriteMonitorData() {
        when(metricConfigCacheService.selectEnabledByDeviceBrandModel(any()))
            .thenReturn(GisCacheListValue.of(List.of()));
        service.handle(context, "{\"messageId\":\"m-5\",\"data\":{\"pressure\":1}}");

        verify(monitorDataWriteService, never()).write(any());
        verify(messageLogService).updateStatus(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log ->
            "FAILED".equals(log.getProcessStatus()) && log.getErrorMessage() != null));
    }

    @Test
    void monitorDataWriteFailureUpdatesRawRecordToFailed() {
        doThrow(new IllegalStateException("监测数据写入失败"))
            .when(monitorDataWriteService).write(any());

        service.handle(context,
            "{\"messageId\":\"m-6\",\"collectTime\":\"2026-08-18T20:00:00\",\"data\":{\"pressure\":12.5}}");

        verify(rawDataMapper).updateById(org.mockito.ArgumentMatchers.<GisDeviceRawData>argThat(raw -> Long.valueOf(100L).equals(raw.getRawDataId())
            && "FAILED".equals(raw.getParseStatus())
            && "监测数据写入失败".equals(raw.getErrorMessage())));
        verify(messageLogService).updateStatus(argThat(log -> "FAILED".equals(log.getProcessStatus())
            && "监测数据写入失败".equals(log.getErrorMessage())));
    }
}
