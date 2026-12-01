package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS设备接入协议枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeviceAccessProtocolEnum {

    /**
     * HTTP协议。
     */
    HTTP("HTTP", "HTTP"),

    /**
     * HTTPS协议。
     */
    HTTPS("HTTPS", "HTTPS"),

    /**
     * MQTT协议。
     */
    MQTT("MQTT", "MQTT"),

    /**
     * WebSocket协议。
     */
    WebSocket("WebSocket", "WebSocket"),

    /**
     * Modbus TCP协议。
     */
    ModbusTCP("ModbusTCP", "Modbus TCP"),

    /**
     * Modbus RTU协议。
     */
    ModbusRTU("ModbusRTU", "Modbus RTU"),

    /**
     * GB28181视频协议。
     */
    GB28181("GB28181", "GB28181"),

    /**
     * HJ 212-2017协议。
     */
    HJ212("HJ212", "HJ 212-2017"),

    /**
     * SL 651-2014水文监测数据通信规约。
     */
    SL651("SL651", "SL 651-2014"),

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
        for (GisDeviceAccessProtocolEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
