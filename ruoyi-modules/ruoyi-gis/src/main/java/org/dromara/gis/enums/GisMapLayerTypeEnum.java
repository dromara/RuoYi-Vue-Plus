package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS地图图层类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMapLayerTypeEnum {

    /**
     * 点图层。
     */
    POINT("POINT", "点图层"),

    /**
     * 线图层。
     */
    LINE("LINE", "线图层"),

    /**
     * 面图层。
     */
    POLYGON("POLYGON", "面图层");

    /**
     * 编码。
     */
    private final String code;

    /**
     * 描述。
     */
    private final String info;
}
