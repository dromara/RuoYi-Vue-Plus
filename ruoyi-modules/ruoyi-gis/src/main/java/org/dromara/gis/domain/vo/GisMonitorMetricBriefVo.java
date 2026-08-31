package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 水利设施详情场景的精简最新指标视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMonitorMetricBriefVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 指标编码。 */
    private String metricCode;

    /** 指标名称。 */
    private String metricName;

    /** 指标值。 */
    private String metricValue;

    /** 指标单位。 */
    private String metricUnit;

    /** 采集时间。 */
    private LocalDateTime collectTime;

    /**
     * 从完整最新指标对象构建精简响应。
     *
     * @param metric 完整最新指标对象
     * @return 精简指标对象，指标为空时返回空
     */
    public static GisMonitorMetricBriefVo from(GisMonitorDataLatestVo metric) {
        if (metric == null) {
            return null;
        }
        GisMonitorMetricBriefVo brief = new GisMonitorMetricBriefVo();
        brief.setMetricCode(metric.getMetricCode());
        brief.setMetricName(metric.getMetricName());
        brief.setMetricValue(metric.getMetricValue());
        brief.setMetricUnit(metric.getMetricUnit());
        brief.setCollectTime(metric.getCollectTime());
        return brief;
    }
}
