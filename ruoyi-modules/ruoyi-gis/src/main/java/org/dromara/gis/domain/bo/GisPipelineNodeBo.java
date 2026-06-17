package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisPipelineNode;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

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
     * 部门ID。
     */
    @ExcelProperty(value = "部门ID")
    private Long deptId;

    /**
     * 节点编号。
     */
    @ExcelProperty(value = "节点编号")
    @NotBlank(message = "排水节点编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String nodeCode;

    /**
     * 节点名称。
     */
    @ExcelProperty(value = "节点名称")
    @NotBlank(message = "排水节点名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String nodeName;

    /**
     * 节点类型。
     */
    @ExcelProperty(value = "节点类型")
    private String nodeType;

    /**
     * 所属管网ID。
     */
    @ExcelProperty(value = "所属管网ID")
    private Long pipelineId;

    /**
     * 所属管网ID列表。
     */
    private List<Long> pipelineIds;

    /**
     * 所属区域名称。
     */
    @ExcelProperty(value = "所属区域名称")
    private String regionName;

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
     * 井室尺寸。
     */
    @ExcelProperty(value = "井室尺寸")
    private String chamberSize;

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
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}
