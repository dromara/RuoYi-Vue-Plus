package org.dromara.gis.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.pull.GisDevicePullExecutor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * GIS设备主动拉取定时任务。
 *
 * <p>调度器只负责「扫描到期任务」，真正的采集间隔由每个任务的
 * {@code collect_interval} 决定。因此扫描频率高于采集频率是安全的：
 * 每轮扫描都会推进 {@code next_collect_time}，多轮扫描不会重复抓取。</p>
 *
 * <p>默认**关闭**（{@code matchIfMissing} 未设置为 true），与既有被动通道
 * （{@code gis.mqtt.enabled} / {@code gis.hj212.enabled}）的写法保持一致：
 * 需要显式配置才生效，避免种子数据刚导入就开始对县级政务平台发起轮询。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "gis.device-pull-scheduler", name = "enabled", havingValue = "true")
public class GisDevicePullScheduler {

    /**
     * 主动拉取执行器。
     */
    private final GisDevicePullExecutor pullExecutor;

    /**
     * 扫描并执行到期的主动拉取任务。
     */
    @Scheduled(
        fixedDelayString = "${gis.device-pull-scheduler.fixed-delay:30000}",
        initialDelayString = "${gis.device-pull-scheduler.initial-delay:30000}"
    )
    public void pullDueTasks() {
        int processed = pullExecutor.executeDueTasks();
        if (processed > 0) {
            log.info("【污染源在线监测平台】主动拉取轮次完成，处理采集任务 {} 个", processed);
        }
    }
}
