package org.dromara.gis.service.support;

import org.dromara.gis.domain.param.GisWaterQualitySamplePoint;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 水质采样点去重。
 *
 * <p>实现《水质报警规则》§1 计算顺序的第一步。去重是<b>必需步骤</b>而非防御性代码：
 * dev 库实测同一 {@code (device_code, metric_code, collect_time)} 最多存在 23 条重复写入，
 * COD 的 51326 个点里只有 50418 组是单条。</p>
 *
 * <p>去重键为「设备 + 指标 + 采样时刻」，同一键存在多条时保留 {@code historyId} 最大者
 * （即最后写入的一条）。理由：同一采样时刻被多次上报时，最后一次写入代表最新的修正值；
 * 保留首条会让「平台先报错值再修正」的场景固化成错值。</p>
 *
 * @author Liu Hao
 */
public final class GisWaterQualityPointDedup {

    private GisWaterQualityPointDedup() {
    }

    /**
     * 去重并按采样时刻升序排列。
     *
     * @param points 原始采样点，可为null
     * @return 去重后的升序采样点列表，永不返回null
     */
    public static List<GisWaterQualitySamplePoint> dedup(Collection<GisWaterQualitySamplePoint> points) {
        if (points == null || points.isEmpty()) {
            return List.of();
        }
        Map<SampleKey, GisWaterQualitySamplePoint> retained = new LinkedHashMap<>();
        for (GisWaterQualitySamplePoint point : points) {
            if (point == null) {
                continue;
            }
            SampleKey key = new SampleKey(point.deviceId(), point.metricCode(), point.collectTime());
            GisWaterQualitySamplePoint existing = retained.get(key);
            if (existing == null || historyId(point) > historyId(existing)) {
                retained.put(key, point);
            }
        }
        List<GisWaterQualitySamplePoint> ordered = new ArrayList<>(retained.values());
        ordered.sort(Comparator
            .comparing(GisWaterQualitySamplePoint::collectTime, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(GisWaterQualityPointDedup::historyId));
        return List.copyOf(ordered);
    }

    /**
     * 取历史数据ID用于比较，缺失时视为最小值。
     *
     * @param point 采样点
     * @return 可比较的历史数据ID
     */
    private static long historyId(GisWaterQualitySamplePoint point) {
        return point.historyId() == null ? Long.MIN_VALUE : point.historyId();
    }

    /**
     * 去重键。
     *
     * @param deviceId 设备ID
     * @param metricCode 指标编码
     * @param collectTime 采样时刻
     */
    private record SampleKey(Long deviceId, String metricCode, LocalDateTime collectTime) {
    }
}
