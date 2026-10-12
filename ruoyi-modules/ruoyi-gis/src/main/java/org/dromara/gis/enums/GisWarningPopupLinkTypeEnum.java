package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 提示窗与预警记录的关联类型枚举。
 *
 * <p>描述「这条预警记录是在本轮的哪个阶段挂到提示窗上的」。</p>
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningPopupLinkTypeEnum {

    /**
     * 触发：本轮开窗的那条预警记录。
     */
    TRIGGER("TRIGGER", "触发开窗"),

    /**
     * 升级：本轮把提示窗刷新到更高一级的那条记录。
     */
    ESCALATE("ESCALATE", "升级"),

    /**
     * 刷新：本轮同级持续或风险回落时刷新提示窗的那条记录。
     */
    REFRESH("REFRESH", "刷新");

    /**
     * 类型编码。
     */
    private final String code;

    /**
     * 类型说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 类型编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisWarningPopupLinkTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
