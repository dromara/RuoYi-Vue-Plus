package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS坐标系枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisCoordinateSystemEnum {

    /**
     * WGS84坐标系。
     */
    WGS84("WGS84", "WGS84坐标系"),

    /**
     * GCJ02坐标系。
     */
    GCJ02("GCJ02", "GCJ02坐标系"),

    /**
     * BD09坐标系。
     */
    BD09("BD09", "BD09坐标系");

    /**
     * 坐标系编码。
     */
    private final String code;

    /**
     * 坐标系说明。
     */
    private final String info;
}
