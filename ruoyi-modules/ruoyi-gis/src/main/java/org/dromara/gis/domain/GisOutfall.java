package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * 排口信息对象 gis_outfall。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_outfall")
public class GisOutfall extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID。
     */
    @TableId(value = "outfall_id")
    private Long outfallId;

    /**
     * 所属园区ID（部门ID）。
     */
    private Long deptId;

    /**
     * 排口编号。
     */
    private String outfallCode;

    /**
     * 排口名称。
     */
    private String outfallName;

    /**
     * 节点编号。
     */
    private String outfallNodeCode;

    /**
     * 所属对象类型。
     */
    private String targetType;

    /**
     * 所属对象ID。
     */
    private Long targetId;

    /**
     * 排口类型。
     */
    private String outfallType;

    /**
     * 排放类型。
     */
    private String dischargeType;

    /**
     * 排放去向。
     */
    private String dischargeDestination;

    /**
     * 河道桩号。
     */
    private String stakeNo;

    /**
     * 管径。
     */
    private Double pipeDiameter;

    /**
     * 管底高程。
     */
    private Double pipeBottomElevation;

    /**
     * 设计排放量。
     */
    private Double designDischarge;

    /**
     * 许可排放量。
     */
    private Double permittedDischarge;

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
    // @TableLogic
    private String delFlag;
}
