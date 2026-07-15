package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS预警等级枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningLevelEnum {

    /**
     * 一级预警。
     */
    LEVEL_1("LEVEL_1", "一级预警"),

    /**
     * 二级预警。
     */
    LEVEL_2("LEVEL_2", "二级预警"),

    /**
     * 三级预警。
     */
    LEVEL_3("LEVEL_3", "三级预警");

    /**
     * 等级编码。
     */
    private final String code;

    /**
     * 等级说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 等级编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisWarningLevelEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
