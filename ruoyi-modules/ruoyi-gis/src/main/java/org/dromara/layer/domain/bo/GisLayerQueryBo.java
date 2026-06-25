package org.dromara.layer.domain.bo;

import lombok.Data;

/**
 * GIS 图层查询对象。
 *
 * @author gssong
 */
@Data
public class GisLayerQueryBo {

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 图层名称。
     */
    private String layerName;

    /**
     * 几何类型。
     */
    private String geometryType;

    /**
     * 是否可见。
     */
    private Boolean visible;

    /**
     * 是否已发布。
     */
    private Boolean published;
}
