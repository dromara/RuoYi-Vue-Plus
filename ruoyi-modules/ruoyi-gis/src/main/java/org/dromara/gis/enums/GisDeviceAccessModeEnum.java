package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS设备接入模式枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeviceAccessModeEnum {

    /**
     * 平台对接。
     */
    PLATFORM("PLATFORM", "平台对接"),

    /**
     * 设备直连。
     */
    DIRECT("DIRECT", "设备直连");

    /**
     * 模式编码。
     */
    private final String code;

    /**
     * 模式说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 模式编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisDeviceAccessModeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
