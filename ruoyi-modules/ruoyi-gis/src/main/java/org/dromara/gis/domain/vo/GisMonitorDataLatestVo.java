package org.dromara.gis.domain.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMonitorDataLatest;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS最新监测数据视图对象 gis_monitor_data_latest。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMonitorDataLatest.class)
public class GisMonitorDataLatestVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 最新数据ID。 */
    private Long latestId;
    /** 设备ID。 */
    private Long deviceId;
    /** 监测设备精简对象。 */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private GisMonitorDeviceBriefVo device;
    /** 所属园区ID。 */
    private Long deptId;
    /** 所属企业ID。 */
    private Long enterpriseId;
    /** 所属企业对象。 */
    private GisEnterpriseVo enterprise;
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
}
