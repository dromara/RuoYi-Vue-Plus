package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS是否标识枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisFlagEnum {

    /**
     * 否。
     */
    NO("0", "否"),

    /**
     * 是。
     */
    YES("1", "是");

    /**
     * 标识编码。
     */
    private final String code;

    /**
     * 标识说明。
     */
    private final String info;
}
