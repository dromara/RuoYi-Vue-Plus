package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS预警处置动作枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningProcessActionEnum {

    /**
     * 接收。
     */
    ACCEPT("ACCEPT", "接收"),

    /**
     * 派发。
     */
    DISPATCH("DISPATCH", "派发"),

    /**
     * 处置。
     */
    PROCESS("PROCESS", "处置"),

    /**
     * 关闭。
     */
    CLOSE("CLOSE", "关闭"),

    /**
     * 标记误报。
     */
    FALSE_POSITIVE("FALSE_POSITIVE", "标记误报");

    /**
     * 动作编码。
     */
    private final String code;

    /**
     * 动作说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 动作编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisWarningProcessActionEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
