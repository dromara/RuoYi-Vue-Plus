package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 水质报警规则适用的指标枚举。
 *
 * <p>只有化学需氧量与电导率参与本套规则；其他指标走既有预警引擎。</p>
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWaterQualityMetricEnum {

    /**
     * 化学需氧量。
     */
    COD("COD", "化学需氧量"),

    /**
     * 电导率。
     */
    CONDUCTIVITY("CONDUCTIVITY", "电导率");

    /**
     * 指标编码。
     */
    private final String code;

    /**
     * 指标说明。
     */
    private final String info;

    /**
     * 判断编码是否为水质报警适用的指标。
     *
     * @param code 指标编码
     * @return true 表示适用
     */
    public static boolean isSupported(String code) {
        return of(code) != null;
    }

    /**
     * 按编码查找枚举。
     *
     * @param code 指标编码
     * @return 枚举实例，编码为空或不受支持时返回null
     */
    public static GisWaterQualityMetricEnum of(String code) {
        if (code == null) {
            return null;
        }
        for (GisWaterQualityMetricEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
