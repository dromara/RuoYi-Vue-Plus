package org.dromara.gis.mqtt.status;

import org.dromara.gis.service.IGisMonitorDeviceService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;

import java.time.LocalDateTime;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * MQTT设备状态事件消费者测试。
 *
 * @author Liu Hao
 */
@Tag("dev")
class GisMqttDeviceStatusConsumerTest {

    private final IGisMonitorDeviceService deviceService = mock(IGisMonitorDeviceService.class);
    private final GisMqttDeviceStatusConsumer consumer = new GisMqttDeviceStatusConsumer(deviceService);

    @Test
    void mapsConnectAndLastWillToOnlineAndOfflineWithMqttSource() {
        LocalDateTime connectedAt = LocalDateTime.of(2026, 8, 19, 10, 0);
        LocalDateTime disconnectedAt = connectedAt.plusSeconds(5);

        consumer.onConnect("dev-01", connectedAt);
        consumer.onLastWill("dev-01", disconnectedAt);

        verify(deviceService).updateHealthStatusFromExternalEvent("dev-01", "ONLINE", connectedAt, "MQTT");
        verify(deviceService).updateHealthStatusFromExternalEvent("dev-01", "OFFLINE", disconnectedAt, "MQTT");
    }
}
