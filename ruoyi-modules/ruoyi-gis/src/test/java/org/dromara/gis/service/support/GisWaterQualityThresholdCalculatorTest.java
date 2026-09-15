package org.dromara.gis.service.support;

import org.assertj.core.data.Offset;
import org.dromara.gis.domain.param.GisWaterQualityThresholdResult;
import org.dromara.gis.enums.GisWaterQualityThresholdStatusEnum;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.DoubleStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质阈值派生器测试。
 *
 * <p>覆盖《水质报警规则》§3.2–§3.6 的核心计算公式。测试数据刻意构造成可手算的形态，
 * 使期望值可以被独立复算，而不是把实现结果当成期望。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityThresholdCalculatorTest {
    /** 出厂默认口径参数（本次断言的是默认值下的行为）。 */
    private static final GisWaterQualityAlgorithmParams PARAMS =
        GisWaterQualityAlgorithmParams.defaults();

    /** 浮点比较容差。 */
    private static final Offset<Double> TOLERANCE = Offset.offset(1e-6);

    /**
     * COD：样本值完全一致时众数区间退化为单值，容差下限生效。
     */
    @Test
    void codWithIdenticalSamplesUsesToleranceFloor() {
        GisWaterQualityThresholdResult result =
            GisWaterQualityThresholdCalculator.calculate("COD", repeat(20D, 40), PARAMS);

        assertThat(result.getStatus()).isEqualTo(GisWaterQualityThresholdStatusEnum.OK);
        assertThat(result.usable()).isTrue();
        assertThat(result.getSampleCount()).isEqualTo(40);
        assertThat(result.getThresholdSampleCount()).isEqualTo(40);
        assertThat(result.getLowerMode()).isEqualTo(20D);
        assertThat(result.getUpperMode()).isEqualTo(20D);
        // W = 0 → ε 取容差下限 0.1，而非 0.05W
        assertThat(result.getEpsilon()).isCloseTo(0.1D, TOLERANCE);
        assertThat(result.getUpperNormal()).isCloseTo(20.1D, TOLERANCE);
        assertThat(result.getUpperAbnormal()).isCloseTo(40.2D, TOLERANCE);
        assertThat(result.getMedianValue()).isEqualTo(20D);
        assertThat(result.getMadValue()).isZero();
        assertThat(result.getSigmaValue()).isZero();
        assertThat(result.getT2()).isCloseTo(20D, TOLERANCE);
    }

    /**
     * COD：均匀样本上众数区间取最小宽度窗口，T2 = median + 3 × 1.4826 × MAD。
     *
     * <p>样本为 10..39 共 30 点：k = ceil(25.5) = 26，各窗口宽度均为 25，取起始下标最小者
     * 得到 L_mode = 10、U_mode = 35；W = 25 → ε = max(0.1, 1.25) = 1.25；
     * median = 24.5、MAD = 7.5、σ = 11.1195、T2 = 24.5 + 33.3585 = 57.8585。</p>
     */
    @Test
    void codOnUniformSamplesComputesMedianPlusThreeSigma() {
        GisWaterQualityThresholdResult result =
            GisWaterQualityThresholdCalculator.calculate("COD", range(10D, 39D), PARAMS);

        assertThat(result.getStatus()).isEqualTo(GisWaterQualityThresholdStatusEnum.OK);
        assertThat(result.getSampleCount()).isEqualTo(30);
        assertThat(result.getLowerMode()).isCloseTo(10D, TOLERANCE);
        assertThat(result.getUpperMode()).isCloseTo(35D, TOLERANCE);
        assertThat(result.getEpsilon()).isCloseTo(1.25D, TOLERANCE);
        assertThat(result.getUpperNormal()).isCloseTo(36.25D, TOLERANCE);
        assertThat(result.getUpperAbnormal()).isCloseTo(72.5D, TOLERANCE);
        assertThat(result.getMedianValue()).isCloseTo(24.5D, TOLERANCE);
        assertThat(result.getMadValue()).isCloseTo(7.5D, TOLERANCE);
        assertThat(result.getSigmaValue()).isCloseTo(11.1195D, TOLERANCE);
        assertThat(result.getT2()).isCloseTo(57.8585D, TOLERANCE);
        // 电导率才用 P95，COD 不产出该中间量
        assertThat(result.getP95Value()).isNull();
    }

    /**
     * COD：剔除异常上界以上的数据后再计算阈值。
     *
     * <p>样本为 35 个 100 与 5 个 300：众数区间退化到 100，U_normal = 100.1、
     * U_abnormal = 200.2，因此 5 个 300 被剔除，阈值样本只剩 35 个。</p>
     */
    @Test
    void codExcludesSamplesAboveAbnormalUpperBound() {
        List<Double> values = new ArrayList<>(repeat(100D, 35));
        values.addAll(repeat(300D, 5));

        GisWaterQualityThresholdResult result = GisWaterQualityThresholdCalculator.calculate("COD", values, PARAMS);

        assertThat(result.getStatus()).isEqualTo(GisWaterQualityThresholdStatusEnum.OK);
        assertThat(result.getSampleCount()).isEqualTo(40);
        assertThat(result.getThresholdSampleCount()).isEqualTo(35);
        assertThat(result.getUpperAbnormal()).isCloseTo(200.2D, TOLERANCE);
        assertThat(result.getT2()).isCloseTo(100D, TOLERANCE);
    }

    /**
     * COD：阈值超出物理范围时不产出阈值。
     *
     * <p>样本为 15 个 1 与 15 个 498，MAD 极大导致 T2 ≈ 1354.78，超出 {@code (0.1, 499)}。</p>
     */
    @Test
    void codThresholdOutsidePhysicalRangeIsRejected() {
        List<Double> values = new ArrayList<>(repeat(1D, 15));
        values.addAll(repeat(498D, 15));

        GisWaterQualityThresholdResult result = GisWaterQualityThresholdCalculator.calculate("COD", values, PARAMS);

        assertThat(result.getStatus()).isEqualTo(GisWaterQualityThresholdStatusEnum.OUT_OF_RANGE);
        assertThat(result.usable()).isFalse();
        assertThat(result.getT2()).isCloseTo(1354.7783D, Offset.offset(1e-3));
        assertThat(result.getRemark()).contains("物理范围");
    }

    /**
     * COD：贴底值与超量程值都不进入统计。
     *
     * <p>30 个样本中只有 10 个落在 {@code (0.1, 499)}，低于最小样本数即判为样本不足。</p>
     */
    @Test
    void codBottomAndOverRangeSamplesAreExcluded() {
        List<Double> values = new ArrayList<>(repeat(0D, 10));
        values.addAll(repeat(500D, 10));
        values.addAll(range(20D, 29D));

        GisWaterQualityThresholdResult result = GisWaterQualityThresholdCalculator.calculate("COD", values, PARAMS);

        assertThat(result.getStatus()).isEqualTo(GisWaterQualityThresholdStatusEnum.INSUFFICIENT);
        assertThat(result.getSampleCount()).isEqualTo(10);
        assertThat(result.usable()).isFalse();
        assertThat(result.getT2()).isNull();
    }

    /**
     * 电导率：T2 取 P95、median + 3σ、U_normal 三者最小值，本用例中 P95 最小。
     *
     * <p>样本为 100..139 共 40 点：k = 34，各窗口宽度均为 33，取起始下标最小者得到
     * L_mode = 100、U_mode = 133；W = 33 → ε = max(1.0, 1.65) = 1.65 → U_normal = 134.65；
     * 阈值样本限定在 [100, 133] 共 34 点 → median = 116.5、MAD = 8.5、σ = 12.6021、
     * median + 3σ = 154.3063、P95 = 第 33 位 = 132 → T2 = 132。</p>
     */
    @Test
    void conductivityTakesMinimumOfThreeTerms() {
        GisWaterQualityThresholdResult result =
            GisWaterQualityThresholdCalculator.calculate("CONDUCTIVITY", range(100D, 139D), PARAMS);

        assertThat(result.getStatus()).isEqualTo(GisWaterQualityThresholdStatusEnum.OK);
        assertThat(result.getSampleCount()).isEqualTo(40);
        assertThat(result.getThresholdSampleCount()).isEqualTo(34);
        assertThat(result.getLowerMode()).isCloseTo(100D, TOLERANCE);
        assertThat(result.getUpperMode()).isCloseTo(133D, TOLERANCE);
        assertThat(result.getEpsilon()).isCloseTo(1.65D, TOLERANCE);
        assertThat(result.getUpperNormal()).isCloseTo(134.65D, TOLERANCE);
        assertThat(result.getMedianValue()).isCloseTo(116.5D, TOLERANCE);
        assertThat(result.getMadValue()).isCloseTo(8.5D, TOLERANCE);
        assertThat(result.getP95Value()).isCloseTo(132D, TOLERANCE);
        assertThat(result.getT2()).isCloseTo(132D, TOLERANCE);
        assertThat(result.getT2()).isCloseTo(result.getP95Value(), TOLERANCE);
    }

    /**
     * 电导率：阈值样本限定在众数区间内，区间外的样本不参与。
     */
    @Test
    void conductivitySampleSetIsLimitedToModeWindow() {
        List<Double> values = new ArrayList<>(repeat(100D, 34));
        values.addAll(repeat(200D, 6));

        GisWaterQualityThresholdResult result = GisWaterQualityThresholdCalculator.calculate("CONDUCTIVITY", values, PARAMS);

        assertThat(result.getStatus()).isEqualTo(GisWaterQualityThresholdStatusEnum.OK);
        assertThat(result.getSampleCount()).isEqualTo(40);
        assertThat(result.getThresholdSampleCount()).isEqualTo(34);
        assertThat(result.getLowerMode()).isCloseTo(100D, TOLERANCE);
        assertThat(result.getUpperMode()).isCloseTo(100D, TOLERANCE);
        assertThat(result.getT2()).isCloseTo(100D, TOLERANCE);
    }

    /**
     * 电导率：容差下限为 1.0（与 COD 的 0.1 不同）。
     */
    @Test
    void conductivityToleranceFloorIsOne() {
        GisWaterQualityThresholdResult result =
            GisWaterQualityThresholdCalculator.calculate("CONDUCTIVITY", repeat(100D, 40), PARAMS);

        assertThat(result.getEpsilon()).isCloseTo(1.0D, TOLERANCE);
        assertThat(result.getUpperNormal()).isCloseTo(101D, TOLERANCE);
        assertThat(result.getUpperAbnormal()).isCloseTo(202D, TOLERANCE);
    }

    /**
     * 电导率：贴底值（0）不进入统计。
     */
    @Test
    void conductivityBottomSamplesAreExcluded() {
        List<Double> values = new ArrayList<>(repeat(0D, 25));
        values.addAll(range(100D, 114D));

        GisWaterQualityThresholdResult result = GisWaterQualityThresholdCalculator.calculate("CONDUCTIVITY", values, PARAMS);

        assertThat(result.getStatus()).isEqualTo(GisWaterQualityThresholdStatusEnum.INSUFFICIENT);
        assertThat(result.getSampleCount()).isEqualTo(15);
    }

    /**
     * 样本数低于最小要求时不产出阈值。
     */
    @Test
    void insufficientSamplesProduceNoThreshold() {
        GisWaterQualityThresholdResult result =
            GisWaterQualityThresholdCalculator.calculate("COD", range(20D, 30D), PARAMS);

        assertThat(result.getStatus()).isEqualTo(GisWaterQualityThresholdStatusEnum.INSUFFICIENT);
        assertThat(result.getSampleCount()).isEqualTo(11);
        assertThat(result.usable()).isFalse();
        assertThat(result.getLowerMode()).isNull();
        assertThat(result.getRemark()).contains("低于");
    }

    /**
     * 空样本、null 值与不可解析值都不抛异常。
     */
    @Test
    void handlesEmptyAndNullValues() {
        assertThat(GisWaterQualityThresholdCalculator.calculate("COD", null, PARAMS).getStatus())
            .isEqualTo(GisWaterQualityThresholdStatusEnum.INSUFFICIENT);
        assertThat(GisWaterQualityThresholdCalculator.calculate("COD", List.of(), PARAMS).getStatus())
            .isEqualTo(GisWaterQualityThresholdStatusEnum.INSUFFICIENT);

        List<Double> withNulls = new ArrayList<>(repeat(20D, 25));
        withNulls.add(null);
        withNulls.addAll(Arrays.asList(null, null));
        GisWaterQualityThresholdResult result = GisWaterQualityThresholdCalculator.calculate("COD", withNulls, PARAMS);
        assertThat(result.getStatus()).isEqualTo(GisWaterQualityThresholdStatusEnum.OK);
        assertThat(result.getSampleCount()).isEqualTo(25);
    }

    /**
     * 不受支持的指标返回null，不产出阈值。
     */
    @Test
    void unsupportedMetricReturnsNull() {
        assertThat(GisWaterQualityThresholdCalculator.calculate("PH", repeat(7D, 40), PARAMS)).isNull();
        assertThat(GisWaterQualityThresholdCalculator.calculate(null, repeat(7D, 40), PARAMS)).isNull();
    }

    /**
     * 不变式：T2 不会大于日常上界。
     *
     * <p>电导率的阈值样本被限定在 {@code [L_mode, U_mode]} 内，因此
     * {@code P95 <= U_mode < U_mode + ε = U_normal}，公式里第三个待选项
     * {@code U_normal} 实际上不可能成为最小值——第三项起到的是「兜底不超过日常上界」的作用，
     * 而不是一个会独立胜出的分支。此处把该不变式固定下来。</p>
     */
    @Test
    void conductivityThresholdNeverExceedsDailyUpperBound() {
        List<List<Double>> datasets = List.of(
            range(100D, 139D),
            repeat(100D, 40),
            concat(repeat(90D, 20), repeat(110D, 20)),
            concat(repeat(100D, 34), repeat(200D, 6))
        );
        for (List<Double> dataset : datasets) {
            GisWaterQualityThresholdResult result =
                GisWaterQualityThresholdCalculator.calculate("CONDUCTIVITY", dataset, PARAMS);
            assertThat(result.getT2()).isLessThanOrEqualTo(result.getUpperNormal());
            assertThat(result.getT2()).isLessThanOrEqualTo(result.getP95Value());
        }
    }

    /**
     * 生成 n 个相同值。
     *
     * @param value 值
     * @param count 个数
     * @return 值列表
     */
    private static List<Double> repeat(double value, int count) {
        return DoubleStream.generate(() -> value).limit(count).boxed().toList();
    }

    /**
     * 生成从 from 到 to 的整数步长序列（含端点）。
     *
     * @param from 起始值
     * @param to 结束值
     * @return 值列表
     */
    private static List<Double> range(double from, double to) {
        List<Double> values = new ArrayList<>();
        for (double value = from; value <= to; value += 1D) {
            values.add(value);
        }
        return values;
    }

    /**
     * 拼接两组值。
     *
     * @param first 第一组
     * @param second 第二组
     * @return 合并后的值列表
     */
    private static List<Double> concat(List<Double> first, List<Double> second) {
        List<Double> values = new ArrayList<>(first);
        values.addAll(second);
        return values;
    }
}
