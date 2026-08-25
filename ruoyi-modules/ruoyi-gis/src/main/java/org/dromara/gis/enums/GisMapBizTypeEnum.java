package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS地图业务对象类型枚举。
 *
 * <p>运维记录 bizType 取值：ENTERPRISE=排水户、OUTFALL=排口、EMERGENCY_POOL=应急池、
 * RIVER=河道、HYDRAULIC_FACILITY=河道水利设施、PIPELINE=管网、PIPELINE_NODE=管网节点、
 * MONITOR_DEVICE=监测设备、MARKER=用户标注点。</p>
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMapBizTypeEnum {


    /**
     * 排水户。
     */
    ENTERPRISE("ENTERPRISE", "enterprise", "排水户"),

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
     * 管网节点。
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
