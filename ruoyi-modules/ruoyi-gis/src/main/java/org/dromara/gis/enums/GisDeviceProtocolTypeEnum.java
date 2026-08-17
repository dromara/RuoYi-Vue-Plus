package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS设备协议类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeviceProtocolTypeEnum {

    /**
     * HTTP协议。
     */
    HTTP("HTTP", "HTTP"),

    /**
     * MQTT协议。
     */
    MQTT("MQTT", "MQTT"),

    /**
     * Modbus协议。
     */
    MODBUS("MODBUS", "Modbus"),

    /**
     * WebSocket协议。
     */
    WEBSOCKET("WEBSOCKET", "WebSocket"),

    /**
     * GB28181协议。
     */
    GB28181("GB28181", "GB28181"),

    /**
     * HJ 212-2017协议。
     */
    HJ212("HJ212", "HJ 212-2017"),

    /**
     * 其他协议。
     */
    OTHER("OTHER", "其他");

    /**
     * 协议编码。
     */
    private final String code;

    /**
     * 协议说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 协议编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisDeviceProtocolTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
