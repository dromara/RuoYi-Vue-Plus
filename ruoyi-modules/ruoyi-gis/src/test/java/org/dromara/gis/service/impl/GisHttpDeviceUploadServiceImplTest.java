package org.dromara.gis.service.impl;

import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.http.GisHttpDeviceUploadContext;
import org.dromara.gis.service.http.IGisHttpDeviceUploadAdapter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * HTTP设备上传门面服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHttpDeviceUploadServiceImplTest {

    /**
     * 匹配到适配器时委托适配器处理并返回适配器ACK。
     */
    @Test
    void handleUploadDelegatesToFirstSupportedAdapter() {
        FakeAdapter adapter = new FakeAdapter();
        GisDeviceRawDataMapper rawDataMapper = mock(GisDeviceRawDataMapper.class);
        GisHttpDeviceUploadServiceImpl service = new GisHttpDeviceUploadServiceImpl(List.of(adapter), rawDataMapper, accessConfigResolver());

        Map<String, Object> ack = service.handleUpload("""
            {"deviceCode":"GEN-001","serial":7}
            """);

        assertThat(ack).containsEntry("ST", "GEN-001").containsEntry("MARK", 1).containsEntry("SERIAL", 7);
        assertThat(adapter.handled).isTrue();
        assertThat(adapter.received.valueAsText("deviceCode")).isEqualTo("GEN-001");
        assertThat(adapter.received.valueAsText("DEVICECODE")).isEqualTo("GEN-001");
    }

    /**
     * JSON解析失败时记录失败原始数据并返回ACK。
     */
    @Test
    void handleUploadRecordsFailedRawWhenJsonParseFails() {
        GisDeviceRawDataMapper rawDataMapper = mock(GisDeviceRawDataMapper.class);
        GisHttpDeviceUploadServiceImpl service = new GisHttpDeviceUploadServiceImpl(List.of(), rawDataMapper, accessConfigResolver());

        Map<String, Object> ack = service.handleUpload("{\"ST\":\"0032006009\",\"SERIAL\":0721141819}");

        assertThat(ack).containsEntry("MARK", 1).containsEntry("ST", null).containsEntry("SERIAL", null);
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "HTTP".equals(raw.getProtocolType())
                && "FAILED".equals(raw.getParseStatus())
                && Long.valueOf(300L).equals(raw.getAccessConfigId())
                && raw.getRawContent().contains("0032006009")
                && raw.getErrorMessage().contains("JSON解析失败")
        ));
    }

    /**
     * 无适配器支持时记录失败原始数据并返回ACK。
     */
    @Test
    void handleUploadRecordsFailedRawWhenNoAdapterSupportsPayload() {
        GisDeviceRawDataMapper rawDataMapper = mock(GisDeviceRawDataMapper.class);
        GisHttpDeviceUploadServiceImpl service = new GisHttpDeviceUploadServiceImpl(List.of(), rawDataMapper, accessConfigResolver());

        Map<String, Object> ack = service.handleUpload("""
            {"ST":"0032006009","SERIAL":9}
            """);

        assertThat(ack).containsEntry("MARK", 1).containsEntry("ST", "0032006009").containsEntry("SERIAL", 9);
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "HTTP".equals(raw.getProtocolType())
                && "FAILED".equals(raw.getParseStatus())
                && Long.valueOf(300L).equals(raw.getAccessConfigId())
                && raw.getErrorMessage().contains("未匹配到HTTP设备上传适配器")
        ));
    }

    /**
     * 适配器未预期异常时记录失败原始数据并返回ACK。
     */
    @Test
    void handleUploadRecordsFailedRawWhenAdapterThrowsRuntimeException() {
        GisDeviceRawDataMapper rawDataMapper = mock(GisDeviceRawDataMapper.class);
        GisHttpDeviceUploadServiceImpl service = new GisHttpDeviceUploadServiceImpl(
            List.of(new ThrowingAdapter()),
            rawDataMapper,
            accessConfigResolver()
        );

        Map<String, Object> ack = service.handleUpload("""
            {"ST":"0032006009","SERIAL":10}
            """);

        assertThat(ack).containsEntry("MARK", 1).containsEntry("ST", "0032006009").containsEntry("SERIAL", 10);
        verify(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>argThat(raw ->
            "HTTP".equals(raw.getProtocolType())
                && "FAILED".equals(raw.getParseStatus())
                && Long.valueOf(300L).equals(raw.getAccessConfigId())
                && raw.getErrorMessage().contains("HTTP设备上传适配器处理异常")
        ));
    }

    /**
     * 模拟不同HTTP设备真实JSON上报并验证嵌套字段路径统一为标准指标编码。
     */
    @Test
    void handleUploadSimulatesDifferentDevicesAndNestedSourceFieldPath() {
        GisMonitorDeviceMapper monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
        GisDeviceMetricConfigMapper metricConfigMapper = mock(GisDeviceMetricConfigMapper.class);
        GisDeviceRawDataMapper rawDataMapper = mock(GisDeviceRawDataMapper.class);
        IGisMonitorDataWriteService monitorDataWriteService = mock(IGisMonitorDataWriteService.class);
        GisHttpDeviceAccessConfigResolver accessConfigResolver = accessConfigResolver();
        GisGenericHttpJsonUploadAdapter adapter = new GisGenericHttpJsonUploadAdapter(
            monitorDeviceMapper,
            new GisDeviceMetricConfigCacheService(metricConfigMapper),
            rawDataMapper,
            monitorDataWriteService,
            accessConfigResolver
        );
        GisHttpDeviceUploadServiceImpl service = new GisHttpDeviceUploadServiceImpl(
            List.of(adapter),
            rawDataMapper,
            accessConfigResolver
        );
        AtomicLong rawId = new AtomicLong(500L);
        doAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(rawId.getAndIncrement());
            return 1;
        }).when(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>any());
        when(monitorDeviceMapper.selectByDeviceCode("A-FLAT-001"))
            .thenReturn(device(21L, "A-FLAT-001", "A品牌", "A-100"));
        when(monitorDeviceMapper.selectByDeviceCode("B-NESTED-001"))
            .thenReturn(device(22L, "B-NESTED-001", "B品牌", "B-100"));
        when(monitorDeviceMapper.selectByDeviceCode("0032006009"))
            .thenReturn(device(23L, "0032006009", "SCJ", "RTU01"));
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(
            ArgumentMatchers.any(GisMonitorDeviceVo.class)
        )).thenAnswer(invocation -> {
            GisMonitorDeviceVo device = invocation.getArgument(0);
            return switch (device.getDeviceCode()) {
                case "A-FLAT-001" -> List.of(metric("VT", "电压", "VT", "V", "A品牌"));
                case "B-NESTED-001" -> List.of(metric("VT", "电压", "DATA.A", "V", "B品牌"));
                case "0032006009" -> List.of(
                    metric("FLOW", "总瞬时流量", "Q", "m3/s", "SCJ"),
                    metric("PH", "pH", "PH", null, "SCJ")
                );
                default -> List.of();
            };
        });
        when(monitorDataWriteService.write(ArgumentMatchers.any())).thenReturn(new GisMonitorDataHistoryVo());

        Map<String, Object> flatAck = service.handleUpload("""
            {"ST":"A-FLAT-001","TT":"2026-07-21 13:00:00","VT":11.8,"SERIAL":101}
            """);
        Map<String, Object> nestedAck = service.handleUpload("""
            {"ST":"B-NESTED-001","TT":"2026-07-21 13:05:00","data":{"a":12.4},"SERIAL":102}
            """);
        Map<String, Object> waterQualityAck = service.handleUpload("""
            {"ST":"0032006009","TT":"2026-07-21 13:10:00","Q":2.345,"PH":7.08,"SERIAL":103}
            """);

        assertThat(flatAck).containsEntry("ST", "A-FLAT-001").containsEntry("MARK", 1).containsEntry("SERIAL", 101);
        assertThat(nestedAck).containsEntry("ST", "B-NESTED-001").containsEntry("MARK", 1).containsEntry("SERIAL", 102);
        assertThat(waterQualityAck).containsEntry("ST", "0032006009").containsEntry("MARK", 1).containsEntry("SERIAL", 103);
        ArgumentCaptor<GisMonitorDataWriteBo> writeCaptor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(monitorDataWriteService, org.mockito.Mockito.times(4)).write(writeCaptor.capture());
        assertThat(writeCaptor.getAllValues()).extracting(GisMonitorDataWriteBo::getDeviceId)
            .containsExactly(21L, 22L, 23L, 23L);
        assertThat(writeCaptor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricCode)
            .containsExactly("VT", "VT", "FLOW", "PH");
        assertThat(writeCaptor.getAllValues()).extracting(GisMonitorDataWriteBo::getMetricValue)
            .containsExactly("11.8", "12.4", "2.345", "7.08");
        assertThat(writeCaptor.getAllValues()).extracting(GisMonitorDataWriteBo::getRawDataId)
            .containsExactly(500L, 501L, 502L, 502L);
        assertThat(writeCaptor.getAllValues()).extracting(GisMonitorDataWriteBo::getCollectTime)
            .containsExactly(
                LocalDateTime.parse("2026-07-21T13:00:00"),
                LocalDateTime.parse("2026-07-21T13:05:00"),
                LocalDateTime.parse("2026-07-21T13:10:00"),
                LocalDateTime.parse("2026-07-21T13:10:00")
            );
    }

    /**
     * HTTP上报将指标写入统一监测写入服务，供后续预警评估使用。
     */
    @Test
    void handleUploadPassesMetricWriteToUnifiedServiceForWarningEvaluation() {
        GisMonitorDeviceMapper monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
        GisDeviceMetricConfigMapper metricConfigMapper = mock(GisDeviceMetricConfigMapper.class);
        GisDeviceRawDataMapper rawDataMapper = mock(GisDeviceRawDataMapper.class);
        IGisMonitorDataWriteService monitorDataWriteService = mock(IGisMonitorDataWriteService.class);
        GisHttpDeviceAccessConfigResolver accessConfigResolver = accessConfigResolver();
        GisGenericHttpJsonUploadAdapter adapter = new GisGenericHttpJsonUploadAdapter(
            monitorDeviceMapper,
            new GisDeviceMetricConfigCacheService(metricConfigMapper),
            rawDataMapper,
            monitorDataWriteService,
            accessConfigResolver
        );
        GisHttpDeviceUploadServiceImpl service = new GisHttpDeviceUploadServiceImpl(
            List.of(adapter),
            rawDataMapper,
            accessConfigResolver
        );
        doAnswer(invocation -> {
            GisDeviceRawData raw = invocation.getArgument(0);
            raw.setRawDataId(9001L);
            return 1;
        }).when(rawDataMapper).insert(ArgumentMatchers.<GisDeviceRawData>any());
        when(monitorDeviceMapper.selectByDeviceCode("GIS-SIM-A-001"))
            .thenReturn(device(10L, "GIS-SIM-A-001", "A品牌", "A-100"));
        GisDeviceMetricConfigVo metric = metric("FLOW", "瞬时流量", "Q", "m3/h", "A品牌");
        metric.setMetricConfigId(6001L);
        when(metricConfigMapper.selectEnabledByDeviceBrandModel(
            ArgumentMatchers.any(GisMonitorDeviceVo.class)
        )).thenReturn(List.of(metric));
        when(monitorDataWriteService.write(ArgumentMatchers.any())).thenReturn(new GisMonitorDataHistoryVo());

        Map<String, Object> ack = service.handleUpload("""
            {"ST":"GIS-SIM-A-001","TT":"2026-07-22 10:00:00","Q":15,"SERIAL":2201}
            """);

        assertThat(ack).containsEntry("ST", "GIS-SIM-A-001").containsEntry("MARK", 1).containsEntry("SERIAL", 2201);
        verify(monitorDataWriteService).write(ArgumentMatchers.<GisMonitorDataWriteBo>argThat(bo ->
            Long.valueOf(10L).equals(bo.getDeviceId())
                && Long.valueOf(6001L).equals(bo.getMetricConfigId())
                && Long.valueOf(9001L).equals(bo.getRawDataId())
                && "FLOW".equals(bo.getMetricCode())
                && "15".equals(bo.getMetricValue())
                && LocalDateTime.of(2026, 7, 22, 10, 0).equals(bo.getCollectTime())
        ));
    }

    /**
     * 构造接入配置解析器。
     *
     * @return 接入配置解析器
     */
    private GisHttpDeviceAccessConfigResolver accessConfigResolver() {
        GisHttpDeviceAccessConfigResolver resolver = mock(GisHttpDeviceAccessConfigResolver.class);
        when(resolver.resolveId("HTTP_GENERIC_JSON")).thenReturn(300L);
        return resolver;
    }

    /**
     * 构造监测设备。
     *
     * @param deviceId 设备ID
     * @param deviceCode 设备编码
     * @param deviceBrand 设备品牌
     * @param deviceModel 设备型号
     * @return 监测设备
     */
    private GisMonitorDeviceVo device(Long deviceId, String deviceCode, String deviceBrand, String deviceModel) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(deviceId);
        device.setDeviceCode(deviceCode);
        device.setDeviceType("WATER_QUALITY");
        device.setDeviceBrand(deviceBrand);
        device.setDeviceModel(deviceModel);
        device.setProtocolType("HTTP");
        device.setStatus("0");
        return device;
    }

    /**
     * 构造指标配置。
     *
     * @param metricCode 指标编码
     * @param metricName 指标名称
     * @param sourceField 来源字段或路径
     * @param unit 单位
     * @param deviceBrand 设备品牌
     * @return 指标配置
     */
    private GisDeviceMetricConfigVo metric(String metricCode, String metricName, String sourceField, String unit, String deviceBrand) {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricCode(metricCode);
        metric.setMetricName(metricName);
        metric.setSourceField(sourceField);
        metric.setUnit(unit);
        metric.setDeviceBrand(deviceBrand);
        return metric;
    }

    /**
     * 测试适配器。
     */
    private static class FakeAdapter implements IGisHttpDeviceUploadAdapter {

        /**
         * 是否已处理。
         */
        private boolean handled;

        /**
         * 收到的上下文。
         */
        private GisHttpDeviceUploadContext received;

        @Override
        public boolean supports(GisHttpDeviceUploadContext context) {
            return context.valueAsText("DEVICECODE") != null;
        }

        @Override
        public Map<String, Object> handle(GisHttpDeviceUploadContext context) {
            handled = true;
            received = context;
            Map<String, Object> ack = new LinkedHashMap<>();
            ack.put("ST", context.valueAsText("DEVICECODE"));
            ack.put("TM", "2026-07-21 12:00:00");
            ack.put("MARK", 1);
            ack.put("SERIAL", context.payload().get("SERIAL"));
            return ack;
        }
    }

    /**
     * 抛出异常的测试适配器。
     */
    private static class ThrowingAdapter implements IGisHttpDeviceUploadAdapter {

        @Override
        public boolean supports(GisHttpDeviceUploadContext context) {
            return true;
        }

        @Override
        public Map<String, Object> handle(GisHttpDeviceUploadContext context) {
            throw new IllegalStateException("boom");
        }
    }
}
