package org.dromara.gis.service.support;

import org.dromara.gis.constant.GisWaterQualityWarningConstants;
import org.dromara.gis.enums.GisWarningConditionTypeEnum;

/**
 * 水质报警规则的默认值与取值兜底。
 *
 * <p>{@code confirm_points} / {@code recover_points} / {@code threshold_multiplier} 是本次新增的列，
 * 对存量行与尚未执行增量脚本的窗口期都是 {@code NULL}。这里对 {@code NULL} 取《水质报警规则》
 * §4 总表的默认值而<b>不抛异常</b>，避免脚本执行前后出现行为断层。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityRuleSupport {

    private GisWaterQualityRuleSupport() {
    }

    /**
     * 取确认点数。
     *
     * @param configured 规则表配置值，可为null
     * @param conditionType 条件类型
     * @return 生效的确认点数，至少为1
     */
    public static int confirmPoints(Integer configured, String conditionType) {
        if (configured != null && configured > 0) {
            return configured;
        }
        return defaultConfirmPoints(conditionType);
    }

    /**
     * 取恢复点数。
     *
     * @param configured 规则表配置值，可为null
     * @param conditionType 条件类型
     * @return 生效的恢复点数，至少为1
     */
    public static int recoverPoints(Integer configured, String conditionType) {
        if (configured != null && configured > 0) {
            return configured;
        }
        return defaultRecoverPoints(conditionType);
    }

    /**
     * 取倍数型阈值。
     *
     * @param configured 规则表配置值，可为null
     * @return 生效的倍数
     */
    public static double thresholdMultiplier(Double configured) {
        return configured != null && configured > 0
            ? configured
            : GisWaterQualityWarningConstants.DEFAULT_CONDUCTIVITY_SEVERE_MULTIPLIER;
    }

    /**
     * 取绝对阈值型的三级报警阈值。
     *
     * @param configured 规则表配置值，可为null
     * @return 生效的绝对阈值
     */
    public static double severeAbsoluteThreshold(Double configured) {
        return configured != null && configured > 0
            ? configured
            : GisWaterQualityWarningConstants.DEFAULT_COD_SEVERE_THRESHOLD;
    }

    /**
     * 取状态机的状态键。
     *
     * <p>「水位异常」是跨指标判定，但仍需要一个状态键来保证「已报就不重复报」，
     * 其 {@code metric_code} 固定取 COD（该规则的左值指标）。</p>
     *
     * @param conditionType 条件类型
     * @return 状态键
     */
    public static String stateKey(String conditionType) {
        return conditionType;
    }

    /**
     * 把「持续上涨风险」的确认点数换算为需要累计的上涨次数。
     *
     * <p>规则文档说「连续 4 次上涨，且 5 个点均合格」——5 个点是观测范围，
     * 而逐点判定时每个点只能回答「本点相对前一点是否上涨」，
     * 因此需要累计的是 {@code 确认点数 - 1} 次上涨。其余规则的点数与计数一一对应。</p>
     *
     * @param confirmPoints 规则表配置的确认点数
     * @return 需要累计的上涨次数，至少为1
     */
    public static int requiredRiseCount(Integer confirmPoints) {
        int points = confirmPoints == null || confirmPoints <= 0
            ? GisWaterQualityWarningConstants.DEFAULT_RISING_CONFIRM_POINTS
            : confirmPoints;
        return Math.max(1, points - 1);
    }

    /**
     * 按条件类型取默认确认点数。
     *
     * @param conditionType 条件类型
     * @return 默认确认点数
     */
    private static int defaultConfirmPoints(String conditionType) {
        if (conditionType == null) {
            return GisWaterQualityWarningConstants.DEFAULT_INSTANT_CONFIRM_POINTS;
        }
        return switch (conditionType) {
            case "RISING_RISK" -> GisWaterQualityWarningConstants.DEFAULT_RISING_CONFIRM_POINTS;
            case "LEVEL2_BREACH" -> GisWaterQualityWarningConstants.DEFAULT_LEVEL2_CONFIRM_POINTS;
            case "DIRECT_BREACH" -> GisWaterQualityWarningConstants.DEFAULT_DIRECT_BREACH_CONFIRM_POINTS;
            default -> GisWaterQualityWarningConstants.DEFAULT_INSTANT_CONFIRM_POINTS;
        };
    }

    /**
     * 按条件类型取默认恢复点数。
     *
     * @param conditionType 条件类型
     * @return 默认恢复点数
     */
    private static int defaultRecoverPoints(String conditionType) {
        if (conditionType == null) {
            return GisWaterQualityWarningConstants.DEFAULT_INSTANT_CONFIRM_POINTS;
        }
        return switch (conditionType) {
            case "RISING_RISK" -> GisWaterQualityWarningConstants.DEFAULT_RISING_RECOVER_POINTS;
            case "LEVEL2_BREACH", "DIRECT_BREACH" -> GisWaterQualityWarningConstants.DEFAULT_BREACH_RECOVER_POINTS;
            default -> GisWaterQualityWarningConstants.DEFAULT_INSTANT_CONFIRM_POINTS;
        };
    }

    /**
     * 判断条件类型是否由水质规则评估引擎处理。
     *
     * @param conditionType 条件类型
     * @return true 表示由本引擎处理
     */
    public static boolean isWaterQualityRule(String conditionType) {
        return GisWarningConditionTypeEnum.isWaterQualityRule(conditionType);
    }
}
