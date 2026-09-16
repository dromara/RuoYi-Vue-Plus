package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.param.GisWaterQualitySamplePoint;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 设备异常静默窗口的测试。
 *
 * <p>窗口的每一处边界都只体现在「哪些点被判为无效」上，判错时不会有任何报错，
 * 只是报警条数与时机变了，因此这里按边界逐条穷举：触发点自身、左闭右开区间、
 * 提前解除、贴底不构成恢复证据、到期不续期、到期仍异常开新窗口、无日常上界、窗口被关闭。</p>
 *
 * <p>数据约定：COD 指标，采样间隔 10 分钟；{@code upperNormal = 36}、{@code upperAbnormal = 72}，
 * 于是「正常值」= 数值合格且不超过 36；背景值取 20..27 的递增序列，
 * 既不贴底（&le; 0.1）也不连续同值，从而不会误触发设备异常的其它判据。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityDeviceSilenceSupportTest {

    /** 序列起点。 */
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 9, 16, 10, 0);

    /** 日常上界 U_normal。 */
    private static final Double UPPER_NORMAL = 36D;

    /** 异常上界 U_abnormal。 */
    private static final Double UPPER_ABNORMAL = 72D;

    @Test
    void windowCoversTriggerPointAndTheNextTwentyMinutes() {
        // 11:20 超过异常上界 72 → 触发；11:50 是窗口右端点，不含
        Set<LocalDateTime> silenced = silenceOf(List.of(
            20D, 21D, 22D, 23D, 24D, 25D, 26D, 27D,
            100D, 40D, 45D, 25D, 26D));

        assertThat(silenced).containsExactlyInAnyOrder(
            at(80), at(90), at(100));
        assertThat(silenced)
            .as("触发点自身属于窗口，其数据同样无效")
            .contains(at(80));
        assertThat(silenced)
            .as("窗口右端点（触发后整 30 分钟）起不再静默")
            .doesNotContain(at(110), at(120));
    }

    @Test
    void revertingToDailyUpperBoundReleasesTheWindowImmediately() {
        // 触发后 10 分钟即回到 25（≤ 36 且数值合格），立刻解除
        Set<LocalDateTime> silenced = silenceOf(List.of(
            20D, 21D, 22D, 23D, 24D, 25D, 26D, 27D,
            100D, 25D, 26D, 27D));

        assertThat(silenced)
            .as("只有触发点自身被静默，解除点及其后正常参与预警")
            .containsExactly(at(80));
    }

    @Test
    void bottomReadingIsNotEvidenceOfRecovery() {
        // 贴底值（COD ≤ 0.1）天然不大于日常上界，但它是设备故障的形态，不能用来解除静默
        Set<LocalDateTime> silenced = silenceOf(List.of(
            20D, 21D, 22D, 23D, 24D, 25D, 26D, 27D,
            100D, 0.05D, 0D, 25D));

        assertThat(silenced)
            .as("贴底点不能让静默提前结束——否则干涸的传感器会把整套报警关掉")
            .containsExactlyInAnyOrder(at(80), at(90), at(100));
    }

    @Test
    void windowIsNotExtendedByLaterAbnormalPoints() {
        // 11:30 再次超过异常上界，但它在窗口内，不把锚点挪到 11:30
        Set<LocalDateTime> silenced = silenceOf(List.of(
            20D, 21D, 22D, 23D, 24D, 25D, 26D, 27D,
            100D, 200D, 45D, 25D, 26D));

        assertThat(silenced)
            .as("窗口锚点固定在首次触发点上，11:50 即到期")
            .containsExactlyInAnyOrder(at(80), at(90), at(100));
        assertThat(silenced)
            .as("若实现成滚动续期，11:50 与 12:00 也会被静默")
            .doesNotContain(at(110), at(120));
    }

    @Test
    void expiredWindowReopensWhenThePointIsStillAbnormal() {
        // 11:50 正好到期，且该点仍超过异常上界 → 视为新的触发，再开一个窗口
        Set<LocalDateTime> silenced = silenceOf(List.of(
            20D, 21D, 22D, 23D, 24D, 25D, 26D, 27D,
            100D, 40D, 41D, 100D, 42D, 43D, 25D));

        assertThat(silenced).containsExactlyInAnyOrder(
            at(80), at(90), at(100), at(110), at(120), at(130));
        assertThat(silenced)
            .as("第二个窗口在 12:20 到期")
            .doesNotContain(at(140));
    }

    @Test
    void windowReleasesOnScheduleWhenTheExpiredPointIsNoLongerAbnormal() {
        // 到期点既不满足设备异常判据、也超过日常上界 → 窗口结束，该点照常参与预警
        Set<LocalDateTime> silenced = silenceOf(List.of(
            20D, 21D, 22D, 23D, 24D, 25D, 26D, 27D,
            100D, 40D, 41D, 45D, 46D));

        assertThat(silenced).containsExactlyInAnyOrder(at(80), at(90), at(100));
    }

    @Test
    void withoutDailyUpperBoundNothingReleasesTheWindowEarly() {
        List<GisWaterQualitySamplePoint> points = sequence(List.of(
            20D, 21D, 22D, 23D, 24D, 25D, 26D, 27D,
            100D, 25D, 26D, 27D));

        Set<LocalDateTime> silenced = GisWaterQualityDeviceSilenceSupport.silencedTimes(
            "COD", points, UPPER_ABNORMAL, null, GisWaterQualityAlgorithmParams.defaults());

        assertThat(silenced)
            .as("拿不到日常上界就无从判定「恢复正常」，只能等窗口自然到期")
            .containsExactlyInAnyOrder(at(80), at(90), at(100));
        assertThat(silenced)
            .as("同一序列在给出日常上界时会提前解除，两者行为必须可区分")
            .isNotEqualTo(GisWaterQualityDeviceSilenceSupport.silencedTimes(
                "COD", points, UPPER_ABNORMAL, UPPER_NORMAL, GisWaterQualityAlgorithmParams.defaults()));
    }

    @Test
    void parameterCanDisableTheWindowEntirely() {
        List<GisWaterQualitySamplePoint> points = sequence(List.of(
            20D, 21D, 22D, 23D, 24D, 25D, 26D, 27D,
            100D, 40D, 45D, 25D, 26D));
        GisWaterQualityAlgorithmParams params = GisWaterQualityAlgorithmParams.of(
            Map.of(GisWaterQualityAlgorithmParams.KEY_DEVICE_ABNORMAL_SILENCE_MINUTES, 0D));

        Set<LocalDateTime> silenced = GisWaterQualityDeviceSilenceSupport.silencedTimes(
            "COD", points, UPPER_ABNORMAL, UPPER_NORMAL, params);

        assertThat(silenced)
            .as("参数置 0 表示关闭窗口，只保留点位级的设备异常门")
            .isEmpty();
    }

    @Test
    void emptyInputsYieldNoSilence() {
        assertThat(GisWaterQualityDeviceSilenceSupport.silencedTimes(
            "COD", List.of(), UPPER_ABNORMAL, UPPER_NORMAL, GisWaterQualityAlgorithmParams.defaults()))
            .isEmpty();
        assertThat(GisWaterQualityDeviceSilenceSupport.silencedTimes(
            "COD", null, UPPER_ABNORMAL, UPPER_NORMAL, GisWaterQualityAlgorithmParams.defaults()))
            .isEmpty();
    }

    @Test
    void pointsWithoutParsedValueNeitherOpenNorReleaseTheWindow() {
        List<GisWaterQualitySamplePoint> points = new ArrayList<>(sequence(List.of(
            20D, 21D, 22D, 23D, 24D, 25D, 26D, 27D,
            100D, 40D, 45D, 25D)));
        // 把窗口内的一个点换成「原始值无法解析」
        points.set(10, new GisWaterQualitySamplePoint(1L, "COD", 10L, at(100), null, "bad", null, null));

        Set<LocalDateTime> silenced = GisWaterQualityDeviceSilenceSupport.silencedTimes(
            "COD", points, UPPER_ABNORMAL, UPPER_NORMAL, GisWaterQualityAlgorithmParams.defaults());

        assertThat(silenced)
            .as("无数值的点既不能开启窗口，也不能作为恢复正常证据")
            .containsExactlyInAnyOrder(at(80), at(90), at(100));
    }

    // ------------------------------------------------------------------ 辅助

    /**
     * 用出厂参数推导静默时刻集合。
     *
     * @param values 每 10 分钟一个点的数值序列
     * @return 静默时刻集合
     */
    private static Set<LocalDateTime> silenceOf(List<Double> values) {
        return GisWaterQualityDeviceSilenceSupport.silencedTimes(
            "COD", sequence(values), UPPER_ABNORMAL, UPPER_NORMAL, GisWaterQualityAlgorithmParams.defaults());
    }

    /**
     * 构造每 10 分钟一个采样点的 COD 序列。
     *
     * @param values 数值序列
     * @return 采样点集合
     */
    private static List<GisWaterQualitySamplePoint> sequence(List<Double> values) {
        List<GisWaterQualitySamplePoint> points = new ArrayList<>(values.size());
        for (int index = 0; index < values.size(); index++) {
            Double value = values.get(index);
            points.add(new GisWaterQualitySamplePoint(
                1L, "COD", (long) index, at(index * 10), value,
                value == null ? null : String.valueOf(value), null, null));
        }
        return points;
    }

    /**
     * 取相对序列起点的时刻。
     *
     * @param minutes 相对分钟数
     * @return 时刻
     */
    private static LocalDateTime at(int minutes) {
        return BASE.plusMinutes(minutes);
    }
}
