package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 水质报警状态机的阶段。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWaterQualityRulePhaseEnum {

    /**
     * 正常：未达到确认点数，也未处于报警中。
     */
    NORMAL("NORMAL", "正常"),

    /**
     * 累计中：已开始累计确认点数，但尚未触发。
     */
    ACCUMULATING("ACCUMULATING", "累计中"),

    /**
     * 报警中：已产出报警、尚未恢复。
     */
    FIRING("FIRING", "报警中");

    /**
     * 阶段编码。
     */
    private final String code;

    /**
     * 阶段说明。
     */
    private final String info;

    /**
     * 按编码查找阶段，未知或为空时回落为 {@link #NORMAL}。
     *
     * @param code 阶段编码
     * @return 阶段
     */
    public static GisWaterQualityRulePhaseEnum of(String code) {
        if (code != null) {
            for (GisWaterQualityRulePhaseEnum item : values()) {
                if (item.code.equals(code)) {
                    return item;
                }
            }
        }
        return NORMAL;
    }
}
