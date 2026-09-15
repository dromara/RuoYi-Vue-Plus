package org.dromara.gis.pull;

import org.dromara.common.core.utils.StringUtils;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 一次拉取中某个站点的读数。
 *
 * @param deviceCodeCandidates 可匹配的设备编号，按优先级从具体到宽泛排列。
 *                             适配器负责给出候选，执行器按顺序取第一个命中的设备；
 *                             这样「排放口改名」这类平台侧变更不会直接断链。
 * @param siteKey              站点标识，仅用于日志与备注，如「341124001/污水总排口」
 * @param sampleTime           平台采样时间，作为写入的采集时间
 * @param metricValues         指标值，键为指标配置的来源字段（平台表头原文）；无数据的项不入映射
 * @author Liu Hao
 */
public record GisDevicePullReading(
    List<String> deviceCodeCandidates,
    String siteKey,
    LocalDateTime sampleTime,
    Map<String, String> metricValues
) {

    /**
     * 构造读数并做归一化。
     *
     * <p>候选设备编号会去掉空白并丢弃空串；指标值中的空白键、空值会被丢弃，
     * 保证执行器「有值即写」的判定成立。</p>
     *
     * @param deviceCodeCandidates 可匹配的设备编号
     * @param siteKey              站点标识
     * @param sampleTime           平台采样时间
     * @param metricValues         指标值
     */
    public GisDevicePullReading {
        deviceCodeCandidates = deviceCodeCandidates == null ? List.of() : deviceCodeCandidates.stream()
            .filter(StringUtils::isNotBlank)
            .map(String::trim)
            .distinct()
            .toList();
        Map<String, String> values = new LinkedHashMap<>();
        if (metricValues != null) {
            metricValues.forEach((key, value) -> {
                if (StringUtils.isNotBlank(key) && StringUtils.isNotBlank(value)) {
                    values.put(key.trim(), value.trim());
                }
            });
        }
        metricValues = Map.copyOf(values);
    }

    /**
     * 判断该读数是否带有可写入的指标值。
     *
     * @return true 表示至少有一项指标值
     */
    public boolean hasMetricValues() {
        return !metricValues.isEmpty();
    }
}
