package org.dromara.gis.service.support;

import org.dromara.gis.domain.GisWarningPopup;
import org.dromara.gis.domain.param.GisWarningPopupMetric;

import java.util.Map;

/**
 * 提示窗状态机的推进结果。
 *
 * @param popup 推进后的提示窗对象（开窗时为新对象；忽略时为原对象）
 * @param metrics 推进后的指标明细（指标编码到明细），由调用方序列化后落库
 * @param action 动作
 * @param push 是否需要推送
 * @author Liu Hao
 */
public record GisWarningPopupDecision(
    GisWarningPopup popup,
    Map<String, GisWarningPopupMetric> metrics,
    Action action,
    boolean push
) {

    /**
     * 提示窗状态机动作。
     */
    public enum Action {
        /** 新开一轮。 */
        OPEN,
        /** 轮内升级。 */
        ESCALATE,
        /** 轮内刷新。 */
        REFRESH,
        /** 业务人员确认。 */
        CONFIRM,
        /** 跨重置周期刷新。 */
        EXPIRE,
        /** 不处理。 */
        IGNORE
    }

    /**
     * 构造「不处理」结果。
     *
     * @param popup 原提示窗
     * @param metrics 原指标明细
     * @return 不处理结果
     */
    public static GisWarningPopupDecision ignore(GisWarningPopup popup,
                                                 Map<String, GisWarningPopupMetric> metrics) {
        return new GisWarningPopupDecision(popup, metrics, Action.IGNORE, false);
    }
}
