package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.gis.domain.GisWaterQualityThreshold;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 水质自适应阈值视图对象 gis_water_quality_threshold。
 *
 * <p>用于阈值核查页：运维可直接看到某设备某指标当前生效的阈值及其计算依据。</p>
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWaterQualityThreshold.class)
public class GisWaterQualityThresholdVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 阈值ID。 */
    @ExcelIgnore
    private Long thresholdId;
    /** 设备ID。 */
    @ExcelIgnore
    private Long deviceId;
    /** 设备编码。 */
    @ExcelProperty(value = "设备编码")
    private String deviceCode;
    /** 设备名称（非表字段，由 Service 批量回填）。 */
    @ExcelProperty(value = "设备名称")
    private String deviceName;
    /** 指标编码。 */
    @ExcelProperty(value = "指标编码")
    private String metricCode;
    /** 指标名称（非表字段，由 Service 批量回填）。 */
    @ExcelProperty(value = "指标名称")
    private String metricName;
    /** 派生状态。 */
    @ExcelProperty(value = "派生状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_water_quality_threshold_status")
    private String calcStatus;
    /** 计算方式编码（自动/手动）。 */
    private String calcMode;
    /** 计算方式说明（非表字段，由 Service 回填）。 */
    @ExcelProperty(value = "计算方式")
    private String calcModeInfo;
    /** 本次计算时刻。 */
    @ExcelProperty(value = "计算时刻")
    private LocalDateTime calcTime;
    /** 下次重算时刻。 */
    @ExcelProperty(value = "下次重算时刻")
    private LocalDateTime nextCalcTime;
    /** 取样窗口开始时刻。 */
    @ExcelProperty(value = "取样窗口开始")
    private LocalDateTime windowStart;
    /** 取样窗口结束时刻。 */
    @ExcelProperty(value = "取样窗口结束")
    private LocalDateTime windowEnd;
    /** 进入统计的有效样本数。 */
    @ExcelProperty(value = "有效样本数")
    private Integer sampleCount;
    /** 85% 众数区间下界 L_mode。 */
    @ExcelProperty(value = "众数区间下界 L_mode")
    private Double lowerMode;
    /** 85% 众数区间上界 U_mode。 */
    @ExcelProperty(value = "众数区间上界 U_mode")
    private Double upperMode;
    /** 容差 ε。 */
    @ExcelProperty(value = "容差 epsilon")
    private Double epsilon;
    /** 日常上界 U_normal。 */
    @ExcelProperty(value = "日常上界 U_normal")
    private Double upperNormal;
    /** 异常上界 U_abnormal。 */
    @ExcelProperty(value = "异常上界 U_abnormal")
    private Double upperAbnormal;
    /** 阈值样本中位数。 */
    @ExcelProperty(value = "中位数")
    private Double medianValue;
    /** 阈值样本中位数绝对偏差。 */
    @ExcelProperty(value = "中位数绝对偏差 MAD")
    private Double madValue;
    /** 由 MAD 换算的标准差 σ。 */
    @ExcelProperty(value = "标准差 sigma")
    private Double sigmaValue;
    /** 阈值样本 P95。 */
    @ExcelProperty(value = "P95，仅电导率")
    private Double p95Value;
    /** 二级阈值 T2。 */
    @ExcelProperty(value = "二级阈值 T2")
    private Double t2;
    /** 备注。 */
    @ExcelProperty(value = "备注")
    private String remark;
}
