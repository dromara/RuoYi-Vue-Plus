package org.dromara.gis.domain.bo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS 数据 Excel 导入请求业务对象。
 *
 * @author Liu Hao
 */
@Data
public class GisExcelImportBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层名称（GeoServer 发布名称）。
     */
    @NotBlank(message = "图层名称不能为空")
    private String layerName;

    /**
     * 图层编码。
     */
    @NotBlank(message = "图层编码不能为空")
    private String layerCode;

    /**
     * 数据类型：pipeline（管线，默认）或 point（管点）。
     */
    private String dataType;

    /**
     * 井类型：1-雨水篦（RAIN_GRATE），2-雨水井（RAIN_WELL），dataType=point 时必填。
     */
    private String wellType;

    /**
     * 工作区名称（可选，默认 nandaGIS）。
     */
    private String workspace;

    /**
     * 坐标系（可选，默认 EPSG:4548）。
     */
    private String srs;
}
