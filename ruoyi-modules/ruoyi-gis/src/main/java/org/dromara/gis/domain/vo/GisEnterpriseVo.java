package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisEnterprise;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 企业基础信息视图对象 gis_enterprise。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisEnterprise.class)
public class GisEnterpriseVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 企业ID。
     */
    private Long enterpriseId;

    /**
     * 部门ID。
     */
    private Long deptId;

    /**
     * 企业编号。
     */
    private String enterpriseCode;

    /**
     * 企业名称。
     */
    private String enterpriseName;

    /**
     * 统一社会信用代码。
     */
    private String creditCode;

    /**
     * 所属行业。
     */
    private String industry;

    /**
     * 所属区域名称。
     */
    private String regionName;

    /**
     * 企业地址。
     */
    private String address;

    /**
     * 法定代表人。
     */
    private String legalPerson;

    /**
     * 联系人。
     */
    private String contactPerson;

    /**
     * 联系电话。
     */
    private String contactPhone;

    /**
     * 邮箱。
     */
    private String email;

    /**
     * 排水许可编号。
     */
    private String drainagePermitNo;

    /**
     * 排水许可开始日期。
     */
    private LocalDate drainagePermitStartDate;

    /**
     * 排水许可结束日期。
     */
    private LocalDate drainagePermitEndDate;

    /**
     * 企业边界JSON。
     */
    private String boundaryJson;

    /**
     * 经度。
     */
    private Double longitude;

    /**
     * 纬度。
     */
    private Double latitude;

    /**
     * 坐标系。
     */
    private String coordinateSystem;

    /**
     * 经营范围。
     */
    private String businessScope;

    /**
     * 运维单位。
     */
    private String operationUnit;

    /**
     * 状态。
     */
    private String status;

    /**
     * 备注。
     */
    private String remark;

    /**
     * 创建部门。
     */
    private Long createDept;

    /**
     * 创建者。
     */
    private Long createBy;

    /**
     * 创建时间。
     */
    private LocalDateTime createTime;

    /**
     * 更新者。
     */
    private Long updateBy;

    /**
     * 更新时间。
     */
    private LocalDateTime updateTime;
}
