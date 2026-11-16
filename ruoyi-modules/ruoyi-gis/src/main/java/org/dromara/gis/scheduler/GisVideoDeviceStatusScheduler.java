package org.dromara.gis.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.service.IGisVideoDeviceStatusService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * GIS视频设备在线状态定时刷新任务。
 *
 * <p>每 10 分钟扫描一次：查星流通道列表，列表非空且存在在线通道的设备标记为在线，
 * 否则标记为离线。与按采集时间刷新的健康状态任务分开，两者互不覆盖。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "gis.video-device-status-scheduler", name = "enabled",
    havingValue = "true", matchIfMissing = true)
public class GisVideoDeviceStatusScheduler {

    /**
     * 视频设备在线状态服务。
     */
    private final IGisVideoDeviceStatusService videoDeviceStatusService;

    /**
     * 定时按星流通道刷新视频设备在线状态。
     */
    @Scheduled(
        fixedDelayString = "${gis.video-device-status-scheduler.fixed-delay:600000}",
        initialDelayString = "${gis.video-device-status-scheduler.initial-delay:60000}"
    )
    public void refreshVideoDeviceHealthStatus() {
        int changedCount = videoDeviceStatusService.refreshOnlineStatus();
        if (changedCount > 0) {
            log.info("定时刷新视频设备在线状态，状态变化设备数量：{}", changedCount);
        }
    }
}
