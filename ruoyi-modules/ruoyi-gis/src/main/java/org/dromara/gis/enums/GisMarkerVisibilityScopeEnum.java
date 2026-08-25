package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS用户标注点可见范围枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMarkerVisibilityScopeEnum {

    /**
     * 仅自己可见。
     */
    PRIVATE("PRIVATE", "仅自己可见"),

    /**
     * 同排水户用户可见。
     */
    ENTERPRISE("ENTERPRISE", "同排水户用户可见"),

    /**
     * 园区内可见。
     */
    PARK("PARK", "园区内可见"),

    /**
     * 全平台可见。
     */
    PUBLIC("PUBLIC", "全平台可见");

    /**
     * 范围编码。
     */
    private final String code;

    /**
     * 范围说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 范围编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisMarkerVisibilityScopeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
