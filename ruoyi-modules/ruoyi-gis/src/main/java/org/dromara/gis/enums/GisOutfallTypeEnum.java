package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS排口类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisOutfallTypeEnum {

    /**
     * 雨水排口。
     */
    RAIN("RAIN", "雨水"),

    /**
     * 污水排口。
     */
    SEWAGE("SEWAGE", "污水"),

    /**
     * 合流排口。
     */
    COMBINED("COMBINED", "合流"),

    /**
     * 应急排口。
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
        for (GisOutfallTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
