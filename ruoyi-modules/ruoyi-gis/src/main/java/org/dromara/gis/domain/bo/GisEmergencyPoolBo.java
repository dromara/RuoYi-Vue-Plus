package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisEmergencyPool;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS应急池业务对象 gis_emergency_pool
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisEmergencyPool.class, reverseConvertGenerate = false)
public class GisEmergencyPoolBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 应急池ID
     */
    @NotNull(message = "应急池ID不能为空", groups = { EditGroup.class })
    private Long poolId;

    /**
     * 所属组织/园区ID
     */
    @NotNull(message = "所属组织/园区不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long deptId;

    /**
     * 所属企业ID
     */
    private Long enterpriseId;

    /**
     * 应急池编号
     */
    @NotBlank(message = "应急池编号不能为空", groups = { AddGroup.class, EditGroup.class })
    private String poolCode;

    /**
     * 应急池名称
     */
    @NotBlank(message = "应急池名称不能为空", groups = { AddGroup.class, EditGroup.class })
    private String poolName;

    /**
     * 应急池类型
     */
    @NotBlank(message = "应急池类型不能为空", groups = { AddGroup.class, EditGroup.class })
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
