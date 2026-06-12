package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * GIS企业信息对象 gis_enterprise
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
     * 企业ID
     */
    @TableId(value = "enterprise_id")
    private Long enterpriseId;

    /**
     * 所属组织/园区ID
     */
    private Long deptId;

    /**
     * 企业编号
     */
    private String enterpriseCode;

    /**
     * 企业名称
     */
    private String enterpriseName;

    /**
     * 统一社会信用代码
     */
    private String creditCode;

    /**
     * 所属行业
     */
    private String industry;

    /**
     * 所属区域
     */
    private String regionName;

    /**
     * 企业地址
     */
    private String address;

    /**
     * 法定代表人
     */
    private String legalPerson;

    /**
     * 联系人
     */
    private String contactPerson;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 排水许可编号
     */
    private String drainageLicenseNo;

    /**
     * 排水许可有效期开始
     */
    private LocalDate licenseValidFrom;

    /**
     * 排水许可有效期结束
     */
    private LocalDate licenseValidTo;

    /**
     * 中心点经度
     */
    private BigDecimal longitude;

    /**
     * 中心点纬度
     */
    private BigDecimal latitude;

    /**
     * 坐标系
     */
    private String coordinateSystem;

    /**
     * 企业边界GeoJSON
     */
    private String boundaryJson;

    /**
     * 经营范围
     */
    private String businessScope;

    /**
     * 建设时间
     */
    private LocalDate buildTime;

    /**
     * 运维单位
     */
    private String operationUnit;

    /**
     * 状态
     */
    private String status;

    /**
     * 删除标志
     */
    @TableLogic
    private String delFlag;

    /**
     * 备注
     */
    private String remark;

}
