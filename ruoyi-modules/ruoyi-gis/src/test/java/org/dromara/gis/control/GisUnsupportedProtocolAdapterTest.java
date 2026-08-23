package org.dromara.gis.control;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.control.adapter.GisDeviceControlAdapterRegistry;
import org.dromara.gis.control.adapter.IGisDeviceControlAdapter;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * GIS未实现协议适配器边界测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisUnsupportedProtocolAdapterTest {

    @Test
    void unknownHttpAdapterMustFailClosedInsteadOfFallingBackToMqtt() {
        GisDeviceControlAdapterRegistry registry = new GisDeviceControlAdapterRegistry(List.of());
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(1L);
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("CUSTOM_HTTP_ACTION");
        action.setAdapterCode("HTTP_JSON");

        assertThatThrownBy(() -> registry.prepare("HTTP_JSON", device, action, "{}", "corr-1"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("控制适配器未注册");
    }

    @Test
    void unknownHj212AdapterMustFailClosedInsteadOfFallingBackToMqtt() {
        GisDeviceControlAdapterRegistry registry = new GisDeviceControlAdapterRegistry(List.of());
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(1L);
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode("CUSTOM_HJ212_ACTION");
        action.setAdapterCode("HJ212_CONTROL");

        assertThatThrownBy(() -> registry.prepare("HJ212_CONTROL", device, action, "{}", "corr-2"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("控制适配器未注册");
    }
}
