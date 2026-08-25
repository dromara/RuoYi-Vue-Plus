package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS设备绑定对象类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeviceBindTargetTypeEnum {

    /**
     * 排水户。
     */
    ENTERPRISE("ENTERPRISE", "排水户"),

    /**
     * 排口。
     */
    OUTFALL("OUTFALL", "排口"),

    /**
     * 应急池。
     */
    EMERGENCY_POOL("EMERGENCY_POOL", "应急池"),

    /**
     * 河道。
     */
    RIVER("RIVER", "河道"),

    /**
     * 水利设施。
     */
    HYDRAULIC_FACILITY("HYDRAULIC_FACILITY", "水利设施"),

    /**
     * 管网。
     */
    PIPELINE("PIPELINE", "管网"),

    /**
     * 排水节点。
     */
    PIPELINE_NODE("PIPELINE_NODE", "排水节点"),

    /**
     * 实测点。
     */
    MEASURE_POINT("MEASURE_POINT", "实测点");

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
        for (GisDeviceBindTargetTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
