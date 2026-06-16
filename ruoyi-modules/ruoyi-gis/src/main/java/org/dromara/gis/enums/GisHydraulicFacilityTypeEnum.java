package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS河道水利设施类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisHydraulicFacilityTypeEnum {

    /**
     * 闸门。
     */
    GATE("GATE", "闸门"),

    /**
     * 泵站。
     */
    PUMP_STATION("PUMP_STATION", "泵站"),

    /**
     * 其他设施。
     */
    OTHER("OTHER", "其他");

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
        for (GisHydraulicFacilityTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
