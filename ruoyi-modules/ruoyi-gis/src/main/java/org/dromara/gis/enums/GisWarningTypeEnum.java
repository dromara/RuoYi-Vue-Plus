package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS预警类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningTypeEnum {

    /**
     * 水质超标。
     */
    WATER_QUALITY("WATER_QUALITY", "水质超标"),

    /**
     * 液位超限。
     */
    WATER_LEVEL("WATER_LEVEL", "液位超限"),

    /**
     * 流量异常。
     */
    FLOW("FLOW", "流量异常"),

    /**
     * 雨量异常。
     */
    RAINFALL("RAINFALL", "雨量异常"),

    /**
     * 设备离线。
     */
    DEVICE_OFFLINE("DEVICE_OFFLINE", "设备离线"),

    /**
     * 设备故障。
     */
    DEVICE_FAULT("DEVICE_FAULT", "设备故障"),

    /**
     * 数据异常。
     */
    DATA_ABNORMAL("DATA_ABNORMAL", "数据异常"),

    /**
     * 应急池容量不足。
     */
    EMERGENCY_POOL_CAPACITY("EMERGENCY_POOL_CAPACITY", "应急池容量不足");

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
        for (GisWarningTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
