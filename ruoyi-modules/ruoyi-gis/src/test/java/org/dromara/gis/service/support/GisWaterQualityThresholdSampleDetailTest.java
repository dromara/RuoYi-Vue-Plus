package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.param.GisWaterQualityThresholdResult;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.dromara.gis.enums.GisWaterQualitySampleExcludeReasonEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 阈值统计样本剔除判定与明细测试。
 *
 * <p>守住剔除原因的分类与「参数化剔除下界」两件事：
 * 原因分类错误会让运维看不懂样本为何没参与；剔除下界失效会让低值异常样本污染阈值。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityThresholdSampleDetailTest {

    /** 出厂默认口径参数。 */
    private static final GisWaterQualityAlgorithmParams PARAMS = GisWaterQualityAlgorithmParams.defaults();

    /**
     * 第一道剔除：按指标对候选样本分类。
     */
    @Test
    void stageOneClassifiesEveryCandidate() {
        assertThat(reason("COD", -1D)).isEqualTo(GisWaterQualitySampleExcludeReasonEnum.INVALID);
        assertThat(reason("COD", 499D)).isEqualTo(GisWaterQualitySampleExcludeReasonEnum.OVER_RANGE);
        assertThat(reason("COD", 0D)).isEqualTo(GisWaterQualitySampleExcludeReasonEnum.BOTTOM);
        assertThat(reason("COD", 0.1D)).isEqualTo(GisWaterQualitySampleExcludeReasonEnum.BOTTOM);
        assertThat(reason("COD", 0.2D)).isNull();

        assertThat(reason("CONDUCTIVITY", -1D)).isEqualTo(GisWaterQualitySampleExcludeReasonEnum.INVALID);
        assertThat(reason("CONDUCTIVITY", 0D)).isEqualTo(GisWaterQualitySampleExcludeReasonEnum.BOTTOM);
        assertThat(reason("CONDUCTIVITY", 99.9D))
            .isEqualTo(GisWaterQualitySampleExcludeReasonEnum.BELOW_EXCLUDE_LOWER_BOUND);
        assertThat(reason("CONDUCTIVITY", 100D)).isNull();

        assertThat(reason("COD", null)).isEqualTo(GisWaterQualitySampleExcludeReasonEnum.INVALID);
    }

    /**
     * 第二道剔除：有效样本是否进入 T2 样本集。
     */
    @Test
    void thresholdReasonClassifiesValidSamples() {
        assertThat(GisWaterQualityThresholdExclusionSupport.thresholdExcludeReason(
            GisWaterQualityMetricEnum.COD, 50D, 10D, 30D, 40D, PARAMS))
            .isEqualTo(GisWaterQualitySampleExcludeReasonEnum.ABOVE_ABNORMAL_UPPER);
        assertThat(GisWaterQualityThresholdExclusionSupport.thresholdExcludeReason(
            GisWaterQualityMetricEnum.COD, 20D, 10D, 30D, 40D, PARAMS)).isNull();

        assertThat(GisWaterQualityThresholdExclusionSupport.thresholdExcludeReason(
            GisWaterQualityMetricEnum.CONDUCTIVITY, 5D, 100D, 140D, 200D, PARAMS))
            .isEqualTo(GisWaterQualitySampleExcludeReasonEnum.OUT_OF_MODE_WINDOW);
        assertThat(GisWaterQualityThresholdExclusionSupport.thresholdExcludeReason(
            GisWaterQualityMetricEnum.CONDUCTIVITY, 120D, 100D, 140D, 200D, PARAMS)).isNull();
    }

    /**
     * 派生结果携带全部候选样本：无效值、超量程、超出异常上界各有原因，参与点被标记。
     */
    @Test
    void resultCarriesDetailsForEveryCandidate() {
        List<Double> values = new ArrayList<>();
        values.addAll(repeat(100D, 35));
        values.add(300D);
        values.add(-1D);
        values.add(500D);

        GisWaterQualityThresholdResult result =
            GisWaterQualityThresholdCalculator.calculate("COD", values, PARAMS);

        assertThat(result.getSampleDetails()).hasSize(38);
        assertThat(result.getSampleDetails())
            .filteredOn(detail -> detail.value() != null && detail.value() == -1D)
            .singleElement()
            .extracting(detail -> detail.excludeReason())
            .isEqualTo(GisWaterQualitySampleExcludeReasonEnum.INVALID);
        assertThat(result.getSampleDetails())
            .filteredOn(detail -> detail.value() != null && detail.value() == 500D)
            .singleElement()
            .extracting(detail -> detail.excludeReason())
            .isEqualTo(GisWaterQualitySampleExcludeReasonEnum.OVER_RANGE);
        assertThat(result.getSampleDetails())
            .filteredOn(detail -> detail.value() != null && detail.value() == 300D)
            .singleElement()
            .extracting(detail -> detail.excludeReason())
            .isEqualTo(GisWaterQualitySampleExcludeReasonEnum.ABOVE_ABNORMAL_UPPER);
        assertThat(result.getSampleDetails())
            .filteredOn(detail -> detail.value() != null && detail.value() == 100D)
            .allMatch(detail -> detail.participable() && detail.excludeReason() == null);
    }

    /**
     * 样本不足时，通过第一道剔除的样本标记为「本次未产出阈值」。
     */
    @Test
    void detailsExplainNoThresholdProduced() {
        GisWaterQualityThresholdResult result =
            GisWaterQualityThresholdCalculator.calculate("COD", repeat(20D, 5), PARAMS);

        assertThat(result.getSampleDetails()).hasSize(5);
        assertThat(result.getSampleDetails()).allMatch(detail -> !detail.participable()
            && detail.excludeReason() == GisWaterQualitySampleExcludeReasonEnum.NO_THRESHOLD_PRODUCED);
    }

    /**
     * 调用剔除判定。
     *
     * @param metricCode 指标编码
     * @param value 采样值
     * @return 剔除原因
     */
    private static GisWaterQualitySampleExcludeReasonEnum reason(String metricCode, Double value) {
        return GisWaterQualityThresholdExclusionSupport.stageOneReason(metricCode, value, PARAMS);
    }

    /**
     * 生成 n 个相同值。
     *
     * @param value 值
     * @param count 个数
     * @return 值列表
     */
    private static List<Double> repeat(double value, int count) {
        List<Double> values = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            values.add(value);
        }
        return values;
    }
}
