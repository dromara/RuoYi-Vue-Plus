package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisMqttMetricMapping;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/** GIS MQTT指标映射业务对象。 @author Liu Hao */
@Data
@AutoMapper(target = GisMqttMetricMapping.class, reverseConvertGenerate = false)
public class GisMqttMetricMappingBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    /** 映射ID。 */ @NotNull(message = "映射ID不能为空", groups = EditGroup.class) private Long mappingId;
    /** Topic规则ID。 */ private Long ruleId;
    /** 标准指标编码。 */ private String metricCode;
    /** JSON Pointer字段路径。 */ private String jsonPointer;
    /** 状态。 */ private String status;
    /** 查询参数。 */ private Map<String, Object> params = new HashMap<>();
}
