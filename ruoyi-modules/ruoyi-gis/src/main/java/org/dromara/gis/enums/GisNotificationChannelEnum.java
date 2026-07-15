package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS通知渠道枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisNotificationChannelEnum {

    /**
     * 系统消息。
     */
    SYSTEM("SYSTEM", "系统消息"),

    /**
     * 短信。
     */
    SMS("SMS", "短信"),

    /**
     * 邮件。
     */
    EMAIL("EMAIL", "邮件"),

    /**
     * 企业微信。
     */
    WECHAT_WORK("WECHAT_WORK", "企业微信"),

    /**
     * 钉钉。
     */
    DINGTALK("DINGTALK", "钉钉");

    /**
     * 渠道编码。
     */
    private final String code;

    /**
     * 渠道说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 渠道编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisNotificationChannelEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
