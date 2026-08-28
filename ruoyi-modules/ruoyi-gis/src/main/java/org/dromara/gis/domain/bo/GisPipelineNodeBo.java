package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.gis.domain.GisPipelineNode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 排水节点业务对象 gis_pipeline_node。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisPipelineNode.class, reverseConvertGenerate = false)
public class GisPipelineNodeBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排水节点ID。
     */
    @ExcelProperty(value = "排水节点ID")
    @NotNull(message = "排水节点ID不能为空", groups = {EditGroup.class})
    private Long nodeId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区ID（部门ID）")
    private Long deptId;

    /**
     * 节点编号。
     */
    @ExcelProperty(value = "节点编号")
    private String nodeCode;

    /**
     * 节点名称。
     */
    @ExcelProperty(value = "节点名称")
    @NotBlank(message = "排水节点名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String pipelineNodeName;

    /**
     * 节点类型。
     * 枚举值：INSPECTION_WELL=检查井，RAIN_WELL=雨水井，RAIN_GRATE=雨水篦，SEWAGE_WELL=污水井，
     * THREE_WAY_WELL=三通井，PIPELINE_ENDPOINT=管网端点，OTHER=其他。
     */
    @ExcelProperty(value = "节点类型")
    private String nodeType;

    /**
     * 归属信息。
     * 枚举值：MUNICIPAL=市政。
     */
    @ExcelProperty(value = "归属信息", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_owner_type")
    private String ownerType;

    /**
     * 经度。
     */
    @ExcelProperty(value = "经度")
    private Double longitude;

    /**
     * 纬度。
     */
    @ExcelProperty(value = "纬度")
    private Double latitude;

    /**
     * 井深。
     */
    @ExcelProperty(value = "井深")
    private Double wellDepth;

    /**
     * 管径。
     */
    @ExcelProperty(value = "管径")
    private Double pipeDiameter;

    /**
     * 材质。
     * 枚举值：PVC=PVC，HDPE=HDPE，砼=砼，波纹管=波纹管，钢=钢，PE=PE，
     * 砖石=砖石，玻璃钢=玻璃钢。
     */
    @ExcelProperty(value = "材质", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_material")
    private String material;

    /**
     * 井室尺寸。
     */
    @ExcelProperty(value = "井室尺寸")
    private String chamberSize;

    /**
     * 井室类型。
     * 枚举值：THREE_WAY_WELL=三通井。
     */
    @ExcelProperty(value = "井室类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_chamber_type")
    private String chamberType;

    /**
     * 井底高程。
     */
    @ExcelProperty(value = "井底高程")
    private Double bottomElevation;

    /**
     * 地面高程。
     */
    @ExcelProperty(value = "地面高程")
    private Double groundElevation;

    /**
     * 建设时间。
     */
    @ExcelProperty(value = "建设时间")
    private LocalDate constructionDate;

    /**
     * 是否满水。
     * 枚举值：FULL=满水，NOT_FULL=不满水。
     */
    @ExcelProperty(value = "是否满水", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_full_water")
    private String fullWater;

    /**
     * 探测单位。
     */
    @ExcelProperty(value = "探测单位")
    private String surveyUnit;

    /**
     * 探测日期。
     */
    @ExcelProperty(value = "探测日期")
    private LocalDate surveyDate;

    /**
     * 接入管数量。
     */
    @ExcelProperty(value = "接入管数量")
    private Integer inletCount;

    /**
     * 接出管数量。
     */
    @ExcelProperty(value = "接出管数量")
    private Integer outletCount;

    /**
     * 运维单位。
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 状态。
     * 枚举值：0=启用，1=禁用。
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}
