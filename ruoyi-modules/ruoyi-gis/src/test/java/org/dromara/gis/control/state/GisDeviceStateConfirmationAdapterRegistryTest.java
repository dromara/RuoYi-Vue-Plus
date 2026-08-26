package org.dromara.gis.control.state;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisStateConfirmationAdapterVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * GIS设备状态确认适配器注册表测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDeviceStateConfirmationAdapterRegistryTest {

    @Test
    void getRequiredResolvesRegisteredAdapterAndRejectsUnknown() {
        GisDeviceStateConfirmationAdapterRegistry registry =
            new GisDeviceStateConfirmationAdapterRegistry(List.of(new NamedAdapter("FBOX_STATE_CONFIRM")));

        assertThat(registry.getRequired("FBOX_STATE_CONFIRM").code()).isEqualTo("FBOX_STATE_CONFIRM");
        assertThatThrownBy(() -> registry.getRequired("UNKNOWN"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("状态确认适配器未注册");
    }

    @Test
    void rejectsDuplicateAdapterCode() {
        assertThatThrownBy(() -> new GisDeviceStateConfirmationAdapterRegistry(List.of(
            new NamedAdapter("DUP"), new NamedAdapter("DUP"))))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("状态确认适配器编码重复");
    }

    @Test
    void listsAdapterMetadataInRegistrationOrderAndFilters() {
        GisDeviceStateConfirmationAdapterRegistry registry = new GisDeviceStateConfirmationAdapterRegistry(List.of(
            new NamedAdapter("FBOX_STATE_CONFIRM", "FBOX状态确认适配器", "FBOX标准指标确认"),
            new NamedAdapter("CUSTOM_STATE", "自定义状态确认", "自定义指标确认")));

        List<GisStateConfirmationAdapterVo> adapters = registry.list();
        assertThat(adapters).extracting(GisStateConfirmationAdapterVo::getCode)
            .containsExactly("FBOX_STATE_CONFIRM", "CUSTOM_STATE");

        assertThat(registry.list("fbox", null)).extracting(GisStateConfirmationAdapterVo::getCode)
            .containsExactly("FBOX_STATE_CONFIRM");
        assertThat(registry.list(null, "custom")).extracting(GisStateConfirmationAdapterVo::getCode)
            .containsExactly("CUSTOM_STATE");
        assertThat(registry.list("不存在", null)).isEmpty();
    }

    private static final class NamedAdapter implements IGisDeviceStateConfirmationAdapter {
        private final String code;
        private final String name;
        private final String remark;

        private NamedAdapter(String code) {
            this(code, code, "");
        }

        private NamedAdapter(String code, String name, String remark) {
            this.code = code;
            this.name = name;
            this.remark = remark;
        }

        @Override
        public String code() {
            return code;
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public String remark() {
            return remark;
        }

        @Override
        public GisStateConfirmationResult confirm(GisStateConfirmationContext context) {
            return GisStateConfirmationResult.pending("未实现");
        }
    }
}
