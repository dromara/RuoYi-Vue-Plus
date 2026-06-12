package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisEnterpriseOutfall;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS企业排口业务对象 gis_enterprise_outfall
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisEnterpriseOutfall.class, reverseConvertGenerate = false)
public class GisEnterpriseOutfallBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID
     */
    @NotNull(message = "排口ID不能为空", groups = { EditGroup.class })
    private Long outfallId;

    /**
     * 所属组织/园区ID
     */
    @NotNull(message = "所属组织/园区不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long deptId;

    /**
     * 所属企业ID
     */
    @NotNull(message = "所属企业不能为空", groups = { AddGroup.class, EditGroup.class })
    private Long enterpriseId;

    /**
     * 排口编号
     */
    @NotBlank(message = "排口编号不能为空", groups = { AddGroup.class, EditGroup.class })
    private String outfallCode;

    /**
     * 排口名称
     */
    @NotBlank(message = "排口名称不能为空", groups = { AddGroup.class, EditGroup.class })
    private String outfallName;

    /**
     * 排口类型
     */
    @NotBlank(message = "排口类型不能为空", groups = { AddGroup.class, EditGroup.class })
    private String outfallType;

    /**
     * 排放类型
     */
    private String dischargeType;

    /**
     * 排放去向
     */
    private String dischargeDirection;

    /**
     * 接入河道ID
     */
    private Long riverId;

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
     * 管径
     */
    private BigDecimal pipeDiameter;

    /**
     * 管底高程
     */
    private BigDecimal pipeBottomElevation;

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
