package org.dromara.gis.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GeoJSON Geometry 数据传输对象。
 *
 * @author Liu Hao
 */
@Data
public class GeoJsonGeometryDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 几何类型，如 "Point", "LineString", "MultiLineString", "Polygon" 等。
     */
    private String type;

    /**
     * 坐标数据，结构根据类型不同而变化。
     * MultiLineString: List<List<List<Double>>>
     * LineString: List<List<Double>>
     * Point: List<Double>
     */
    private Object coordinates;
}