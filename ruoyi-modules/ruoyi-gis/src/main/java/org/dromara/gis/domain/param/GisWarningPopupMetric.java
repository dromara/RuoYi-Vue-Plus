package org.dromara.gis.domain.param;

import java.time.LocalDateTime;

/**
 * 提示窗内的单指标明细。
 *
 * <p>COD 与电导率在同一提示窗内分别显示判定指标，本对象承载其中一个指标的
 * 级别、报警名称、最新读数与最近更新时间。序列化后写入
 * {@code gis_warning_popup.metric_details}。</p>
 *
 * @param metricCode 指标编码
 * @param metricName 指标名称
 * @param warningLevel 该指标当前报警级别
 * @param warningName 该指标当前报警名称
 * @param metricValue 该指标最新读数
 * @param updateTime 该指标最近更新时间
 * @author Liu Hao
 */
public record GisWarningPopupMetric(
    String metricCode,
    String metricName,
    String warningLevel,
    String warningName,
    String metricValue,
    LocalDateTime updateTime
) {
}
