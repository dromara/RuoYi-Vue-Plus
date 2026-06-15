package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS应急池可用状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisEmergencyPoolAvailableStatusEnum {

    /**
     * 可用。
     */
    AVAILABLE("available", "可用"),

    /**
     * 不可用。
     */
    UNAVAILABLE("unavailable", "不可用"),

    /**
     * 维护中。
     */
    MAINTENANCE("maintenance", "维护中");

    /**
     * 可用状态编码。
     */
    private final String code;

    /**
     * 可用状态说明。
     */
    private final String info;
}
