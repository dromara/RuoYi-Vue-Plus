package org.dromara.gis.hj212.protocol;

/**
 * HJ212污染物指标值。
 *
 * @param pollutantCode 污染物基础编码
 * @param valueField 指标值字段名
 * @param value 指标值文本
 * @author Liu Hao
 */
public record GisHj212MetricValue(String pollutantCode, String valueField, String value) {
}
