package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDate;

/**
 * 排水户基础信息对象 gis_enterprise。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_enterprise")
public class GisEnterprise extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排水户ID。
     */
    @TableId(value = "enterprise_id")
    private Long enterpriseId;

    /**
     * 所属园区ID（部门ID）。
     */
    private Long deptId;

    /**
     * 排水户编号。
     */
    private String enterpriseCode;

    /**
     * 排水户名称。
     */
    private String enterpriseName;

    /**
     * 排水户类型。
     * 枚举值：COMPANY=公司，RESIDENTIAL=小区，PUBLIC=公建。
     */
    private String enterpriseType;

    /**
     * 排水户等级。
     * 枚举值：NORMAL=一般，KEY=重点。
     */
    private String drainageUserLevel;

    /**
     * 统一社会信用代码。
     */
    private String creditCode;

    /**
     * 所属行业。
     */
    private String industry;

    /**
     * 排水户地址。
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
     * 排水户边界JSON。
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
     * 删除标志。
     */
    // @TableLogic
    private String delFlag;
}
