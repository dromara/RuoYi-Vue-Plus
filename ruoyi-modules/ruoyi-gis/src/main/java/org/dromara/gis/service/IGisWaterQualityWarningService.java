package org.dromara.gis.service;

import java.time.LocalDateTime;

/**
 * 水质报警规则评估Service接口。
 *
 * @author Liu Hao
 */
public interface IGisWaterQualityWarningService {

    /**
     * 执行一轮增量评估。
     *
     * <p>只处理上次评估游标之后的采样点，且<b>跳过当前序列的最后一个点</b>——
     * 尖峰判据需要 {@code x_{t+1}}，最后一个点还没有后继点，留到下一轮它成为中间点时再判。
     * 因此本方法可以被重复调用而不会重复报警。</p>
     *
     * @param now 当前时刻，为空时取系统时间
     * @return 本轮评估的 (设备, 指标) 组合数
     */
    int evaluateOnce(LocalDateTime now);
}
