package org.dromara.layer.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS 图层发布配置对象 gis_layer。
 *
 * @author gssong
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_layer")
public class GisLayer extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    @TableId(value = "id")
    private Long id;

    /**
     * 图层编码，作为业务唯一标识。
     */
    private String layerCode;

    /**
     * 图层名称，用于前端展示。
     */
    private String layerName;

    /**
     * GeoServer 工作区。
     */
    private String workspace;

    /**
     * 源 GeoJSON 文件 OSS ID。
     */
    private Long ossId;

    /**
     * 发布用 Shapefile 的 shp 文件路径。
     */
    private String publishShpPath;

    /**
     * 几何类型：POINT、LINESTRING、POLYGON。
     */
    private String geometryType;

    /**
     * 坐标系，默认 EPSG:4326。
     */
    private String srs;

    /**
     * GeoServer WMS 预览地址。
     */
    private String previewUrl;

    /**
     * 是否在地图中默认显示。
     */
    private Boolean visible;

    /**
     * 是否已发布到 GeoServer。
     */
    private Boolean published;

    /**
     * 排序值，越小越靠前。
     */
    private Integer sortOrder;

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
