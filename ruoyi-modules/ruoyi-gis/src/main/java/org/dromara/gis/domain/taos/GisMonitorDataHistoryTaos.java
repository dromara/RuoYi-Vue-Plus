package org.dromara.gis.domain.taos;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import org.dromara.gis.domain.GisMonitorDataHistory;

import java.time.LocalDateTime;

/**
 * GIS历史监测数据TDengine实体。
 *
 * @author Liu Hao
 */
@Data
@TableName("gis.gis_monitor_history")
public class GisMonitorDataHistoryTaos {

    /** 历史数据ID。 */
    @TableId(value = "history_id")
    private Long historyId;

    /** 设备编号标签。 */
    @TableField(exist = false)
    private String deviceCode;

    /** 指标编码标签。 */
    @TableField(exist = false)
    private String metricCode;

    /** TDengine子表名称。 */
    @TableField(exist = false)
    private String tableName;

    /** 采集时间。 */
    private LocalDateTime collectTime;

    /** 设备ID。 */
    private Long deviceId;

    /** 可聚合的数值型指标值。 */
    private Double metricValueNum;

    /** 原始指标值。 */
    private String metricValueRaw;

    /** 指标名称。 */
    private String metricName;

    /** 指标单位。 */
    private String metricUnit;

    /** 数据状态。 */
    private String dataStatus;

    /** 数据来源。 */
    private String sourceType;

    /** 原始数据ID。 */
    private Long rawDataId;

    /** 绑定对象类型。 */
    private String targetType;

    /** 绑定对象ID。 */
    private Long targetId;

    /** 所属企业ID。 */
    private Long enterpriseId;

    /** 所属园区ID。 */
    private Long deptId;

    /** 备注。 */
    private String remark;

    /**
     * 将MySQL历史数据对象转换为TDengine实体。
     *
     * @param history 历史数据对象
     * @param deviceCode 设备编号
     * @return TDengine历史数据实体
     */
    public static GisMonitorDataHistoryTaos from(GisMonitorDataHistory history, String deviceCode) {
        GisMonitorDataHistoryTaos row = new GisMonitorDataHistoryTaos();
        row.setHistoryId(history.getHistoryId());
        row.setDeviceCode(deviceCode);
        row.setMetricCode(history.getMetricCode());
        row.setTableName(GisMonitorDataHistoryTaosTable.childTable(deviceCode, history.getMetricCode()));
        row.setCollectTime(history.getCollectTime());
        row.setDeviceId(history.getDeviceId());
        row.setMetricValueNum(numericValue(history.getMetricValue()));
        row.setMetricValueRaw(history.getMetricValue());
        row.setMetricName(history.getMetricName());
        row.setMetricUnit(history.getMetricUnit());
        row.setDataStatus(history.getDataStatus());
        row.setSourceType(history.getSourceType());
        row.setRawDataId(history.getRawDataId());
        row.setTargetType(history.getTargetType());
        row.setTargetId(history.getTargetId());
        row.setEnterpriseId(history.getEnterpriseId());
        row.setDeptId(history.getDeptId());
        row.setRemark(history.getRemark());
        return row;
    }

    /**
     * 将原始指标值转换为可聚合数值。
     *
     * @param value 原始指标值
     * @return 可聚合数值，无法转换时返回空
     */
    private static Double numericValue(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
