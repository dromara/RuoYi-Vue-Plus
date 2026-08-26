package org.dromara.gis.control.adapter;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisDeviceControlAdapterVo;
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

    @Test
    void listsAdapterMetadataInRegistrationOrder() {
        NamedAdapter fbox = new NamedAdapter("FBOX_JSON", "FBOX JSON控制适配器", "FBOX设备控制");
        NamedAdapter http = new NamedAdapter("HTTP_CUSTOM", "HTTP自定义适配器", "HTTP设备控制");
        GisDeviceControlAdapterRegistry registry = new GisDeviceControlAdapterRegistry(List.of(fbox, http));

        List<GisDeviceControlAdapterVo> adapters = registry.list();

        assertThat(adapters).extracting(GisDeviceControlAdapterVo::getCode)
            .containsExactly("FBOX_JSON", "HTTP_CUSTOM");
        assertThat(adapters).extracting(GisDeviceControlAdapterVo::getName)
            .containsExactly("FBOX JSON控制适配器", "HTTP自定义适配器");
        assertThat(adapters).extracting(GisDeviceControlAdapterVo::getRemark)
            .containsExactly("FBOX设备控制", "HTTP设备控制");
    }

    @Test
    void filtersAdaptersByNameOrCodeCaseInsensitively() {
        GisDeviceControlAdapterRegistry registry = new GisDeviceControlAdapterRegistry(List.of(
            new NamedAdapter("FBOX_JSON", "FBOX JSON控制适配器", "FBOX设备控制"),
            new NamedAdapter("GENERIC_JSON", "通用JSON适配器", "自定义JSON设备")));

        List<GisDeviceControlAdapterVo> byName = registry.list("fbox", null);
        List<GisDeviceControlAdapterVo> byCode = registry.list(null, "generic");
        List<GisDeviceControlAdapterVo> emptyResult = registry.list("不存在", null);
        List<GisDeviceControlAdapterVo> fullMatch = registry.list("json", "json");

        assertThat(byName).extracting(GisDeviceControlAdapterVo::getCode).containsExactly("FBOX_JSON");
        assertThat(byCode).extracting(GisDeviceControlAdapterVo::getCode).containsExactly("GENERIC_JSON");
        assertThat(emptyResult).isEmpty();
        assertThat(fullMatch).extracting(GisDeviceControlAdapterVo::getCode)
            .containsExactly("FBOX_JSON", "GENERIC_JSON");
    }

    private static final class NamedAdapter extends CapturingAdapter {
        private final String name;
        private final String remark;

        private NamedAdapter(String code, String name, String remark) {
            super(code);
            this.name = name;
            this.remark = remark;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public String remark() {
            return remark;
        }
    }

    private static class CapturingAdapter implements IGisDeviceControlAdapter {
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
