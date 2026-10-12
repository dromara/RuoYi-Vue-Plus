package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisWaterQualityThresholdSample;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 水质自适应阈值样本明细视图对象 gis_water_quality_threshold_sample。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWaterQualityThresholdSample.class)
public class GisWaterQualityThresholdSampleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 样本明细ID。 */
    private Long sampleId;
    /** 关联的阈值记录ID。 */
    private Long thresholdId;
    /** 设备ID。 */
    private Long deviceId;
    /** 设备编码。 */
    private String deviceCode;
    /** 设备名称（非表字段，由 Service 回填）。 */
    private String deviceName;
    /** 指标编码。 */
    private String metricCode;
    /** 指标名称（非表字段，由 Service 回填）。 */
    private String metricName;
    /** 计算方式编码。 */
    private String calcMode;
    /** 计算方式说明（非表字段，由 Service 回填）。 */
    private String calcModeInfo;
    /** 取样窗口开始时刻。 */
    private LocalDateTime windowStart;
    /** 取样窗口结束时刻。 */
    private LocalDateTime windowEnd;
    /** 采样时刻。 */
    private LocalDateTime sampleTime;
    /** 采样值。 */
    private Double sampleValue;
    /** 是否参与 T2 阈值统计。 */
    private Boolean participable;
    /** 未参与原因编码。 */
    private String excludeReason;
    /** 未参与原因说明（非表字段，由 Service 回填）。 */
    private String excludeReasonInfo;
    /** 本次计算时刻。 */
    private LocalDateTime calcTime;
}
