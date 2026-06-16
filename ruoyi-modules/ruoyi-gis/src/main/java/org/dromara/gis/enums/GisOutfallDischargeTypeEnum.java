package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS排口排放类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisOutfallDischargeTypeEnum {

    /**
     * 连续排放。
     */
    CONTINUOUS("CONTINUOUS", "连续"),

    /**
     * 间歇排放。
     */
    INTERMITTENT("INTERMITTENT", "间歇"),

    /**
     * 应急排放。
     */
    EMERGENCY("EMERGENCY", "应急");

    /**
     * 类型编码。
     */
    private final String code;

    /**
     * 类型说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 类型编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisOutfallDischargeTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
