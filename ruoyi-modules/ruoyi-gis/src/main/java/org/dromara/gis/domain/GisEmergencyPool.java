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
 * GIS应急池对象 gis_emergency_pool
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
     * 应急池ID
     */
    @TableId(value = "pool_id")
    private Long poolId;

    /**
     * 所属组织/园区ID
     */
    private Long deptId;

    /**
     * 所属企业ID
     */
    private Long enterpriseId;

    /**
     * 应急池编号
     */
    private String poolCode;

    /**
     * 应急池名称
     */
    private String poolName;

    /**
     * 应急池类型
     */
    private String poolType;

    /**
     * 位置描述
     */
    private String locationDesc;

    /**
     * 经度
     */
    private BigDecimal longitude;

    /**
     * 纬度
     */
    private BigDecimal latitude;

    /**
     * 坐标系
     */
    private String coordinateSystem;

    /**
     * 总容量
     */
    private BigDecimal totalCapacity;

    /**
     * 可用容量
     */
    private BigDecimal availableCapacity;

    /**
     * 当前液位
     */
    private BigDecimal currentLevel;

    /**
     * 可用状态
     */
    private String availableStatus;

    /**
     * 建设时间
     */
    private LocalDate buildTime;

    /**
     * 运维单位
     */
    private String operationUnit;

    /**
     * 联系人
     */
    private String contactPerson;

    /**
     * 联系电话
     */
    private String contactPhone;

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
