package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 水质自适应阈值计算样本明细对象 gis_water_quality_threshold_sample。
 *
 * <p>承载「某次阈值计算窗口内每个候选采样点的处置」：{@code participable} 为真表示该点
 * 进入 T2 统计样本集，为假时 {@code exclude_reason} 给出剔除原因。按阈值记录
 * （{@code threshold_id}）关联，重算时先物理删除旧明细再写入新明细，使「按阈值查看本次
 * 参与计算的有效样本」成为可查询能力。</p>
 *
 * <p>本表不设逻辑删除字段：明细只服务当前有效阈值，删除一律物理 {@code DELETE}，
 * 避免逻辑删除与唯一键 {@code (threshold_id, sample_time)} 冲突。</p>
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_water_quality_threshold_sample")
public class GisWaterQualityThresholdSample extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 样本明细ID。 */
    @TableId(value = "sample_id")
    private Long sampleId;
    /** 关联的阈值记录ID。 */
    private Long thresholdId;
    /** 设备ID。 */
    private Long deviceId;
    /** 设备编码，冗余便于排查。 */
    private String deviceCode;
    /** 指标编码。 */
    private String metricCode;
    /** 计算方式，取 {@code GisWaterQualityThresholdCalcModeEnum}。 */
    private String calcMode;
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
    /** 未参与原因，取 {@code GisWaterQualitySampleExcludeReasonEnum}；参与时为空。 */
    private String excludeReason;
    /** 本次计算时刻。 */
    private LocalDateTime calcTime;
}
