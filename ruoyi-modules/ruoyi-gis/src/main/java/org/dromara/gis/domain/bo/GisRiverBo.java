package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.excel.annotation.ExcelRequired;
import org.dromara.gis.domain.GisRiver;

import java.io.Serial;
import java.io.Serializable;

/**
 * 河道基础信息业务对象 gis_river。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisRiver.class, reverseConvertGenerate = false)
public class GisRiverBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 河道ID。
     */
    @ExcelIgnore
    @NotNull(message = "河道ID不能为空", groups = {EditGroup.class})
    private Long riverId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区ID（部门ID）")
    private Long deptId;

    /**
     * 河道编号。
     */
    @ExcelProperty(value = "河道编号")
    private String riverCode;

    /**
     * 河道名称。
     */
    @ExcelRequired
    @ExcelProperty(value = "河道名称")
    @NotBlank(message = "河道名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String riverName;

    /**
     * 河道等级。
     * 枚举值：MAIN=主干河道，BRANCH=支流河道，INTERNAL=内河，OTHER=其他。
     */
    @ExcelProperty(value = "河道等级")
    private String riverLevel;

    /**
     * 起点描述。
     */
    @ExcelProperty(value = "起点描述")
    private String startLocation;

    /**
     * 终点描述。
     */
    @ExcelProperty(value = "终点描述")
    private String endLocation;

    /**
     * 河道长度。
     */
    @ExcelProperty(value = "河道长度")
    private Double length;

    /**
     * 河道边界JSON。
     */
    @ExcelProperty(value = "河道边界JSON")
    private String boundaryJson;

    /**
     * 流域面积。
     */
    @ExcelProperty(value = "流域面积")
    private Double basinArea;

    /**
     * 管理单位。
     */
    @ExcelProperty(value = "管理单位")
    private String managementUnit;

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
