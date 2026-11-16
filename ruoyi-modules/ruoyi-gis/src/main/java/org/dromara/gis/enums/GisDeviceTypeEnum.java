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
     * 企业监测设备。
     *
     * <p>指通过外部平台批量接入的企业排口/排放口监测设备，与自建站点采集的
     * {@link #WATER_QUALITY} 保持独立，便于按来源口径分别筛选与统计。</p>
     */
    ENTERPRISE_MONITOR("ENTERPRISE_MONITOR", "企业监测设备"),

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

    /**
     * 判断逗号分隔的设备类型集合里是否含视频设备。
     *
     * @param deviceType 设备类型，多个用英文逗号分隔
     * @return true 表示含视频设备
     */
    public static boolean containsVideo(String deviceType) {
        if (deviceType == null || deviceType.isBlank()) {
            return false;
        }
        for (String type : deviceType.split(",")) {
            if (VIDEO.getCode().equals(type.trim())) {
                return true;
            }
        }
        return false;
    }
}
