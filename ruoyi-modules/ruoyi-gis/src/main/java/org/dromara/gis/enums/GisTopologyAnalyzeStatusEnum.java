package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS排口拓扑分析状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisTopologyAnalyzeStatusEnum {

    /**
     * 分析中。
     */
    ANALYZING("ANALYZING", "分析中"),

    /**
     * 已完成。
     */
    COMPLETED("COMPLETED", "已完成"),

    /**
     * 失败。
     */
    FAILED("FAILED", "失败");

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
        for (GisTopologyAnalyzeStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
