package org.dromara.layer.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.layer.domain.GisLayer;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * GIS 图层发布配置视图对象。
 *
 * @author gssong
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
     * 源 GeoJSON 文件 OSS ID。
     */
    private Long ossId;

    /**
     * 发布用 Shapefile 的 shp 文件路径。
     */
    private String publishShpPath;

    /**
     * 几何类型。
     */
    private String geometryType;

    /**
     * 坐标系。
     */
    private String srs;

    /**
     * GeoServer WMS 预览地址。
     */
    private String previewUrl;

    /**
     * 是否可见。
     */
    private Boolean visible;

    /**
     * 是否已发布。
     */
    private Boolean published;

    /**
     * 排序值。
     */
    private Integer sortOrder;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 创建时间。
     */
    private Date createTime;

    /**
     * 更新时间。
     */
    private Date updateTime;
}
