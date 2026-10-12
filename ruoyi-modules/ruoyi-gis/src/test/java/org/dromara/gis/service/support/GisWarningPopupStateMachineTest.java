package org.dromara.gis.service.support;

import org.dromara.gis.domain.GisWarningPopup;
import org.dromara.gis.domain.param.GisWarningPopupMetric;
import org.dromara.gis.enums.GisWarningLevelEnum;
import org.dromara.gis.enums.GisWarningPointStatusEnum;
import org.dromara.gis.enums.GisWarningPopupStatusEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 报警提示窗状态机的单元测试。
 *
 * <p>覆盖《风险预警提示窗》的开窗、同级刷新、升级到三级补推、回落保留最高级、确认幂等与跨周期刷新。
 * 这些是最容易在运行期表现为「多推了一次」或「级别不升级」的部分，故在此逐条锁定。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWarningPopupStateMachineTest {

    private static final LocalDateTime T0 = LocalDateTime.of(2026, 10, 10, 8, 0);

    @Test
    void onlyRiskConditionTypesEnterPopup() {
        assertThat(GisWarningPopupStateMachine.isPopupAlarm("LEVEL_1", "RISING_RISK")).isTrue();
        assertThat(GisWarningPopupStateMachine.isPopupAlarm("LEVEL_2", "LEVEL2_BREACH")).isTrue();
        assertThat(GisWarningPopupStateMachine.isPopupAlarm("LEVEL_3", "SEVERE_EXCEED")).isTrue();
        assertThat(GisWarningPopupStateMachine.isPopupAlarm("LEVEL_1", "WATER_LEVEL_ABNORMAL"))
            .as("水位较低的规则级别同样是 LEVEL_1，但不入窗")
            .isFalse();
        assertThat(GisWarningPopupStateMachine.isPopupAlarm("LEVEL_1", "DEVICE_VALUE_ABNORMAL"))
            .as("设备健康状况不入窗")
            .isFalse();
        assertThat(GisWarningPopupStateMachine.isPopupAlarm("LEVEL_3", "DIRECT_BREACH"))
            .as("超阈值报警不在入窗白名单")
            .isFalse();
    }

    @Test
    void firstRiskOpensNewRoundAndPushesOnce() {
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRiskAlarm(
            null, null, alarm(GisWarningLevelEnum.LEVEL_1.getCode(), "RISING_RISK", "COD", T0), 3);

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.OPEN);
        assertThat(decision.push()).as("开窗推送一次").isTrue();
        GisWarningPopup popup = decision.popup();
        assertThat(popup.getRoundNo()).isEqualTo(3);
        assertThat(popup.getPopupStatus()).isEqualTo(GisWarningPopupStatusEnum.ACTIVE.getCode());
        assertThat(popup.getWarningLevel()).isEqualTo("LEVEL_1");
        assertThat(popup.getMaxLevel()).isEqualTo("LEVEL_1");
        assertThat(popup.getPushCount()).isEqualTo(1);
        assertThat(popup.getConfirmed()).isEqualTo("0");
        assertThat(popup.getPointStatus()).isEqualTo(GisWarningPointStatusEnum.LEVEL_1_UNCONFIRMED.getCode());
        assertThat(popup.getMetricCodes()).isEqualTo("COD");
    }

    @Test
    void sameLevelOnlyRefreshesWithoutPush() {
        GisWarningPopup active = active("LEVEL_1", "LEVEL_1", T0);
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRiskAlarm(
            active, null, alarm("LEVEL_1", "RISING_RISK", "COD", T0.plusMinutes(10)), 1);

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.REFRESH);
        assertThat(decision.push()).isFalse();
        assertThat(decision.popup().getMaxLevel()).isEqualTo("LEVEL_1");
        assertThat(decision.popup().getLatestUpdateTime()).isEqualTo(T0.plusMinutes(10));
    }

    @Test
    void escalationToLevelTwoRefreshesWithoutPush() {
        GisWarningPopup active = active("LEVEL_1", "LEVEL_1", T0);
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRiskAlarm(
            active, null, alarm("LEVEL_2", "LEVEL2_BREACH", "COD", T0.plusMinutes(10)), 1);

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.ESCALATE);
        assertThat(decision.push()).as("未确认前升级不追加推送").isFalse();
        assertThat(decision.popup().getWarningLevel()).isEqualTo("LEVEL_2");
        assertThat(decision.popup().getMaxLevel()).isEqualTo("LEVEL_2");
        assertThat(decision.popup().getPointStatus())
            .isEqualTo(GisWarningPointStatusEnum.LEVEL_2_UNCONFIRMED.getCode());
    }

    @Test
    void escalationToLevelThreePushesAgain() {
        GisWarningPopup active = active("LEVEL_2", "LEVEL_2", T0);
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRiskAlarm(
            active, null, alarm("LEVEL_3", "SEVERE_EXCEED", "CONDUCTIVITY", T0.plusMinutes(20)), 1);

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.ESCALATE);
        assertThat(decision.popup().getWarningLevel()).isEqualTo("LEVEL_3");
        assertThat(decision.popup().getMaxLevel()).isEqualTo("LEVEL_3");
        assertThat(decision.push())
            .as("升到三级风险要按文档补推一次")
            .isTrue();
        assertThat(decision.popup().getPushCount()).as("推送次数累加").isEqualTo(2);
        assertThat(decision.popup().getLastPushTime()).isEqualTo(T0.plusMinutes(20));
    }

    @Test
    void levelThreePushHappensAtMostOncePerRound() {
        GisWarningPopup first = GisWarningPopupStateMachine.onRiskAlarm(
            null, null, alarm("LEVEL_1", "RISING_RISK", "COD", T0), 1).popup();
        GisWarningPopupDecision toLevel2 = GisWarningPopupStateMachine.onRiskAlarm(
            first, null, alarm("LEVEL_2", "LEVEL2_BREACH", "COD", T0.plusMinutes(10)), 1);
        assertThat(toLevel2.push()).as("升二级不补推").isFalse();

        GisWarningPopupDecision toLevel3 = GisWarningPopupStateMachine.onRiskAlarm(
            toLevel2.popup(), null, alarm("LEVEL_3", "SEVERE_EXCEED", "COD", T0.plusMinutes(20)), 1);
        assertThat(toLevel3.push()).as("升三级补推一次").isTrue();

        GisWarningPopupDecision stillLevel3 = GisWarningPopupStateMachine.onRiskAlarm(
            toLevel3.popup(), null, alarm("LEVEL_3", "SEVERE_EXCEED", "COD", T0.plusMinutes(30)), 1);
        assertThat(stillLevel3.action()).isEqualTo(GisWarningPopupDecision.Action.REFRESH);
        assertThat(stillLevel3.push()).as("已达最高级别后不再重复补推").isFalse();
        assertThat(stillLevel3.popup().getPushCount()).isEqualTo(2);
    }

    @Test
    void downgradeKeepsHighestLevelOfRound() {
        GisWarningPopup active = active("LEVEL_2", "LEVEL_2", T0);
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRiskAlarm(
            active, null, alarm("LEVEL_1", "RISING_RISK", "COD", T0.plusMinutes(30)), 1);

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.REFRESH);
        assertThat(decision.popup().getWarningLevel())
            .as("回落保留本轮最高级别")
            .isEqualTo("LEVEL_2");
        assertThat(decision.popup().getMaxLevel()).isEqualTo("LEVEL_2");
    }

    @Test
    void bothMetricsShareOneWindow() {
        GisWarningPopupDecision first = GisWarningPopupStateMachine.onRiskAlarm(
            null, null, alarm("LEVEL_1", "RISING_RISK", "COD", T0), 1);
        GisWarningPopupDecision second = GisWarningPopupStateMachine.onRiskAlarm(
            first.popup(), first.metrics(),
            alarm("LEVEL_1", "RISING_RISK", "CONDUCTIVITY", T0.plusMinutes(10)), 1);

        assertThat(second.action()).isEqualTo(GisWarningPopupDecision.Action.REFRESH);
        Map<String, GisWarningPopupMetric> metrics = second.metrics();
        assertThat(metrics).containsKeys("COD", "CONDUCTIVITY");
        assertThat(second.popup().getMetricCodes()).isEqualTo("COD,CONDUCTIVITY");
    }

    @Test
    void nonPopupAlarmIsIgnored() {
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRiskAlarm(
            null, null, alarm("LEVEL_1", "WATER_LEVEL_ABNORMAL", "COD", T0), 1);

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.IGNORE);
        assertThat(decision.push()).isFalse();
        assertThat(decision.popup()).isNull();
    }

    @Test
    void confirmClosesRoundWithoutPushAndKeepsConfirmedLevel() {
        GisWarningPopup active = active("LEVEL_2", "LEVEL_2", T0);
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onConfirm(
            active, null, 99L, T0.plusMinutes(40));

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.CONFIRM);
        assertThat(decision.push()).isFalse();
        assertThat(decision.popup().getPopupStatus()).isEqualTo(GisWarningPopupStatusEnum.CONFIRMED.getCode());
        assertThat(decision.popup().getConfirmed()).isEqualTo("1");
        assertThat(decision.popup().getConfirmUserId()).isEqualTo(99L);
        assertThat(decision.popup().getPointStatus())
            .as("确认后点位状态保留在当前确认级别")
            .isEqualTo(GisWarningPointStatusEnum.LEVEL_2_CONFIRMED.getCode());
    }

    @Test
    void confirmIsIdempotent() {
        GisWarningPopup done = active("LEVEL_2", "LEVEL_2", T0);
        done.setPopupStatus(GisWarningPopupStatusEnum.CONFIRMED.getCode());
        done.setConfirmUserId(1L);
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onConfirm(
            done, null, 2L, T0.plusMinutes(50));

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.IGNORE);
        assertThat(done.getConfirmUserId()).isEqualTo(1L);
    }

    @Test
    void afterConfirmNextRiskOpensNewRoundAndPushesAgain() {
        GisWarningPopup decided = active("LEVEL_2", "LEVEL_2", T0);
        decided.setPopupStatus(GisWarningPopupStatusEnum.CONFIRMED.getCode());
        int nextRound = decided.getRoundNo() + 1;
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRiskAlarm(
            null, null, alarm("LEVEL_1", "RISING_RISK", "COD", T0.plusHours(1)), nextRound);

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.OPEN);
        assertThat(decision.push()).isTrue();
        assertThat(decision.popup().getRoundNo()).isEqualTo(nextRound);
    }

    @Test
    void popupLinksToTriggeringWarningRecord() {
        GisWarningPopupDecision opened = GisWarningPopupStateMachine.onRiskAlarm(
            null, null, alarm(101L, "LEVEL_1", "RISING_RISK", "COD", T0), 1);
        assertThat(opened.popup().getTriggerWarningId())
            .as("开窗时记录触发预警记录")
            .isEqualTo(101L);
        assertThat(opened.popup().getLatestWarningId()).isEqualTo(101L);

        GisWarningPopupDecision escalated = GisWarningPopupStateMachine.onRiskAlarm(
            opened.popup(), opened.metrics(),
            alarm(202L, "LEVEL_3", "SEVERE_EXCEED", "CONDUCTIVITY", T0.plusMinutes(20)), 1);
        assertThat(escalated.popup().getTriggerWarningId())
            .as("升级不改写触发记录，仍是开窗那条")
            .isEqualTo(101L);
        assertThat(escalated.popup().getLatestWarningId())
            .as("升级刷新最近关联记录")
            .isEqualTo(202L);

        GisWarningPopupDecision refreshed = GisWarningPopupStateMachine.onRiskAlarm(
            escalated.popup(), escalated.metrics(),
            alarm(303L, "LEVEL_1", "RISING_RISK", "COD", T0.plusMinutes(30)), 1);
        assertThat(refreshed.action()).isEqualTo(GisWarningPopupDecision.Action.REFRESH);
        assertThat(refreshed.popup().getTriggerWarningId()).isEqualTo(101L);
        assertThat(refreshed.popup().getLatestWarningId()).isEqualTo(303L);
    }

    @Test
    void refreshAdvancesLastUpdateTimeWithoutPushOrRelink() {
        GisWarningPopupDecision opened = GisWarningPopupStateMachine.onRiskAlarm(
            null, null, alarm(101L, "LEVEL_1", "RISING_RISK", "COD", T0), 1);
        GisWarningPopupDecision refreshed = GisWarningPopupStateMachine.onRefresh(
            opened.popup(), opened.metrics(),
            alarm(null, "LEVEL_1", "RISING_RISK", "COD", T0.plusMinutes(30)));

        assertThat(refreshed.action()).isEqualTo(GisWarningPopupDecision.Action.REFRESH);
        assertThat(refreshed.push()).as("同级持续不推送").isFalse();
        assertThat(refreshed.popup().getLatestUpdateTime()).isEqualTo(T0.plusMinutes(30));
        assertThat(refreshed.popup().getLatestWarningId())
            .as("没有新记录，最近来源不应被改写")
            .isEqualTo(101L);
        assertThat(refreshed.popup().getPushCount()).isEqualTo(1);
    }

    @Test
    void refreshDoesNotReopenConfirmedRound() {
        GisWarningPopup active = active("LEVEL_3", "LEVEL_3", T0);
        active.setPopupStatus(GisWarningPopupStatusEnum.CONFIRMED.getCode());
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRefresh(
            active, null, alarm(null, "LEVEL_3", "SEVERE_EXCEED", "COD", T0.plusHours(1)));

        assertThat(decision.action())
            .as("确认后条件仍在持续也不得重开本轮（需求 §5.5）")
            .isEqualTo(GisWarningPopupDecision.Action.IGNORE);
        assertThat(decision.push()).isFalse();
    }

    @Test
    void refreshIgnoresWhenNoActivePopup() {
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRefresh(
            null, null, alarm(null, "LEVEL_1", "RISING_RISK", "COD", T0));

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.IGNORE);
    }

    @Test
    void refreshIgnoresNonPopupAlarm() {
        GisWarningPopupDecision opened = GisWarningPopupStateMachine.onRiskAlarm(
            null, null, alarm(101L, "LEVEL_1", "RISING_RISK", "COD", T0), 1);
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onRefresh(
            opened.popup(), opened.metrics(),
            alarm(null, "LEVEL_1", "WATER_LEVEL_ABNORMAL", "COD", T0.plusMinutes(10)));

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.IGNORE);
    }

    @Test
    void resetBoundaryExpiresActivePopupWithoutPush() {
        GisWarningPopup active = active("LEVEL_3", "LEVEL_3", T0);
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onResetBoundary(
            active, null, T0.plusDays(1));

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.EXPIRE);
        assertThat(decision.push()).isFalse();
        assertThat(decision.popup().getPopupStatus()).isEqualTo(GisWarningPopupStatusEnum.EXPIRED.getCode());
        assertThat(decision.popup().getPointStatus()).isEqualTo(GisWarningPointStatusEnum.NONE.getCode());
    }

    @Test
    void resetBoundaryIgnoresTerminalPopup() {
        GisWarningPopup done = active("LEVEL_1", "LEVEL_1", T0);
        done.setPopupStatus(GisWarningPopupStatusEnum.CONFIRMED.getCode());
        GisWarningPopupDecision decision = GisWarningPopupStateMachine.onResetBoundary(
            done, null, T0.plusDays(1));

        assertThat(decision.action()).isEqualTo(GisWarningPopupDecision.Action.IGNORE);
    }

    private static GisWarningPopup active(String level, String maxLevel, LocalDateTime time) {
        GisWarningPopup popup = new GisWarningPopup();
        popup.setDeviceId(1L);
        popup.setRoundNo(1);
        popup.setPopupStatus(GisWarningPopupStatusEnum.ACTIVE.getCode());
        popup.setWarningLevel(level);
        popup.setMaxLevel(maxLevel);
        popup.setWarningName("名称");
        popup.setConfirmed("0");
        popup.setPushCount(1);
        popup.setFirstTriggerTime(time);
        popup.setLatestUpdateTime(time);
        popup.setPointStatus(GisWarningPointStatusEnum.of(level, false).getCode());
        return popup;
    }

    private static GisWarningPopupAlarm alarm(String level, String conditionType,
                                              String metricCode, LocalDateTime time) {
        return alarm(1L, level, conditionType, metricCode, time);
    }

    private static GisWarningPopupAlarm alarm(Long warningId, String level, String conditionType,
                                              String metricCode, LocalDateTime time) {
        return new GisWarningPopupAlarm(warningId, level, conditionType, "名称",
            metricCode, metricCode, "10", time);
    }


}
