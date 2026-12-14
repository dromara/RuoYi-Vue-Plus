package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.annotation.ExcelDynamicOptions;
import org.dromara.common.excel.annotation.ExcelNotation;
import org.dromara.common.excel.annotation.ExcelRequired;
import org.dromara.common.excel.convert.DeptExcelConverter;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.common.excel.core.DeptExcelOptions;
import org.dromara.gis.domain.GisPipeline;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 管网基础信息业务对象 gis_pipeline。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisPipeline.class, reverseConvertGenerate = false)
public class GisPipelineBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 管网ID。
     */
    @ExcelIgnore
    @NotNull(message = "管网ID不能为空", groups = {EditGroup.class})
    private Long pipelineId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区", converter = DeptExcelConverter.class)
    @ExcelDynamicOptions(providerClass = DeptExcelOptions.class)
    private Long deptId;

    /**
     * 管网编号。
     */
    @ExcelNotation("留空时按「起点节点编号_终点节点编号」自动生成")
    @ExcelProperty(value = "管网编号")
    private String pipelineCode;

    /**
     * 管网名称。
     */
    @ExcelRequired
    @ExcelProperty(value = "管网名称")
    @NotBlank(message = "管网名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String pipelineName;

    /**
     * 管网类型。
     * 枚举值：RAIN=雨水，SEWAGE=污水，COMBINED=合流，COMMUNITY=小区。
     */
    @ExcelProperty(value = "管网类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_type")
    private String pipelineType;

    /**
     * 归属信息。
     * 枚举值：MUNICIPAL=市政。
     */
    @ExcelProperty(value = "归属信息", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_owner_type")
    private String ownerType;

    /**
     * 起点节点编号。
     */
    @ExcelRequired
    @ExcelProperty(value = "起点节点编号")
    private String startNodeId;

    /**
     * 终点节点编号。
     */
    @ExcelRequired
    @ExcelProperty(value = "终点节点编号")
    private String endNodeId;

    /**
     * 总长度。
     */
    @ExcelProperty(value = "总长度")
    private Double totalLength;

    /**
     * 管径。
     */
    @ExcelProperty(value = "管径")
    private Double pipeDiameter;

    /**
     * 管材。
     * 枚举值：PVC=PVC，HDPE=HDPE，砼=砼，波纹管=波纹管，钢=钢，PE=PE，
     * 砖石=砖石，玻璃钢=玻璃钢。
     */
    @ExcelProperty(value = "管材", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_pipeline_material")
    private String pipeMaterial;

    /**
     * 起点埋深。
     */
    @ExcelProperty(value = "起点埋深")
    private Double startBurialDepth;

    /**
     * 终点埋深。
     */
    @ExcelProperty(value = "终点埋深")
    private Double endBurialDepth;

    /**
     * 流向描述。
     * 枚举值：1=顺，0=逆。
     */
    @ExcelProperty(value = "流向描述（1=顺，0=逆）")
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
     * 枚举值：OPEN_CUT=明挖，PIPE_JACKING=顶管，DIRECTIONAL_DRILLING=拖拉管。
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
     * 所属区域名称。
     */
    @ExcelIgnore
    private String regionName;

    /**
     * 状态。
     * 枚举值：0=启用，1=禁用。
     */
    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_common_status")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}
