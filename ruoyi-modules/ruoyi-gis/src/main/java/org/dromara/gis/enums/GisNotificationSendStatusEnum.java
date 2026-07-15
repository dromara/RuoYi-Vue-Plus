package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS通知发送状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisNotificationSendStatusEnum {

    /**
     * 待发送。
     */
    PENDING("PENDING", "待发送"),

    /**
     * 发送成功。
     */
    SUCCESS("SUCCESS", "发送成功"),

    /**
     * 发送失败。
     */
    FAILED("FAILED", "发送失败"),

    /**
     * 跳过。
     */
    SKIPPED("SKIPPED", "跳过");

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
        for (GisNotificationSendStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
