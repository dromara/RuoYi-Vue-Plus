package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS远程控制Outbox状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisControlOutboxStatusEnum {

    /** 待发布。 */
    PENDING("PENDING", "待发布"),
    /** 已发布。 */
    SENT("SENT", "已发布"),
    /** 已收到回执，等待设备状态确认。 */
    WAITING_STATE("WAITING_STATE", "等待状态确认"),
    /** 状态确认成功。 */
    SUCCESS("SUCCESS", "成功"),
    /** 发布或设备执行失败。 */
    FAILED("FAILED", "失败"),
    /** 发布超时。 */
    TIMEOUT("TIMEOUT", "超时"),
    /** 已撤销。 */
    CANCELED("CANCELED", "撤销");

    /** 状态编码。 */
    private final String code;
    /** 状态说明。 */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 状态编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisControlOutboxStatusEnum item : values()) {
            if (item.code.equals(code)) {
                return true;
            }
        }
        return false;
    }
}
