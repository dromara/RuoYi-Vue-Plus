package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS河道等级枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisRiverLevelEnum {

    /**
     * 主干河道。
     */
    MAIN("MAIN", "主干河道"),

    /**
     * 支流河道。
     */
    BRANCH("BRANCH", "支流河道"),

    /**
     * 内河。
     */
    INTERNAL("INTERNAL", "内河"),

    /**
     * 其他。
     */
    OTHER("OTHER", "其他");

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
        for (GisRiverLevelEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
