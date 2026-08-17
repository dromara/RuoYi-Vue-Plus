package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS设备认证方式枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeviceAuthTypeEnum {

    /**
     * 无认证。
     */
    NONE("NONE", "无认证"),

    /**
     * Token认证。
     */
    TOKEN("TOKEN", "Token"),

    /**
     * Basic认证。
     */
    BASIC("BASIC", "Basic"),

    /**
     * 密码认证。
     */
    PASSWORD("PASSWORD", "密码"),

    /**
     * 签名认证。
     */
    SIGN("SIGN", "签名"),

    /**
     * 证书认证。
     */
    CERT("CERT", "证书");

    /**
     * 认证编码。
     */
    private final String code;

    /**
     * 认证说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 认证编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisDeviceAuthTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
