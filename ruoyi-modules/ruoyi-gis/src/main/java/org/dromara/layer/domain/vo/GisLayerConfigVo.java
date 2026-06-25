package org.dromara.layer.domain.vo;

import lombok.Data;

/**
 * 前端地图图层配置。
 *
 * @author gssong
 */
@Data
public class GisLayerConfigVo {

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 图层名称。
     */
    private String layerName;

    /**
     * GeoServer WMS 地址。
     */
    private String url;

    /**
     * GeoServer 工作区。
     */
    private String workspace;

    /**
     * GeoServer WMS 预览地址。
     */
    private String previewUrl;

    /**
     * 是否可见。
     */
    private Boolean visible;

    /**
     * 坐标系。
     */
    private String srs;
}
