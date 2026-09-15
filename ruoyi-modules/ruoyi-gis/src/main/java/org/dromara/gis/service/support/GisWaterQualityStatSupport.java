package org.dromara.gis.service.support;

import org.dromara.gis.constant.GisWaterQualityWarningConstants;

import java.util.ArrayList;
import java.util.List;

/**
 * 水质报警规则的统计工具。
 *
 * <p>全部实现为无状态纯函数，便于逐条单测断言。刻意不引入 Apache Commons Math 等统计依赖，
 * 用 JDK 集合实现——本套规则用到的统计量只有中位数、中位数绝对偏差与分位数。</p>
 *
 * <p>分位数采用<b>最近秩法</b>（不插值）：秩 {@code r = ceil(q * n)}，取升序序列第 {@code r} 个元素。
 * 若甲方要求插值口径（如 Excel 的 {@code PERCENTILE.INC}），只需改 {@link #quantile} 一处。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityStatSupport {

    private GisWaterQualityStatSupport() {
    }

    /**
     * 计算中位数。
     *
     * <p>偶数个样本取中间两个值的算术平均。</p>
     *
     * @param sorted 已按升序排列的样本，不得为空
     * @return 中位数
     */
    public static double median(List<Double> sorted) {
        int n = sorted.size();
        if (n == 0) {
            throw new IllegalArgumentException("中位数计算要求样本非空");
        }
        int middle = n / 2;
        if (n % 2 == 1) {
            return sorted.get(middle);
        }
        return (sorted.get(middle - 1) + sorted.get(middle)) / 2D;
    }

    /**
     * 计算中位数绝对偏差 {@code MAD = median(|x - median|)}。
     *
     * @param sorted 已按升序排列的样本，不得为空
     * @param median 该样本的中位数
     * @return 中位数绝对偏差
     */
    public static double medianAbsoluteDeviation(List<Double> sorted, double median) {
        if (sorted.isEmpty()) {
            throw new IllegalArgumentException("中位数绝对偏差计算要求样本非空");
        }
        List<Double> deviations = new ArrayList<>(sorted.size());
        for (double value : sorted) {
            deviations.add(Math.abs(value - median));
        }
        deviations.sort(Double::compareTo);
        return median(deviations);
    }

    /**
     * 由中位数绝对偏差换算标准差 {@code σ = k × MAD}。
     *
     * @param mad 中位数绝对偏差
     * @param madToSigma MAD 到标准差的一致性系数（默认 1.4826）
     * @return 换算后的标准差
     */
    public static double sigmaFromMad(double mad, double madToSigma) {
        return madToSigma * mad;
    }

    /**
     * 按最近秩法计算分位数，不做线性插值。
     *
     * @param sorted 已按升序排列的样本，不得为空
     * @param quantile 分位点，取值区间 (0, 1]
     * @return 分位数
     */
    public static double quantile(List<Double> sorted, double quantile) {
        int n = sorted.size();
        if (n == 0) {
            throw new IllegalArgumentException("分位数计算要求样本非空");
        }
        if (quantile <= 0D || quantile > 1D) {
            throw new IllegalArgumentException("分位点必须落在 (0, 1] 区间");
        }
        int rank = (int) Math.ceil(quantile * n);
        rank = Math.max(1, Math.min(rank, n));
        return sorted.get(rank - 1);
    }

    /**
     * 计算众数区间的覆盖点数 {@code k = ceil(ratio × n)}。
     *
     * @param sampleCount 有效样本数
     * @param ratio 覆盖率（默认 0.85）
     * @return 覆盖点数；样本为空时返回0
     */
    public static int modeWindowSize(int sampleCount, double ratio) {
        if (sampleCount <= 0) {
            return 0;
        }
        return (int) Math.ceil(ratio * sampleCount);
    }

    /**
     * 计算众数区间。
     *
     * <p>在升序样本上取覆盖 {@code k} 个点的窗口，宽度 {@code w_i = v_{i+k-1} - v_i}，
     * 选出宽度最小的窗口。出现并列最小宽度时取<b>起始下标最小</b>者，
     * 保证同一组样本重复计算结果一致。</p>
     *
     * @param sorted 已按升序排列的有效样本
     * @param ratio 覆盖率（默认 0.85）
     * @return 众数区间；样本为空时返回null
     */
    public static ModeWindow modeWindow(List<Double> sorted, double ratio) {
        int n = sorted.size();
        if (n == 0) {
            return null;
        }
        int k = modeWindowSize(n, ratio);
        int bestStart = 0;
        double bestWidth = Double.POSITIVE_INFINITY;
        for (int i = 0; i + k - 1 < n; i++) {
            double width = sorted.get(i + k - 1) - sorted.get(i);
            // 严格小于：并列时保留更小的起始下标
            if (width < bestWidth) {
                bestWidth = width;
                bestStart = i;
            }
        }
        return new ModeWindow(sorted.get(bestStart), sorted.get(bestStart + k - 1), bestStart, k);
    }

    /**
     * 85% 众数区间。
     *
     * @param lower 区间下界 L_mode
     * @param upper 区间上界 U_mode
     * @param startIndex 选中窗口在升序样本中的起始下标
     * @param size 窗口覆盖点数 k
     */
    public record ModeWindow(double lower, double upper, int startIndex, int size) {

        /**
         * 窗口宽度 {@code W = U_mode - L_mode}。
         *
         * @return 窗口宽度
         */
        public double width() {
            return upper - lower;
        }
    }
}
