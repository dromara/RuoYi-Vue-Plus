package org.dromara.gis.service.support;

import org.dromara.gis.domain.GisWaterQualityWarningState;
import org.dromara.gis.enums.GisWaterQualityRulePhaseEnum;

/**
 * 水质报警规则的通用计数状态机。
 *
 * <p>《水质报警规则》§4 的 11 条规则都能归约为同一个形态：<b>连续满足触发条件 N 个点则报警，
 * 连续满足恢复条件 M 个点则恢复</b>。差别只在 N、M 与「什么算满足」——后者由调用方按规则
 * 逐点求出 {@code conditionMet} 与 {@code recoverMet} 传进来。因此这里只实现一套计数逻辑，
 * 避免为 11 条规则写 11 份相似的状态流转。</p>
 *
 * <table border="1">
 *   <caption>各规则的 N / M 与条件口径</caption>
 *   <tr><th>规则</th><th>N（确认点数）</th><th>M（恢复点数）</th><th>触发条件</th><th>恢复条件</th></tr>
 *   <tr><td>水位异常</td><td>1</td><td>1</td><td>两指标同时贴底</td><td>任一指标不再贴底</td></tr>
 *   <tr><td>指标设备异常</td><td>1</td><td>1</td><td>命中 4 条判据之一</td><td>不再命中</td></tr>
 *   <tr><td>三级严重超标</td><td>1</td><td>1</td><td>超过三级阈值</td><td>回落到阈值内</td></tr>
 *   <tr><td>持续上涨风险</td><td>5 个点（=4 次上涨）</td><td>2</td><td>本点较前一点上涨</td><td>本点不再上涨</td></tr>
 *   <tr><td>二级破阈</td><td>4</td><td>4</td><td>窗口达标</td><td>低于 T2</td></tr>
 *   <tr><td>超阈值</td><td>3</td><td>4</td><td>窗口达标</td><td>低于 T2</td></tr>
 * </table>
 *
 * <p><b>为什么「持续上涨风险」传进来的是 4 而不是 5</b>：规则文档说「连续 4 次上涨，且 5 个点均合格」。
 * 5 个点是「4 次上涨」这个事件的观测范围，而逐点计数时每个点只能判「本点相对前一点是否上涨」，
 * 因此需要累计的是 4 次上涨。调用方用
 * {@link GisWaterQualityRuleSupport#requiredRiseCount(Integer)} 做这个换算。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityRuleStateMachine {

    private GisWaterQualityRuleStateMachine() {
    }

    /**
     * 按本点的条件满足情况推进状态。
     *
     * @param state 待推进的状态对象（会被就地修改），不得为null
     * @param conditionMet 本点是否满足该规则的触发条件
     * @param recoverMet 本点是否满足该规则的恢复条件
     * @param confirmPoints 确认所需连续点数
     * @param recoverPoints 恢复所需连续点数
     * @return 推进结果
     */
    public static GisWaterQualityRuleDecision advance(GisWaterQualityWarningState state,
                                                      boolean conditionMet, boolean recoverMet,
                                                      int confirmPoints, int recoverPoints) {
        if (state == null) {
            throw new IllegalArgumentException("推进状态机要求状态对象非空");
        }
        GisWaterQualityRulePhaseEnum phase = GisWaterQualityRulePhaseEnum.of(state.getState());
        int requiredConfirm = Math.max(1, confirmPoints);
        int requiredRecover = Math.max(1, recoverPoints);

        if (phase == GisWaterQualityRulePhaseEnum.FIRING) {
            return advanceWhileFiring(state, recoverMet, requiredRecover, phase);
        }
        return advanceWhileIdle(state, conditionMet, requiredConfirm, phase);
    }

    /**
     * 报警中的推进：只累计恢复点数，不再重复开单。
     *
     * @param state 状态对象
     * @param recoverMet 本点是否满足恢复条件
     * @param requiredRecover 恢复所需连续点数
     * @param phase 当前阶段
     * @return 推进结果
     */
    private static GisWaterQualityRuleDecision advanceWhileFiring(GisWaterQualityWarningState state,
                                                                  boolean recoverMet, int requiredRecover,
                                                                  GisWaterQualityRulePhaseEnum phase) {
        if (!recoverMet) {
            // 条件仍在满足或证据不足，恢复计数清零，继续报警
            state.setRecoverCount(0);
            state.setState(phase.getCode());
            return GisWaterQualityRuleDecision.idle(phase);
        }
        int recoverCount = count(state.getRecoverCount()) + 1;
        if (recoverCount >= requiredRecover) {
            state.setRecoverCount(0);
            state.setConfirmCount(0);
            state.setState(GisWaterQualityRulePhaseEnum.NORMAL.getCode());
            return new GisWaterQualityRuleDecision(false, true, GisWaterQualityRulePhaseEnum.NORMAL,
                "连续 " + recoverCount + " 点满足恢复条件");
        }
        state.setRecoverCount(recoverCount);
        state.setState(phase.getCode());
        return GisWaterQualityRuleDecision.idle(phase);
    }

    /**
     * 未报警时的推进：累计确认点数，达到即触发。
     *
     * @param state 状态对象
     * @param conditionMet 本点是否满足触发条件
     * @param requiredConfirm 确认所需连续点数
     * @param phase 当前阶段
     * @return 推进结果
     */
    private static GisWaterQualityRuleDecision advanceWhileIdle(GisWaterQualityWarningState state,
                                                                boolean conditionMet, int requiredConfirm,
                                                                GisWaterQualityRulePhaseEnum phase) {
        // 未报警时恢复计数无意义
        state.setRecoverCount(0);
        if (!conditionMet) {
            state.setConfirmCount(0);
            state.setState(GisWaterQualityRulePhaseEnum.NORMAL.getCode());
            return GisWaterQualityRuleDecision.idle(GisWaterQualityRulePhaseEnum.NORMAL);
        }
        int confirmCount = count(state.getConfirmCount()) + 1;
        if (confirmCount >= requiredConfirm) {
            state.setConfirmCount(0);
            state.setState(GisWaterQualityRulePhaseEnum.FIRING.getCode());
            return new GisWaterQualityRuleDecision(true, false, GisWaterQualityRulePhaseEnum.FIRING,
                "连续 " + confirmCount + " 点满足触发条件");
        }
        state.setConfirmCount(confirmCount);
        state.setState(GisWaterQualityRulePhaseEnum.ACCUMULATING.getCode());
        return GisWaterQualityRuleDecision.idle(GisWaterQualityRulePhaseEnum.ACCUMULATING);
    }

    /**
     * 断开连续段时重置累计，保证「同一连续段」这一约束成立。
     *
     * <p>跨段的窗口不成立，因此确认与恢复计数都要清零；已处于报警中的记录不受影响——
     * 空窗不构成恢复证据，报警保持到出现明确的恢复点为止。</p>
     *
     * @param state 状态对象
     */
    public static void resetOnSegmentBreak(GisWaterQualityWarningState state) {
        if (state == null) {
            return;
        }
        state.setConfirmCount(0);
        state.setRecoverCount(0);
        GisWaterQualityRulePhaseEnum phase = GisWaterQualityRulePhaseEnum.of(state.getState());
        if (phase != GisWaterQualityRulePhaseEnum.FIRING) {
            state.setState(GisWaterQualityRulePhaseEnum.NORMAL.getCode());
        }
    }

    /**
     * 空安全的计数取值。
     *
     * @param value 计数
     * @return 非负计数
     */
    private static int count(Integer value) {
        return value == null || value < 0 ? 0 : value;
    }
}
