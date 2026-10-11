package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 点位报警状态枚举。
 *
 * <p>描述「当前报警级别 + 是否已确认」，供地图与大屏按点位消费。业务人员确认后，
 * 点位状态保留在当前确认级别，直到下一轮风险再次触发才改写；跨重置周期刷新后回到
 * {@link #NONE}。</p>
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningPointStatusEnum {

    /**
     * 无风险。
     */
    NONE("NONE", "无风险"),

    /**
     * 一级风险，未确认。
     */
    LEVEL_1_UNCONFIRMED("LEVEL_1_UNCONFIRMED", "一级风险，未确认"),

    /**
     * 二级风险，未确认。
     */
    LEVEL_2_UNCONFIRMED("LEVEL_2_UNCONFIRMED", "二级风险，未确认"),

    /**
     * 三级风险，未确认。
     */
    LEVEL_3_UNCONFIRMED("LEVEL_3_UNCONFIRMED", "三级风险，未确认"),

    /**
     * 一级风险，已确认。
     */
    LEVEL_1_CONFIRMED("LEVEL_1_CONFIRMED", "一级风险，已确认"),

    /**
     * 二级风险，已确认。
     */
    LEVEL_2_CONFIRMED("LEVEL_2_CONFIRMED", "二级风险，已确认"),

    /**
     * 三级风险，已确认。
     */
    LEVEL_3_CONFIRMED("LEVEL_3_CONFIRMED", "三级风险，已确认");

    /**
     * 状态编码。
     */
    private final String code;

    /**
     * 状态说明。
     */
    private final String info;

    /**
     * 按级别与确认态求点位状态。
     *
     * @param warningLevel 报警级别，取 {@link GisWarningLevelEnum}；为空或未知时回落为无风险
     * @param confirmed 是否已确认
     * @return 点位状态
     */
    public static GisWarningPointStatusEnum of(String warningLevel, boolean confirmed) {
        if (!GisWarningLevelEnum.isValid(warningLevel)) {
            return NONE;
        }
        return switch (warningLevel) {
            case "LEVEL_1" -> confirmed ? LEVEL_1_CONFIRMED : LEVEL_1_UNCONFIRMED;
            case "LEVEL_2" -> confirmed ? LEVEL_2_CONFIRMED : LEVEL_2_UNCONFIRMED;
            case "LEVEL_3" -> confirmed ? LEVEL_3_CONFIRMED : LEVEL_3_UNCONFIRMED;
            default -> NONE;
        };
    }

    /**
     * 判断编码是否合法。
     *
     * @param code 状态编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisWarningPointStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
