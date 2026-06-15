package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS用户标注类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMarkerTypeEnum {

    /**
     * 问题点。
     */
    PROBLEM("problem", "问题点"),

    /**
     * 巡查点。
     */
    INSPECTION("inspection", "巡查点"),

    /**
     * 其他。
     */
    OTHER("other", "其他");

    /**
     * 标注类型编码。
     */
    private final String code;

    /**
     * 标注类型说明。
     */
    private final String info;
}
