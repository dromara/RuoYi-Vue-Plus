package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS轻量拓扑方向枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisTopologyDirectionEnum {

    /**
     * 当前对象作为起点流出。
     */
    OUTGOING("OUTGOING", "流出"),

    /**
     * 当前对象作为终点流入。
     */
    INCOMING("INCOMING", "流入");

    /**
     * 方向编码。
     */
    private final String code;

    /**
     * 方向说明。
     */
    private final String info;
}
