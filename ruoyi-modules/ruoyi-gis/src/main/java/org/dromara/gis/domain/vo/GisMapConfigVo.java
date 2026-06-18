package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS地图基础配置视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapConfigVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 中心经度。
     */
    private Double centerLongitude;

    /**
     * 中心纬度。
     */
    private Double centerLatitude;

    /**
     * 默认缩放级别。
     */
    private Integer defaultZoom;

    /**
     * 最小缩放级别。
     */
    private Integer minZoom;

    /**
     * 最大缩放级别。
     */
    private Integer maxZoom;

    /**
     * 底图列表。
     */
    private List<GisMapBaseLayerVo> baseLayers;

    /**
     * 默认图层编码列表。
     */
    private List<String> defaultLayerCodes;
}
