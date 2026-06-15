package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS删除标志枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeleteFlagEnum {

    /**
     * 存在。
     */
    EXISTS("0", "存在"),

    /**
     * 删除。
     */
    DELETED("1", "删除");

    /**
     * 删除标志编码。
     */
    private final String code;

    /**
     * 删除标志说明。
     */
    private final String info;
}
