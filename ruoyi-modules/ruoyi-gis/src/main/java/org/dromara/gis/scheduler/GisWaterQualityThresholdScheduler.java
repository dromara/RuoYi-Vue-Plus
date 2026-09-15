package org.dromara.gis.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.service.IGisWaterQualityThresholdService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 水质自适应阈值定时重算任务。
 *
 * <p>按 30 天周期从滚动窗口重算阈值。任务本身可以高频运行——是否真的重算由
 * {@code gis_water_quality_threshold.next_calc_time} 决定，因此「30 天内保持固定」的约束
 * 不依赖扫描频率。</p>
 *
 * <p>开关默认关闭：{@code gis.water-quality-warning.threshold-refresh-enabled}。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "gis.water-quality-warning", name = "threshold-refresh-enabled",
    havingValue = "true")
public class GisWaterQualityThresholdScheduler {

    private final IGisWaterQualityThresholdService thresholdService;

    /** 单轮最多重算的组合数。 */
    @Value("${gis.water-quality-warning.threshold-refresh-batch-size:200}")
    private int batchSize;

    /**
     * 定时重算到期的阈值。
     */
    @Scheduled(
        fixedDelayString = "${gis.water-quality-warning.threshold-refresh-fixed-delay:86400000}",
        initialDelayString = "${gis.water-quality-warning.threshold-refresh-initial-delay:60000}"
    )
    public void refreshThresholds() {
        try {
            int refreshed = thresholdService.refreshDueThresholds(LocalDateTime.now(), batchSize);
            if (refreshed > 0) {
                log.info("水质自适应阈值重算完成，本轮重算组合数：{}", refreshed);
            }
        } catch (Exception e) {
            // 定时任务不能把异常抛给调度线程，否则后续轮次会被一并取消
            log.error("水质自适应阈值重算失败", e);
        }
    }
}
