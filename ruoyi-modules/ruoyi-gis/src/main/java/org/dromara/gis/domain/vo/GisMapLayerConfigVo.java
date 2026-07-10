package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMapLayerConfig;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS地图图层配置视图对象 gis_map_layer_config。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMapLayerConfig.class)
public class GisMapLayerConfigVo implements Serializable {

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
     * 创建部门。
     */
    private Long createDept;

    /**
     * 创建者。
     */
    private Long createBy;

    /**
     * 创建时间。
     */
    private LocalDateTime createTime;

    /**
     * 更新者。
     */
    private Long updateBy;

    /**
     * 更新时间。
     */
    private LocalDateTime updateTime;

}
