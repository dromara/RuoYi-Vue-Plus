package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS地图要素几何类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMapGeometryTypeEnum {

    /**
     * 点要素。
     */
    POINT("POINT", "点要素"),

    /**
     * 线要素。
     */
    LINE("LINE", "线要素"),

    /**
     * 面要素。
     */
    POLYGON("POLYGON", "面要素");

    /**
     * 编码。
     */
    private final String code;

    /**
     * 描述。
     */
    private final String info;
}
