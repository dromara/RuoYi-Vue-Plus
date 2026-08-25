package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS应急池归属类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisEmergencyPoolOwnerTypeEnum {

    /**
     * 排水户应急池。
     */
    ENTERPRISE("ENTERPRISE", "排水户"),

    /**
     * 公共应急池。
     */
    PUBLIC("PUBLIC", "公共");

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
        for (GisEmergencyPoolOwnerTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
