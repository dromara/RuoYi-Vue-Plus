package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMapLayer;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS地图图层配置视图对象 gis_map_layer
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMapLayer.class)
public class GisMapLayerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层ID
     */
    private Long layerId;

    /**
     * 图层编码
     */
    private String layerCode;

    /**
     * 图层名称
     */
    private String layerName;

    /**
     * 图层分类
     */
    private String layerCategory;

    /**
     * 关联要素类型
     */
    private String featureType;

    /**
     * 图标
     */
    private String icon;

    /**
     * 是否默认显示
     */
    private String defaultVisible;

    /**
     * 是否在图层面板显示
     */
    private String visibleFlag;

    /**
     * 最小缩放级别
     */
    private Integer minZoom;

    /**
     * 最大缩放级别
     */
    private Integer maxZoom;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 状态
     */
    private String status;

    /**
     * 备注
     */
    private String remark;
}
