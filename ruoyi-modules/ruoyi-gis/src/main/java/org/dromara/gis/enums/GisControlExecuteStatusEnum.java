package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS远程控制执行状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisControlExecuteStatusEnum {

    /**
     * 待执行。
     */
    PENDING("PENDING", "待执行"),

    /**
     * 执行中。
     */
    EXECUTING("EXECUTING", "执行中"),

    /** 已收到设备回执。 */
    REPLIED("REPLIED", "已收到回执"),

    /** 等待设备遥测状态确认。 */
    WAITING_STATE("WAITING_STATE", "等待状态确认"),

    /**
     * 成功。
     */
    SUCCESS("SUCCESS", "成功"),

    /**
     * 失败。
     */
    FAILED("FAILED", "失败"),

    /**
     * 超时。
     */
    TIMEOUT("TIMEOUT", "超时"),

    /**
     * 撤销。
     */
    CANCELED("CANCELED", "撤销");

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
        for (GisControlExecuteStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
