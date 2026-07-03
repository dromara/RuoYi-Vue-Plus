package org.dromara.gis.domain.dto;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * GeoJSON FeatureCollection 数据传输对象。
 *
 * @author Liu Hao
 */
@Data
public class GeoJsonFeatureCollectionDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 类型，固定为 "FeatureCollection"。
     */
    private String type;

    /**
     * 要素列表。
     */
    private List<GeoJsonFeatureDto> features;

    /**
     * 总要素数。
     */
    private Integer totalFeatures;

    /**
     * 匹配数。
     */
    private Integer numberMatched;

    /**
     * 返回数。
     */
    private Integer numberReturned;

    /**
     * 时间戳。
     */
    private String timeStamp;

    /**
     * 坐标参考系统。
     */
    private Map<String, Object> crs;

    /**
     * 边界框。
     */
    private List<Double> bbox;
}