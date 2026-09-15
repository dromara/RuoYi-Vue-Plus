package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.DoubleStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 水质统计工具测试。
 *
 * <p>覆盖《水质报警规则》§3.1 的 85% 众数区间、中位数绝对偏差与最近秩法分位数。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityStatSupportTest {
    /** 出厂默认口径参数（本次断言的是默认值下的行为）。 */
    private static final GisWaterQualityAlgorithmParams PARAMS =
        GisWaterQualityAlgorithmParams.defaults();

    /**
     * 覆盖点数按 {@code k = ceil(0.85n)} 向上取整。
     */
    @Test
    void modeWindowSizeRoundsUp() {
        assertThat(GisWaterQualityStatSupport.modeWindowSize(10, PARAMS.modeWindowRatio())).isEqualTo(9);
        assertThat(GisWaterQualityStatSupport.modeWindowSize(20, PARAMS.modeWindowRatio())).isEqualTo(17);
        assertThat(GisWaterQualityStatSupport.modeWindowSize(40, PARAMS.modeWindowRatio())).isEqualTo(34);
        assertThat(GisWaterQualityStatSupport.modeWindowSize(1, PARAMS.modeWindowRatio())).isEqualTo(1);
        assertThat(GisWaterQualityStatSupport.modeWindowSize(0, PARAMS.modeWindowRatio())).isZero();
    }

    /**
     * 样本为空时不产出众数区间。
     */
    @Test
    void modeWindowReturnsNullForEmptySample() {
        assertThat(GisWaterQualityStatSupport.modeWindow(List.of(), PARAMS.modeWindowRatio())).isNull();
    }

    /**
     * 并列最小宽度时取起始下标最小者，且重复计算结果一致。
     */
    @Test
    void modeWindowPrefersSmallestStartIndexOnTie() {
        List<Double> sorted = List.of(0D, 0D, 0D, 0D, 0D, 0D, 0D, 0D, 5D, 5D);
        GisWaterQualityStatSupport.ModeWindow window = GisWaterQualityStatSupport.modeWindow(sorted, PARAMS.modeWindowRatio());
        assertThat(window).isNotNull();
        assertThat(window.size()).isEqualTo(9);
        assertThat(window.startIndex()).isZero();
        assertThat(window.lower()).isZero();
        assertThat(window.upper()).isEqualTo(5D);
        assertThat(window.width()).isEqualTo(5D);

        GisWaterQualityStatSupport.ModeWindow repeated = GisWaterQualityStatSupport.modeWindow(sorted, PARAMS.modeWindowRatio());
        assertThat(repeated.startIndex()).isEqualTo(window.startIndex());
        assertThat(repeated.lower()).isEqualTo(window.lower());
        assertThat(repeated.upper()).isEqualTo(window.upper());
    }

    /**
     * 众数区间窗口宽度取最小者。
     */
    @Test
    void modeWindowPicksNarrowestWindow() {
        List<Double> sorted = DoubleStream.of(0D, 1D, 2D, 3D, 4D, 5D, 6D, 7D, 8D, 100D)
            .boxed().sorted().toList();
        GisWaterQualityStatSupport.ModeWindow window = GisWaterQualityStatSupport.modeWindow(sorted, PARAMS.modeWindowRatio());
        assertThat(window).isNotNull();
        assertThat(window.lower()).isZero();
        assertThat(window.upper()).isEqualTo(8D);
    }

    /**
     * 单样本时窗口退化为该值本身。
     */
    @Test
    void modeWindowHandlesSingleSample() {
        GisWaterQualityStatSupport.ModeWindow window = GisWaterQualityStatSupport.modeWindow(List.of(5D), PARAMS.modeWindowRatio());
        assertThat(window).isNotNull();
        assertThat(window.size()).isEqualTo(1);
        assertThat(window.lower()).isEqualTo(5D);
        assertThat(window.upper()).isEqualTo(5D);
        assertThat(window.width()).isZero();
    }

    /**
     * 中位数：奇数个取中间值、偶数个取中间两者平均。
     */
    @Test
    void medianHandlesBothParities() {
        assertThat(GisWaterQualityStatSupport.median(List.of(1D, 2D, 3D))).isEqualTo(2D);
        assertThat(GisWaterQualityStatSupport.median(List.of(1D, 2D, 3D, 4D))).isEqualTo(2.5D);
        assertThat(GisWaterQualityStatSupport.median(List.of(7D))).isEqualTo(7D);
    }

    /**
     * 中位数绝对偏差。
     */
    @Test
    void medianAbsoluteDeviationIsComputedOnAbsoluteDeviations() {
        List<Double> sorted = List.of(1D, 2D, 3D, 4D, 5D);
        double median = GisWaterQualityStatSupport.median(sorted);
        assertThat(median).isEqualTo(3D);
        assertThat(GisWaterQualityStatSupport.medianAbsoluteDeviation(sorted, median)).isEqualTo(1D);
    }

    /**
     * 由 MAD 换算标准差。
     */
    @Test
    void sigmaFromMadAppliesConsistencyFactor() {
        assertThat(GisWaterQualityStatSupport.sigmaFromMad(10D, PARAMS.madToSigma())).isCloseTo(14.826D, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(GisWaterQualityStatSupport.sigmaFromMad(0D, PARAMS.madToSigma())).isZero();
    }

    /**
     * 分位数采用最近秩法，不做线性插值。
     */
    @Test
    void quantileUsesNearestRankWithoutInterpolation() {
        List<Double> hundred = DoubleStream.iterate(1D, v -> v + 1D).limit(100).boxed().toList();
        assertThat(GisWaterQualityStatSupport.quantile(hundred, 0.95D)).isEqualTo(95D);

        assertThat(GisWaterQualityStatSupport.quantile(List.of(1D, 2D, 3D, 4D), 0.5D)).isEqualTo(2D);
        assertThat(GisWaterQualityStatSupport.quantile(List.of(1D, 2D, 3D, 4D), 0.95D)).isEqualTo(4D);
        assertThat(GisWaterQualityStatSupport.quantile(List.of(1D, 2D, 3D, 4D), 1D)).isEqualTo(4D);
    }

    /**
     * 空样本与非法分位点应被拒绝。
     */
    @Test
    void quantileRejectsEmptySampleAndIllegalQuantile() {
        assertThatThrownBy(() -> GisWaterQualityStatSupport.quantile(List.of(), 0.95D))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> GisWaterQualityStatSupport.quantile(List.of(1D), 0D))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> GisWaterQualityStatSupport.quantile(List.of(1D), 1.5D))
            .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * 中位数对空样本应抛异常而非静默返回0。
     */
    @Test
    void medianRejectsEmptySample() {
        assertThatThrownBy(() -> GisWaterQualityStatSupport.median(List.of()))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
