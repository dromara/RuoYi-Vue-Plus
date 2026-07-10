package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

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
        return fromCode(code).isPresent();
    }

    /**
     * 根据编码查询管网类型。
     *
     * @param code 类型编码
     * @return 管网类型
     */
    public static Optional<GisPipelineTypeEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.getCode().equals(code))
            .findFirst();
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
