package org.dromara.gis.domain.param;

import lombok.Builder;
import lombok.Value;
import org.dromara.gis.enums.GisWaterQualityThresholdStatusEnum;

import java.util.List;

/**
 * 水质阈值派生结果。
 *
 * <p>同时承载「供判定使用的输出」与「供运维核查的中间量」。中间量刻意不丢：
 * 阈值算出来不对时，只有看到众数区间、容差、样本数才能定位是数据问题还是算法问题。</p>
 *
 * @author Liu Hao
 */
@Value
@Builder
public class GisWaterQualityThresholdResult {

    /** 指标编码。 */
    String metricCode;

    /** 派生状态。 */
    GisWaterQualityThresholdStatusEnum status;

    /** 进入统计的有效样本数（已剔除贴底与超量程）。 */
    int sampleCount;

    /** 进入 T2 计算的样本数。 */
    int thresholdSampleCount;

    /**
     * 本次计算的候选样本明细。
     *
     * <p>含窗口内全部候选点：参与计算的与被剔除的都在内，被剔除的带原因。
     * 计算被判定为「样本不足」「超出物理范围」时同样携带，保证失败也能被核查。</p>
     */
    @Builder.Default
    List<GisWaterQualitySampleDetail> sampleDetails = List.of();

    /** 85% 众数区间下界 L_mode。 */
    Double lowerMode;

    /** 85% 众数区间上界 U_mode。 */
    Double upperMode;

    /** 容差 ε。 */
    Double epsilon;

    /** 日常上界 U_normal。 */
    Double upperNormal;

    /** 异常上界 U_abnormal。 */
    Double upperAbnormal;

    /** 阈值样本中位数。 */
    Double medianValue;

    /** 阈值样本中位数绝对偏差。 */
    Double madValue;

    /** 由 MAD 换算的标准差 σ。 */
    Double sigmaValue;

    /** 阈值样本 P95（仅电导率使用）。 */
    Double p95Value;

    /** 二级阈值 T2。 */
    Double t2;

    /** 备注，说明未产出的原因。 */
    String remark;

    /**
     * 判断本次派生是否产出了可用于报警判定的阈值。
     *
     * @return true 表示可用
     */
    public boolean usable() {
        return status != null && status.usable() && t2 != null;
    }

    /**
     * 构造「样本不足」结果。
     *
     * @param metricCode 指标编码
     * @param sampleCount 有效样本数
     * @return 结果
     */
    public static GisWaterQualityThresholdResult insufficient(String metricCode, int sampleCount) {
        return insufficient(metricCode, sampleCount, List.of());
    }

    /**
     * 构造「样本不足」结果，并携带候选样本明细。
     *
     * @param metricCode 指标编码
     * @param sampleCount 有效样本数
     * @param sampleDetails 候选样本明细
     * @return 结果
     */
    public static GisWaterQualityThresholdResult insufficient(String metricCode, int sampleCount,
                                                              List<GisWaterQualitySampleDetail> sampleDetails) {
        return GisWaterQualityThresholdResult.builder()
            .metricCode(metricCode)
            .status(GisWaterQualityThresholdStatusEnum.INSUFFICIENT)
            .sampleCount(sampleCount)
            .sampleDetails(sampleDetails == null ? List.of() : sampleDetails)
            .remark("有效样本数 " + sampleCount + " 低于支撑统计量所需的最小样本数")
            .build();
    }

    /**
     * 构造「超出物理范围」结果。
     *
     * @param metricCode 指标编码
     * @param sampleCount 有效样本数
     * @param thresholdSampleCount 阈值样本数
     * @param t2 计算出的越界阈值
     * @return 结果
     */
    public static GisWaterQualityThresholdResult outOfRange(String metricCode, int sampleCount,
                                                             int thresholdSampleCount, Double t2) {
        return outOfRange(metricCode, sampleCount, thresholdSampleCount, t2, List.of());
    }

    /**
     * 构造「超出物理范围」结果，并携带候选样本明细。
     *
     * @param metricCode 指标编码
     * @param sampleCount 有效样本数
     * @param thresholdSampleCount 阈值样本数
     * @param t2 计算出的越界阈值
     * @param sampleDetails 候选样本明细
     * @return 结果
     */
    public static GisWaterQualityThresholdResult outOfRange(String metricCode, int sampleCount,
                                                             int thresholdSampleCount, Double t2,
                                                             List<GisWaterQualitySampleDetail> sampleDetails) {
        return GisWaterQualityThresholdResult.builder()
            .metricCode(metricCode)
            .status(GisWaterQualityThresholdStatusEnum.OUT_OF_RANGE)
            .sampleCount(sampleCount)
            .thresholdSampleCount(thresholdSampleCount)
            .sampleDetails(sampleDetails == null ? List.of() : sampleDetails)
            .t2(t2)
            .remark("计算出的 T2=" + t2 + " 未落在 COD 的物理范围 (0.1, 499) 内")
            .build();
    }
}
