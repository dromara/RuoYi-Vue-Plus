package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisMqttMetricMapping;

import java.io.Serial;
import java.io.Serializable;

/** GIS MQTT指标映射视图对象。 @author Liu Hao */
@Data
@AutoMapper(target = GisMqttMetricMapping.class)
public class GisMqttMetricMappingVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    /** 映射ID。 */ private Long mappingId;
    /** Topic规则ID。 */ private Long ruleId;
    /** 标准指标编码。 */ private String metricCode;
    /** JSON Pointer字段路径。 */ private String jsonPointer;
    /** 状态。 */ private String status;
}
