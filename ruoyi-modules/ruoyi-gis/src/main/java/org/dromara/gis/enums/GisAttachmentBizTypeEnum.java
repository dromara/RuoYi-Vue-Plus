package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS附件关联业务类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisAttachmentBizTypeEnum {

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
     * 管网节点。
     */
    PIPELINE_NODE("PIPELINE_NODE", "管网节点"),

    /**
     * 监测设备。
     */
    MONITOR_DEVICE("MONITOR_DEVICE", "监测设备"),

    /**
     * 用户标注点。
     */
    MARKER("MARKER", "用户标注点"),

    /**
     * 运维记录。
     */
    OPERATION_RECORD("OPERATION_RECORD", "运维"),

    /** 检测记录。 */
    INSPECTION_RECORD("INSPECTION_RECORD", "检测记录");

    /**
     * 编码。
     */
    private final String code;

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
    public static Optional<GisAttachmentBizTypeEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .findFirst();
    }
}
