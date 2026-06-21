package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS用户标注点类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMarkerTypeEnum {

    /**
     * 问题点。
     */
    PROBLEM("PROBLEM", "问题点"),

    /**
     * 巡查点。
     */
    INSPECTION("INSPECTION", "巡查点"),

    /**
     * 隐患点。
     */
    RISK("RISK", "隐患点"),

    /**
     * 应急处置点。
     */
    EMERGENCY("EMERGENCY", "应急处置点"),

    /**
     * 其他。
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
        for (GisMarkerTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
