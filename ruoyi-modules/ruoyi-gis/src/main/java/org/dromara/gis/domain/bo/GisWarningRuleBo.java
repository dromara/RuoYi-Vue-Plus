package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisWarningRule;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS预警规则业务对象 gis_warning_rule。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWarningRule.class, reverseConvertGenerate = false)
public class GisWarningRuleBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 规则ID。 */
    @NotNull(message = "规则ID不能为空", groups = {EditGroup.class})
    private Long ruleId;
    /** 规则编号。 */
    private String ruleCode;
    /** 规则名称。 */
    private String ruleName;
    /** 规则对象类型。 */
    private String targetType;
    /** 规则对象ID。 */
    private Long targetId;
    /** 设备类型。 */
    private String deviceType;
    /** 指标编码。 */
    private String metricCode;
    /** 条件类型。 */
    private String conditionType;
    /** 阈值。 */
    private Double thresholdValue;
    /** 最小阈值。 */
    private Double thresholdMin;
    /** 最大阈值。 */
    private Double thresholdMax;
    /** 持续时间，单位分钟。 */
    private Integer durationMinutes;
    /** 预警等级。 */
    private String warningLevel;
    /** 预警类型。 */
    private String warningType;
    /** 是否启用，0启用，1停用。 */
    private String enabled;
    /** 状态，0启用，1禁用。 */
    private String status;
    /** 备注。 */
    private String remark;
    /** 查询参数。 */
    private Map<String, Object> params = new HashMap<>();
}
