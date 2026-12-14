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
import org.dromara.gis.domain.GisHydraulicFacility;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 河道水利设施业务对象 gis_hydraulic_facility。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisHydraulicFacility.class, reverseConvertGenerate = false)
public class GisHydraulicFacilityBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 水利设施ID。
     */
    @ExcelIgnore
    @NotNull(message = "水利设施ID不能为空", groups = {EditGroup.class})
    private Long facilityId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区ID（部门ID）")
    private Long deptId;

    /**
     * 设施编号。
     */
    @ExcelProperty(value = "设施编号")
    private String facilityCode;

    /**
     * 设施名称。
     */
    @ExcelRequired
    @ExcelProperty(value = "设施名称")
    @NotBlank(message = "水利设施名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String facilityName;

    /**
     * 设施类型。
     * 枚举值：GATE=闸门，PUMP_STATION=泵站，OTHER=其他。
     */
    @ExcelProperty(value = "设施类型")
    private String facilityType;

    /**
     * 所属河道ID。
     */
    @ExcelProperty(value = "所属河道ID")
    private Long riverId;

    /**
     * 所属河道ID列表。
     */
    @ExcelIgnore
    private List<Long> riverIds;

    /**
     * 河道桩号。
     */
    @ExcelProperty(value = "河道桩号")
    private String stakeNo;

    /**
     * 位置描述。
     */
    @ExcelProperty(value = "位置描述")
    private String address;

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
     * 是否支持远程控制。
     * 枚举值：0=否，1=是。
     */
    @ExcelProperty(value = "是否支持远程控制")
    private String controlSupported;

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
