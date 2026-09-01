package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.math.BigDecimal;

/**
 * GIS图层发布配置对象 gis_layer。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_layer")
public class GisLayer extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键。
     */
    @TableId(value = "id")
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
     * 删除标志。
     */
    //@TableLogic
    private String delFlag;

    /**
     * geoJson文件OSS ID。
     */
    private Long ossId;

    /**
     * GeoServer WMS 预览地址。
     */
    private String previewUrl;
}
