package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisHydraulicFacility;

import java.io.Serial;
import java.io.Serializable;

/**
 * 河道水利设施视图对象 gis_hydraulic_facility。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisHydraulicFacility.class)
public class GisHydraulicFacilityVo extends LayerBaseVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 水利设施ID。
     */
    @ExcelProperty(value = "水利设施ID")
    private Long facilityId;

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
     * 设施编号。
     */
    @ExcelProperty(value = "设施编号")
    private String facilityCode;

    /**
     * 设施名称。
     */
    @ExcelProperty(value = "设施名称")
    private String facilityName;

    /**
     * 设施类型。
     */
    @ExcelProperty(value = "设施类型")
    private String facilityType;

    /**
     * 所属河道ID。
     */
    @ExcelIgnore
    private Long riverId;

    /**
     * 所属河道名称。
     */
    @ExcelProperty(value = "所属河道")
    private String riverName;

    /**
     * 所属河道对象。
     */
    @ExcelIgnore
    private GisRiverVo river;

    /**
     * 所属河道精简对象（详情接口收口响应）。
     */
    @ExcelIgnore
    private GisRiverBriefVo riverBrief;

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
     */
    @ExcelProperty(value = "是否支持远程控制")
    private String controlSupported;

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
