package org.dromara.gis.mqtt.command;

import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mqtt.adapter.FboxJsonMqttProtocolAdapter;
import org.dromara.gis.mqtt.adapter.GisMqttAdapterRegistry;
import org.dromara.gis.mqtt.model.GisMqttCommandMessage;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.json.JsonMapper;
import org.dromara.gis.mqtt.config.GisMqttProperties;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * FBOX MQTT控制指令工厂测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisFboxMqttCommandFactoryTest {
    private final GisMqttProperties properties = new GisMqttProperties();
    private final GisFboxMqttCommandFactory factory = new GisFboxMqttCommandFactory(
        new GisMqttAdapterRegistry(List.of(new FboxJsonMqttProtocolAdapter(JsonMapper.builder().build(), properties))));

    @ParameterizedTest
    @CsvSource({
        "PUMP_STATION,START,remote_open", "PUMP_STATION,STOP,remote_stop",
        "GATE,OPEN,remote_ascent", "GATE,STOP,remote_stop", "GATE,CLOSE,remote_descent"
    })
    void mapsSystemCommandToFboxField(String deviceType, String commandType, String field) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN1787116630");
        device.setDeviceType(deviceType);
        GisMqttCommandMessage result = factory.create(device, commandType, "m-1");
        assertThat(result.topic()).isEqualTo("device/SN1787116630/server");
        assertThat(result.payload()).contains("\"" + field + "\":1", "\"flexem_message_id\":\"m-1\"");
    }

    @Test
    void rejectsUnsupportedDeviceType() {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceCode("SN1787123482");
        device.setDeviceType("ELECTRIC_CABINET");
        assertThatThrownBy(() -> factory.create(device, "START", "m-1"))
            .isInstanceOf(org.dromara.common.core.exception.ServiceException.class);
    }
}
