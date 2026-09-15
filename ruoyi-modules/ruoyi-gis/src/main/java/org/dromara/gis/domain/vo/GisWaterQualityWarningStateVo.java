package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisWaterQualityWarningState;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 水质报警状态机视图对象 gis_water_quality_warning_state。
 *
 * <p>主要为状态表的读取与排查提供类型；本对象不直接对外暴露为管理端列表。</p>
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisWaterQualityWarningState.class)
public class GisWaterQualityWarningStateVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 状态ID。 */
    private Long stateId;
    /** 设备ID。 */
    private Long deviceId;
    /** 指标编码。 */
    private String metricCode;
    /** 状态键，取条件类型取值。 */
    private String stateKey;
    /** 当前阶段。 */
    private String state;
    /** 连续上涨次数。 */
    private Integer riseCount;
    /** 阈值窗口内连续达标点数。 */
    private Integer confirmCount;
    /** 连续满足恢复条件的点数。 */
    private Integer recoverCount;
    /** 上一个已评估采样点的时刻。 */
    private LocalDateTime lastPointTime;
    /** 当前连续段的起点时刻。 */
    private LocalDateTime segmentStartTime;
    /** 上一个已评估采样点的数值。 */
    private Double lastPointValue;
    /** 最近一次评估时刻。 */
    private LocalDateTime lastEvalTime;
    /** 当前未闭环的预警记录ID。 */
    private Long openWarningId;
    /** 备注。 */
    private String remark;
}
