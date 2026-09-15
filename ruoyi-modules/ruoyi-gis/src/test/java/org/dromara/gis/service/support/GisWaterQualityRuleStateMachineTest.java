package org.dromara.gis.service.support;

import org.dromara.gis.domain.GisWaterQualityWarningState;
import org.dromara.gis.enums.GisWaterQualityRulePhaseEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 水质报警规则状态机测试。
 *
 * <p>覆盖确认点数、恢复点数、计数重置与断段重置四类流转。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityRuleStateMachineTest {

    /**
     * 确认点数为 1（水位异常、设备异常、三级）时首个满足点即触发。
     */
    @Test
    void instantRuleFiresOnFirstSatisfiedPoint() {
        GisWaterQualityWarningState state = state();

        GisWaterQualityRuleDecision decision = GisWaterQualityRuleStateMachine
            .advance(state, true, false, 1, 1);

        assertThat(decision.fire()).isTrue();
        assertThat(decision.recover()).isFalse();
        assertThat(state.getState()).isEqualTo(GisWaterQualityRulePhaseEnum.FIRING.getCode());
    }

    /**
     * 确认点数为 4 时需连续 4 个满足点才触发，中途断开则重新累计。
     */
    @Test
    void counterRuleRequiresConsecutivePoints() {
        GisWaterQualityWarningState state = state();

        assertThat(GisWaterQualityRuleStateMachine.advance(state, true, false, 4, 4).fire()).isFalse();
        assertThat(GisWaterQualityRuleStateMachine.advance(state, true, false, 4, 4).fire()).isFalse();
        assertThat(state.getState()).isEqualTo(GisWaterQualityRulePhaseEnum.ACCUMULATING.getCode());
        assertThat(state.getConfirmCount()).isEqualTo(2);

        // 第三个点不满足，计数清零
        assertThat(GisWaterQualityRuleStateMachine.advance(state, false, false, 4, 4).fire()).isFalse();
        assertThat(state.getConfirmCount()).isZero();
        assertThat(state.getState()).isEqualTo(GisWaterQualityRulePhaseEnum.NORMAL.getCode());

        assertThat(GisWaterQualityRuleStateMachine.advance(state, true, false, 4, 4).fire()).isFalse();
        assertThat(GisWaterQualityRuleStateMachine.advance(state, true, false, 4, 4).fire()).isFalse();
        assertThat(GisWaterQualityRuleStateMachine.advance(state, true, false, 4, 4).fire()).isFalse();
        assertThat(GisWaterQualityRuleStateMachine.advance(state, true, false, 4, 4).fire())
            .as("重新累计满 4 点后触发")
            .isTrue();
    }

    /**
     * 报警中不重复开单。
     */
    @Test
    void firingStateDoesNotFireAgain() {
        GisWaterQualityWarningState state = state();
        GisWaterQualityRuleStateMachine.advance(state, true, false, 1, 1);

        for (int i = 0; i < 5; i++) {
            GisWaterQualityRuleDecision decision = GisWaterQualityRuleStateMachine
                .advance(state, true, false, 1, 1);
            assertThat(decision.fire()).as("第 %d 次不应重复触发", i).isFalse();
            assertThat(decision.recover()).isFalse();
        }
        assertThat(state.getState()).isEqualTo(GisWaterQualityRulePhaseEnum.FIRING.getCode());
    }

    /**
     * 恢复点数为 4 时需连续 4 个恢复点才闭环。
     */
    @Test
    void recoveryRequiresConfiguredConsecutivePoints() {
        GisWaterQualityWarningState state = firing();

        for (int i = 1; i <= 3; i++) {
            GisWaterQualityRuleDecision decision = GisWaterQualityRuleStateMachine
                .advance(state, false, true, 4, 4);
            assertThat(decision.recover()).as("第 %d 个恢复点不应闭环", i).isFalse();
            assertThat(state.getRecoverCount()).isEqualTo(i);
        }
        GisWaterQualityRuleDecision last = GisWaterQualityRuleStateMachine.advance(state, false, true, 4, 4);
        assertThat(last.recover()).isTrue();
        assertThat(state.getState()).isEqualTo(GisWaterQualityRulePhaseEnum.NORMAL.getCode());
        assertThat(state.getRecoverCount()).isZero();
        assertThat(state.getConfirmCount()).isZero();
    }

    /**
     * 恢复过程中条件重新满足，恢复计数清零，报警继续。
     */
    @Test
    void recoveryCounterResetsWhenConditionReturns() {
        GisWaterQualityWarningState state = firing();

        GisWaterQualityRuleStateMachine.advance(state, false, true, 4, 4);
        GisWaterQualityRuleStateMachine.advance(state, false, true, 4, 4);
        assertThat(state.getRecoverCount()).isEqualTo(2);

        GisWaterQualityRuleStateMachine.advance(state, true, false, 4, 4);
        assertThat(state.getRecoverCount())
            .as("条件重新满足时恢复计数必须清零")
            .isZero();
        assertThat(state.getState()).isEqualTo(GisWaterQualityRulePhaseEnum.FIRING.getCode());
    }

    /**
     * 恢复点数为 1 时首个恢复点即闭环。
     */
    @Test
    void instantRecoveryClosesImmediately() {
        GisWaterQualityWarningState state = firing();

        GisWaterQualityRuleDecision decision = GisWaterQualityRuleStateMachine
            .advance(state, false, true, 1, 1);

        assertThat(decision.recover()).isTrue();
        assertThat(state.getState()).isEqualTo(GisWaterQualityRulePhaseEnum.NORMAL.getCode());
    }

    /**
     * 断段重置确认与恢复计数，但不影响已处于报警中的记录。
     */
    @Test
    void segmentBreakResetsCountersButKeepsFiring() {
        GisWaterQualityWarningState firing = firing();
        firing.setRecoverCount(2);
        GisWaterQualityRuleStateMachine.resetOnSegmentBreak(firing);
        assertThat(firing.getRecoverCount()).isZero();
        assertThat(firing.getConfirmCount()).isZero();
        assertThat(firing.getState())
            .as("空窗不构成恢复证据，报警保持")
            .isEqualTo(GisWaterQualityRulePhaseEnum.FIRING.getCode());

        GisWaterQualityWarningState accumulating = state();
        GisWaterQualityRuleStateMachine.advance(accumulating, true, false, 4, 4);
        GisWaterQualityRuleStateMachine.advance(accumulating, true, false, 4, 4);
        GisWaterQualityRuleStateMachine.resetOnSegmentBreak(accumulating);
        assertThat(accumulating.getConfirmCount()).isZero();
        assertThat(accumulating.getState()).isEqualTo(GisWaterQualityRulePhaseEnum.NORMAL.getCode());
    }

    /**
     * 断段重置对 null 状态安全。
     */
    @Test
    void segmentBreakToleratesNullState() {
        GisWaterQualityRuleStateMachine.resetOnSegmentBreak(null);
    }

    /**
     * 计数缺失或为负时按 0 处理，不抛异常。
     */
    @Test
    void nullAndNegativeCountersAreTolerated() {
        GisWaterQualityWarningState state = state();
        state.setConfirmCount(null);
        assertThat(GisWaterQualityRuleStateMachine.advance(state, true, false, 2, 1).fire()).isFalse();

        state.setConfirmCount(-5);
        assertThat(GisWaterQualityRuleStateMachine.advance(state, true, false, 2, 1).fire())
            .as("-5 视为 0，本点累计到 1，未达 2")
            .isFalse();
    }

    /**
     * 未知阶段按「正常」处理。
     */
    @Test
    void unknownPhaseFallsBackToNormal() {
        GisWaterQualityWarningState state = state();
        state.setState("SOMETHING_ELSE");
        assertThat(GisWaterQualityRuleStateMachine.advance(state, false, false, 1, 1).phase())
            .isEqualTo(GisWaterQualityRulePhaseEnum.NORMAL);
    }

    /**
     * 持续上涨风险的确认点数换算：5 个点 = 4 次上涨。
     */
    @Test
    void risingRiskConfirmPointsConvertToRiseCount() {
        assertThat(GisWaterQualityRuleSupport.requiredRiseCount(5)).isEqualTo(4);
        assertThat(GisWaterQualityRuleSupport.requiredRiseCount(null)).isEqualTo(4);
        assertThat(GisWaterQualityRuleSupport.requiredRiseCount(0)).isEqualTo(4);
        assertThat(GisWaterQualityRuleSupport.requiredRiseCount(2)).isEqualTo(1);
        assertThat(GisWaterQualityRuleSupport.requiredRiseCount(1)).isEqualTo(1);
    }

    /**
     * null 状态应被明确拒绝，避免静默丢计数。
     */
    @Test
    void nullStateIsRejected() {
        assertThatThrownBy(() -> GisWaterQualityRuleStateMachine.advance(null, true, false, 1, 1))
            .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * 构造初始状态。
     *
     * @return 状态
     */
    private static GisWaterQualityWarningState state() {
        GisWaterQualityWarningState state = new GisWaterQualityWarningState();
        state.setDeviceId(1L);
        state.setMetricCode("COD");
        state.setStateKey("LEVEL2_BREACH");
        state.setState(GisWaterQualityRulePhaseEnum.NORMAL.getCode());
        state.setConfirmCount(0);
        state.setRecoverCount(0);
        return state;
    }

    /**
     * 构造已处于报警中的状态。
     *
     * @return 状态
     */
    private static GisWaterQualityWarningState firing() {
        GisWaterQualityWarningState state = state();
        state.setState(GisWaterQualityRulePhaseEnum.FIRING.getCode());
        state.setOpenWarningId(100L);
        return state;
    }
}
