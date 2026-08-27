package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.DeptExcelConverter;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisEnterprise;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 排水户基础信息视图对象 gis_enterprise。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisEnterprise.class)
public class GisEnterpriseVo extends LayerBaseVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排水户ID。
     */
    @ExcelIgnore
    private Long enterpriseId;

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
     * 排水户编号。
     */
    @ExcelProperty(value = "排水户编号")
    private String enterpriseCode;

    /**
     * 排水户名称。
     */
    @ExcelProperty(value = "排水户名称")
    private String enterpriseName;

    /**
     * 排水户类型。
     */
    @ExcelProperty(value = "排水户类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_enterprise_type")
    private String enterpriseType;

    /**
     * 排水户等级。
     */
    @ExcelProperty(value = "排水户等级", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_drainage_user_level")
    private String drainageUserLevel;

    /**
     * 统一社会信用代码。
     */
    @ExcelProperty(value = "统一社会信用代码")
    private String creditCode;

    /**
     * 所属行业。
     */
    @ExcelProperty(value = "所属行业")
    private String industry;

    /**
     * 排水户地址。
     */
    @ExcelProperty(value = "排水户地址")
    private String address;

    /**
     * 法定代表人。
     */
    @ExcelProperty(value = "法定代表人")
    private String legalPerson;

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
     * 邮箱。
     */
    @ExcelProperty(value = "邮箱")
    private String email;

    /**
     * 排水许可编号。
     */
    @ExcelProperty(value = "排水许可编号")
    private String drainagePermitNo;

    /**
     * 排水许可开始日期。
     */
    @ExcelProperty(value = "排水许可开始日期")
    private LocalDate drainagePermitStartDate;

    /**
     * 排水许可结束日期。
     */
    @ExcelProperty(value = "排水许可结束日期")
    private LocalDate drainagePermitEndDate;

    /**
     * 排水户边界JSON。
     */
    @ExcelProperty(value = "排水户边界JSON")
    private String boundaryJson;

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
     * 坐标系。
     */
    @ExcelProperty(value = "坐标系")
    private String coordinateSystem;

    /**
     * 经营范围。
     */
    @ExcelProperty(value = "经营范围")
    private String businessScope;

    /**
     * 运维单位。
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 状态。
     * 导出时转换为字典标签（启用、禁用）。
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
     * 排口数量。
     */
    @ExcelIgnore
    private Long outfallCount;

    /**
     * 应急池数量。
     */
    @ExcelIgnore
    private Long emergencyPoolCount;

    /**
     * 创建部门。
     */
    @ExcelProperty(value = "创建部门")
    private Long createDept;

    /**
     * 创建者。
     */
    @ExcelProperty(value = "创建者")
    private Long createBy;

    /**
     * 创建时间。
     */
    @ExcelProperty(value = "创建时间")
    private LocalDateTime createTime;

    /**
     * 更新者。
     */
    @ExcelProperty(value = "更新者")
    private Long updateBy;

    /**
     * 更新时间。
     */
    @ExcelProperty(value = "更新时间")
    private LocalDateTime updateTime;


}
