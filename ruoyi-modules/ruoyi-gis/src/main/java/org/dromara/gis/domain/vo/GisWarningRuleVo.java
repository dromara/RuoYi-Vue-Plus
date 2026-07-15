package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisWarningRule;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS预警规则视图对象 gis_warning_rule。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWarningRule.class)
public class GisWarningRuleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 规则ID。 */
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
}
