package org.dromara.gis.domain.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.apache.fesod.sheet.annotation.ExcelIgnore;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.dromara.common.excel.annotation.ExcelDictFormat;
import org.dromara.common.excel.convert.ExcelDictConvert;
import org.dromara.gis.domain.GisMonitorDataHistory;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS历史监测数据视图对象 gis_monitor_data_history。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMonitorDataHistory.class)
public class GisMonitorDataHistoryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 历史数据ID。
     */
    @ExcelIgnore
    private Long historyId;

    /**
     * 设备ID。
     */
    @ExcelIgnore
    private Long deviceId;

    /**
     * 设备编码（导出平铺字段，由设备对象回填）。
     */
    @ExcelProperty(value = "设备编码")
    private String deviceCode;

    /**
     * 设备名称（导出平铺字段，由设备对象回填）。
     */
    @ExcelProperty(value = "设备名称")
    private String deviceName;

    /**
     * 监测设备精简对象。
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @ExcelIgnore
    private GisMonitorDeviceBriefVo device;

    /**
     * 所属园区ID。
     */
    @ExcelIgnore
    private Long deptId;

    /**
     * 所属企业ID。
     */
    @ExcelIgnore
    private Long enterpriseId;

    /**
     * 排水户名称（导出平铺字段，由所属企业对象回填）。
     */
    @ExcelProperty(value = "排水户名称")
    private String enterpriseName;

    /**
     * 所属企业对象。
     */
    @ExcelIgnore
    private GisEnterpriseVo enterprise;

    /**
     * 绑定对象类型。
     * 导出时转换为字典标签（河道、公建、小区、企业）。
     */
    @ExcelProperty(value = "绑定对象", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_device_bind_target_type")
    private String targetType;

    /**
     * 绑定对象ID。
     */
    @ExcelIgnore
    private Long targetId;

    /**
     * 绑定对象编码。
     */
    @ExcelIgnore
    private String targetCode;

    /**
     * 绑定对象名称。
     */
    @ExcelIgnore
    private String targetName;

    /**
     * 指标编码。
     */
    @ExcelProperty(value = "指标编码")
    private String metricCode;

    /**
     * 指标名称。
     */
    @ExcelProperty(value = "指标名称")
    private String metricName;

    /**
     * 指标值。
     */
    @ExcelProperty(value = "指标值")
    private String metricValue;

    /**
     * 指标单位。
     */
    @ExcelProperty(value = "单位")
    private String metricUnit;

    /**
     * 阈值核查的二级阈值 T2。
     *
     * <p>非表字段：历史数据落在 TDengine，阈值落在主库 {@code gis_water_quality_threshold}，
     * 只能按「设备ID + 指标编码」对齐，由 Service 批量回填。该设备该指标不存在阈值（或未产出 T2）时为 {@code null}，
     * 调用方据此区分「没有阈值」与「阈值为 0」。导出不包含该列。</p>
     */
    @ExcelIgnore
    private Double t2;

    /**
     * 采集时间。
     */
    @ExcelProperty(value = "采集时间")
    private LocalDateTime collectTime;

    /**
     * 数据状态。
     * 导出时转换为字典标签（正常、超标）。
     */
    @ExcelProperty(value = "数据状态", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_monitor_data_status")
    private String dataStatus;

    /**
     * 数据来源。
     * 导出时转换为字典标签（手工、模拟、设备上报）。
     */
    @ExcelProperty(value = "数据来源", converter = ExcelDictConvert.class)
    @ExcelDictFormat(dictType = "gis_monitor_data_source_type")
    private String sourceType;

    /**
     * 原始数据ID。
     */
    @ExcelIgnore
    private Long rawDataId;

    /**
     * 备注。
     */
    @ExcelIgnore
    private String remark;
}
