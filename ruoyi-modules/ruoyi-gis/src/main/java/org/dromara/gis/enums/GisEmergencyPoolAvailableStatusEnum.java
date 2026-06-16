package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS应急池可用状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisEmergencyPoolAvailableStatusEnum {

    /**
     * 可用。
     */
    AVAILABLE("AVAILABLE", "可用"),

    /**
     * 已满。
     */
    FULL("FULL", "已满"),

    /**
     * 维修中。
     */
    MAINTENANCE("MAINTENANCE", "维修中"),

    /**
     * 禁用。
     */
    DISABLED("DISABLED", "禁用");

    /**
     * 状态编码。
     */
    private final String code;

    /**
     * 状态说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 状态编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisEmergencyPoolAvailableStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
