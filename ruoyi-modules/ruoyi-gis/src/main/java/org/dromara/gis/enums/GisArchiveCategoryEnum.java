package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS资料归档目录类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisArchiveCategoryEnum {

    /**
     * 基础资料。
     */
    BASIC("basic", "基础资料"),

    /**
     * 排水许可。
     */
    DRAINAGE_LICENSE("drainage_license", "排水许可"),

    /**
     * 巡检资料。
     */
    INSPECTION("inspection", "巡检资料"),

    /**
     * 整改资料。
     */
    RECTIFICATION("rectification", "整改资料"),

    /**
     * 应急资料。
     */
    EMERGENCY("emergency", "应急资料"),

    /**
     * 其他资料。
     */
    OTHER("other", "其他资料");

    /**
     * 归档目录类型编码。
     */
    private final String code;

    /**
     * 归档目录类型说明。
     */
    private final String info;
}
