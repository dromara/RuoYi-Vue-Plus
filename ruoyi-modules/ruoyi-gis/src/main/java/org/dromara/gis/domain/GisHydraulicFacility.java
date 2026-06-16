package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * 河道水利设施对象 gis_hydraulic_facility。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_hydraulic_facility")
public class GisHydraulicFacility extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 水利设施ID。
     */
    @TableId(value = "facility_id")
    private Long facilityId;

    /**
     * 部门ID。
     */
    private Long deptId;

    /**
     * 设施编号。
     */
    private String facilityCode;

    /**
     * 设施名称。
     */
    private String facilityName;

    /**
     * 设施类型。
     */
    private String facilityType;

    /**
     * 所属河道ID。
     */
    private Long riverId;

    /**
     * 所属区域名称。
     */
    private String regionName;

    /**
     * 河道桩号。
     */
    private String stakeNo;

    /**
     * 位置描述。
     */
    private String address;

    /**
     * 经度。
     */
    private Double longitude;

    /**
     * 纬度。
     */
    private Double latitude;

    /**
     * 运维单位。
     */
    private String operationUnit;

    /**
     * 联系人。
     */
    private String contactPerson;

    /**
     * 联系电话。
     */
    private String contactPhone;

    /**
     * 是否支持远程控制。
     */
    private String controlSupported;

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
    @TableLogic
    private String delFlag;
}
