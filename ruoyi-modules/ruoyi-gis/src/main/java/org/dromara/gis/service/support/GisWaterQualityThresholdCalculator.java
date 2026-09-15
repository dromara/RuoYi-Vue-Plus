package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.param.GisWaterQualityThresholdResult;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.dromara.gis.enums.GisWaterQualityThresholdStatusEnum;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 水质指标的自适应阈值派生器。
 *
 * <p>实现《水质报警规则》§3 的核心计算公式。两步走：</p>
 *
 * <ol>
 *   <li><b>众数区间与两级上界</b>：在「有效样本」上取众数区间得到 {@code L_mode} / {@code U_mode}，
 *       以窗口宽度导出容差 {@code ε = max(容差下限, 容差比例 × W)}、日常上界 {@code U_normal = U_mode + ε}
 *       与异常上界 {@code U_abnormal = 倍数 × U_normal}。</li>
 *   <li><b>二级阈值 T2</b>：COD 在 {@code 贴底上界 < x <= U_abnormal} 的样本上取
 *       {@code median + σ倍数 × k × MAD}；电导率在 {@code L_mode <= x <= U_mode} 的样本上取
 *       {@code P95}、{@code median + σ倍数 × k × MAD}、{@code U_normal} 三者中的最小值。</li>
 * </ol>
 *
 * <p><b>「有效样本」的口径</b>（本实现的关键判断）：指通过有效值检查、可参与判定的样本，
 * 即 COD 的 {@code 贴底上界 < x < 量程上界} 与电导率的 {@code x > 贴底取值}。
 * 贴底值与超量程值都<b>不</b>进入统计——dev 库 COD 有约 15% 的点贴底，若把它们计入，
 * {@code L_mode} 会被拉到 0、窗口宽度被撑大，由此导出的日常上界会明显偏高，
 * 等于人为抬高报警门槛。</p>
 *
 * <p>全部口径参数来自 {@link GisWaterQualityAlgorithmParams}（数据库表承载 + 内存缓存），
 * 调参不需要改代码、不需要重启。本类无状态、无外部依赖，可直接以样本集合与参数构造测试。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityThresholdCalculator {

    private GisWaterQualityThresholdCalculator() {
    }

    /**
     * 按指标派生阈值。
     *
     * @param metricCode 指标编码，只支持 COD 与 CONDUCTIVITY
     * @param values 候选样本值，调用方传入即可，无需预先排序或过滤
     * @param params 算法口径参数
     * @return 派生结果；指标不受支持时返回null
     */
    public static GisWaterQualityThresholdResult calculate(String metricCode, Collection<Double> values,
                                                           GisWaterQualityAlgorithmParams params) {
        GisWaterQualityMetricEnum metric = GisWaterQualityMetricEnum.of(metricCode);
        if (metric == null) {
            return null;
        }
        List<Double> valid = validSamples(metric, values, params);
        if (valid.size() < params.minThresholdSampleCount()) {
            return GisWaterQualityThresholdResult.insufficient(metricCode, valid.size());
        }
        GisWaterQualityStatSupport.ModeWindow mode = GisWaterQualityStatSupport
            .modeWindow(valid, params.modeWindowRatio());
        if (mode == null) {
            return GisWaterQualityThresholdResult.insufficient(metricCode, valid.size());
        }
        double window = mode.width();
        double tolerance = Math.max(params.toleranceFloor(metricCode), params.toleranceRatio() * window);
        double upperNormal = mode.upper() + tolerance;
        double upperAbnormal = params.abnormalUpperMultiplier() * upperNormal;

        List<Double> thresholdSamples = thresholdSamples(metric, valid, mode, upperAbnormal, params);
        if (thresholdSamples.size() < params.minThresholdSampleCount()) {
            return GisWaterQualityThresholdResult.insufficient(metricCode, valid.size());
        }
        double median = GisWaterQualityStatSupport.median(thresholdSamples);
        double mad = GisWaterQualityStatSupport.medianAbsoluteDeviation(thresholdSamples, median);
        double sigma = GisWaterQualityStatSupport.sigmaFromMad(mad, params.madToSigma());
        double medianPlusSigma = median + params.sigmaMultiplier() * sigma;
        Double p95 = metric == GisWaterQualityMetricEnum.CONDUCTIVITY
            ? GisWaterQualityStatSupport.quantile(thresholdSamples, 0.95D)
            : null;
        double t2 = metric == GisWaterQualityMetricEnum.COD
            ? medianPlusSigma
            : Math.min(p95, Math.min(medianPlusSigma, upperNormal));

        if (metric == GisWaterQualityMetricEnum.COD && !withinCodPhysicalRange(t2, metricCode, params)) {
            return GisWaterQualityThresholdResult.outOfRange(metricCode, valid.size(), thresholdSamples.size(), t2);
        }
        return GisWaterQualityThresholdResult.builder()
            .metricCode(metricCode)
            .status(GisWaterQualityThresholdStatusEnum.OK)
            .sampleCount(valid.size())
            .thresholdSampleCount(thresholdSamples.size())
            .lowerMode(mode.lower())
            .upperMode(mode.upper())
            .epsilon(tolerance)
            .upperNormal(upperNormal)
            .upperAbnormal(upperAbnormal)
            .medianValue(median)
            .madValue(mad)
            .sigmaValue(sigma)
            .p95Value(p95)
            .t2(t2)
            .build();
    }

    /**
     * 取有效样本并升序排列。
     *
     * @param metric 指标
     * @param values 候选样本值
     * @param params 算法口径参数
     * @return 升序的有效样本
     */
    private static List<Double> validSamples(GisWaterQualityMetricEnum metric, Collection<Double> values,
                                             GisWaterQualityAlgorithmParams params) {
        List<Double> sorted = new ArrayList<>();
        if (values == null) {
            return sorted;
        }
        for (Double value : values) {
            if (value != null && GisWaterQualityValiditySupport.isParticipable(metric.getCode(), value, params)) {
                sorted.add(value);
            }
        }
        sorted.sort(Double::compareTo);
        return sorted;
    }

    /**
     * 取进入 T2 计算的样本。
     *
     * <p>COD 剔除异常上界以上的数据；电导率限定在众数区间内。</p>
     *
     * @param metric 指标
     * @param sorted 升序的有效样本
     * @param mode 众数区间
     * @param upperAbnormal 异常上界
     * @param params 算法口径参数
     * @return 升序的阈值样本
     */
    private static List<Double> thresholdSamples(GisWaterQualityMetricEnum metric, List<Double> sorted,
                                                 GisWaterQualityStatSupport.ModeWindow mode,
                                                 double upperAbnormal,
                                                 GisWaterQualityAlgorithmParams params) {
        List<Double> samples = new ArrayList<>();
        for (Double value : sorted) {
            if (metric == GisWaterQualityMetricEnum.COD) {
                if (value > params.bottomUpper(metric.getCode()) && value <= upperAbnormal) {
                    samples.add(value);
                }
            } else if (value >= mode.lower() && value <= mode.upper()) {
                samples.add(value);
            }
        }
        return samples;
    }

    /**
     * 判断 COD 阈值是否落在物理范围内。
     *
     * @param t2 阈值
     * @param metricCode 指标编码
     * @param params 算法口径参数
     * @return true 表示落在物理范围内
     */
    private static boolean withinCodPhysicalRange(double t2, String metricCode,
                                                  GisWaterQualityAlgorithmParams params) {
        return t2 > params.t2LowerBound(metricCode) && t2 < params.t2UpperBound(metricCode);
    }
}
