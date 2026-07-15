package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS预警处置状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningStatusEnum {

    /**
     * 待处置。
     */
    PENDING("PENDING", "待处置"),

    /**
     * 处理中。
     */
    PROCESSING("PROCESSING", "处理中"),

    /**
     * 已处置。
     */
    PROCESSED("PROCESSED", "已处置"),

    /**
     * 已关闭。
     */
    CLOSED("CLOSED", "已关闭"),

    /**
     * 误报。
     */
    FALSE_POSITIVE("FALSE_POSITIVE", "误报");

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
        for (GisWarningStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
