package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisOutfall;

import java.io.Serial;
import java.io.Serializable;

/**
 * 排口信息视图对象 gis_outfall。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisOutfall.class)
public class GisOutfallVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID。
     */
    private Long outfallId;

    /**
     * 部门ID。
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
     * 所属企业ID。
     */
    private Long enterpriseId;

    /**
     * 接入河道ID。
     */
    private Long riverId;

    /**
     * 所属区域名称。
     */
    private String regionName;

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
}
