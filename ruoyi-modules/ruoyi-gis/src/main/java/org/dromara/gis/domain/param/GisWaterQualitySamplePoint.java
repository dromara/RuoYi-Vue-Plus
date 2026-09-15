package org.dromara.gis.domain.param;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.domain.vo.GisMonitorDataHistoryVo;

import java.time.LocalDateTime;

/**
 * 水质规则评估用的采样点。
 *
 * <p>把 TDengine 返回的 {@link GisMonitorDataHistoryVo} 归一化为判定引擎与统计工具直接可用的形态：
 * 数值已解析、时间与标识已就位。这样做的好处是判定与统计逻辑<b>不依赖 VO 结构</b>，
 * 纯函数可以直接用本记录构造测试数据。</p>
 *
 * @param deviceId 设备ID
 * @param metricCode 指标编码
 * @param historyId 历史数据ID，用于去重时挑选最后写入的一条
 * @param collectTime 采样时刻
 * @param value 解析后的数值；原始值缺失或无法解析时为null
 * @param rawValue 原始值文本，便于排查
 * @param deptId 所属园区ID，来自历史数据行（设备实体上并没有该维度）
 * @param enterpriseId 所属企业ID，来自历史数据行
 * @author Liu Hao
 */
public record GisWaterQualitySamplePoint(
    Long deviceId,
    String metricCode,
    Long historyId,
    LocalDateTime collectTime,
    Double value,
    String rawValue,
    Long deptId,
    Long enterpriseId
) {

    /**
     * 由 TDengine 历史数据视图对象构造采样点。
     *
     * <p>原始值无法解析为数值时，{@code value} 置为null 并保留 {@code rawValue}，
     * 由判定环节按「无有效值」处理，<b>不静默丢弃</b>该点。</p>
     *
     * @param history 历史监测数据
     * @param metricCode 指标编码
     * @return 采样点；入参为空时返回null
     */
    public static GisWaterQualitySamplePoint of(GisMonitorDataHistoryVo history, String metricCode) {
        if (history == null) {
            return null;
        }
        String raw = history.getMetricValue();
        return new GisWaterQualitySamplePoint(
            history.getDeviceId(),
            metricCode,
            history.getHistoryId(),
            history.getCollectTime(),
            parse(raw),
            raw,
            history.getDeptId(),
            history.getEnterpriseId()
        );
    }

    /**
     * 解析原始值文本。
     *
     * @param raw 原始值
     * @return 解析结果，无法解析时返回null
     */
    private static Double parse(String raw) {
        if (StringUtils.isBlank(raw)) {
            return null;
        }
        try {
            return Double.valueOf(raw.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 判断采样点是否具备可比较的数值。
     *
     * @return true 表示数值已解析
     */
    public boolean hasValue() {
        return value != null;
    }
}
