package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.apache.fesod.sheet.annotation.write.style.ColumnWidth;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.DeptExcelConverter;
import org.dromara.common.excel.convert.ExcelDictConvert;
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
public class GisOutfallVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 排口ID。
     */
    @ExcelIgnore
    private Long outfallId;

    /**
     * 所属园区ID（部门ID）。
     */
    @ExcelProperty(value = "所属园区", converter = DeptExcelConverter.class)
    private Long deptId;

    /**
     * 所属园区名称。
     */
    @Translation(type = TransConstant.DEPT_ID_TO_NAME, mapper = "deptId")
    @ExcelIgnore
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
     * 节点编号。
     */
    @ExcelProperty(value = "节点编号")
    private String outfallNodeCode;

    /**
     * 所属对象类型。
     * 导出时转换为字典标签（河道、公建、小区、企业）。
     */
    @ExcelProperty(value = "所属对象类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_outfall_target_type")
    private String targetType;

    /**
     * 所属对象ID。
     */
    @ExcelIgnore
    private Long targetId;

    /**
     * 所属对象名称。
     */
    @ExcelProperty(value = "所属对象")
    private String targetName;

    /**
     * 所属目标对象，按 targetType 返回对应 GIS 业务 VO。
     */
    @ExcelIgnore
    private Object target;

    /**
     * 排口类型。
     * 导出时转换为字典标签（雨水、污水等）。
     */
    @ExcelProperty(value = "排口类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_outfall_type")
    private String outfallType;

    /**
     * 排放类型。
     * 导出时转换为字典标签（连续、间歇等）。
     */
    @ExcelProperty(value = "排放类型", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_outfall_discharge_type")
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
    @ColumnWidth(15)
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
    @ColumnWidth(15)
    private Double longitude;

    /**
     * 纬度。
     */
    @ExcelProperty(value = "纬度")
    @ColumnWidth(15)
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
     * 导出时转换为字典标签（启用、禁用）。
     */
    @ExcelProperty(value = "状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_common_status")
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
