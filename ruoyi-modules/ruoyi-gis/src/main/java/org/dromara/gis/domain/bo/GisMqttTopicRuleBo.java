package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisMqttTopicRule;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/** GIS MQTT Topic规则业务对象。 @author Liu Hao */
@Data
@AutoMapper(target = GisMqttTopicRule.class, reverseConvertGenerate = false)
public class GisMqttTopicRuleBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    /** 规则ID。 */ @NotNull(message = "规则ID不能为空", groups = EditGroup.class) private Long ruleId;
    /** 规则名称。 */ private String ruleName;
    /** Topic模板。 */ private String topicTemplate;
    /** 消息类型。 */ private String messageType;
    /** 适配器编码。 */ private String adapterCode;
    /** 优先级。 */ private Integer priority;
    /** 状态。 */ private String status;
    /** 查询参数。 */ private Map<String, Object> params = new HashMap<>();
}
