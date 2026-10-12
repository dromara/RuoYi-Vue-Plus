package org.dromara.gis.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 水质自适应阈值样本明细查询对象。
 *
 * @author Liu Hao
 */
@Data
public class GisWaterQualityThresholdSampleBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 阈值记录ID，必填。 */
    private Long thresholdId;
    /** 指标编码，可选。 */
    private String metricCode;
    /** 是否只查参与计算的有效样本；为空表示全部候选样本。 */
    private Boolean participable;
}
