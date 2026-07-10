package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS地图图层配置对象 gis_map_layer_config。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_map_layer_config")
public class GisMapLayerConfig extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层ID。
     */
    @TableId(value = "layer_id")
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
     * 默认是否显示。
     */
    private String defaultVisible;

    /**
     * 图标地址。
     */
    private String iconUrl;

    /**
     * 图层颜色。
     */
    private String color;

    /**
     * 数据来源（1-图层 2-接口数据）。
     */
    private Integer dataSource;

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

    /**
     * 删除标志。
     */
    @TableLogic
    private String delFlag;
}
