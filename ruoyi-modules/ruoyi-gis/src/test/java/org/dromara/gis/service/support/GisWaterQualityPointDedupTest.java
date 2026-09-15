package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualitySamplePoint;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 水质采样点去重测试。
 *
 * <p>dev 库实测同一 {@code (device_code, metric_code, collect_time)} 最多存在 23 条重复写入，
 * 因此去重口径必须被单测固定。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityPointDedupTest {

    /** 采样时刻基准。 */
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 9, 15, 10, 0);

    /**
     * 同一设备同一指标同一时刻的多条记录只保留最后写入的一条。
     */
    @Test
    void keepsLastWrittenPointOnSameTimestamp() {
        List<GisWaterQualitySamplePoint> points = List.of(
            point(1L, "COD", 100L, 0, 20D),
            point(1L, "COD", 500L, 0, 30D),
            point(1L, "COD", 300L, 0, 25D)
        );
        List<GisWaterQualitySamplePoint> result = GisWaterQualityPointDedup.dedup(points);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).historyId()).isEqualTo(500L);
        assertThat(result.get(0).value()).isEqualTo(30D);
    }

    /**
     * 不同采样时刻的记录全部保留，并按时间升序返回。
     */
    @Test
    void keepsDistinctTimestampsAndSortsAscending() {
        List<GisWaterQualitySamplePoint> points = List.of(
            point(1L, "COD", 3L, 20, 22D),
            point(1L, "COD", 1L, 0, 20D),
            point(1L, "COD", 2L, 10, 21D)
        );
        List<GisWaterQualitySamplePoint> result = GisWaterQualityPointDedup.dedup(points);
        assertThat(result).hasSize(3);
        assertThat(result).extracting(GisWaterQualitySamplePoint::collectTime)
            .containsExactly(BASE, BASE.plusMinutes(10), BASE.plusMinutes(20));
    }

    /**
     * 去重键包含设备与指标，不同设备或不同指标不互相覆盖。
     */
    @Test
    void dedupKeyIncludesDeviceAndMetric() {
        List<GisWaterQualitySamplePoint> points = List.of(
            point(1L, "COD", 10L, 0, 20D),
            point(2L, "COD", 11L, 0, 200D),
            point(1L, "CONDUCTIVITY", 12L, 0, 900D)
        );
        List<GisWaterQualitySamplePoint> result = GisWaterQualityPointDedup.dedup(points);
        assertThat(result).hasSize(3);
        assertThat(result).extracting(GisWaterQualitySamplePoint::metricCode)
            .containsExactlyInAnyOrder("COD", "COD", "CONDUCTIVITY");
    }

    /**
     * 历史数据ID相同时保留先出现的一条，保证结果确定。
     */
    @Test
    void identicalHistoryIdIsDeterministic() {
        GisWaterQualitySamplePoint first = point(1L, "COD", 77L, 0, 20D);
        GisWaterQualitySamplePoint second = point(1L, "COD", 77L, 0, 99D);
        List<GisWaterQualitySamplePoint> result = GisWaterQualityPointDedup.dedup(List.of(first, second));
        assertThat(result).hasSize(1);
        assertThat(result.get(0).value()).isEqualTo(20D);

        List<GisWaterQualitySamplePoint> reversed = GisWaterQualityPointDedup.dedup(List.of(second, first));
        assertThat(reversed.get(0).value()).isEqualTo(99D);
    }

    /**
     * 历史数据ID缺失时视为最小值，不会被非空ID覆盖。
     */
    @Test
    void nullHistoryIdIsTreatedAsOldest() {
        List<GisWaterQualitySamplePoint> points = List.of(
            point(1L, "COD", null, 0, 20D),
            point(1L, "COD", 5L, 0, 30D)
        );
        List<GisWaterQualitySamplePoint> result = GisWaterQualityPointDedup.dedup(points);
        assertThat(result).hasSize(1);
        assertThat(result.get(0).historyId()).isEqualTo(5L);
    }

    /**
     * 空输入返回空列表且不抛异常。
     */
    @Test
    void handlesEmptyAndNullInput() {
        assertThat(GisWaterQualityPointDedup.dedup(null)).isEmpty();
        assertThat(GisWaterQualityPointDedup.dedup(List.of())).isEmpty();

        List<GisWaterQualitySamplePoint> withNull = new ArrayList<>();
        withNull.add(null);
        withNull.add(point(1L, "COD", 1L, 0, 20D));
        assertThat(GisWaterQualityPointDedup.dedup(withNull)).hasSize(1);
    }

    /**
     * 构造采样点。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param historyId 历史数据ID
     * @param offsetMinutes 相对基准的分钟偏移
     * @param value 数值
     * @return 采样点
     */
    private GisWaterQualitySamplePoint point(Long deviceId, String metricCode, Long historyId,
                                             long offsetMinutes, Double value) {
        return new GisWaterQualitySamplePoint(deviceId, metricCode, historyId,
            BASE.plusMinutes(offsetMinutes), value, String.valueOf(value), null, null);
    }
}
