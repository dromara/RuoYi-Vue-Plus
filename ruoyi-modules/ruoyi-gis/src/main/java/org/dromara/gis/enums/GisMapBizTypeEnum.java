package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS地图业务对象类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMapBizTypeEnum {

    /**
     * 企业。
     */
    ENTERPRISE("ENTERPRISE", "enterprise", "企业"),

    /**
     * 排口。
     */
    OUTFALL("OUTFALL", "outfall", "排口"),

    /**
     * 应急池。
     */
    EMERGENCY_POOL("EMERGENCY_POOL", "emergency_pool", "应急池"),

    /**
     * 河道。
     */
    RIVER("RIVER", "river", "河道"),

    /**
     * 河道水利设施。
     */
    HYDRAULIC_FACILITY("HYDRAULIC_FACILITY", "hydraulic_facility", "河道水利设施"),

    /**
     * 管网。
     */
    PIPELINE("PIPELINE", "pipeline", "管网"),

    /**
     * 排水节点。
     */
    PIPELINE_NODE("PIPELINE_NODE", "pipeline_node", "节点"),

    /**
     * 监测设备。
     */
    MONITOR_DEVICE("MONITOR_DEVICE", "monitor_device", "监测设备"),

    /**
     * 用户标注点。
     */
    MARKER("MARKER", "marker", "用户标注点");

    /** 企业编码常量。 */
    public static final String ENTERPRISE_CODE = "ENTERPRISE";
    /** 排口编码常量。 */
    public static final String OUTFALL_CODE = "OUTFALL";
    /** 应急池编码常量。 */
    public static final String EMERGENCY_POOL_CODE = "EMERGENCY_POOL";
    /** 河道编码常量。 */
    public static final String RIVER_CODE = "RIVER";
    /** 河道水利设施编码常量。 */
    public static final String HYDRAULIC_FACILITY_CODE = "HYDRAULIC_FACILITY";
    /** 管网编码常量。 */
    public static final String PIPELINE_CODE = "PIPELINE";
    /** 排水节点编码常量。 */
    public static final String PIPELINE_NODE_CODE = "PIPELINE_NODE";
    /** 监测设备编码常量。 */
    public static final String MONITOR_DEVICE_CODE = "MONITOR_DEVICE";
    /** 用户标注点编码常量。 */
    public static final String MARKER_CODE = "MARKER";

    /**
     * 编码。
     */
    private final String code;

    /**
     * 默认图层编码。
     */
    private final String layerCode;

    /**
     * 描述。
     */
    private final String info;

    /**
     * 根据编码查询业务类型。
     *
     * @param code 编码
     * @return 业务类型
     */
    public static Optional<GisMapBizTypeEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .findFirst();
    }
}
