package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.apache.fesod.sheet.annotation.write.style.ColumnWidth;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.DeptExcelConverter;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisPipeline;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 管网基础信息视图对象 gis_pipeline。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisPipeline.class)
public class GisPipelineVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 管网ID。
     */
    @ExcelIgnore
    private Long pipelineId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区", converter = DeptExcelConverter.class)
    private Long deptId;

    /**
     * 所属园区名称。
     */
    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")
    @ExcelIgnore
    private String deptName;

    /**
     * 管网编号。
     */
    @ExcelProperty(value = "管网编号")
    private String pipelineCode;

    /**
     * 管网名称。
     */
    @ExcelProperty(value = "管网名称")
    private String pipelineName;

    /**
     * 管网类型。
     */
    @ExcelProperty(value = "管网类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_type")
    private String pipelineType;

    /**
     * 归属信息。
     */
    @ExcelProperty(value = "归属信息", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_owner_type")
    private String ownerType;

    /**
     * 起点节点编号。
     */
    @ExcelProperty(value = "起点节点")
    private String startNodeId;

    /**
     * 起点节点。
     */
    @ExcelIgnore
    private GisPipelineNodeVo startNode;

    /**
     * 起点节点名称。
     */
    @ExcelIgnore
    private String startNodeName;

    /**
     * 终点节点编号。
     */
    @ExcelProperty(value = "终点节点")
    private String endNodeId;

    /**
     * 终点节点。
     */
    @ExcelIgnore
    private GisPipelineNodeVo endNode;

    /**
     * 终点节点名称。
     */
    @ExcelIgnore
    private String endNodeName;

    /**
     * 总长度。
     */
    @ExcelProperty(value = "总长度")
    @ColumnWidth(10)
    private Double totalLength;

    /**
     * 管径。
     */
    @ExcelProperty(value = "管径")
    @ColumnWidth(10)
    private Double pipeDiameter;

    /**
     * 管材。
     */
    @ExcelProperty(value = "管材", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_material")
    @ColumnWidth(10)
    private String pipeMaterial;

    /**
     * 起点埋深。
     */
    @ExcelProperty(value = "起点埋深")
    @ColumnWidth(15)
    private Double startBurialDepth;

    /**
     * 终点埋深。
     */
    @ExcelProperty(value = "终点埋深")
    @ColumnWidth(15)
    private Double endBurialDepth;

    /**
     * 流向描述。
     * 字典：1=顺，0=逆。
     */
    @ExcelProperty(value = "流向描述", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_flow_direction")
    private String flowDirection;

    /**
     * 管线JSON。
     */
    @ExcelProperty(value = "管线JSON")
    private String lineJson;

    /**
     * 建设时间。
     */
    @ExcelProperty(value = "建设时间")
    private LocalDate constructionDate;

    /**
     * 竣工验收时间。
     */
    @ExcelProperty(value = "竣工验收时间")
    private LocalDate acceptanceDate;

    /**
     * 施工方式。
     */
    @ExcelProperty(value = "施工方式", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_construction_method")
    private String constructionMethod;

    /**
     * 运维单位。
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 状态。
     */
    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_common_status")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;

    /**
     * 创建时间。
     */
    @ExcelIgnore
    private LocalDateTime createTime;

    /**
     * 更新时间。
     */
    @ExcelIgnore
    private LocalDateTime updateTime;
}
