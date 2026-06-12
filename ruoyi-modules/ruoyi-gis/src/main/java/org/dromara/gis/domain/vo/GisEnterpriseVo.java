package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnoreUnannotated;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.gis.domain.GisEnterprise;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

/**
 * GIS企业信息视图对象 gis_enterprise
 *
 * @author Liu Hao
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = GisEnterprise.class)
public class GisEnterpriseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 企业ID
     */
    @ExcelProperty(value = "企业ID")
    private Long enterpriseId;

    /**
     * 所属组织/园区ID
     */
    @ExcelProperty(value = "所属组织/园区ID")
    private Long deptId;

    /**
     * 企业编号
     */
    @ExcelProperty(value = "企业编号")
    private String enterpriseCode;

    /**
     * 企业名称
     */
    @ExcelProperty(value = "企业名称")
    private String enterpriseName;

    /**
     * 统一社会信用代码
     */
    @ExcelProperty(value = "统一社会信用代码")
    private String creditCode;

    /**
     * 所属行业
     */
    @ExcelProperty(value = "所属行业")
    private String industry;

    /**
     * 所属区域
     */
    @ExcelProperty(value = "所属区域")
    private String regionName;

    /**
     * 企业地址
     */
    @ExcelProperty(value = "企业地址")
    private String address;

    /**
     * 法定代表人
     */
    @ExcelProperty(value = "法定代表人")
    private String legalPerson;

    /**
     * 联系人
     */
    @ExcelProperty(value = "联系人")
    private String contactPerson;

    /**
     * 联系电话
     */
    @ExcelProperty(value = "联系电话")
    private String contactPhone;

    /**
     * 邮箱
     */
    @ExcelProperty(value = "邮箱")
    private String email;

    /**
     * 排水许可编号
     */
    @ExcelProperty(value = "排水许可编号")
    private String drainageLicenseNo;

    /**
     * 排水许可有效期开始
     */
    @ExcelProperty(value = "排水许可有效期开始")
    private LocalDate licenseValidFrom;

    /**
     * 排水许可有效期结束
     */
    @ExcelProperty(value = "排水许可有效期结束")
    private LocalDate licenseValidTo;

    /**
     * 中心点经度
     */
    @ExcelProperty(value = "中心点经度")
    private BigDecimal longitude;

    /**
     * 中心点纬度
     */
    @ExcelProperty(value = "中心点纬度")
    private BigDecimal latitude;

    /**
     * 坐标系
     */
    @ExcelProperty(value = "坐标系")
    private String coordinateSystem;

    /**
     * 企业边界GeoJSON
     */
    private String boundaryJson;

    /**
     * 经营范围
     */
    @ExcelProperty(value = "经营范围")
    private String businessScope;

    /**
     * 建设时间
     */
    @ExcelProperty(value = "建设时间")
    private LocalDate buildTime;

    /**
     * 运维单位
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 状态
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 创建部门
     */
    private Long createDept;

    /**
     * 创建者
     */
    private Long createBy;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新者
     */
    private Long updateBy;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 备注
     */
    @ExcelProperty(value = "备注")
    private String remark;

}
