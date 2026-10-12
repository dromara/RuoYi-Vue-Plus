package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 水质自适应阈值对象 gis_water_quality_threshold。
 *
 * <p>按「一设备一指标一条当前有效阈值」维护：唯一键为 {@code (device_id, metric_code)}。
 * 每次重算覆盖当前行并推进 {@code next_calc_time}，不做历史快照——规则只要求
 * 「30 天内保持固定」，判定只需要当前有效值。</p>
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_water_quality_threshold")
public class GisWaterQualityThreshold extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 阈值ID。 */
    @TableId(value = "threshold_id")
    private Long thresholdId;
    /** 设备ID。 */
    private Long deviceId;
    /** 设备编码，冗余便于排查。 */
    private String deviceCode;
    /** 指标编码。 */
    private String metricCode;
    /** 取样窗口开始时刻。 */
    private LocalDateTime windowStart;
    /** 取样窗口结束时刻。 */
    private LocalDateTime windowEnd;
    /** 进入统计的有效样本数。 */
    private Integer sampleCount;
    /** 本次计算时刻。 */
    private LocalDateTime calcTime;
    /** 下次重算时刻。 */
    private LocalDateTime nextCalcTime;
    /** 派生状态，见 GisWaterQualityThresholdStatusEnum。 */
    private String calcStatus;
    /** 计算方式，见 GisWaterQualityThresholdCalcModeEnum。 */
    private String calcMode;
    /** 85% 众数区间下界 L_mode。 */
    private Double lowerMode;
    /** 85% 众数区间上界 U_mode。 */
    private Double upperMode;
    /** 容差 ε。 */
    private Double epsilon;
    /** 日常上界 U_normal。 */
    private Double upperNormal;
    /** 异常上界 U_abnormal。 */
    private Double upperAbnormal;
    /** 阈值样本中位数。 */
    private Double medianValue;
    /** 阈值样本中位数绝对偏差。 */
    private Double madValue;
    /** 由 MAD 换算的标准差 σ。 */
    private Double sigmaValue;
    /** 阈值样本 P95，仅电导率使用。 */
    private Double p95Value;
    /** 二级阈值 T2。 */
    private Double t2;
    /** 备注。 */
    private String remark;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
