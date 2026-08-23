package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisMqttTopicRule;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS MQTT Topic规则业务对象。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisMqttTopicRule.class, reverseConvertGenerate = false)
public class GisMqttTopicRuleBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 规则ID。 */
    @NotNull(message = "规则ID不能为空", groups = EditGroup.class)
    private Long ruleId;
    /** 规则名称。 */
    @NotBlank(message = "规则名称不能为空", groups = {AddGroup.class, EditGroup.class})
    private String ruleName;
    /** Topic模板。 */
    @NotBlank(message = "Topic模板不能为空", groups = {AddGroup.class, EditGroup.class})
    private String topicTemplate;
    /** 消息类型。 */
    @NotBlank(message = "消息类型不能为空", groups = {AddGroup.class, EditGroup.class})
    private String messageType;
    /** 适配器编码。 */
    @NotBlank(message = "适配器编码不能为空", groups = {AddGroup.class, EditGroup.class})
    private String adapterCode;
    /** 优先级。 */
    private Integer priority;
    /** 状态。 */
    private String status;
    /** 备注。 */
    private String remark;
}
