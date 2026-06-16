package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisEmergencyPool;

import java.io.Serial;
import java.io.Serializable;

/**
 * 应急池信息视图对象 gis_emergency_pool。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisEmergencyPool.class)
public class GisEmergencyPoolVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 应急池ID。
     */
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
}
