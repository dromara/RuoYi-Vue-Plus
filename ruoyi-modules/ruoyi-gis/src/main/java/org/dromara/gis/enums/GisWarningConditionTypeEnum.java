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
    DATA_ABNORMAL("DATA_ABNORMAL", "数据异常");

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
}
