package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.excel.annotation.ExcelDynamicOptions;
import org.dromara.common.excel.core.DeptExcelOptions;
import org.dromara.gis.domain.GisEnterprise;
import org.dromara.common.excel.convert.DeptExcelConverter;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 企业基础信息业务对象 gis_enterprise。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisEnterprise.class, reverseConvertGenerate = false)
public class GisEnterpriseBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 企业ID。
     */
    @ExcelIgnore
    @NotNull(message = "企业ID不能为空", groups = {EditGroup.class})
    private Long enterpriseId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区", converter = DeptExcelConverter.class)
    @ExcelDynamicOptions(providerClass = DeptExcelOptions.class)
    private Long deptId;

    /**
     * 企业编号。
     */
    @ExcelProperty(value = "企业编号")
    private String enterpriseCode;

    /**
     * 企业名称。
     */
    @ExcelProperty(value = "企业名称")
    @NotBlank(message = "企业名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String enterpriseName;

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
     * 企业地址。
     */
    @ExcelProperty(value = "企业地址")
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
     * 企业边界JSON。
     */
    @ExcelProperty(value = "企业边界JSON")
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
