package org.dromara.gis.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.service.IGisWaterQualityWarningService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 水质报警规则定时评估任务。
 *
 * <p>用定时增量扫描而不是「写时触发」：尖峰判据需要 {@code x_{t+1}}、水位异常需要同一时刻的另一个指标、
 * 设备异常需要最近 8 点，这三件事在数据写入的瞬间都不成立。</p>
 *
 * <p>默认 5 分钟一轮，远高于业务对水质报警的时效要求（采样间隔本身是 10 分钟）。</p>
 *
 * <p>开关默认关闭：{@code gis.water-quality-warning.evaluation-enabled}。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "gis.water-quality-warning", name = "evaluation-enabled",
    havingValue = "true")
public class GisWaterQualityWarningScheduler {

    private final IGisWaterQualityWarningService warningService;

    /**
     * 定时增量评估。
     */
    @Scheduled(
        fixedDelayString = "${gis.water-quality-warning.scan-interval:300000}",
        initialDelayString = "${gis.water-quality-warning.scan-initial-delay:60000}"
    )
    public void evaluate() {
        try {
            int evaluated = warningService.evaluateOnce(LocalDateTime.now());
            if (evaluated > 0) {
                log.debug("水质报警规则评估完成，本轮评估组合数：{}", evaluated);
            }
        } catch (Exception e) {
            // 定时任务不能把异常抛给调度线程，否则后续轮次会被一并取消
            log.error("水质报警规则评估失败", e);
        }
    }
}
