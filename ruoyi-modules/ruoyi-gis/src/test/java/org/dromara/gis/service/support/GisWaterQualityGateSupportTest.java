package org.dromara.gis.service.support;

import org.dromara.gis.enums.GisWarningConditionTypeEnum;
import org.dromara.gis.enums.GisWaterQualityMetricEnum;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质报警判定门控规则的测试。
 *
 * <p>三道互斥门是整套判定里最容易改错的部分：命中的含义是「该规则本点既不确认也不恢复」，
 * 而不是「顺延到下一条」——把门写成优先级排序会让报警条数与时机都错，且不会有任何报错。
 * 抽成纯函数后可以在这里穷举验证，不必装配 Spring 上下文。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityGateSupportTest {

    /** 除水位异常外的全部水质条件类型。 */
    private static final List<String> OTHER_CONDITION_TYPES = List.of(
        GisWarningConditionTypeEnum.DEVICE_VALUE_ABNORMAL.getCode(),
        GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode(),
        GisWarningConditionTypeEnum.RISING_RISK.getCode(),
        GisWarningConditionTypeEnum.LEVEL2_BREACH.getCode(),
        GisWarningConditionTypeEnum.DIRECT_BREACH.getCode());

    @Test
    void waterLevelGateBlocksEveryOtherRule() {
        for (String conditionType : OTHER_CONDITION_TYPES) {
            assertThat(GisWaterQualityGateSupport.blockedByWaterLevel(conditionType, true))
                .as("水位异常命中时 %s 必须被门挡住", conditionType)
                .isTrue();
        }
    }

    @Test
    void waterLevelGateDoesNotBlockItself() {
        String waterLevel = GisWarningConditionTypeEnum.WATER_LEVEL_ABNORMAL.getCode();

        assertThat(GisWaterQualityGateSupport.blockedByWaterLevel(waterLevel, true))
            .as("水位异常不能挡住自己，否则该规则永远报不出来")
            .isFalse();
    }

    @Test
    void waterLevelGateIsInactiveWhenWaterLevelDoesNotHold() {
        assertThat(OTHER_CONDITION_TYPES)
            .allSatisfy(conditionType -> assertThat(
                GisWaterQualityGateSupport.blockedByWaterLevel(conditionType, false))
                .as("水位异常未命中时 %s 不应被门挡住", conditionType)
                .isFalse());
    }

    @Test
    void deviceAbnormalGateBlocksThresholdComparisons() {
        assertThat(List.of(
            GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode(),
            GisWarningConditionTypeEnum.LEVEL2_BREACH.getCode(),
            GisWarningConditionTypeEnum.DIRECT_BREACH.getCode()))
            .allSatisfy(conditionType -> assertThat(
                GisWaterQualityGateSupport.blockedByDeviceAbnormal(conditionType, true))
                .as("设备异常时 %s 的数值比较没有意义，必须被门挡住", conditionType)
                .isTrue());
    }

    @Test
    void deviceAbnormalGateSparesDeviceAbnormalAndRisingRisk() {
        // 挡住设备异常自身会让报警永远无法自动恢复（恢复条件同为「不再满足设备异常」）
        assertThat(GisWaterQualityGateSupport.blockedByDeviceAbnormal(
            GisWarningConditionTypeEnum.DEVICE_VALUE_ABNORMAL.getCode(), true))
            .as("设备异常规则必须能自行恢复")
            .isFalse();
        // 持续上涨风险是纯趋势信号，设备偶尔贴底不影响「连着四次比上一次高」
        assertThat(GisWaterQualityGateSupport.blockedByDeviceAbnormal(
            GisWarningConditionTypeEnum.RISING_RISK.getCode(), true))
            .as("持续上涨风险不应被设备异常挡掉")
            .isFalse();
    }

    @Test
    void deviceAbnormalGateIsInactiveWhenDeviceIsHealthy() {
        assertThat(GisWaterQualityGateSupport.blockedByDeviceAbnormal(
            GisWarningConditionTypeEnum.DIRECT_BREACH.getCode(), false))
            .isFalse();
    }

    @Test
    void missingThresholdGateBlocksT2DependentRules() {
        assertThat(List.of(
            GisWarningConditionTypeEnum.LEVEL2_BREACH.getCode(),
            GisWarningConditionTypeEnum.DIRECT_BREACH.getCode()))
            .allSatisfy(conditionType -> assertThat(GisWaterQualityGateSupport.blockedByMissingThreshold(
                conditionType, GisWaterQualityMetricEnum.COD, null))
                .as("无 T2 时 %s 必须被门挡住", conditionType)
                .isTrue());
        assertThat(GisWaterQualityGateSupport.blockedByMissingThreshold(
            GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode(), GisWaterQualityMetricEnum.CONDUCTIVITY, null))
            .as("电导率三级用 1.3×T2，无 T2 时必须被门挡住")
            .isTrue();
    }

    @Test
    void missingThresholdGateSparesAbsoluteThresholdAndTrendRules() {
        assertThat(GisWaterQualityGateSupport.blockedByMissingThreshold(
            GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode(), GisWaterQualityMetricEnum.COD, null))
            .as("COD 三级用固定阈值 40，冷启动无 T2 时照常生效")
            .isFalse();
        assertThat(GisWaterQualityGateSupport.blockedByMissingThreshold(
            GisWarningConditionTypeEnum.RISING_RISK.getCode(), GisWaterQualityMetricEnum.COD, null))
            .as("持续上涨风险的判据与 T2 无关，冷启动时照常生效")
            .isFalse();
        assertThat(GisWaterQualityGateSupport.blockedByMissingThreshold(
            GisWarningConditionTypeEnum.WATER_LEVEL_ABNORMAL.getCode(), GisWaterQualityMetricEnum.COD, null))
            .isFalse();
        assertThat(GisWaterQualityGateSupport.blockedByMissingThreshold(
            GisWarningConditionTypeEnum.DEVICE_VALUE_ABNORMAL.getCode(), GisWaterQualityMetricEnum.COD, null))
            .isFalse();
    }

    @Test
    void missingThresholdGateIsInactiveWhenThresholdExists() {
        assertThat(List.of(
            GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode(),
            GisWarningConditionTypeEnum.LEVEL2_BREACH.getCode(),
            GisWarningConditionTypeEnum.DIRECT_BREACH.getCode()))
            .allSatisfy(conditionType -> assertThat(GisWaterQualityGateSupport.blockedByMissingThreshold(
                conditionType, GisWaterQualityMetricEnum.CONDUCTIVITY, 120D))
                .as("已有 T2 时 %s 不应被门挡住", conditionType)
                .isFalse());
    }

    /**
     * 冷启动的完整期望：无 T2 时仍能报出四类不依赖阈值的报警。
     */
    @Test
    void coldStartStillAllowsEveryNonThresholdRule() {
        List<String> expectedActive = List.of(
            GisWarningConditionTypeEnum.WATER_LEVEL_ABNORMAL.getCode(),
            GisWarningConditionTypeEnum.DEVICE_VALUE_ABNORMAL.getCode(),
            GisWarningConditionTypeEnum.RISING_RISK.getCode(),
            GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode());

        for (String conditionType : expectedActive) {
            assertThat(GisWaterQualityGateSupport.blocked(conditionType, GisWaterQualityMetricEnum.COD,
                false, false, false, null))
                .as("冷启动期间 %s 应照常参与判定", conditionType)
                .isFalse();
        }
        for (String conditionType : List.of(
            GisWarningConditionTypeEnum.LEVEL2_BREACH.getCode(),
            GisWarningConditionTypeEnum.DIRECT_BREACH.getCode())) {
            assertThat(GisWaterQualityGateSupport.blocked(conditionType, GisWaterQualityMetricEnum.COD,
                false, false, false, null))
                .as("冷启动期间 %s 应被停用", conditionType)
                .isTrue();
        }
    }

    /**
     * 三道门的优先级：水位异常先于设备异常。
     *
     * <p>顺序写反的表现是「水位异常被设备异常抢先报出」——两个判据在贴底场景下几乎同时成立，
     * 顺序错了只体现在报警名称上，不会有任何报错。</p>
     */
    @Test
    void waterLevelTakesPrecedenceOverDeviceAbnormal() {
        assertThat(GisWaterQualityGateSupport.blocked(
            GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode(), GisWaterQualityMetricEnum.COD,
            true, true, false, null))
            .as("两个门同时命中时仍应被挡住")
            .isTrue();
        assertThat(GisWaterQualityGateSupport.blockedByWaterLevel(
            GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode(), true))
            .as("第一道门先命中，与设备异常是否成立无关")
            .isTrue();
        // 水位异常命中时，设备异常自身也被挡（与「水位异常覆盖设备异常」的文档要求一致）
        assertThat(GisWaterQualityGateSupport.blocked(
            GisWarningConditionTypeEnum.DEVICE_VALUE_ABNORMAL.getCode(), GisWaterQualityMetricEnum.COD,
            true, true, false, null))
            .as("水位异常命中时应由它覆盖设备异常")
            .isTrue();
    }

    /**
     * 第四道门：设备异常静默窗口挡住该指标的其余全部规则。
     */
    @Test
    void deviceSilenceGateBlocksEveryOtherRuleInTheSameMetric() {
        assertThat(List.of(
            GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode(),
            GisWarningConditionTypeEnum.RISING_RISK.getCode(),
            GisWarningConditionTypeEnum.LEVEL2_BREACH.getCode(),
            GisWarningConditionTypeEnum.DIRECT_BREACH.getCode()))
            .allSatisfy(conditionType -> assertThat(
                GisWaterQualityGateSupport.blockedByDeviceSilence(conditionType, true))
                .as("静默期内 %s 必须被门挡住", conditionType)
                .isTrue());
    }

    /**
     * 静默窗口放过设备异常自身与水位异常。
     */
    @Test
    void deviceSilenceGateSparesDeviceAbnormalAndWaterLevel() {
        assertThat(GisWaterQualityGateSupport.blockedByDeviceSilence(
            GisWarningConditionTypeEnum.DEVICE_VALUE_ABNORMAL.getCode(), true))
            .as("挡住设备异常自身会让报警永远无法自动恢复")
            .isFalse();
        assertThat(GisWaterQualityGateSupport.blockedByDeviceSilence(
            GisWarningConditionTypeEnum.WATER_LEVEL_ABNORMAL.getCode(), true))
            .as("水位异常是跨指标的第一道门，不能被后面的门挡住")
            .isFalse();
    }

    /**
     * 窗口外不受影响。
     */
    @Test
    void deviceSilenceGateIsInactiveOutsideTheWindow() {
        assertThat(List.of(
            GisWarningConditionTypeEnum.SEVERE_EXCEED.getCode(),
            GisWarningConditionTypeEnum.RISING_RISK.getCode(),
            GisWarningConditionTypeEnum.LEVEL2_BREACH.getCode(),
            GisWarningConditionTypeEnum.DIRECT_BREACH.getCode()))
            .allSatisfy(conditionType -> assertThat(
                GisWaterQualityGateSupport.blockedByDeviceSilence(conditionType, false))
                .as("不在静默期内时 %s 不应被门挡住", conditionType)
                .isFalse());
    }

    /**
     * 静默窗口改变了「设备异常不挡持续上涨」这一既有例外。
     *
     * <p>点位级的第二道门刻意放过持续上涨风险（趋势信号与单点读数形态无关）；
     * 但静默期数据的语义是「设备未修好，先别报」，此时连趋势信号也不成立——
     * 一路贴底回升的假趋势正是最容易被误报成上涨风险的情形。</p>
     */
    @Test
    void deviceSilenceBlocksRisingRiskThatThePointLevelGateSpares() {
        String risingRisk = GisWarningConditionTypeEnum.RISING_RISK.getCode();

        assertThat(GisWaterQualityGateSupport.blockedByDeviceAbnormal(risingRisk, true))
            .as("点位级门仍放过持续上涨")
            .isFalse();
        assertThat(GisWaterQualityGateSupport.blocked(risingRisk, GisWaterQualityMetricEnum.COD,
            false, true, true, 120D))
            .as("静默期内持续上涨必须被挡住，这是本门相对第二道门的唯一增量")
            .isTrue();
    }
}
