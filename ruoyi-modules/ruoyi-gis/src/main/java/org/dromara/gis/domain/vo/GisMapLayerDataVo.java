package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS地图图层数据视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapLayerDataVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 要素列表。
     */
    private List<GisMapFeatureVo> features;

    /**
     * 原始要素总数。
     */
    private Long total;

    /**
     * 是否截断。
     */
    private Boolean truncated;
}
