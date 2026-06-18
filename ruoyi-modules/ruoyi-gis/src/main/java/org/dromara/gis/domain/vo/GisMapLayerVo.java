package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS地图图层视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapLayerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层ID。
     */
    private Long layerId;

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 图层名称。
     */
    private String layerName;

    /**
     * 图层类型。
     */
    private String layerType;

    /**
     * 业务对象类型。
     */
    private String bizType;

    /**
     * 是否显示。
     */
    private String visible;

    /**
     * 图标地址。
     */
    private String iconUrl;

    /**
     * 图层颜色。
     */
    private String color;

    /**
     * 排序。
     */
    private Integer sortOrder;

    /**
     * 状态。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;
}
