package org.dromara.gis.domain.taos;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.TableField;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.tdengine.annotation.NCharLength;
import org.dromara.common.tdengine.annotation.Tags;
import org.dromara.common.tdengine.core.BaseTaosModel;
import org.dromara.gis.domain.GisMonitorDataHistory;

import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * GIS历史监测数据TDengine实体。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis.gis_monitor_history")
public class GisMonitorDataHistoryTaos extends BaseTaosModel<GisMonitorDataHistoryTaos> {

    /** 历史数据ID。 */
    @TableId(value = "history_id")
    private Long historyId;

    /** 设备编号标签。 */
    @Tags(1)
    @NCharLength(64)
    @TableField(exist = false)
    private String deviceCode;

    /** 指标编码标签。 */
    @Tags(2)
    @NCharLength(64)
    @TableField(exist = false)
    private String metricCode;

    /** 采集时间。 */
    @TableField(exist = false)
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
     * 构造历史 Taos 实体。
     */
    public GisMonitorDataHistoryTaos() {
        super();
    }

    /**
     * 设置采集时间，同时同步通用模型时间戳。
     *
     * @param collectTime 采集时间
     */
    public void setCollectTime(LocalDateTime collectTime) {
        this.collectTime = collectTime;
        setTs(collectTime == null ? null : Timestamp.valueOf(collectTime));
    }

    /**
     * 根据 GIS 历史表固定契约生成超级表定义。
     *
     * @return TDengine 建表字段定义
     */
    @Override
    public String getCreateSql() {
        return "(collect_time timestamp, history_id bigint composite key, device_id bigint, "
            + "metric_value_num double, metric_value_raw varchar(128), metric_name varchar(128), "
            + "metric_unit varchar(32), data_status varchar(32), source_type varchar(32), "
            + "raw_data_id bigint, target_type varchar(32), target_id bigint, enterprise_id bigint, "
            + "dept_id bigint, remark varchar(500)) tags (device_code varchar(64), metric_code varchar(64))";
    }

    /**
     * 生成 GIS 历史表列或值 SQL。
     *
     * @param model Taos 历史实体
     * @param isColumn true 返回列，false 返回值
     * @return SQL 片段
     */
    @Override
    public String getValues(org.dromara.common.tdengine.core.BaseTaosModel<?> model, boolean isColumn) {
        GisMonitorDataHistoryTaos row = (GisMonitorDataHistoryTaos) model;
        String columns = "(collect_time, history_id, device_id, metric_value_num, metric_value_raw, "
            + "metric_name, metric_unit, data_status, source_type, raw_data_id, target_type, target_id, "
            + "enterprise_id, dept_id, remark)";
        String values = "(" + timestampValue(row) + ", "
            + numberValue(row.getHistoryId()) + ", "
            + numberValue(row.getDeviceId()) + ", "
            + numberValue(row.getMetricValueNum()) + ", "
            + sqlValue(row.getMetricValueRaw()) + ", "
            + sqlValue(row.getMetricName()) + ", "
            + sqlValue(row.getMetricUnit()) + ", "
            + sqlValue(row.getDataStatus()) + ", "
            + sqlValue(row.getSourceType()) + ", "
            + numberValue(row.getRawDataId()) + ", "
            + sqlValue(row.getTargetType()) + ", "
            + numberValue(row.getTargetId()) + ", "
            + numberValue(row.getEnterpriseId()) + ", "
            + numberValue(row.getDeptId()) + ", "
            + sqlValue(row.getRemark()) + ")";
        return isColumn ? columns : values;
    }

    /**
     * 生成 GIS 历史表标签列或值 SQL。
     *
     * @param model Taos 历史实体
     * @param isColumn true 返回列，false 返回值
     * @return SQL 片段
     */
    @Override
    public String getTags(org.dromara.common.tdengine.core.BaseTaosModel<?> model, boolean isColumn) {
        GisMonitorDataHistoryTaos row = (GisMonitorDataHistoryTaos) model;
        return isColumn ? "(device_code, metric_code)"
            : "(" + sqlValue(row.getDeviceCode()) + ", " + sqlValue(row.getMetricCode()) + ")";
    }

    /**
     * 将模型初始化，并保持公共基类字段和 GIS 采集时间同步。
     *
     * @param model Taos 历史实体
     */
    @Override
    public void init(org.dromara.common.tdengine.core.BaseTaosModel<?> model) {
        GisMonitorDataHistoryTaos row = (GisMonitorDataHistoryTaos) model;
        if (row.getTs() == null && row.getCollectTime() != null) {
            row.setTs(Timestamp.valueOf(row.getCollectTime()));
        }
        super.init(model);
        if (row.getCollectTime() == null && row.getTs() != null) {
            row.collectTime = row.getTs().toLocalDateTime();
        }
    }

    /** 将时间转换为 TDengine 毫秒值。 */
    private static String timestampValue(GisMonitorDataHistoryTaos row) {
        if (row.getTs() == null && row.getCollectTime() == null) {
            row.setCollectTime(LocalDateTime.now());
        }
        return Long.toString(row.getTs().getTime());
    }

    /** 将数值转换为 SQL 字面量。 */
    private static String numberValue(Number value) {
        return value == null ? "NULL" : value.toString();
    }

    /** 将字符串转换为安全 SQL 字面量。 */
    private static String sqlValue(String value) {
        return value == null ? "NULL" : "'" + value.replace("'", "''") + "'";
    }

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
