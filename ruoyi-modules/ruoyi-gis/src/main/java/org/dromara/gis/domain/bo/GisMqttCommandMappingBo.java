package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisMqttCommandMapping;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/** GIS MQTT控制映射业务对象。 @author Liu Hao */
@Data
@AutoMapper(target = GisMqttCommandMapping.class, reverseConvertGenerate = false)
public class GisMqttCommandMappingBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    /** 映射ID。 */ @NotNull(message = "映射ID不能为空", groups = EditGroup.class) private Long mappingId;
    /** Topic规则ID。 */ private Long ruleId;
    /** 系统控制指令编码。 */ private String commandCode;
    /** 控制Topic模板。 */ private String commandTopicTemplate;
    /** 控制报文模板。 */ private String payloadTemplate;
    /** 回执Topic模板。 */ private String replyTopicTemplate;
    /** 状态。 */ private String status;
    /** 查询参数。 */ private Map<String, Object> params = new HashMap<>();
}
