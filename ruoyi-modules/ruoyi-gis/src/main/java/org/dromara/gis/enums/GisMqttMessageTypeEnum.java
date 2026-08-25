package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS MQTT消息类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMqttMessageTypeEnum {

    /**
     * 遥测数据。
     */
    TELEMETRY("TELEMETRY", "遥测数据"),

    /**
     * 服务器应答。
     */
    SERVER_REPLY("SERVER_REPLY", "服务器应答"),

    /**
     * 通用回执。
     */
    REPLY("REPLY", "通用回执"),

    /**
     * 控制回执。
     */
    CONTROL_REPLY("CONTROL_REPLY", "控制回执");

    /**
     * 消息类型编码。
     */
    private final String code;

    /**
     * 消息类型说明。
     */
    private final String info;

    /**
     * 判断消息类型编码是否合法，兼容存量小写数据。
     *
     * @param code 消息类型编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        if (code == null) {
            return false;
        }
        for (GisMqttMessageTypeEnum item : values()) {
            if (item.code.equalsIgnoreCase(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断是否为遥测数据消息。
     *
     * @param code 消息类型编码
     * @return true 表示遥测数据消息
     */
    public static boolean isTelemetry(String code) {
        return TELEMETRY.code.equalsIgnoreCase(code);
    }

    /**
     * 判断是否为设备回执消息。
     *
     * @param code 消息类型编码
     * @return true 表示设备回执消息
     */
    public static boolean isReply(String code) {
        return REPLY.code.equalsIgnoreCase(code)
            || SERVER_REPLY.code.equalsIgnoreCase(code)
            || CONTROL_REPLY.code.equalsIgnoreCase(code);
    }
}
