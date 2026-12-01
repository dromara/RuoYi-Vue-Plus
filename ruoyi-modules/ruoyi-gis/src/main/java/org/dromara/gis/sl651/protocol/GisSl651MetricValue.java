package org.dromara.gis.sl651.protocol;

/**
 * SL 651-2014 定时报指标值。
 *
 * @param identifier 标识符
 * @param rawValue   原始 BCD 整数值
 * @param value      换算后的工程值
 * @param unit       单位
 * @author Liu Hao
 */
public record GisSl651MetricValue(String identifier, String rawValue, String value, String unit) {
}
