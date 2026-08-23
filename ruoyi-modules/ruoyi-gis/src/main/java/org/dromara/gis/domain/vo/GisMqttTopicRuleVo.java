package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMqttTopicRule;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS MQTT Topic规则视图对象。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMqttTopicRule.class)
public class GisMqttTopicRuleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 规则ID。 */
    private Long ruleId;
    /** 规则名称。 */
    private String ruleName;
    /** Topic模板。 */
    private String topicTemplate;
    /** 消息类型。 */
    private String messageType;
    /** 适配器编码。 */
    private String adapterCode;
    /** 优先级。 */
    private Integer priority;
    /** 状态。 */
    private String status;
    /** 备注。 */
    private String remark;
}
