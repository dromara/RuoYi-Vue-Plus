package org.dromara.layer.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.layer.domain.GisLayer;

/**
 * GIS 图层发布配置业务对象。
 *
 * @author gssong
 */
@Data
@AutoMapper(target = GisLayer.class, reverseConvertGenerate = false)
public class GisLayerBo {

    /**
     * 主键。
     */
    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    /**
     * 图层编码，新增后不建议修改。
     */
    @NotBlank(message = "图层编码不能为空", groups = {AddGroup.class})
    private String layerCode;

    /**
     * 图层名称。
     */
    @NotBlank(message = "图层名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String layerName;

    /**
     * GeoServer 工作区。
     */
    private String workspace;

    /**
     * 几何类型：POINT、LINESTRING、POLYGON。
     */
    @NotBlank(message = "几何类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String geometryType;

    /**
     * 坐标系。
     */
    private String srs;

    /**
     * 是否在地图中默认显示。
     */
    private Boolean visible;

    /**
     * 排序值。
     */
    private Integer sortOrder;

    /**
     * 备注。
     */
    private String remark;
}
