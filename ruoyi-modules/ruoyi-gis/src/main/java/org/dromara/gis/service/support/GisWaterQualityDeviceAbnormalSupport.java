package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.param.GisWaterQualitySamplePoint;
import org.dromara.gis.enums.GisWaterQualityPointKindEnum;

import java.util.List;

/**
 * 水质指标的设备异常判定。
 *
 * <p>实现《水质报警规则》§2.4。满足任一条件即判为设备异常，此时<b>只报该指标的设备异常</b>，
 * 该点不进入该指标的水质报警判定。</p>
 *
 * <ol>
 *   <li>最近 8 个点中贴底点占比不低于 75%；</li>
 *   <li>最近 8 个连续点数值完全相同且不是贴底值；</li>
 *   <li>当前值超过异常上界 {@code U_abnormal = 2 × U_normal}；</li>
 *   <li>孤立尖峰：{@code x_t > 3 × max(x_{t-1}, x_{t+1})} 且 {@code |x_{t+1} - x_{t-1}| < 0.3 × x_t}。</li>
 * </ol>
 *
 * <p><b>关于「最近 8 个点」的取法</b>：取序列中当前点及其之前共 8 个已去重采样点，
 * 不额外要求这 8 个点位于同一连续段。理由：贴底率与连续同值本身刻画的是设备读数形态，
 * 中间夹一个空窗并不改变「读数一直不动」这一事实；若额外加连续段约束，
 * 反而会在通信不稳的站点上漏掉真实的设备异常。</p>
 *
 * <p><b>关于尖峰判据</b>：需要 {@code x_{t+1}}，因此评估引擎会推迟处理序列中的最后一个点，
 * 等它拿到后继点后再判（见 {@code GisWaterQualityWarningServiceImpl} 的游标推进逻辑）。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityDeviceAbnormalSupport {

    private GisWaterQualityDeviceAbnormalSupport() {
    }

    /**
     * 判定结果。
     *
     * @param abnormal 是否设备异常
     * @param reason 命中的判据说明；未命中时为空串
     */
    public record Result(boolean abnormal, String reason) {

        /** 未命中。 */
        private static final Result NOT_ABNORMAL = new Result(false, "");

        /**
         * 构造未命中结果。
         *
         * @return 结果
         */
        public static Result none() {
            return NOT_ABNORMAL;
        }

        /**
         * 构造命中结果。
         *
         * @param reason 命中的判据说明
         * @return 结果
         */
        public static Result hit(String reason) {
            return new Result(true, reason);
        }
    }

    /**
     * 判定指定下标的采样点是否设备异常。
     *
     * @param metricCode 指标编码
     * @param points 已去重并按采样时刻升序排列的采样点
     * @param index 当前点在序列中的下标
     * @param upperAbnormal 该指标的异常上界；尚无阈值时传null，此时「超过异常上界」判据不参与
     * @param params 算法口径参数
     * @return 判定结果
     */
    public static Result check(String metricCode, List<GisWaterQualitySamplePoint> points, int index,
                               Double upperAbnormal, GisWaterQualityAlgorithmParams params) {
        if (points == null || index < 0 || index >= points.size()) {
            return Result.none();
        }
        GisWaterQualitySamplePoint current = points.get(index);
        if (!current.hasValue()) {
            // 数值无法解析时不判设备异常，交由其它链路排查
            return Result.none();
        }
        double value = current.value();

        Result overUpperBound = checkUpperBound(value, upperAbnormal);
        if (overUpperBound.abnormal()) {
            return overUpperBound;
        }
        Result window = checkEightPointWindow(metricCode, points, index, params);
        if (window.abnormal()) {
            return window;
        }
        return checkSpike(points, index, value, params);
    }

    /**
     * 判据 3：当前值超过异常上界。
     *
     * @param value 当前值
     * @param upperAbnormal 异常上界
     * @return 判定结果
     */
    private static Result checkUpperBound(double value, Double upperAbnormal) {
        if (upperAbnormal != null && value > upperAbnormal) {
            return Result.hit("当前值超过异常上界 " + upperAbnormal);
        }
        return Result.none();
    }

    /**
     * 判据 1 与 2：最近 N 点的贴底率与连续同值。
     *
     * @param metricCode 指标编码
     * @param points 采样点序列
     * @param index 当前点下标
     * @param params 算法口径参数
     * @return 判定结果
     */
    private static Result checkEightPointWindow(String metricCode, List<GisWaterQualitySamplePoint> points,
                                                int index, GisWaterQualityAlgorithmParams params) {
        int lookback = params.deviceAbnormalLookback();
        if (index < lookback - 1) {
            return Result.none();
        }
        int bottomCount = 0;
        int withValueCount = 0;
        boolean allSame = true;
        Double firstValue = null;
        for (int i = index - lookback + 1; i <= index; i++) {
            GisWaterQualitySamplePoint point = points.get(i);
            if (!point.hasValue()) {
                allSame = false;
                continue;
            }
            withValueCount++;
            if (GisWaterQualityPointKindEnum.BOTTOM
                == GisWaterQualityValiditySupport.classify(metricCode, point.value(), params)) {
                bottomCount++;
            }
            if (firstValue == null) {
                firstValue = point.value();
            } else if (Double.compare(firstValue, point.value()) != 0) {
                allSame = false;
            }
        }
        double requiredBottom = Math.ceil(params.deviceAbnormalBottomRatio() * lookback);
        if (withValueCount == lookback && bottomCount >= requiredBottom) {
            return Result.hit("最近 " + lookback + " 点贴底率 " + bottomCount + "/" + lookback
                + " 不低于 " + params.deviceAbnormalBottomRatio());
        }
        boolean currentBottom = GisWaterQualityPointKindEnum.BOTTOM
            == GisWaterQualityValiditySupport.classify(metricCode, points.get(index).value(), params);
        if (withValueCount == lookback && allSame && !currentBottom) {
            return Result.hit("最近 " + lookback + " 个连续点数值完全相同且非贴底");
        }
        return Result.none();
    }

    /**
     * 判据 4：孤立尖峰。
     *
     * @param points 采样点序列
     * @param index 当前点下标
     * @param value 当前值
     * @param params 算法口径参数
     * @return 判定结果
     */
    private static Result checkSpike(List<GisWaterQualitySamplePoint> points, int index, double value,
                                     GisWaterQualityAlgorithmParams params) {
        if (index < 1 || index + 1 >= points.size()) {
            return Result.none();
        }
        Double previous = points.get(index - 1).value();
        Double next = points.get(index + 1).value();
        if (previous == null || next == null) {
            return Result.none();
        }
        double neighbourMax = Math.max(previous, next);
        boolean spike = value > params.spikeMultiplier() * neighbourMax;
        boolean neighbourClose = Math.abs(next - previous)
            < params.spikeNeighborDiffRatio() * value;
        if (spike && neighbourClose) {
            return Result.hit("孤立尖峰（前后相邻点 " + previous + " / " + next + "）");
        }
        return Result.none();
    }
}
