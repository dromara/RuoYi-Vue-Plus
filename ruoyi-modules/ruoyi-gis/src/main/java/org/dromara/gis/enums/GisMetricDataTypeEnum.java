package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS监测指标数据类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMetricDataTypeEnum {

    /**
     * 数值。
     */
    NUMBER("NUMBER", "数值"),

    /**
     * 文本。
     */
    TEXT("TEXT", "文本"),

    /**
     * 布尔。
     */
    BOOLEAN("BOOLEAN", "布尔"),

    /**
     * JSON。
     */
    JSON("JSON", "JSON");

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
        for (GisMetricDataTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
