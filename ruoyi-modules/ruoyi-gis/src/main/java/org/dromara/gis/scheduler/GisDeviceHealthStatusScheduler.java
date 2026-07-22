package org.dromara.gis.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.service.IGisMonitorDeviceService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * GIS设备健康状态定时刷新任务。
 *
 * @author Liu Hao
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "gis.device-health-scheduler", name = "enabled", havingValue = "true", matchIfMissing = true)
public class GisDeviceHealthStatusScheduler {

    /**
     * 监测设备服务。
     */
    private final IGisMonitorDeviceService monitorDeviceService;

    /**
     * 定时刷新设备在线离线状态。
     */
    @Scheduled(
        fixedDelayString = "${gis.device-health-scheduler.fixed-delay:30000}",
        initialDelayString = "${gis.device-health-scheduler.initial-delay:30000}"
    )
    public void refreshDeviceHealthStatus() {
        int changedCount = monitorDeviceService.refreshAllHealthStatus();
        if (changedCount > 0) {
            log.info("定时刷新设备健康状态，状态变化设备数量：{}", changedCount);
        }
    }
}
