package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS预警规则对象 gis_warning_rule。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_warning_rule")
public class GisWarningRule extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 规则ID。 */
    @TableId(value = "rule_id")
    private Long ruleId;
    /** 规则编号。 */
    private String ruleCode;
    /** 规则名称。 */
    private String ruleName;
    /** 规则范围。 */
    private String ruleScope;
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
    /** 最小总升幅，连续上升窗口末值减首值需达到该值。 */
    private Double riseValue;
    /** 确认所需连续点数；为空时按条件类型的默认值取。 */
    private Integer confirmPoints;
    /** 恢复所需连续点数；为空时按条件类型的默认值取。 */
    private Integer recoverPoints;
    /** 倍数型阈值；为空时按条件类型的默认倍数取（如电导率三级为 1.3 倍 T2）。 */
    private Double thresholdMultiplier;
    /** 预警等级。 */
    private String warningLevel;
    /** 预警类型。 */
    private String warningType;
    /** 是否启用，0启用，1停用。 */
    private String enabled;
    /** 预警内容模板。 */
    private String contentTemplate;
    /** 状态，0启用，1禁用。 */
    private String status;
    /** 备注。 */
    private String remark;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
