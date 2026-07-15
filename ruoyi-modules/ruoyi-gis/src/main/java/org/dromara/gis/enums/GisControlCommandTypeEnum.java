package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS远程控制指令类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisControlCommandTypeEnum {

    /**
     * 开启。
     */
    OPEN("OPEN", "开启"),

    /**
     * 关闭。
     */
    CLOSE("CLOSE", "关闭"),

    /**
     * 启动。
     */
    START("START", "启动"),

    /**
     * 停止。
     */
    STOP("STOP", "停止"),

    /**
     * 开度调节。
     */
    ADJUST_OPENING("ADJUST_OPENING", "开度调节"),

    /**
     * 复位。
     */
    RESET("RESET", "复位");

    /**
     * 指令编码。
     */
    private final String code;

    /**
     * 指令说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 指令编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisControlCommandTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
