package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS MQTT控制映射对象 gis_mqtt_command_mapping。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_mqtt_command_mapping")
public class GisMqttCommandMapping extends BaseEntity {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 映射ID。 */
    @TableId(value = "mapping_id")
    private Long mappingId;
    /** Topic规则ID。 */
    private Long ruleId;
    /** 系统控制指令编码。 */
    private String commandCode;
    /** 厂家控制Topic模板。 */
    private String commandTopicTemplate;
    /** 厂家控制报文模板。 */
    private String payloadTemplate;
    /** 厂家回执Topic模板。 */
    private String replyTopicTemplate;
    /** 状态，0启用，1禁用。 */
    private String status;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
