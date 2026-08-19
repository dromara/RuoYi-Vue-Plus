package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS监测设备类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeviceTypeEnum {

    /**
     * 流量仪。
     */
    FLOW("FLOW", "流量仪"),

    /**
     * 水质仪。
     */
    WATER_QUALITY("WATER_QUALITY", "水质仪"),

    /**
     * 微水质仪。
     */
    MICRO_WATER_QUALITY("MICRO_WATER_QUALITY", "微水质仪"),

    /**
     * 液位计。
     */
    LEVEL("LEVEL", "液位计"),

    /**
     * 雨量计。
     */
    RAINFALL("RAINFALL", "雨量计"),

    /**
     * 视频设备。
     */
    VIDEO("VIDEO", "视频"),

    /**
     * 泵站设备。
     */
    PUMP_STATION("PUMP_STATION", "泵站设备"),

    /**
     * 闸门设备。
     */
    GATE("GATE", "闸门设备"),

    /**
     * 电柜设备。
     */
    ELECTRIC_CABINET("ELECTRIC_CABINET", "电柜设备"),

    /**
     * 其他设备。
     */
    OTHER("OTHER", "其他");

    /**
     * 类型编码。
     */
    private final String code;

    /**
     * 类型说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 类型编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisDeviceTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
