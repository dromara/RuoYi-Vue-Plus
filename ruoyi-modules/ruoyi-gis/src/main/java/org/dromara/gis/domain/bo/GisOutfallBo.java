package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisOutfall;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 排口信息业务对象 gis_outfall。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisOutfall.class, reverseConvertGenerate = false)
public class GisOutfallBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID。
     */
    @ExcelProperty(value = "排口ID")
    @NotNull(message = "排口ID不能为空", groups = {EditGroup.class})
    private Long outfallId;

    /**
     * 部门ID。
     */
    @ExcelProperty(value = "部门ID")
    private Long deptId;

    /**
     * 排口编号。
     */
    @ExcelProperty(value = "排口编号")
    @NotBlank(message = "排口编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String outfallCode;

    /**
     * 排口名称。
     */
    @ExcelProperty(value = "排口名称")
    @NotBlank(message = "排口名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String outfallName;

    /**
     * 所属企业ID。
     */
    @ExcelProperty(value = "所属企业ID")
    private Long enterpriseId;

    /**
     * 所属企业ID列表。
     */
    private List<Long> enterpriseIds;

    /**
     * 接入河道ID。
     */
    @ExcelProperty(value = "接入河道ID")
    private Long riverId;

    /**
     * 接入河道ID列表。
     */
    private List<Long> riverIds;

    /**
     * 所属区域名称。
     */
    @ExcelProperty(value = "所属区域名称")
    private String regionName;

    /**
     * 排口类型。
     */
    @ExcelProperty(value = "排口类型")
    private String outfallType;

    /**
     * 排放类型。
     */
    @ExcelProperty(value = "排放类型")
    private String dischargeType;

    /**
     * 排放去向。
     */
    @ExcelProperty(value = "排放去向")
    private String dischargeDestination;

    /**
     * 河道桩号。
     */
    @ExcelProperty(value = "河道桩号")
    private String stakeNo;

    /**
     * 管径。
     */
    @ExcelProperty(value = "管径")
    private Double pipeDiameter;

    /**
     * 管底高程。
     */
    @ExcelProperty(value = "管底高程")
    private Double pipeBottomElevation;

    /**
     * 设计排放量。
     */
    @ExcelProperty(value = "设计排放量")
    private Double designDischarge;

    /**
     * 许可排放量。
     */
    @ExcelProperty(value = "许可排放量")
    private Double permittedDischarge;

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
     * 运维单位。
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 联系人。
     */
    @ExcelProperty(value = "联系人")
    private String contactPerson;

    /**
     * 联系电话。
     */
    @ExcelProperty(value = "联系电话")
    private String contactPhone;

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
