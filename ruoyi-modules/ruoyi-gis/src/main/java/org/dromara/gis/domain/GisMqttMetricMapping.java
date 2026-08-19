package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS MQTT指标映射对象 gis_mqtt_metric_mapping。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_mqtt_metric_mapping")
public class GisMqttMetricMapping extends BaseEntity {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 映射ID。 */
    @TableId(value = "mapping_id")
    private Long mappingId;
    /** Topic规则ID。 */
    private Long ruleId;
    /** 标准指标编码。 */
    private String metricCode;
    /** JSON Pointer字段路径。 */
    private String jsonPointer;
    /** 状态，0启用，1禁用。 */
    private String status;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
