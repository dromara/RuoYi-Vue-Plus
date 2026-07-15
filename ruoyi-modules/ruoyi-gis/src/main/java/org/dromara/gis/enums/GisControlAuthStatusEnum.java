package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS远程控制认证状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisControlAuthStatusEnum {

    /**
     * 待认证。
     */
    PENDING("PENDING", "待认证"),

    /**
     * 认证通过。
     */
    PASSED("PASSED", "认证通过"),

    /**
     * 认证失败。
     */
    FAILED("FAILED", "认证失败"),

    /**
     * 无需认证。
     */
    NOT_REQUIRED("NOT_REQUIRED", "无需认证");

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
        for (GisControlAuthStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
