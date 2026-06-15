package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS排口类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisOutfallTypeEnum {

    /**
     * 雨水排口。
     */
    RAINWATER("rainwater", "雨水排口"),

    /**
     * 污水排口。
     */
    SEWAGE("sewage", "污水排口"),

    /**
     * 混接排口。
     */
    MIXED("mixed", "混接排口"),

    /**
     * 其他排口。
     */
    OTHER("other", "其他排口");

    /**
     * 排口类型编码。
     */
    private final String code;

    /**
     * 排口类型说明。
     */
    private final String info;
}
