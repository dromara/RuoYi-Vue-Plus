package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisWarningRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS预警记录视图对象 gis_warning_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWarningRecord.class)
public class GisWarningRecordVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 预警ID。 */
    private Long warningId;
    /** 预警编号。 */
    private String warningCode;
    /** 预警标题。 */
    private String warningTitle;
    /** 预警内容。 */
    private String warningContent;
    /** 预警等级。 */
    private String warningLevel;
    /** 预警类型。 */
    private String warningType;
    /** 预警规则ID。 */
    private Long ruleId;
    /** 设备ID。 */
    private Long deviceId;
    /** 业务对象类型。 */
    private String targetType;
    /** 业务对象ID。 */
    private Long targetId;
    /** 所属园区ID。 */
    private Long deptId;
    /** 所属企业ID。 */
    private Long enterpriseId;
    /** 指标编码。 */
    private String metricCode;
    /** 触发值。 */
    private String metricValue;
    /** 阈值描述。 */
    private String thresholdDesc;
    /** 触发时间。 */
    private LocalDateTime triggerTime;
    /** 最近触发时间。 */
    private LocalDateTime latestTriggerTime;
    /** 触发次数。 */
    private Integer triggerCount;
    /** 处置状态。 */
    private String warningStatus;
    /** 关闭时间。 */
    private LocalDateTime closeTime;
    /** 备注。 */
    private String remark;
}
