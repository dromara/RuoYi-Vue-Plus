package org.dromara.gis.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 管线发布请求业务对象。
 *
 * @author Liu Hao
 */
@Data
public class PipelinePublishBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图层名称（用于 GeoServer 发布）。
     */
    @NotBlank(message = "图层名称不能为空", groups = {AddGroup.class})
    private String layerName;

    /**
     * 图层编码（用于数据库存储）。
     */
    @NotBlank(message = "图层编码不能为空", groups = {AddGroup.class})
    private String layerCode;

    /**
     * 工作区名称（可选，默认使用配置的工作区 nandaGIS）。
     */
    private String workspace;

    /**
     * 坐标系（可选，默认 EPSG:4548）。
     */
    private String srs;

    /**
     * 样式名称（可选，默认使用 line 样式）。
     */
    private String styleName;

    /**
     * 管线数据列表（从 Excel 解析）。
     */
    @NotEmpty(message = "管线数据不能为空", groups = {AddGroup.class})
    private List<GisPipelineExcelBo> pipelines;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 排序。
     */
    private Integer sortOrder;
}
