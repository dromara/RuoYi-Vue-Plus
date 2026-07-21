package org.dromara.gis.service.impl;

import org.dromara.gis.domain.GisDeviceRawData;
import org.dromara.gis.mapper.GisDeviceRawDataMapper;
import org.dromara.gis.service.http.GisHttpDeviceUploadContext;
import org.dromara.gis.service.http.IGisHttpDeviceUploadAdapter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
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
