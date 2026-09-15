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
 * 水质报警状态机对象 gis_water_quality_warning_state。
 *
 * <p>唯一键为 {@code (device_id, metric_code, state_key)}，其中 {@code state_key} 取
 * {@code GisWarningConditionTypeEnum} 的取值。COD 与电导率的报警状态<b>互不共用</b>，
 * 同一指标下不同报警类型各有独立状态。</p>
 *
 * <p>唯一键同时承担并发保护：评估时先按唯一键 upsert 状态、再据状态产出报警，
 * 且 {@code open_warning_id} 非空时不重复开单。</p>
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_water_quality_warning_state")
public class GisWaterQualityWarningState extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 状态ID。 */
    @TableId(value = "state_id")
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
    /**
     * 上一个已评估采样点的数值。
     *
     * <p>列名刻意用 {@code last_point_value} 而非 {@code last_value}：后者是 MySQL 8 的保留字，
     * 而 MyBatis-Plus 生成的 SQL 不会给列名加反引号。</p>
     */
    private Double lastPointValue;
    /** 最近一次评估时刻。 */
    private LocalDateTime lastEvalTime;
    /** 当前未闭环的预警记录ID，用于恢复时精确定位。 */
    private Long openWarningId;
    /** 备注。 */
    private String remark;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
