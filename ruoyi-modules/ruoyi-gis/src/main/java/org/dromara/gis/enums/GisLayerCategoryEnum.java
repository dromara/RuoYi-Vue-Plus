package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS图层分类枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisLayerCategoryEnum {

    /**
     * 管网类。
     */
    NETWORK("network", "管网类"),

    /**
     * 业务对象类。
     */
    BUSINESS("business", "业务对象类"),

    /**
     * 设施类。
     */
    FACILITY("facility", "设施类"),

    /**
     * 水系类。
     */
    WATER("water", "水系类"),

    /**
     * 应急类。
     */
    EMERGENCY("emergency", "应急类"),

    /**
     * 监测类。
     */
    MONITOR("monitor", "监测类"),

    /**
     * 标注类。
     */
    ANNOTATION("annotation", "标注类");

    /**
     * 图层分类编码。
     */
    private final String code;

    /**
     * 图层分类说明。
     */
    private final String info;
}
