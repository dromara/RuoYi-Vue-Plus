package org.dromara.gis.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceControlActionMapper;
import org.dromara.gis.service.query.GisDeviceControlActionScope;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * GIS设备控制动作解析测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDeviceControlActionResolverTest {

    @Test
    void resolvesDeviceScopeBeforeAccessAndBrandModel() {
        GisDeviceControlActionMapper mapper = mock(GisDeviceControlActionMapper.class);
        GisMonitorDeviceVo device = device(10L, 20L, "FLEXEM", "FBOX_PUMP", "PUMP_STATION");
        GisDeviceControlActionVo access = action("PUMP_START", "MQTT_FBOX", 20);
        access.setAccessConfigId(20L);
        GisDeviceControlActionVo deviceAction = action("PUMP_START", "MQTT_FBOX_DEVICE", 10);
        deviceAction.setDeviceId(10L);
        when(mapper.selectEnabledCandidates(eq("PUMP_START"), any(GisDeviceControlActionScope.class)))
            .thenReturn(List.of(access, deviceAction));

        GisDeviceControlActionVo result = new GisDeviceControlActionResolver(mapper).resolve(device, "PUMP_START");

        assertThat(result.getAdapterCode()).isEqualTo("MQTT_FBOX_DEVICE");
    }

    @Test
    void rejectsUnknownActionInsteadOfFallingBackToMqtt() {
        GisDeviceControlActionMapper mapper = mock(GisDeviceControlActionMapper.class);
        when(mapper.selectEnabledCandidates(eq("UNKNOWN_ACTION"), any(GisDeviceControlActionScope.class)))
            .thenReturn(List.of());

        assertThatThrownBy(() -> new GisDeviceControlActionResolver(mapper)
            .resolve(device(10L, 20L, "FLEXEM", "FBOX_PUMP", "PUMP_STATION"), "UNKNOWN_ACTION"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("控制动作未配置");
    }

    @Test
    void rejectsBlankActionCode() {
        GisDeviceControlActionMapper mapper = mock(GisDeviceControlActionMapper.class);

        assertThatThrownBy(() -> new GisDeviceControlActionResolver(mapper)
            .resolve(device(10L, 20L, "FLEXEM", "FBOX_PUMP", "PUMP_STATION"), " "))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("控制动作编码不能为空");
    }

    private GisMonitorDeviceVo device(Long deviceId, Long accessConfigId, String brand, String model, String type) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(deviceId);
        device.setAccessConfigId(accessConfigId);
        device.setDeviceBrand(brand);
        device.setDeviceModel(model);
        device.setDeviceType(type);
        return device;
    }

    private GisDeviceControlActionVo action(String actionCode, String adapterCode, int priority) {
        GisDeviceControlActionVo action = new GisDeviceControlActionVo();
        action.setActionCode(actionCode);
        action.setAdapterCode(adapterCode);
        action.setPriority(priority);
        action.setStatus("0");
        return action;
    }
}
