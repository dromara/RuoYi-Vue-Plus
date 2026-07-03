package org.dromara.gis.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * GeoJSON Feature 数据传输对象。
 *
 * @author Liu Hao
 */
@Data
public class GeoJsonFeatureDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 类型，固定为 "Feature"。
     */
    private String type;

    /**
     * 要素ID。
     */
    private String id;

    /**
     * 几何信息。
     */
    private GeoJsonGeometryDto geometry;

    /**
     * 几何字段名称。
     */
    private String geometry_name;

    /**
     * 属性信息。
     */
    private GeoJsonPropertiesDto properties;

    /**
     * 边界框。
     */
    private List<Double> bbox;
}