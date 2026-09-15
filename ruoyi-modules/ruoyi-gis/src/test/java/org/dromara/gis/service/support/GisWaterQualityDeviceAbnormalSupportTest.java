package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.param.GisWaterQualitySamplePoint;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质指标设备异常判定测试。
 *
 * <p>覆盖《水质报警规则》§2.4 的四条判据及其边界。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityDeviceAbnormalSupportTest {
    /** 出厂默认口径参数（本次断言的是默认值下的行为）。 */
    private static final GisWaterQualityAlgorithmParams PARAMS =
        GisWaterQualityAlgorithmParams.defaults();

    /** 采样时刻基准。 */
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 9, 15, 10, 0);

    /**
     * 判据 1：最近 8 点贴底率不低于 75%。
     *
     * <p>6/8 = 75% 恰好达标，5/8 = 62.5% 不达标。</p>
     */
    @Test
    void bottomRatioBoundaryIsSeventyFivePercent() {
        List<GisWaterQualitySamplePoint> hit = series(0D, 0D, 0D, 0D, 0D, 0D, 30D, 40D);
        assertThat(checkLast("COD", hit, null).abnormal())
            .as("6/8 恰好 75%，应判设备异常")
            .isTrue();

        List<GisWaterQualitySamplePoint> miss = series(0D, 0D, 0D, 0D, 0D, 30D, 40D, 50D);
        GisWaterQualityDeviceAbnormalSupport.Result result = checkLast("COD", miss, null);
        assertThat(result.abnormal())
            .as("5/8 低于 75%，不应判设备异常")
            .isFalse();
    }

    /**
     * 判据 2：最近 8 个连续点数值完全相同，且该值不是贴底值。
     */
    @Test
    void eightIdenticalNonBottomPointsAreAbnormal() {
        GisWaterQualityDeviceAbnormalSupport.Result hit = checkLast("COD", series(
            50D, 50D, 50D, 50D, 50D, 50D, 50D, 50D), null);
        assertThat(hit.abnormal()).isTrue();
        assertThat(hit.reason()).contains("完全相同");
    }

    /**
     * 判据 2 的例外：8 个点完全相同但都是贴底值，只按判据 1 处理。
     */
    @Test
    void eightIdenticalBottomPointsUseBottomRatioInstead() {
        GisWaterQualityDeviceAbnormalSupport.Result result = checkLast("COD", series(
            0D, 0D, 0D, 0D, 0D, 0D, 0D, 0D), null);
        assertThat(result.abnormal()).isTrue();
        assertThat(result.reason())
            .as("贴底率 8/8 命中判据 1，不应报「完全相同」")
            .contains("贴底率");
    }

    /**
     * 判据 2 不成立：8 个点中有差异。
     */
    @Test
    void eightPointsWithVariationAreNotAbnormal() {
        GisWaterQualityDeviceAbnormalSupport.Result result = checkLast("COD", series(
            50D, 50D, 50D, 50D, 50D, 50D, 50D, 51D), null);
        assertThat(result.abnormal()).isFalse();
    }

    /**
     * 判据 3：当前值超过异常上界；无阈值时该判据不参与。
     */
    @Test
    void valueAboveAbnormalUpperBoundIsAbnormal() {
        List<GisWaterQualitySamplePoint> points = series(20D, 20D, 22D, 21D, 20D, 23D, 20D, 20D);
        assertThat(checkLast("COD", points, 100D).abnormal())
            .as("20 未超过上界 100，不命中")
            .isFalse();
        assertThat(checkLast("COD", points, 25D).reason())
            .as("20 未超过上界 25，不命中")
            .doesNotContain("异常上界");

        List<GisWaterQualitySamplePoint> exceed = series(20D, 20D, 22D, 21D, 20D, 23D, 20D, 300D);
        GisWaterQualityDeviceAbnormalSupport.Result result = checkLast("COD", exceed, 100D);
        assertThat(result.abnormal()).isTrue();
        assertThat(result.reason()).contains("异常上界");
    }

    /**
     * 无阈值时「超过异常上界」判据不参与，但其它判据照常。
     */
    @Test
    void withoutThresholdOtherCriteriaStillApply() {
        GisWaterQualityDeviceAbnormalSupport.Result result = checkLast("COD", series(
            0D, 0D, 0D, 0D, 0D, 0D, 30D, 40D), null);
        assertThat(result.abnormal()).isTrue();
    }

    /**
     * 判据 4：孤立尖峰（需要前后相邻点）。
     */
    @Test
    void isolatedSpikeIsAbnormal() {
        // 当前点 100，前后相邻点都接近 10：100 > 3 × 10 且 |10 - 10| < 0.3 × 100
        GisWaterQualityDeviceAbnormalSupport.Result result = checkAt("COD", series(
            20D, 10D, 100D, 10D, 20D, 30D, 40D, 50D), 2, null);
        assertThat(result.abnormal()).isTrue();
        assertThat(result.reason()).contains("尖峰");
    }

    /**
     * 非尖峰：当前值未达到相邻点 3 倍。
     */
    @Test
    void moderatePeakIsNotSpike() {
        assertThat(checkAt("COD", series(20D, 10D, 25D, 10D, 20D, 30D, 40D, 50D), 2, null).abnormal())
            .isFalse();
    }

    /**
     * 非尖峰：相邻点自身差异过大（不满足第二个子条件）。
     */
    @Test
    void spikeWithDivergentNeighboursIsNotIsolated() {
        // 当前 100，前 10 后 300：|300 - 10| = 290 不小于 0.3 × 100
        assertThat(checkAt("COD", series(20D, 10D, 100D, 300D, 20D, 30D, 40D, 50D), 2, null).abnormal())
            .isFalse();
    }

    /**
     * 序列首点没有前驱，尖峰判据不参与且不抛异常。
     */
    @Test
    void firstPointSkipsSpikeCriterion() {
        assertThat(checkAt("COD", series(999D, 10D, 10D, 10D, 10D, 10D, 10D, 10D), 0, null).abnormal())
            .isFalse();
    }

    /**
     * 序列末点没有后继，尖峰判据不参与（评估引擎会推迟处理该点）。
     */
    @Test
    void lastPointSkipsSpikeCriterion() {
        List<GisWaterQualitySamplePoint> points = series(10D, 10D, 10D, 10D, 10D, 10D, 10D, 999D);
        assertThat(checkAt("COD", points, points.size() - 1, null).abnormal())
            .as("末点无后继点，尖峰判据不可得")
            .isFalse();
    }

    /**
     * 数值无法解析时不判设备异常，也不抛异常。
     */
    @Test
    void unparseableValueIsNotDeviceAbnormal() {
        List<GisWaterQualitySamplePoint> points = new ArrayList<>(series(
            20D, 20D, 20D, 20D, 20D, 20D, 20D, 20D));
        points.set(7, new GisWaterQualitySamplePoint(1L, "COD", 7L,
            BASE.plusMinutes(70), null, "N/A", null, null));
        assertThat(checkAt("COD", points, 7, 100D).abnormal()).isFalse();
    }

    /**
     * 电导率同样适用四条判据，贴底判据为等于 0。
     */
    @Test
    void conductivityUsesItsOwnBottomRule() {
        List<GisWaterQualitySamplePoint> points = series(0D, 0D, 0D, 0D, 0D, 0D, 800D, 900D);
        assertThat(checkLast("CONDUCTIVITY", points, null).abnormal()).isTrue();
        assertThat(checkLast("CONDUCTIVITY", series(800D, 800D, 800D, 800D, 800D, 800D, 800D, 800D), null)
            .abnormal()).isTrue();
    }

    /**
     * 参数越界与空输入返回未命中。
     */
    @Test
    void invalidArgumentsAreTolerated() {
        assertThat(GisWaterQualityDeviceAbnormalSupport.check("COD", null, 0, null, PARAMS).abnormal()).isFalse();
        assertThat(GisWaterQualityDeviceAbnormalSupport.check("COD", List.of(), 0, null, PARAMS).abnormal()).isFalse();
        assertThat(GisWaterQualityDeviceAbnormalSupport.check("COD", series(20D, 20D), 5, null, PARAMS).abnormal())
            .isFalse();
        assertThat(GisWaterQualityDeviceAbnormalSupport.check("COD", series(20D, 20D), -1, null, PARAMS).abnormal())
            .isFalse();
    }

    /**
     * 判定末点。
     *
     * @param metricCode 指标编码
     * @param points 采样点序列
     * @param upperAbnormal 异常上界
     * @return 判定结果
     */
    private static GisWaterQualityDeviceAbnormalSupport.Result checkLast(
        String metricCode, List<GisWaterQualitySamplePoint> points, Double upperAbnormal) {
        return checkAt(metricCode, points, points.size() - 1, upperAbnormal);
    }

    /**
     * 判定指定下标。
     *
     * @param metricCode 指标编码
     * @param points 采样点序列
     * @param index 下标
     * @param upperAbnormal 异常上界
     * @return 判定结果
     */
    private static GisWaterQualityDeviceAbnormalSupport.Result checkAt(
        String metricCode, List<GisWaterQualitySamplePoint> points, int index, Double upperAbnormal) {
        return GisWaterQualityDeviceAbnormalSupport.check(metricCode, points, index, upperAbnormal, PARAMS);
    }

    /**
     * 按 10 分钟间隔生成采样点序列。
     *
     * @param values 数值序列
     * @return 采样点列表
     */
    private static List<GisWaterQualitySamplePoint> series(Double... values) {
        List<GisWaterQualitySamplePoint> points = new ArrayList<>(values.length);
        for (int i = 0; i < values.length; i++) {
            points.add(new GisWaterQualitySamplePoint(1L, "COD", (long) i,
                BASE.plusMinutes(10L * i), values[i],
                values[i] == null ? null : String.valueOf(values[i]), null, null));
        }
        return points;
    }
}
