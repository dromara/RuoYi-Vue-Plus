package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS上下游拓扑关系类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisTopologyRelationTypeEnum {

    /**
     * 排水关系。
     */
    DRAINAGE("drainage", "排水关系"),

    /**
     * 溢流关系。
     */
    OVERFLOW("overflow", "溢流关系"),

    /**
     * 应急联动关系。
     */
    EMERGENCY_LINK("emergency_link", "应急联动关系");

    /**
     * 关系类型编码。
     */
    private final String code;

    /**
     * 关系类型说明。
     */
    private final String info;
}
