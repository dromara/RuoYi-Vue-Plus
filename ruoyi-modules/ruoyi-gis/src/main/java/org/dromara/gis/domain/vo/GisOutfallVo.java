package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.gis.domain.GisOutfall;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 排口信息视图对象 gis_outfall。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisOutfall.class)
public class GisOutfallVo extends LayerBaseVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID。
     */
    @ExcelProperty(value = "排口ID")
    private Long outfallId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区ID（部门ID）")
    private Long deptId;

    /**
     * 所属园区名称。
     */
    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")
    @ExcelProperty(value = "所属园区名称")
    private String deptName;

    /**
     * 排口编号。
     */
    @ExcelProperty(value = "排口编号")
    private String outfallCode;

    /**
     * 排口名称。
     */
    @ExcelProperty(value = "排口名称")
    private String outfallName;

    /**
     * 所属企业ID。
     */
    @ExcelIgnore
    private Long enterpriseId;

    /**
     * 所属企业名称。
     */
    @ExcelProperty(value = "所属企业")
    private String enterpriseName;

    /**
     * 接入河道ID。
     */
    @ExcelIgnore
    private Long riverId;

    /**
     * 接入河道名称。
     */
    @ExcelProperty(value = "接入河道")
    private String riverName;

    /**
     * 所属企业对象。
     */
    @ExcelIgnore
    private GisEnterpriseVo enterprise;

    /**
     * 接入河道对象。
     */
    @ExcelIgnore
    private GisRiverVo river;

    /**
     * 排口类型。
     */
    @ExcelProperty(value = "排口类型")
    private String outfallType;

    /**
     * 排放类型。
     */
    @ExcelProperty(value = "排放类型")
    private String dischargeType;

    /**
     * 排放去向。
     */
    @ExcelProperty(value = "排放去向")
    private String dischargeDestination;

    /**
     * 河道桩号。
     */
    @ExcelProperty(value = "河道桩号")
    private String stakeNo;

    /**
     * 管径。
     */
    @ExcelProperty(value = "管径")
    private Double pipeDiameter;

    /**
     * 管底高程。
     */
    @ExcelProperty(value = "管底高程")
    private Double pipeBottomElevation;

    /**
     * 设计排放量。
     */
    @ExcelProperty(value = "设计排放量")
    private Double designDischarge;

    /**
     * 许可排放量。
     */
    @ExcelProperty(value = "许可排放量")
    private Double permittedDischarge;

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

    /**
     * 最新监测读数。
     */
    @ExcelIgnore
    private List<GisMonitorDataLatestVo> latestReadings;

    /**
     * 当前实时流量。
     */
    @ExcelIgnore
    private String currentRealtimeFlow;

    /**
     * 在线状态。
     */
    @ExcelIgnore
    private String onlineStatus;

    /**
     * 预警状态。
     */
    @ExcelIgnore
    private String warningStatus;

    /**
     * 历史排放总量。
     */
    @ExcelIgnore
    private Double historicalDischargeTotal;

    /**
     * 超标次数。
     */
    @ExcelIgnore
    private Long exceedCount;

    /**
     * 预警数量。
     */
    @ExcelIgnore
    private Long warningCount;

    /**
     * 未关闭预警数量。
     */
    @ExcelIgnore
    private Long openWarningCount;
}
