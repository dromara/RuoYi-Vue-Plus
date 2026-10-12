package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.dromara.gis.enums.GisWaterQualitySampleExcludeReasonEnum;

/**
 * 阈值统计的样本剔除判定。
 *
 * <p>分两道：</p>
 * <ol>
 *   <li><b>有效性剔除</b>（{@link #stageOneReason}）：无效值、超量程、贴底，以及低于
 *       {@link GisWaterQualityAlgorithmParams#thresholdExcludeLowerBound(String)}
 *       的异常低值（COD 低于 0.1、电导率低于 100）。</li>
 *   <li><b>阈值样本剔除</b>（{@link #thresholdExcludeReason}）：COD 超出异常上界、
 *       电导率落在众数区间之外。</li>
 * </ol>
 *
 * <p><b>注意</b>：本类的口径只作用于阈值计算，<b>不</b>替代
 * {@link GisWaterQualityValiditySupport}——后者同时服务预警评估链路，
 * 两者的「有效」含义不同，不能互相复用。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityThresholdExclusionSupport {

    private GisWaterQualityThresholdExclusionSupport() {
    }

    /**
     * 判断候选样本是否因有效性原因被剔除。
     *
     * <p>判定顺序：无效值 → 超量程 → 贴底 → 低于剔除下界。贴底判定先于剔除下界，
     * 使常见贴底值（COD 0、电导率 0）在明细里显示为「贴底」而非泛化的「低于剔除下界」。</p>
     *
     * @param metricCode 指标编码
     * @param value 采样值
     * @param params 算法口径参数
     * @return 剔除原因；样本有效时返回null
     */
    public static GisWaterQualitySampleExcludeReasonEnum stageOneReason(String metricCode, Double value,
                                                                        GisWaterQualityAlgorithmParams params) {
        GisWaterQualityMetricEnum metric = GisWaterQualityMetricEnum.of(metricCode);
        if (metric == null || value == null) {
            return GisWaterQualitySampleExcludeReasonEnum.INVALID;
        }
        if (value < 0D) {
            return GisWaterQualitySampleExcludeReasonEnum.INVALID;
        }
        if (metric == GisWaterQualityMetricEnum.COD && value >= params.overRange(metricCode)) {
            return GisWaterQualitySampleExcludeReasonEnum.OVER_RANGE;
        }
        if (metric == GisWaterQualityMetricEnum.COD && value <= params.bottomUpper(metricCode)) {
            return GisWaterQualitySampleExcludeReasonEnum.BOTTOM;
        }
        if (metric == GisWaterQualityMetricEnum.CONDUCTIVITY && value == params.bottomValue(metricCode)) {
            return GisWaterQualitySampleExcludeReasonEnum.BOTTOM;
        }
        if (value < params.thresholdExcludeLowerBound(metricCode)) {
            return GisWaterQualitySampleExcludeReasonEnum.BELOW_EXCLUDE_LOWER_BOUND;
        }
        return null;
    }

    /**
     * 判断有效样本是否未进入 T2 计算样本集。
     *
     * @param metric 指标
     * @param value 采样值
     * @param lowerMode 取整后的众数区间下界
     * @param upperMode 取整后的众数区间上界
     * @param upperAbnormal 取整后的异常上界
     * @param params 算法口径参数
     * @return 未进入 T2 样本集的原因；进入时返回null
     */
    public static GisWaterQualitySampleExcludeReasonEnum thresholdExcludeReason(
        GisWaterQualityMetricEnum metric, double value, double lowerMode, double upperMode,
        double upperAbnormal, GisWaterQualityAlgorithmParams params) {
        if (metric == GisWaterQualityMetricEnum.COD) {
            return value > params.bottomUpper(metric.getCode()) && value <= upperAbnormal
                ? null : GisWaterQualitySampleExcludeReasonEnum.ABOVE_ABNORMAL_UPPER;
        }
        return value >= lowerMode && value <= upperMode
            ? null : GisWaterQualitySampleExcludeReasonEnum.OUT_OF_MODE_WINDOW;
    }
}
