package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS排放类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisOutfallDischargeTypeEnum {

    /**
     * 直接排放。
     */
    DIRECT("direct", "直接排放"),

    /**
     * 间接排放。
     */
    INDIRECT("indirect", "间接排放"),

    /**
     * 雨水排放。
     */
    RAINWATER("rainwater", "雨水排放"),

    /**
     * 污水排放。
     */
    SEWAGE("sewage", "污水排放"),

    /**
     * 其他排放。
     */
    OTHER("other", "其他排放");

    /**
     * 排放类型编码。
     */
    private final String code;

    /**
     * 排放类型说明。
     */
    private final String info;
}
