package org.dromara.gis.mqtt.service;

import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.GisMqttMessageLog;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mqtt.adapter.GisMqttAdapterRegistry;
import org.dromara.gis.mqtt.adapter.GenericJsonMqttProtocolAdapter;
import org.dromara.gis.mqtt.model.GisMqttDeviceContext;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.mqtt.service.impl.GisMqttTelemetryServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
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

    private GisMqttTelemetryServiceImpl service;
    private final GisMqttDeviceContext context = new GisMqttDeviceContext(
        "dev-001", "TELEMETRY", "GENERIC_JSON", "factory/dev-001/telemetry");

    @BeforeEach
    void setUp() {
        service = new GisMqttTelemetryServiceImpl(
            new GisMqttAdapterRegistry(List.of(new GenericJsonMqttProtocolAdapter(JsonMapper.builder().build()))),
            monitorDeviceMapper, messageLogService, rawDataMapper, monitorDataWriteService);
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(10L);
        device.setDeviceCode("dev-001");
        device.setProtocolType("MQTT");
        lenient().when(monitorDeviceMapper.selectByDeviceCode("dev-001")).thenReturn(device);
        lenient().when(messageLogService.save(any(GisMqttMessageLog.class))).thenAnswer(invocation -> invocation.getArgument(0));
        lenient().doNothing().when(messageLogService).updateStatus(any(GisMqttMessageLog.class));
        lenient().when(rawDataMapper.insert(any(GisDeviceRawData.class))).thenAnswer(invocation -> {
            invocation.<GisDeviceRawData>getArgument(0).setRawDataId(100L);
            return 1;
        });
    }

    @Test
    void successLogsRawMessageAndWritesStandardMetricOnce() {
        service.handle(context, "{\"messageId\":\"m-1\",\"collectTime\":\"2026-08-18T20:00:00\",\"data\":{\"pressure\":12.5}}",
            Map.of("pressure", "/data/pressure"));

        verify(monitorDataWriteService).write(any());
        verify(messageLogService).save(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log -> "m-1".equals(log.getMessageId())));
        verify(messageLogService).updateStatus(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log -> "SUCCESS".equals(log.getProcessStatus())));
        verify(rawDataMapper).insert(org.mockito.ArgumentMatchers.<GisDeviceRawData>argThat(raw -> "SUCCESS".equals(raw.getParseStatus())));
    }

    @Test
    void invalidJsonLogsFailedAndDoesNotWriteMonitorData() {
        service.handle(context, "{bad", Map.of("pressure", "/pressure"));

        verify(monitorDataWriteService, never()).write(any());
        verify(messageLogService).updateStatus(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log -> "FAILED".equals(log.getProcessStatus())
            && log.getErrorMessage() != null && !log.getErrorMessage().isBlank()));
    }

    @Test
    void unknownDeviceLogsFailedAndDoesNotWriteMonitorData() {
        when(monitorDeviceMapper.selectByDeviceCode("dev-001")).thenReturn(null);

        service.handle(context, "{\"messageId\":\"m-2\",\"data\":{\"pressure\":1}}",
            Map.of("pressure", "/data/pressure"));

        verify(monitorDataWriteService, never()).write(any());
        verify(messageLogService).updateStatus(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log -> "FAILED".equals(log.getProcessStatus())));
    }

    @Test
    void unknownAdapterLogsFailedAndDoesNotWriteMonitorData() {
        GisMqttDeviceContext unknown = new GisMqttDeviceContext(
            "dev-001", "TELEMETRY", "UNKNOWN", context.topic());

        service.handle(unknown, "{\"messageId\":\"m-3\",\"data\":{\"pressure\":1}}",
            Map.of("pressure", "/data/pressure"));

        verify(monitorDataWriteService, never()).write(any());
        verify(messageLogService).updateStatus(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log -> "FAILED".equals(log.getProcessStatus())));
    }

    @Test
    void duplicateMessageDoesNotWriteAgain() {
        doThrow(new org.springframework.dao.DuplicateKeyException("duplicate"))
            .when(messageLogService).save(any(GisMqttMessageLog.class));

        service.handle(context, "{\"messageId\":\"m-4\",\"data\":{\"pressure\":1}}",
            Map.of("pressure", "/data/pressure"));

        verify(monitorDataWriteService, never()).write(any());
    }

    @Test
    void missingMetricMappingLogsFailedAndDoesNotWriteMonitorData() {
        service.handle(context, "{\"messageId\":\"m-5\",\"data\":{\"pressure\":1}}",
            Map.of("ph", "/data/ph"));

        verify(monitorDataWriteService, never()).write(any());
        verify(messageLogService).updateStatus(org.mockito.ArgumentMatchers.<GisMqttMessageLog>argThat(log ->
            "FAILED".equals(log.getProcessStatus()) && log.getErrorMessage() != null));
    }
}
