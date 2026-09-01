package org.dromara.gis.domain.bo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS 数据 SHP ZIP 导入请求业务对象。
 *
 * @author Liu Hao
 */
@Data
public class GisShpImportBo implements Serializable {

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
     * 数据类型：point=管点，pipeline=管网，river=河道（必填，需与文件几何类型匹配）。
     */
    @NotBlank(message = "数据类型不能为空")
    private String dataType;

    /**
     * 工作区名称（可选，默认 nandaGIS）。
     */
    private String workspace;

    /**
     * 区域名称（可选，回填业务表 region_name）。
     */
    private String regionName;

    /**
     * 导入方式：IMPORT-仅导入数据 / PUBLISH-仅发布图层 / IMPORT_PUBLISH-导入并发布（默认）。
     *
     * @see org.dromara.gis.enums.GisImportModeEnum
     */
    private String importMode;
}
