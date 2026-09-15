package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质采样点时间连续性测试。
 *
 * <p>覆盖《水质报警规则》§2.1 的 {@code 5 <= Δt <= 25} 分钟窗口（含端点）。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualitySegmentSupportTest {
    /** 出厂默认口径参数（本次断言的是默认值下的行为）。 */
    private static final GisWaterQualityAlgorithmParams PARAMS =
        GisWaterQualityAlgorithmParams.defaults();

    /** 采样时刻基准。 */
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 9, 15, 10, 0);

    /**
     * 端点值 5 与 25 分钟视为同一连续段。
     */
    @Test
    void boundariesAreInclusive() {
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, BASE.plusMinutes(5), PARAMS)).isTrue();
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, BASE.plusMinutes(25), PARAMS)).isTrue();
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, BASE.plusMinutes(10), PARAMS)).isTrue();
    }

    /**
     * 间隔小于 5 分钟或大于 25 分钟时断段。
     */
    @Test
    void outOfWindowBreaksSegment() {
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, BASE.plusMinutes(4), PARAMS)).isFalse();
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, BASE.plusMinutes(26), PARAMS)).isFalse();
        assertThat(GisWaterQualitySegmentSupport.breaksSegment(BASE, BASE.plusMinutes(4), PARAMS)).isTrue();
        assertThat(GisWaterQualitySegmentSupport.breaksSegment(BASE, BASE.plusMinutes(26), PARAMS)).isTrue();
    }

    /**
     * 秒级越界也应断段——间隔不可取整为分钟后再比较。
     */
    @Test
    void subMinutePrecisionIsRespected() {
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, BASE.plusMinutes(25).plusSeconds(30), PARAMS)).isFalse();
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, BASE.plusMinutes(4).plusSeconds(59), PARAMS)).isFalse();
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, BASE.plusMinutes(25), PARAMS)).isTrue();
    }

    /**
     * 时刻缺失时判为断段而非抛异常。
     */
    @Test
    void nullTimestampsBreakSegment() {
        assertThat(GisWaterQualitySegmentSupport.isContinuous(null, BASE, PARAMS)).isFalse();
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, null, PARAMS)).isFalse();
        assertThat(GisWaterQualitySegmentSupport.isContinuous(null, null, PARAMS)).isFalse();
    }

    /**
     * 反向时间不算连续。
     */
    @Test
    void reversedTimeIsNotContinuous() {
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE.plusMinutes(10), BASE, PARAMS)).isFalse();
    }

    /**
     * 间隔分钟数用于排查与内容渲染。
     */
    @Test
    void gapMinutesIsReported() {
        assertThat(GisWaterQualitySegmentSupport.gapMinutes(BASE, BASE.plusMinutes(15))).isEqualTo(15L);
        assertThat(GisWaterQualitySegmentSupport.gapMinutes(BASE, BASE.plusMinutes(15).plusSeconds(59))).isEqualTo(15L);
        assertThat(GisWaterQualitySegmentSupport.gapMinutes(BASE, BASE)).isZero();
        assertThat(GisWaterQualitySegmentSupport.gapMinutes(null, BASE)).isNull();
        assertThat(GisWaterQualitySegmentSupport.gapMinutes(BASE.plusMinutes(1), BASE)).isNull();
    }

    /**
     * 自定义窗口可覆盖默认值。
     */
    @Test
    void customWindowIsSupported() {
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, BASE.plusMinutes(3), 1, 5)).isTrue();
        assertThat(GisWaterQualitySegmentSupport.isContinuous(BASE, BASE.plusMinutes(6), 1, 5)).isFalse();
    }

    /**
     * 默认窗口与规则文档一致。
     */
    @Test
    void defaultWindowMatchesRuleDocument() {
        assertThat(PARAMS.continuityMinMinutes()).isEqualTo(5);
        assertThat(PARAMS.continuityMaxMinutes()).isEqualTo(25);
    }
}
