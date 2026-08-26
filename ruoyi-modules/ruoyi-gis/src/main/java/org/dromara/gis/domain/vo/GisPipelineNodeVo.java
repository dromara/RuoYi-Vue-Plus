package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisPipelineNode;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.List;

/**
 * 排水节点视图对象 gis_pipeline_node。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisPipelineNode.class)
public class GisPipelineNodeVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排水节点ID。
     */
    @ExcelProperty(value = "排水节点ID")
    private Long nodeId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区ID（部门ID）")
    private Long deptId;

    /**
     * 所属园区名称。
     */
    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")
    @ExcelProperty(value = "所属园区名称")
    private String deptName;

    /**
     * 节点编号。
     */
    @ExcelProperty(value = "节点编号")
    private String nodeCode;

    /**
     * 节点名称。
     */
    @ExcelProperty(value = "节点名称")
    private String pipelineNodeName;

    /**
     * 节点类型。
     */
    @ExcelProperty(value = "节点类型")
    private String nodeType;

    /**
     * 归属信息。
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
     * 接入管信息。
     */
    @ExcelIgnore
    private List<String> nodeInletPipelines;

    /**
     * 接出管信息。
     */
    @ExcelIgnore
    private List<String> nodeOutletPipelines;

    /**
     * 运维单位。
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 状态。
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}
