package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMqttCommandMapping;

import java.io.Serial;
import java.io.Serializable;

/** GIS MQTT控制映射视图对象。 @author Liu Hao */
@Data
@AutoMapper(target = GisMqttCommandMapping.class)
public class GisMqttCommandMappingVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    /** 映射ID。 */ private Long mappingId;
    /** Topic规则ID。 */ private Long ruleId;
    /** 系统控制指令编码。 */ private String commandCode;
    /** 控制Topic模板。 */ private String commandTopicTemplate;
    /** 控制报文模板。 */ private String payloadTemplate;
    /** 回执Topic模板。 */ private String replyTopicTemplate;
    /** 状态。 */ private String status;
}
