package org.dromara.gis.control.adapter;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * GIS设备控制适配器注册表测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDeviceControlAdapterRegistryTest {

    @Test
    void resolvesAdapterByOpaqueCodeAndPreservesActionParams() {
        CapturingAdapter adapter = new CapturingAdapter("HTTP_CUSTOM");
        GisDeviceControlAdapterRegistry registry = new GisDeviceControlAdapterRegistry(List.of(adapter));
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(1L);
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("CUSTOM_ACTION");
        action.setAdapterCode("HTTP_CUSTOM");
        action.setRequestTemplate("{\"value\":\"{{value}}\"}");

        GisDeviceControlRequest request = registry.prepare("HTTP_CUSTOM", device, action, "{\"value\":7}", "c-1");

        assertThat(request.actionCode()).isEqualTo("CUSTOM_ACTION");
        assertThat(request.actionParams()).isEqualTo("{\"value\":7}");
        assertThat(adapter.lastRequest).isSameAs(request);
    }

    @Test
    void rejectsUnknownAdapterCode() {
        GisDeviceControlAdapterRegistry registry = new GisDeviceControlAdapterRegistry(List.of());

        assertThatThrownBy(() -> registry.prepare("HJ212_CUSTOM", new GisMonitorDeviceVo(),
            new GisDeviceControlActionVo(), "{}", "c-1"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("控制适配器未注册");
    }

    @Test
    void rejectsDuplicateAdapterCode() {
        assertThatThrownBy(() -> new GisDeviceControlAdapterRegistry(List.of(
            new CapturingAdapter("DUP"), new CapturingAdapter("DUP"))))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("控制适配器编码重复");
    }

    private static final class CapturingAdapter implements IGisDeviceControlAdapter {
        private final String code;
        private GisDeviceControlRequest lastRequest;

        private CapturingAdapter(String code) {
            this.code = code;
        }

        @Override
        public String code() {
            return code;
        }

        @Override
        public GisDeviceControlRequest prepare(GisDeviceControlRequest request) {
            lastRequest = request;
            return request;
        }

        @Override
        public GisDeviceControlResult send(GisDeviceControlRequest request) {
            return GisDeviceControlResult.accepted(request.correlationId());
        }
    }
}
