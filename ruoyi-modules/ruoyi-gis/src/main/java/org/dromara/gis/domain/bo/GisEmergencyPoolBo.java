package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisEmergencyPool;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 应急池信息业务对象 gis_emergency_pool。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisEmergencyPool.class, reverseConvertGenerate = false)
public class GisEmergencyPoolBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 应急池ID。
     */
    @ExcelProperty(value = "应急池ID")
    @NotNull(message = "应急池ID不能为空", groups = {EditGroup.class})
    private Long poolId;

    /**
     * 部门ID。
     */
    @ExcelProperty(value = "部门ID")
    private Long deptId;

    /**
     * 应急池编号。
     */
    @ExcelProperty(value = "应急池编号")
    @NotBlank(message = "应急池编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String poolCode;

    /**
     * 应急池名称。
     */
    @ExcelProperty(value = "应急池名称")
    @NotBlank(message = "应急池名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String poolName;

    /**
     * 应急池归属类型。
     */
    @ExcelProperty(value = "应急池归属类型")
    private String poolOwnerType;

    /**
     * 所属企业ID。
     */
    @ExcelProperty(value = "所属企业ID")
    private Long enterpriseId;

    /**
     * 所属企业ID列表。
     */
    private List<Long> enterpriseIds;

    /**
     * 所属区域名称。
     */
    @ExcelProperty(value = "所属区域名称")
    private String regionName;

    /**
     * 位置描述。
     */
    @ExcelProperty(value = "位置描述")
    private String address;

    /**
     * 经度。
     */
    @ExcelProperty(value = "经度")
    private Double longitude;

    /**
     * 纬度。
     */
    @ExcelProperty(value = "纬度")
    private Double latitude;

    /**
     * 总容量。
     */
    @ExcelProperty(value = "总容量")
    private Double totalCapacity;

    /**
     * 可用容量。
     */
    @ExcelProperty(value = "可用容量")
    private Double availableCapacity;

    /**
     * 当前液位。
     */
    @ExcelProperty(value = "当前液位")
    private Double currentLevel;

    /**
     * 可用状态。
     */
    @ExcelProperty(value = "可用状态")
    private String availableStatus;

    /**
     * 运维单位。
     */
    @ExcelProperty(value = "运维单位")
    private String operationUnit;

    /**
     * 联系人。
     */
    @ExcelProperty(value = "联系人")
    private String contactPerson;

    /**
     * 联系电话。
     */
    @ExcelProperty(value = "联系电话")
    private String contactPhone;

    /**
     * 状态。
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 备注。
     */
    @ExcelProperty(value = "备注")
    private String remark;
}
