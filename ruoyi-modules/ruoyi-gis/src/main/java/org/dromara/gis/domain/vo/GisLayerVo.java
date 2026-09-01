package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisLayer;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * GIS图层发布配置视图对象 gis_layer。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisLayer.class)
public class GisLayerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键。
     */
    private Long id;

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 图层名称。
     */
    private String layerName;

    /**
     * GeoServer 工作区。
     */
    private String workspace;

    /**
     * 发布用 shp 文件路径。
     */
    private String publishShpPath;

    /**
     * 几何类型 POINT/LINESTRING/POLYGON。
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

    /**
     * geoJson文件OSS ID。
     */
    private Long ossId;

    /**
     * GeoServer WMS 预览地址。
     */
    private String previewUrl;

    /**
     * 当前用户图层偏好可见状态。
     */
    private String preferenceVisible;
}
