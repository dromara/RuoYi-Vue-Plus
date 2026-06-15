package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS图例类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisLegendTypeEnum {

    /**
     * 图标图例。
     */
    ICON("icon", "图标图例"),

    /**
     * 线型图例。
     */
    LINE("line", "线型图例"),

    /**
     * 面型图例。
     */
    POLYGON("polygon", "面型图例");

    /**
     * 图例类型编码。
     */
    private final String code;

    /**
     * 图例类型说明。
     */
    private final String info;
}
