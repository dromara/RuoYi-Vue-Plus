package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS地图图层配置对象 gis_map_layer
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_map_layer")
public class GisMapLayer extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层ID
     */
    @TableId(value = "layer_id")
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
     * 删除标志
     */
    @TableLogic
    private String delFlag;

    /**
     * 备注
     */
    private String remark;
}
