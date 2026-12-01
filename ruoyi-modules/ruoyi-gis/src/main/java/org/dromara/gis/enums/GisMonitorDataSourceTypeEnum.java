package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS监测数据来源枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMonitorDataSourceTypeEnum {

    /**
     * 接口采集。
     */
    HTTP("HTTP", "接口采集"),

    /**
     * MQTT采集。
     */
    MQTT("MQTT", "MQTT"),

    /**
     * WebSocket采集。
     */
    WEBSOCKET("WEBSOCKET", "WebSocket"),

    /**
     * Modbus采集。
     */
    MODBUS("MODBUS", "Modbus"),

    /**
     * HJ 212-2017采集。
     */
    HJ212("HJ212", "HJ 212-2017"),

    /**
     * SL 651-2014采集。
     */
    SL651("SL651", "SL 651-2014"),

    /**
     * 手工录入。
     */
    MANUAL("MANUAL", "手工录入"),

    /**
     * Excel导入。
     */
    IMPORT("IMPORT", "Excel导入"),

    /**
     * 模拟数据。
     */
    SIMULATE("SIMULATE", "模拟数据");

    /**
     * 来源编码。
     */
    private final String code;

    /**
     * 来源说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 来源编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisMonitorDataSourceTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
