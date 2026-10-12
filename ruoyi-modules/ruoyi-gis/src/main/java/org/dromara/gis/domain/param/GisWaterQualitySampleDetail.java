package org.dromara.gis.domain.param;

import org.dromara.gis.enums.GisWaterQualitySampleExcludeReasonEnum;

import java.time.LocalDateTime;

/**
 * 阈值计算的单个候选样本明细。
 *
 * <p>记录取样窗口内每个候选采样点在本次计算中的处置：
 * {@code participable=true} 表示该点真正参与 T2 阈值统计；否则
 * {@link #excludeReason} 给出未参与的原因。该记录是「按阈值追溯有效样本」
 * 这条需求的最小数据单元，由 {@link GisWaterQualityThresholdResult} 携带。</p>
 *
 * @param sampleTime 采样时刻；按数值集合直接计算时可为null
 * @param value 采样值；无法解析时为null
 * @param participable 是否参与 T2 阈值统计
 * @param excludeReason 未参与原因；参与时为null
 * @author Liu Hao
 */
public record GisWaterQualitySampleDetail(
    LocalDateTime sampleTime,
    Double value,
    boolean participable,
    GisWaterQualitySampleExcludeReasonEnum excludeReason
) {

    /**
     * 构造参与计算的明细。
     *
     * @param sampleTime 采样时刻
     * @param value 采样值
     * @return 明细
     */
    public static GisWaterQualitySampleDetail included(LocalDateTime sampleTime, Double value) {
        return new GisWaterQualitySampleDetail(sampleTime, value, true, null);
    }

    /**
     * 构造被剔除的明细。
     *
     * @param sampleTime 采样时刻
     * @param value 采样值
     * @param reason 剔除原因
     * @return 明细
     */
    public static GisWaterQualitySampleDetail excluded(LocalDateTime sampleTime, Double value,
                                                        GisWaterQualitySampleExcludeReasonEnum reason) {
        return new GisWaterQualitySampleDetail(sampleTime, value, false, reason);
    }
}
