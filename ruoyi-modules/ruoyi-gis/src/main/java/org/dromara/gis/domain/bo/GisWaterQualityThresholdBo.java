package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * 水质自适应阈值查询对象。
 *
 * @author Liu Hao
 */
@Data
public class GisWaterQualityThresholdBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备ID。 */
    private Long deviceId;
    /** 设备名称，模糊匹配。非表字段，由 Service 先解析为设备ID集合再过滤。 */
    private String deviceName;
    /** 设备编码，模糊匹配。非表字段，同上。 */
    private String deviceCode;
    /** 指标编码。 */
    private String metricCode;
    /** 派生状态。 */
    private String calcStatus;
    /** 查询参数。 */
    private Map<String, Object> params = new HashMap<>();
}
