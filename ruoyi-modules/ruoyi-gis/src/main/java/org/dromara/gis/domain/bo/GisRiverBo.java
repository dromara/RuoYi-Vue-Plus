package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisRiver;

import java.io.Serial;
import java.io.Serializable;

/**
 * 河道基础信息业务对象 gis_river。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisRiver.class, reverseConvertGenerate = false)
public class GisRiverBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 河道ID。
     */
    @NotNull(message = "河道ID不能为空", groups = {EditGroup.class})
    private Long riverId;

    /**
     * 部门ID。
     */
    private Long deptId;

    /**
     * 河道编号。
     */
    @NotBlank(message = "河道编号不能为空", groups = {AddGroup.class, EditGroup.class})
    private String riverCode;

    /**
     * 河道名称。
     */
    @NotBlank(message = "河道名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String riverName;

    /**
     * 所属区域名称。
     */
    private String regionName;

    /**
     * 河道等级。
     */
    private String riverLevel;

    /**
     * 起点描述。
     */
    private String startLocation;

    /**
     * 终点描述。
     */
    private String endLocation;

    /**
     * 河道长度。
     */
    private Double length;

    /**
     * 河道中心线JSON。
     */
    private String centerlineJson;

    /**
     * 流域面积。
     */
    private Double basinArea;

    /**
     * 管理单位。
     */
    private String managementUnit;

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
