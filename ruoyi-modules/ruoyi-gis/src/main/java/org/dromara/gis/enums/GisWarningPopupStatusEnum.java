package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报警提示窗状态枚举。
 *
 * <p>一个提示窗对应一个点位的一轮报警。状态只向终态单向流转：
 * {@code ACTIVE → CONFIRMED}（业务人员确认）或 {@code ACTIVE → EXPIRED}（跨重置周期刷新），
 * 终态不可逆。</p>
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningPopupStatusEnum {

    /**
     * 活动中：本轮报警尚未确认，可继续升级、刷新。
     */
    ACTIVE("ACTIVE", "活动中"),

    /**
     * 已确认（终态）：业务人员确认后关闭本轮。
     */
    CONFIRMED("CONFIRMED", "已确认"),

    /**
     * 已过期（终态）：跨过重置周期边界时由系统刷新关闭。
     */
    EXPIRED("EXPIRED", "已过期");

    /**
     * 状态编码。
     */
    private final String code;

    /**
     * 状态说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 状态编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisWarningPopupStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断是否为终态。
     *
     * @param code 状态编码
     * @return true 表示已确认或已过期
     */
    public static boolean isTerminal(String code) {
        return CONFIRMED.getCode().equals(code) || EXPIRED.getCode().equals(code);
    }

    /**
     * 判断是否处于活动中。
     *
     * @param code 状态编码
     * @return true 表示活动中
     */
    public static boolean isActive(String code) {
        return ACTIVE.getCode().equals(code);
    }
}
