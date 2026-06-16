package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS通用业务状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisCommonStatusEnum {

    /**
     * 启用。
     */
    ENABLED("0", "启用"),

    /**
     * 禁用。
     */
    DISABLED("1", "禁用");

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
        for (GisCommonStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
