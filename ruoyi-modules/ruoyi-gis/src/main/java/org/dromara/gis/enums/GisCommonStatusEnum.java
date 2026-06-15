package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS通用状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisCommonStatusEnum {

    /**
     * 启用。
     */
    ENABLED("0", "启用"),

    /**
     * 禁用。
     */
    DISABLED("1", "禁用");

    /**
     * 状态编码。
     */
    private final String code;

    /**
     * 状态说明。
     */
    private final String info;
}
