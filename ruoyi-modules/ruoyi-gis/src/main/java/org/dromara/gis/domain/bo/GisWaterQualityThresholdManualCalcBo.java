package org.dromara.gis.domain.bo;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 水质自适应阈值手动计算对象。
 *
 * <p>用户指定设备范围、指标与日期范围，后端按该窗口复算阈值并落库。
 * 设备与指标都允许为空：设备为空表示全部候选设备，指标为空表示两个指标。</p>
 *
 * @author Liu Hao
 */
@Data
public class GisWaterQualityThresholdManualCalcBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 设备ID集合；为空表示全部候选设备。 */
    private List<Long> deviceIds;
    /** 指标编码；为空表示 COD 与电导率。 */
    private String metricCode;
    /** 计算窗口开始时刻。 */
    @NotNull(message = "开始时间不能为空")
    private LocalDateTime beginTime;
    /** 计算窗口结束时刻。 */
    @NotNull(message = "结束时间不能为空")
    private LocalDateTime endTime;
}
