package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS监测数据状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMonitorDataStatusEnum {

    /**
     * 正常。
     */
    NORMAL("NORMAL", "正常"),

    /**
     * 超标。
     */
    EXCEEDED("EXCEEDED", "超标"),

    /**
     * 异常。
     */
    ABNORMAL("ABNORMAL", "异常"),

    /**
     * 无效。
     */
    INVALID("INVALID", "无效");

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
        for (GisMonitorDataStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
