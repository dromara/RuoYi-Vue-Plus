package org.dromara.gis.mqtt.status;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.enums.GisDeviceHealthStatusEnum;
import org.dromara.gis.service.IGisMonitorDeviceService;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MQTT连接和遗嘱事件设备状态消费者。
 *
 * @author Liu Hao
 */
@Component
@RequiredArgsConstructor
public class GisMqttDeviceStatusConsumer {

    private static final String SOURCE = "MQTT";
    private final IGisMonitorDeviceService deviceService;

    /**
     * 处理设备连接事件。
     *
     * @param deviceCode 设备编号
     * @param eventTime 事件时间
     */
    public void onConnect(String deviceCode, LocalDateTime eventTime) {
        deviceService.updateHealthStatusFromExternalEvent(deviceCode,
            GisDeviceHealthStatusEnum.ONLINE.getCode(), eventTime, SOURCE);
    }

    /**
     * 处理设备遗嘱离线事件。
     *
     * @param deviceCode 设备编号
     * @param eventTime 事件时间
     */
    public void onLastWill(String deviceCode, LocalDateTime eventTime) {
        deviceService.updateHealthStatusFromExternalEvent(deviceCode,
            GisDeviceHealthStatusEnum.OFFLINE.getCode(), eventTime, SOURCE);
    }

    /**
     * 处理EMQX连接状态事件。
     *
     * @param event 状态事件
     */
    public void onEvent(StatusEvent event) {
        if (event == null) {
            return;
        }
        if ("client.connected".equalsIgnoreCase(event.event())) {
            onConnect(event.username(), event.eventTime());
        } else if ("client.disconnected".equalsIgnoreCase(event.event())) {
            onLastWill(event.username(), event.eventTime());
        }
    }

    /**
     * EMQX设备状态事件。
     *
     * @param event EMQX事件名称
     * @param username 设备编号
     * @param eventTime 事件发生时间
     */
    public record StatusEvent(String event, String username, LocalDateTime eventTime) { }
}
