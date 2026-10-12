package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 水质自适应阈值的计算方式。
 *
 * <p>自动计算由定时任务按 30 天滚动窗口触发；手动计算由用户在阈值核查页指定日期范围触发。
 * 两种方式共用同一套算法与落库链路，仅窗口来源与触发入口不同。</p>
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWaterQualityThresholdCalcModeEnum {

    /**
     * 自动计算（定时任务按滚动窗口触发）。
     */
    AUTOMATIC("AUTOMATIC", "自动计算"),

    /**
     * 手动计算（用户指定日期范围触发）。
     */
    MANUAL("MANUAL", "手动计算");

    /**
     * 计算方式编码。
     */
    private final String code;

    /**
     * 计算方式说明。
     */
    private final String info;

    /**
     * 按编码查找枚举。
     *
     * @param code 计算方式编码
     * @return 枚举实例，编码为空或不受支持时返回null
     */
    public static GisWaterQualityThresholdCalcModeEnum of(String code) {
        if (code == null) {
            return null;
        }
        for (GisWaterQualityThresholdCalcModeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        return null;
    }
}
