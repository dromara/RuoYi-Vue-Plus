package org.dromara.gis.domain.vo;

import lombok.Builder;
import lombok.Value;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 水质自适应阈值手动计算结果。
 *
 * @author Liu Hao
 */
@Value
@Builder
public class GisWaterQualityThresholdManualCalcResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 参与计算的设备数。 */
    int deviceCount;

    /** 尝试计算的 (设备, 指标) 组合数。 */
    int combinationCount;

    /** 成功落库的组合数。 */
    int successCount;

    /** 失败的组合数。 */
    int failureCount;

    /** 本次计算时刻。 */
    LocalDateTime calcTime;

    /** 失败摘要，最多保留若干条，避免响应体过大。 */
    List<String> failures;
}
