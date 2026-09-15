package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMonitorDataHistory;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS历史监测数据业务对象 gis_monitor_data_history。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMonitorDataHistory.class, reverseConvertGenerate = false)
public class GisMonitorDataHistoryBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 历史数据ID。 */
    private Long historyId;
    /** 设备ID。 */
    private Long deviceId;
    /** 设备类型，对应 gis_monitor_device.device_type 中以英文逗号分隔的取值之一。 */
    private String deviceType;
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
    /** 请求参数。 */
    private Map<String, Object> params = new HashMap<>();
}
