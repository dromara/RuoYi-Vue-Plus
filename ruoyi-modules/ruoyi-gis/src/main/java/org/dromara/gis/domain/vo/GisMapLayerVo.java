package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMapLayer;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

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
     * 父图层ID
     */
    private Long parentId;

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
     * 业务表名
     */
    private String businessTable;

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
     * 树路径
     */
    private String treePath;

    /**
     * 图层层级
     */
    private Integer layerLevel;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 是否已接入业务数据
     */
    private String implementedFlag;

    /**
     * 状态
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

    /**
     * 子图层
     */
    private List<GisMapLayerVo> children;
}
