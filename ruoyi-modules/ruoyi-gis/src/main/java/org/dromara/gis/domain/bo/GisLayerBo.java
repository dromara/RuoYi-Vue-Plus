package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisLayer;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * GIS图层发布配置业务对象 gis_layer。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisLayer.class, reverseConvertGenerate = false)
public class GisLayerBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键。
     */
    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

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
     * GeoServer 工作区。
     */
    @NotBlank(message = "工作区不能为空", groups = {AddGroup.class, EditGroup.class})
    private String workspace;

    /**
     * 发布用 shp 文件路径。
     */
    private String publishShpPath;

    /**
     * 几何类型 POINT/LINESTRING/POLYGON。
     * 枚举值：POINT=点，LINESTRING=线，POLYGON=面。
     */
    private String geometryType;

    /**
     * 数据类型：point=管点，pipeline=管网，river=河道。
     */
    private String dataType;

    /**
     * 坐标系。
     */
    private String srs;

    /**
     * GeoServer 样式名称。
     */
    private String styleName;

    /**
     * 是否可见。
     */
    private Boolean visible;

    /**
     * 透明度。
     */
    private BigDecimal opacity;

    /**
     * 是否已发布。
     */
    private Boolean published;

    /**
     * 版本号，用于前端刷新缓存。
     */
    private Long version;

    /**
     * 排序。
     */
    private Integer sortOrder;

    /**
     * 备注。
     */
    private String remark;

    /**
     * geoJson文件OSS ID。
     */
    private Long ossId;

    /**
     * GeoServer WMS 预览地址。
     */
    private String previewUrl;
}
