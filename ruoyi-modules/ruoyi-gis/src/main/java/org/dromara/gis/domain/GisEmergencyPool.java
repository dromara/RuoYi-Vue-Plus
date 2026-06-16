package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * 应急池信息对象 gis_emergency_pool。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_emergency_pool")
public class GisEmergencyPool extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 应急池ID。
     */
    @TableId(value = "pool_id")
    private Long poolId;

    /**
     * 部门ID。
     */
    private Long deptId;

    /**
     * 应急池编号。
     */
    private String poolCode;

    /**
     * 应急池名称。
     */
    private String poolName;

    /**
     * 应急池归属类型。
     */
    private String poolOwnerType;

    /**
     * 所属企业ID。
     */
    private Long enterpriseId;

    /**
     * 所属区域名称。
     */
    private String regionName;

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
     * 总容量。
     */
    private Double totalCapacity;

    /**
     * 可用容量。
     */
    private Double availableCapacity;

    /**
     * 当前液位。
     */
    private Double currentLevel;

    /**
     * 可用状态。
     */
    private String availableStatus;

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
