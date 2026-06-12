package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisEnterprise;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS企业信息业务对象 gis_enterprise
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisEnterprise.class, reverseConvertGenerate = false)
public class GisEnterpriseBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 企业ID
     */
    @NotNull(message = "企业ID不能为空", groups = { EditGroup.class })
    private Long enterpriseId;

    /**
     * 所属组织/园区ID
     */
    @NotNull(message = "所属组织/园区不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long deptId;

    /**
     * 企业编号
     */
    @NotBlank(message = "企业编号不能为空", groups = { AddGroup.class, EditGroup.class })
    private String enterpriseCode;

    /**
     * 企业名称
     */
    @NotBlank(message = "企业名称不能为空", groups = { AddGroup.class, EditGroup.class })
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
    private String delFlag;

    /**
     * 备注
     */
    private String remark;

    /**
     * 查询参数
     */
    private Map<String, Object> params = new HashMap<>();

}
