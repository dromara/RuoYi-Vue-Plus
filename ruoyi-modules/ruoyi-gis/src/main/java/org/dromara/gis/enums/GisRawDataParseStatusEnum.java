package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS设备原始数据解析状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisRawDataParseStatusEnum {

    /**
     * 成功。
     */
    SUCCESS("SUCCESS", "成功"),

    /**
     * 失败。
     */
    FAILED("FAILED", "失败"),

    /**
     * 部分成功。
     */
    PARTIAL_SUCCESS("PARTIAL_SUCCESS", "部分成功");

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
        for (GisRawDataParseStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
