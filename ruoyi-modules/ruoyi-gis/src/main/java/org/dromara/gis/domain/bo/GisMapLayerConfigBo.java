package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisMapLayerConfig;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS地图图层配置业务对象 gis_map_layer_config。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMapLayerConfig.class, reverseConvertGenerate = false)
public class GisMapLayerConfigBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层ID。
     */
    @NotNull(message = "图层ID不能为空", groups = {EditGroup.class})
    private Long layerId;

    /**
     * 图层编码。
     */
    @NotBlank(message = "图层编码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String layerCode;

    /**
     * 图层名称。
     */
    @NotBlank(message = "图层名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String layerName;

    /**
     * 图层类型。
     * 枚举值：POINT=点图层，LINE=线图层，POLYGON=面图层。
     */
    private String layerType;

    /**
     * 业务对象类型。
     * 枚举值：ENTERPRISE=企业，OUTFALL=排口，EMERGENCY_POOL=应急池，RIVER=河道，
     * HYDRAULIC_FACILITY=河道水利设施，PIPELINE=管网，PIPELINE_NODE=节点，
     * MONITOR_DEVICE=监测设备，MARKER=用户标注点。
     */
    private String bizType;

    /**
     * 默认是否显示。
     * 枚举值：0=隐藏，1=显示。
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
     * 枚举值：0=启用，1=禁用。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;
}
