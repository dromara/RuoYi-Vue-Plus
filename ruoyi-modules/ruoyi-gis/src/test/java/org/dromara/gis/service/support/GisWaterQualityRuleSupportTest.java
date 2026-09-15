package org.dromara.gis.service.support;

import org.dromara.gis.enums.GisWarningConditionTypeEnum;
import org.dromara.gis.enums.GisWarningStatusEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质报警规则默认值与枚举取值测试。
 *
 * <p>{@code confirm_points} / {@code recover_points} / {@code threshold_multiplier} 是本次新增列，
 * 对存量行与脚本执行前的窗口期均为 {@code NULL}，引擎必须取默认值而非抛异常。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityRuleSupportTest {

    /**
     * 确认点数按《水质报警规则》§4 总表兜底。
     */
    @Test
    void confirmPointsFallsBackToRuleTableDefaults() {
        assertThat(GisWaterQualityRuleSupport.confirmPoints(null, "RISING_RISK")).isEqualTo(5);
        assertThat(GisWaterQualityRuleSupport.confirmPoints(null, "LEVEL2_BREACH")).isEqualTo(4);
        assertThat(GisWaterQualityRuleSupport.confirmPoints(null, "DIRECT_BREACH")).isEqualTo(3);
        assertThat(GisWaterQualityRuleSupport.confirmPoints(null, "SEVERE_EXCEED")).isEqualTo(1);
        assertThat(GisWaterQualityRuleSupport.confirmPoints(null, "WATER_LEVEL_ABNORMAL")).isEqualTo(1);
        assertThat(GisWaterQualityRuleSupport.confirmPoints(null, "DEVICE_VALUE_ABNORMAL")).isEqualTo(1);
    }

    /**
     * 恢复点数按《水质报警规则》§4 总表兜底。
     */
    @Test
    void recoverPointsFallsBackToRuleTableDefaults() {
        assertThat(GisWaterQualityRuleSupport.recoverPoints(null, "RISING_RISK")).isEqualTo(2);
        assertThat(GisWaterQualityRuleSupport.recoverPoints(null, "LEVEL2_BREACH")).isEqualTo(4);
        assertThat(GisWaterQualityRuleSupport.recoverPoints(null, "DIRECT_BREACH")).isEqualTo(4);
        assertThat(GisWaterQualityRuleSupport.recoverPoints(null, "SEVERE_EXCEED")).isEqualTo(1);
        assertThat(GisWaterQualityRuleSupport.recoverPoints(null, "WATER_LEVEL_ABNORMAL")).isEqualTo(1);
    }

    /**
     * 已配置的正整数优先于默认值；非法配置（0 或负数）回落到默认值。
     */
    @Test
    void configuredPositiveValueWins() {
        assertThat(GisWaterQualityRuleSupport.confirmPoints(6, "RISING_RISK")).isEqualTo(6);
        assertThat(GisWaterQualityRuleSupport.recoverPoints(3, "RISING_RISK")).isEqualTo(3);
        assertThat(GisWaterQualityRuleSupport.confirmPoints(0, "RISING_RISK")).isEqualTo(5);
        assertThat(GisWaterQualityRuleSupport.confirmPoints(-1, "RISING_RISK")).isEqualTo(5);
        assertThat(GisWaterQualityRuleSupport.recoverPoints(0, "LEVEL2_BREACH")).isEqualTo(4);
    }

    /**
     * 条件类型为null时不抛异常。
     */
    @Test
    void nullConditionTypeIsTolerated() {
        assertThat(GisWaterQualityRuleSupport.confirmPoints(null, null)).isEqualTo(1);
        assertThat(GisWaterQualityRuleSupport.recoverPoints(null, null)).isEqualTo(1);
        assertThat(GisWaterQualityRuleSupport.confirmPoints(null, "UNKNOWN")).isEqualTo(1);
    }

    /**
     * 倍数型阈值与绝对阈值同样支持兜底。
     */
    @Test
    void thresholdValuesFallBack() {
        assertThat(GisWaterQualityRuleSupport.thresholdMultiplier(null)).isCloseTo(1.3D, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(GisWaterQualityRuleSupport.thresholdMultiplier(0D)).isCloseTo(1.3D, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(GisWaterQualityRuleSupport.thresholdMultiplier(2D)).isCloseTo(2D, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(GisWaterQualityRuleSupport.severeAbsoluteThreshold(null)).isCloseTo(40D, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(GisWaterQualityRuleSupport.severeAbsoluteThreshold(0D)).isCloseTo(40D, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(GisWaterQualityRuleSupport.severeAbsoluteThreshold(50D)).isCloseTo(50D, org.assertj.core.data.Offset.offset(1e-9));
    }

    /**
     * 6 个新增条件类型取值都合法且被识别为水质规则。
     */
    @Test
    void newConditionTypesAreRegisteredAsWaterQualityRules() {
        String[] waterQualityTypes = {
            "WATER_LEVEL_ABNORMAL", "DEVICE_VALUE_ABNORMAL", "SEVERE_EXCEED",
            "LEVEL2_BREACH", "RISING_RISK", "DIRECT_BREACH"
        };
        for (String code : waterQualityTypes) {
            assertThat(GisWarningConditionTypeEnum.isValid(code)).as(code).isTrue();
            assertThat(GisWarningConditionTypeEnum.isWaterQualityRule(code)).as(code).isTrue();
            assertThat(GisWaterQualityRuleSupport.isWaterQualityRule(code)).as(code).isTrue();
        }
    }

    /**
     * 既有取值不被误判为水质规则，确保旧引擎行为不变。
     */
    @Test
    void existingConditionTypesAreNotWaterQualityRules() {
        String[] existing = {"GT", "LT", "OUT_OF_RANGE", "CONTINUOUS_EXCEEDED",
            "DURATION_EXCEEDED", "OFFLINE", "FAULT", "DATA_ABNORMAL", "CONTINUOUS_RISING"};
        for (String code : existing) {
            assertThat(GisWarningConditionTypeEnum.isValid(code)).as(code).isTrue();
            assertThat(GisWarningConditionTypeEnum.isWaterQualityRule(code)).as(code).isFalse();
        }
        assertThat(GisWarningConditionTypeEnum.isWaterQualityRule(null)).isFalse();
    }

    /**
     * 自动恢复终态已注册，且不是既有的 CLOSED。
     */
    @Test
    void autoRecoveredStatusIsRegisteredAndDistinctFromClosed() {
        assertThat(GisWarningStatusEnum.isValid("AUTO_RECOVERED")).isTrue();
        assertThat(GisWarningStatusEnum.AUTO_RECOVERED.getCode()).isEqualTo("AUTO_RECOVERED");
        assertThat(GisWarningStatusEnum.AUTO_RECOVERED.getCode())
            .isNotEqualTo(GisWarningStatusEnum.CLOSED.getCode());
    }

    /**
     * 状态键取条件类型本身，水位异常也需一个状态键用于去重。
     */
    @Test
    void stateKeyEqualsConditionType() {
        assertThat(GisWaterQualityRuleSupport.stateKey("WATER_LEVEL_ABNORMAL")).isEqualTo("WATER_LEVEL_ABNORMAL");
        assertThat(GisWaterQualityRuleSupport.stateKey("RISING_RISK")).isEqualTo("RISING_RISK");
    }
}
