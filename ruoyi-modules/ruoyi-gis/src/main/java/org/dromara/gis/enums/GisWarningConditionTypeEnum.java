package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS预警条件类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningConditionTypeEnum {

    /**
     * 大于。
     */
    GT("GT", "大于"),

    /**
     * 小于。
     */
    LT("LT", "小于"),

    /**
     * 区间外。
     */
    OUT_OF_RANGE("OUT_OF_RANGE", "区间外"),

    /**
     * 连续超标。
     */
    CONTINUOUS_EXCEEDED("CONTINUOUS_EXCEEDED", "连续超标"),

    /**
     * 持续超标。
     */
    DURATION_EXCEEDED("DURATION_EXCEEDED", "持续超标"),

    /**
     * 离线。
     */
    OFFLINE("OFFLINE", "离线"),

    /**
     * 故障。
     */
    FAULT("FAULT", "故障"),

    /**
     * 连续上升。
     */
    CONTINUOUS_RISING("CONTINUOUS_RISING", "连续上升"),

    /**
     * 数据异常。
     */
    DATA_ABNORMAL("DATA_ABNORMAL", "数据异常"),

    /**
     * 水位异常：COD 与电导率同时贴底。
     *
     * <p>仅由水质规则评估引擎处理，优先级高于设备异常与其他水质报警。</p>
     */
    WATER_LEVEL_ABNORMAL("WATER_LEVEL_ABNORMAL", "水位异常"),

    /**
     * 指标设备异常：贴底率、连续同值、超异常上界或孤立尖峰。
     *
     * <p>仅由水质规则评估引擎处理，COD 与电导率靠指标编码区分。</p>
     */
    DEVICE_VALUE_ABNORMAL("DEVICE_VALUE_ABNORMAL", "指标设备异常"),

    /**
     * 三级严重超标报警：COD 超过固定阈值，或电导率超过 T2 的 1.3 倍。
     *
     * <p>仅由水质规则评估引擎处理，当前点立即触发、不累计点数。</p>
     */
    SEVERE_EXCEED("SEVERE_EXCEED", "三级严重超标"),

    /**
     * 二级破阈报警：先形成持续上涨风险，且阈值窗口成立。
     *
     * <p>仅由水质规则评估引擎处理。</p>
     */
    LEVEL2_BREACH("LEVEL2_BREACH", "二级破阈"),

    /**
     * 持续上涨风险：连续上涨且位于同一连续段。
     *
     * <p>仅由水质规则评估引擎处理。<b>与既有的 {@link #CONTINUOUS_RISING} 语义不同</b>：
     * {@code CONTINUOUS_RISING} 按持续时间窗口判定并设最小总升幅（见
     * {@code GisWarningEvaluateServiceImpl#matchesRising}），本取值按「连续上涨次数」
     * 判定且不设最小涨幅，两者不可互相替代。</p>
     */
    RISING_RISK("RISING_RISK", "持续上涨风险"),

    /**
     * 超阈值报警（可能检测设备出现异常）：未先形成持续上涨风险，直接达到阈值窗口。
     *
     * <p>仅由水质规则评估引擎处理。</p>
     */
    DIRECT_BREACH("DIRECT_BREACH", "超阈值报警");

    /**
     * 条件编码。
     */
    private final String code;

    /**
     * 条件说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 条件编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisWarningConditionTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断编码是否由水质规则评估引擎处理。
     *
     * <p>这些取值在既有预警引擎 {@code GisWarningEvaluateServiceImpl} 中落入
     * {@code default -> false} 分支，因此不会被旧引擎误触发。</p>
     *
     * @param code 条件编码
     * @return true 表示由水质规则评估引擎处理
     */
    public static boolean isWaterQualityRule(String code) {
        if (code == null) {
            return false;
        }
        return switch (code) {
            case "WATER_LEVEL_ABNORMAL", "DEVICE_VALUE_ABNORMAL", "SEVERE_EXCEED",
                 "LEVEL2_BREACH", "RISING_RISK", "DIRECT_BREACH" -> true;
            default -> false;
        };
    }
}
