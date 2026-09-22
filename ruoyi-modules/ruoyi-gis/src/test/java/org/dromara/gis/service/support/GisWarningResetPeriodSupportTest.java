package org.dromara.gis.service.support;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 预警重置周期边界计算的单元测试。
 *
 * <p>这是本变更最容易出错、也最难在运行期发现的部分：边界算错一位，表现是「偶尔少报一次重置」
 * 或「重置时刻整体偏了一位」，日志里没有任何异常。因此在这里穷举周期取值与边界情形。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningResetPeriodSupportTest {

    /** 基准日，供用例构造时刻。 */
    private static final LocalDateTime ANCHOR = GisWarningResetPeriodSupport.RESET_ANCHOR;

    @Test
    void samePeriodDoesNotCrossUnder24Hours() {
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(
            at(2026, 9, 22, 23, 0), at(2026, 9, 22, 23, 45), 24))
            .as("同一自然日内不跨越")
            .isFalse();
    }

    @Test
    void crossingMidnightIsDetectedUnder24Hours() {
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(
            at(2026, 9, 22, 23, 45), at(2026, 9, 23, 0, 15), 24))
            .as("跨过 00:00 应判定为跨越")
            .isTrue();
    }

    @Test
    void pointExactlyOnBoundaryBelongsToNewPeriod() {
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(
            at(2026, 9, 22, 23, 45), at(2026, 9, 23, 0, 0), 24))
            .as("恰好落在 00:00 的点归属新周期，应判定为跨越")
            .isTrue();
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 23, 0, 0), 24))
            .as("00:00 所在的周期起点就是它自己")
            .isEqualTo(at(2026, 9, 23, 0, 0));
    }

    @Test
    void crossingMultiplePeriodsIsStillCrossedUnder24Hours() {
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(
            at(2026, 9, 19, 23, 45), at(2026, 9, 22, 0, 15), 24))
            .as("跨过多个周期同样算跨越（跨越次数不影响结果）")
            .isTrue();
    }

    @Test
    void twelveHoursResetsTwiceADay() {
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(
            at(2026, 9, 22, 11, 45), at(2026, 9, 22, 12, 15), 12))
            .as("12 小时周期：跨过 12:00 应判定为跨越")
            .isTrue();
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(
            at(2026, 9, 22, 12, 15), at(2026, 9, 22, 23, 45), 12))
            .as("12 小时周期：同段内不跨越")
            .isFalse();
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 22, 13, 0), 12))
            .as("12 小时周期的段起点应为 12:00")
            .isEqualTo(at(2026, 9, 22, 12, 0));
    }

    @Test
    void fortyEightHoursResetsEveryOtherDay() {
        // 2026-01-01 至 2026-09-22 相隔 6336 小时，6336 / 48 = 132，恰落在边界上
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 22, 10, 0), 48))
            .as("48 小时周期：2026-09-22 恰是边界，段起点为当日 00:00")
            .isEqualTo(at(2026, 9, 22, 0, 0));
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 23, 10, 0), 48))
            .as("48 小时周期：2026-09-23 仍属 09-22 开始的段")
            .isEqualTo(at(2026, 9, 22, 0, 0));
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 24, 10, 0), 48))
            .as("48 小时周期：2026-09-24 开启新段")
            .isEqualTo(at(2026, 9, 24, 0, 0));
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(
            at(2026, 9, 23, 23, 45), at(2026, 9, 24, 0, 15), 48))
            .as("48 小时周期：隔日 00:00 处跨越")
            .isTrue();
    }

    @Test
    void fortyEightHourBoundariesAreStableAcrossMonths() {
        List<String> boundaries = new ArrayList<>();
        LocalDateTime cursor = at(2026, 9, 20, 0, 0);
        while (cursor.isBefore(at(2026, 10, 5, 0, 0))) {
            if (GisWarningResetPeriodSupport.cutoffBeforeReset(cursor, 48).equals(cursor)) {
                boundaries.add(cursor.toLocalDate().toString());
            }
            cursor = cursor.plusDays(1);
        }
        assertThat(boundaries)
            .as("48 小时周期跨 9/10 月时的边界应保持隔日、不因月长变化而错位")
            .containsExactly("2026-09-20", "2026-09-22", "2026-09-24", "2026-09-26",
                "2026-09-28", "2026-09-30", "2026-10-02", "2026-10-04");
    }

    /**
     * 非 24 因数/倍数的周期：边界从锚点起滚动，不会一直落在整日钟点上。
     *
     * <p>锚点起的边界是 01-01 00:00、05:00、10:00、15:00、20:00、01-02 01:00…
     * 到 09-22 已滚动到 04:00 / 09:00 / 14:00 / 19:00 / 次日 00:00。
     * 这是等间隔网格的固有结果，也是设计里记录的那条风险的实测形态。</p>
     */
    @Test
    void fiveHoursRotatesBoundariesAwayFromWholeDayOffsets() {
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 22, 4, 59), 5))
            .as("5 小时周期：04:59 属前一 5 小时段（起点 04:00）")
            .isEqualTo(at(2026, 9, 22, 4, 0));
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 22, 5, 0), 5))
            .as("5 小时周期：05:00 仍属 04:00 段")
            .isEqualTo(at(2026, 9, 22, 4, 0));
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 22, 9, 0), 5))
            .as("5 小时周期：09:00 开启新段")
            .isEqualTo(at(2026, 9, 22, 9, 0));
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(
            at(2026, 9, 22, 8, 45), at(2026, 9, 22, 9, 15), 5))
            .as("5 小时周期：跨过轮转后的边界应判定为跨越")
            .isTrue();
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 23, 0, 0), 5))
            .as("5 小时周期：次日 00:00 恰是锚点网格上的边界")
            .isEqualTo(at(2026, 9, 23, 0, 0));
    }

    @Test
    void oneHourResetsEveryHour() {
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 22, 13, 45), 1))
            .as("1 小时周期：段起点为整点")
            .isEqualTo(at(2026, 9, 22, 13, 0));
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(
            at(2026, 9, 22, 13, 45), at(2026, 9, 22, 14, 0), 1))
            .as("1 小时周期：整点跨越")
            .isTrue();
    }

    @Test
    void nullPreviousDoesNotCross() {
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(null, at(2026, 9, 22, 0, 15), 24))
            .as("首次评估没有前一点，不应判定为跨越（否则会凭空重置一次）")
            .isFalse();
    }

    @Test
    void nullCurrentDoesNotCross() {
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(at(2026, 9, 22, 0, 15), null, 24))
            .as("当前点为空不应判定为跨越")
            .isFalse();
    }

    @Test
    void nonPositiveIntervalDoesNotCross() {
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(
            at(2026, 9, 22, 23, 45), at(2026, 9, 23, 0, 15), 0))
            .as("周期非正时应保守地不重置，而不是抛异常中断评估")
            .isFalse();
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(at(2026, 9, 22, 0, 15), 0))
            .as("周期非正时截止点无意义，返回null")
            .isNull();
    }

    @Test
    void timeBeforeAnchorIsHandledByFloorDivision() {
        // 基准日之前半小时：用 toHours() 会向零截断算成第 0 期，floorDiv 才能算成第 -1 期
        LocalDateTime before = ANCHOR.minusMinutes(30);
        assertThat(GisWarningResetPeriodSupport.isResetCrossed(before, ANCHOR, 24))
            .as("跨过基准日应判定为跨越——这正是 toHours() 会漏判的边界")
            .isTrue();
        assertThat(GisWarningResetPeriodSupport.cutoffBeforeReset(before, 24))
            .as("基准日之前的时刻应归属上一期")
            .isEqualTo(ANCHOR.minusHours(24));
    }

    @Test
    void repeatedCallsAreStable() {
        LocalDateTime previous = at(2026, 9, 22, 23, 45);
        LocalDateTime current = at(2026, 9, 23, 0, 15);
        boolean first = GisWarningResetPeriodSupport.isResetCrossed(previous, current, 24);
        for (int i = 0; i < 5; i++) {
            assertThat(GisWarningResetPeriodSupport.isResetCrossed(previous, current, 24))
                .as("纯函数：重复调用结果必须一致")
                .isEqualTo(first);
        }
    }

    /**
     * 构造时刻。
     *
     * @param year 年
     * @param month 月
     * @param day 日
     * @param hour 时
     * @param minute 分
     * @return 时刻
     */
    private static LocalDateTime at(int year, int month, int day, int hour, int minute) {
        return LocalDateTime.of(year, month, day, hour, minute);
    }
}
