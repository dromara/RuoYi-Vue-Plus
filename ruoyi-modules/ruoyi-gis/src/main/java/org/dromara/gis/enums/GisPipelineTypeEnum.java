package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS管网类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisPipelineTypeEnum {

    /**
     * 雨水管网。
     */
    RAIN("RAIN", "雨水"),

    /**
     * 污水管网。
     */
    SEWAGE("SEWAGE", "污水"),

    /**
     * 合流管网。
     */
    COMBINED("COMBINED", "合流"),

    /**
     * 小区管网。
     */
    COMMUNITY("COMMUNITY", "小区");

    /** 雨水管网编码常量。 */
    public static final String RAIN_CODE = "RAIN";
    /** 污水管网编码常量。 */
    public static final String SEWAGE_CODE = "SEWAGE";
    /** 合流管网编码常量。 */
    public static final String COMBINED_CODE = "COMBINED";
    /** 小区管网编码常量。 */
    public static final String COMMUNITY_CODE = "COMMUNITY";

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
        for (GisPipelineTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 根据类型说明获取类型编码。
     *
     * @param info 类型说明
     * @return 类型编码，未找到则返回 null
     */
    public static String getCodeByInfo(String info) {
        for (GisPipelineTypeEnum item : values()) {
            if (item.getInfo().equals(info)) {
                return item.getCode();
            }
        }
        return null;
    }
}
