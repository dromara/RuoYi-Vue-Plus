package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS MQTT Topic规则对象 gis_mqtt_topic_rule。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_mqtt_topic_rule")
public class GisMqttTopicRule extends BaseEntity {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 规则ID。 */
    @TableId(value = "rule_id")
    private Long ruleId;
    /** 规则名称。 */
    private String ruleName;
    /** Topic模板。 */
    private String topicTemplate;
    /** 消息类型。 */
    private String messageType;
    /** 适配器编码。 */
    private String adapterCode;
    /** 匹配优先级，数值越小优先级越高。 */
    private Integer priority;
    /** 状态，0启用，1禁用。 */
    private String status;
    /** 备注。 */
    private String remark;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
