package org.dromara.layer.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;

/**
 * GIS 图层几何类型。
 *
 * @author gssong
 */
@Getter
@RequiredArgsConstructor
public enum GisGeometryType {

    /**
     * 点。
     */
    POINT("POINT", "Point", Point.class),

    /**
     * 线。
     */
    LINESTRING("LINESTRING", "LineString", LineString.class),

    /**
     * 面。
     */
    POLYGON("POLYGON", "Polygon", Polygon.class);

    /**
     * 系统保存的几何类型编码。
     */
    private final String code;

    /**
     * GeoJSON 中的 geometry.type。
     */
    private final String geoJsonType;

    /**
     * Shapefile schema 使用的 JTS 几何类。
     */
    private final Class<?> geometryClass;

    /**
     * 根据几何类型编码解析枚举。
     *
     * @param code 几何类型编码
     * @return 几何类型
     */
    public static GisGeometryType of(String code) {
        if (StringUtils.isBlank(code)) {
            throw new ServiceException("几何类型不能为空");
        }
        for (GisGeometryType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        throw new ServiceException("几何类型仅支持 POINT、LINESTRING、POLYGON");
    }
}
