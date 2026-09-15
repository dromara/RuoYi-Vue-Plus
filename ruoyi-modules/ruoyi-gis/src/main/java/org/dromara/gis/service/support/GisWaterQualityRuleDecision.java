package org.dromara.gis.service.support;

import org.dromara.gis.enums.GisWaterQualityRulePhaseEnum;

/**
 * 单条水质报警规则在一个采样点上的推进结果。
 *
 * @param fire 本点是否应产出报警（开新单）
 * @param recover 本点是否应闭环已产出的报警
 * @param phase 推进后的阶段
 * @param reason 触发或恢复的说明，便于写入备注与内容模板
 * @author Liu Hao
 */
public record GisWaterQualityRuleDecision(
    boolean fire,
    boolean recover,
    GisWaterQualityRulePhaseEnum phase,
    String reason
) {

    /**
     * 构造无事发生的推进结果。
     *
     * @param phase 推进后的阶段
     * @return 结果
     */
    public static GisWaterQualityRuleDecision idle(GisWaterQualityRulePhaseEnum phase) {
        return new GisWaterQualityRuleDecision(false, false, phase, "");
    }
}
