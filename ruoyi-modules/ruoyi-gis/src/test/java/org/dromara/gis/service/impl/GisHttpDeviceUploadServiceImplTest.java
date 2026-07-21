package org.dromara.gis.service.impl;

import org.dromara.gis.service.http.GisHttpDeviceUploadContext;
import org.dromara.gis.service.http.IGisHttpDeviceUploadAdapter;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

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
        GisHttpDeviceUploadServiceImpl service = new GisHttpDeviceUploadServiceImpl(List.of(adapter));

        Map<String, Object> ack = service.handleUpload("""
            {"deviceCode":"GEN-001","serial":7}
            """);

        assertThat(ack).containsEntry("ST", "GEN-001").containsEntry("MARK", 1).containsEntry("SERIAL", 7);
        assertThat(adapter.handled).isTrue();
        assertThat(adapter.received.valueAsText("deviceCode")).isEqualTo("GEN-001");
        assertThat(adapter.received.valueAsText("DEVICECODE")).isEqualTo("GEN-001");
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
}
