package org.dromara.gis.service.support;

import org.dromara.gis.constant.GisWaterQualityWarningConstants;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.param.GisWaterQualitySampleDetail;
import org.dromara.gis.domain.param.GisWaterQualitySamplePoint;
import org.dromara.gis.domain.param.GisWaterQualityThresholdResult;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.dromara.gis.enums.GisWaterQualitySampleExcludeReasonEnum;
import org.dromara.gis.enums.GisWaterQualityThresholdStatusEnum;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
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
 * <p><b>「有效样本」的口径</b>：通过有效性检查且不低于剔除下界的样本，即 COD 的
 * {@code 0.1 < x < 499} 与电导率的 {@code x >= 100}。剔除下界由
 * {@link GisWaterQualityAlgorithmParams#thresholdExcludeLowerBound(String)} 提供——
 * 这是本变更相对原实现收紧的部分（电导率低于 100 不再参与）。贴底值与超量程值仍然
 * <b>不</b>进入统计。</p>
 *
 * <p><b>样本明细</b>：本类同时产出窗口内每个候选采样点的处置明细
 * （{@link GisWaterQualitySampleDetail}），{@code participable=true} 表示该点进入 T2 统计样本集。
 * 明细随 {@link GisWaterQualityThresholdResult} 返回，由调用方落库，使「本次阈值用了哪些样本」
 * 可事后追溯。</p>
 *
 * <p><b>小数位口径</b>：派生链上的每一步输出都按
 * {@link GisWaterQualityWarningConstants#THRESHOLD_VALUE_SCALE} 位小数取整，且后继步骤
 * 使用取整后的值（如 {@code U_normal} 由取整后的 {@code U_mode} 与容差相加得到）。</p>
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
        List<Candidate> candidates = new ArrayList<>();
        if (values != null) {
            for (Double value : values) {
                candidates.add(new Candidate(null, value));
            }
        }
        return calculateInternal(metricCode, candidates, params);
    }

    /**
     * 按指标与带采样时刻的采样点派生阈值，并产出样本明细。
     *
     * <p>与 {@link #calculate(String, Collection, GisWaterQualityAlgorithmParams)} 使用同一套算法，
     * 差别只在入参携带采样时刻，使明细可落库、可回溯。</p>
     *
     * @param metricCode 指标编码，只支持 COD 与 CONDUCTIVITY
     * @param samples 候选采样点，调用方无需预先排序或过滤
     * @param params 算法口径参数
     * @return 派生结果；指标不受支持时返回null
     */
    public static GisWaterQualityThresholdResult calculateWithSamples(
        String metricCode, List<GisWaterQualitySamplePoint> samples, GisWaterQualityAlgorithmParams params) {
        List<Candidate> candidates = new ArrayList<>();
        if (samples != null) {
            for (GisWaterQualitySamplePoint sample : samples) {
                if (sample != null) {
                    candidates.add(new Candidate(sample.collectTime(), sample.value()));
                }
            }
        }
        return calculateInternal(metricCode, candidates, params);
    }

    /**
     * 统一计算入口。
     *
     * @param metricCode 指标编码
     * @param candidates 候选样本
     * @param params 算法口径参数
     * @return 派生结果；指标不受支持时返回null
     */
    private static GisWaterQualityThresholdResult calculateInternal(String metricCode, List<Candidate> candidates,
                                                                    GisWaterQualityAlgorithmParams params) {
        GisWaterQualityMetricEnum metric = GisWaterQualityMetricEnum.of(metricCode);
        if (metric == null) {
            return null;
        }
        // 第一道剔除：无效值、超量程、贴底、低于剔除下界
        List<Double> valid = new ArrayList<>();
        List<GisWaterQualitySampleExcludeReasonEnum> stageOneReasons = new ArrayList<>(candidates.size());
        for (Candidate candidate : candidates) {
            GisWaterQualitySampleExcludeReasonEnum reason =
                GisWaterQualityThresholdExclusionSupport.stageOneReason(metricCode, candidate.value(), params);
            stageOneReasons.add(reason);
            if (reason == null) {
                valid.add(candidate.value());
            }
        }
        valid.sort(Double::compareTo);

        if (valid.size() < params.minThresholdSampleCount()) {
            return GisWaterQualityThresholdResult.insufficient(metricCode, valid.size(),
                details(candidates, stageOneReasons, metric, null, params));
        }
        GisWaterQualityStatSupport.ModeWindow mode = GisWaterQualityStatSupport
            .modeWindow(valid, params.modeWindowRatio());
        if (mode == null) {
            return GisWaterQualityThresholdResult.insufficient(metricCode, valid.size(),
                details(candidates, stageOneReasons, metric, null, params));
        }
        // 取整后的众数区间：窗口宽度 W 由页面可见的两个边界直接相减得到
        double lowerMode = round(mode.lower());
        double upperMode = round(mode.upper());
        double window = upperMode - lowerMode;
        double tolerance = round(Math.max(params.toleranceFloor(metricCode), params.toleranceRatio() * window));
        double upperNormal = round(upperMode + tolerance);
        double upperAbnormal = round(params.abnormalUpperMultiplier() * upperNormal);
        ThresholdContext context = new ThresholdContext(lowerMode, upperMode, upperAbnormal);

        List<Double> thresholdSamples = thresholdSamples(metric, valid, lowerMode, upperMode, upperAbnormal, params);
        if (thresholdSamples.size() < params.minThresholdSampleCount()) {
            return GisWaterQualityThresholdResult.insufficient(metricCode, valid.size(),
                details(candidates, stageOneReasons, metric, context, params));
        }
        double median = round(GisWaterQualityStatSupport.median(thresholdSamples));
        // MAD 相对取整后的中位数计算，σ 又由取整后的 MAD 换算，同为「可用页面上的数复算」
        double mad = round(GisWaterQualityStatSupport.medianAbsoluteDeviation(thresholdSamples, median));
        double sigma = round(GisWaterQualityStatSupport.sigmaFromMad(mad, params.madToSigma()));
        double medianPlusSigma = round(median + params.sigmaMultiplier() * sigma);
        Double p95 = metric == GisWaterQualityMetricEnum.CONDUCTIVITY
            ? round(GisWaterQualityStatSupport.quantile(thresholdSamples, 0.95D))
            : null;
        double t2 = metric == GisWaterQualityMetricEnum.COD
            ? medianPlusSigma
            : Math.min(p95, Math.min(medianPlusSigma, upperNormal));

        List<GisWaterQualitySampleDetail> details = details(candidates, stageOneReasons, metric, context, params);
        // 用取整后的 T2 做物理范围校验：保证「状态正常」的记录里不会出现越界的 T2
        if (metric == GisWaterQualityMetricEnum.COD && !withinCodPhysicalRange(t2, metricCode, params)) {
            return GisWaterQualityThresholdResult.outOfRange(metricCode, valid.size(),
                thresholdSamples.size(), t2, details);
        }
        return GisWaterQualityThresholdResult.builder()
            .metricCode(metricCode)
            .status(GisWaterQualityThresholdStatusEnum.OK)
            .sampleCount(valid.size())
            .thresholdSampleCount(thresholdSamples.size())
            .sampleDetails(details)
            .lowerMode(lowerMode)
            .upperMode(upperMode)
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
     * 构造候选样本明细。
     *
     * <p>{@code context} 为空表示计算尚未推进到众数区间（样本不足），此时本轮无法判定
     * 谁进入 T2 样本集，通过第一道剔除的样本统一标记为「本次未产出阈值」。</p>
     *
     * @param candidates 候选样本
     * @param stageOneReasons 与候选样本一一对应的第一道剔除原因
     * @param metric 指标
     * @param context 众数区间与异常上界上下文，可为null
     * @param params 算法口径参数
     * @return 明细列表
     */
    private static List<GisWaterQualitySampleDetail> details(
        List<Candidate> candidates, List<GisWaterQualitySampleExcludeReasonEnum> stageOneReasons,
        GisWaterQualityMetricEnum metric, ThresholdContext context, GisWaterQualityAlgorithmParams params) {
        List<GisWaterQualitySampleDetail> details = new ArrayList<>(candidates.size());
        for (int i = 0; i < candidates.size(); i++) {
            Candidate candidate = candidates.get(i);
            GisWaterQualitySampleExcludeReasonEnum reason = stageOneReasons.get(i);
            if (reason != null) {
                details.add(GisWaterQualitySampleDetail.excluded(candidate.sampleTime(), candidate.value(), reason));
                continue;
            }
            if (context == null) {
                details.add(GisWaterQualitySampleDetail.excluded(candidate.sampleTime(), candidate.value(),
                    GisWaterQualitySampleExcludeReasonEnum.NO_THRESHOLD_PRODUCED));
                continue;
            }
            GisWaterQualitySampleExcludeReasonEnum thresholdReason =
                GisWaterQualityThresholdExclusionSupport.thresholdExcludeReason(metric, candidate.value(),
                    context.lowerMode(), context.upperMode(), context.upperAbnormal(), params);
            if (thresholdReason != null) {
                details.add(GisWaterQualitySampleDetail.excluded(candidate.sampleTime(), candidate.value(), thresholdReason));
            } else {
                details.add(GisWaterQualitySampleDetail.included(candidate.sampleTime(), candidate.value()));
            }
        }
        return details;
    }

    /**
     * 把派生值取整到核查口径的小数位。
     *
     * <p>用 {@link BigDecimal#valueOf(double)} 而非 {@code new BigDecimal(double)}：
     * 后者会带入二进制浮点的长尾（{@code 0.1 → 0.1000000000000000055511151231257827}），
     * 取整结果会与「按十进制看」的直觉不一致。四舍五入，不做银行家舍入。</p>
     *
     * @param value 原始值
     * @return 取整后的值
     */
    private static double round(double value) {
        return roundToThresholdScale(value);
    }

    /**
     * 按核查口径把阈值类数值取整到 {@link GisWaterQualityWarningConstants#THRESHOLD_VALUE_SCALE} 位小数。
     *
     * <p>对外暴露给「按设备+指标回填阈值」等消费方，保证核查页之外的展示口径与派生器一致：
     * 同一个 T2 无论出现在阈值核查页还是历史数据接口，小数位都相同。</p>
     *
     * @param value 原始值
     * @return 取整后的值
     */
    public static double roundToThresholdScale(double value) {
        return BigDecimal.valueOf(value)
            .setScale(GisWaterQualityWarningConstants.THRESHOLD_VALUE_SCALE, RoundingMode.HALF_UP)
            .doubleValue();
    }

    /**
     * 取进入 T2 计算的样本。
     *
     * <p>COD 剔除异常上界以上的数据；电导率限定在众数区间内。
     * 边界一律用取整后的值，与核查页上展示的口径一致。</p>
     *
     * @param metric 指标
     * @param sorted 升序的有效样本
     * @param lowerMode 取整后的众数区间下界
     * @param upperMode 取整后的众数区间上界
     * @param upperAbnormal 取整后的异常上界
     * @param params 算法口径参数
     * @return 升序的阈值样本
     */
    private static List<Double> thresholdSamples(GisWaterQualityMetricEnum metric, List<Double> sorted,
                                                 double lowerMode, double upperMode,
                                                 double upperAbnormal,
                                                 GisWaterQualityAlgorithmParams params) {
        List<Double> samples = new ArrayList<>();
        for (Double value : sorted) {
            if (metric == GisWaterQualityMetricEnum.COD) {
                if (value > params.bottomUpper(metric.getCode()) && value <= upperAbnormal) {
                    samples.add(value);
                }
            } else if (value >= lowerMode && value <= upperMode) {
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

    /**
     * 候选样本（采样时刻可空）。
     *
     * @param sampleTime 采样时刻
     * @param value 采样值
     */
    private record Candidate(LocalDateTime sampleTime, Double value) {
    }

    /**
     * 众数区间与异常上界上下文。
     *
     * @param lowerMode 众数区间下界
     * @param upperMode 众数区间上界
     * @param upperAbnormal 异常上界
     */
    private record ThresholdContext(double lowerMode, double upperMode, double upperAbnormal) {
    }
}
