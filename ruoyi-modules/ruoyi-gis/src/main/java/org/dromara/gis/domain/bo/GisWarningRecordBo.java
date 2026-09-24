package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisWarningRecord;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS预警记录业务对象 gis_warning_record。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWarningRecord.class, reverseConvertGenerate = false)
public class GisWarningRecordBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 预警ID。 */
    @NotNull(message = "预警ID不能为空", groups = {EditGroup.class})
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
    /** 所属报警提示窗ID。 */
    private Long popupId;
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
    /** 触发值（首次触发时的读数，报警期间不再改写）。 */
    private String metricValue;
    /** 最新值（报警期间最近一次的读数）。 */
    private String latestMetricValue;
    /** 阈值描述。 */
    private String thresholdDesc;
    /** 触发时间。 */
    private LocalDateTime triggerTime;
    /** 处置状态。 */
    private String warningStatus;
    /** 处置内容。 */
    private String processContent;
    /** 附件ID集合。 */
    private String attachmentIds;
    /** 备注。 */
    private String remark;
    /** 查询参数。 */
    private Map<String, Object> params = new HashMap<>();
}
