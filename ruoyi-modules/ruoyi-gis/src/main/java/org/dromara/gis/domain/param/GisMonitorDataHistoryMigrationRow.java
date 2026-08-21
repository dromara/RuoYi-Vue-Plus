package org.dromara.gis.domain.param;

import lombok.Data;
import org.dromara.gis.domain.GisMonitorDataHistory;

import java.time.LocalDateTime;

/**
 * GIS历史监测数据迁移源数据行。
 *
 * @author Liu Hao
 */
@Data
public class GisMonitorDataHistoryMigrationRow {

    /** 历史数据ID。 */
    private Long historyId;

    /** 设备ID。 */
    private Long deviceId;

    /** 设备编号。 */
    private String deviceCode;

    /** 所属园区ID。 */
    private Long deptId;

    /** 所属企业ID。 */
    private Long enterpriseId;

    /** 绑定对象类型。 */
    private String targetType;

    /** 绑定对象ID。 */
    private Long targetId;

    /** 指标编码。 */
    private String metricCode;

    /** 指标名称。 */
    private String metricName;

    /** 指标值。 */
    private String metricValue;

    /** 指标单位。 */
    private String metricUnit;

    /** 采集时间。 */
    private LocalDateTime collectTime;

    /** 数据状态。 */
    private String dataStatus;

    /** 数据来源。 */
    private String sourceType;

    /** 原始数据ID。 */
    private Long rawDataId;

    /** 备注。 */
    private String remark;

    /**
     * 转换为现有MySQL历史数据实体，供统一TDengine转换逻辑使用。
     *
     * @return MySQL历史数据实体
     */
    public GisMonitorDataHistory toHistory() {
        GisMonitorDataHistory history = new GisMonitorDataHistory();
        history.setHistoryId(historyId);
        history.setDeviceId(deviceId);
        history.setDeptId(deptId);
        history.setEnterpriseId(enterpriseId);
        history.setTargetType(targetType);
        history.setTargetId(targetId);
        history.setMetricCode(metricCode);
        history.setMetricName(metricName);
        history.setMetricValue(metricValue);
        history.setMetricUnit(metricUnit);
        history.setCollectTime(collectTime);
        history.setDataStatus(dataStatus);
        history.setSourceType(sourceType);
        history.setRawDataId(rawDataId);
        history.setRemark(remark);
        return history;
    }
}
