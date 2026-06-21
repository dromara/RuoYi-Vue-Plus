package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS用户标注点处理状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMarkerProcessStatusEnum {

    /**
     * 待处理。
     */
    PENDING("PENDING", "待处理"),

    /**
     * 处理中。
     */
    PROCESSING("PROCESSING", "处理中"),

    /**
     * 已处理。
     */
    PROCESSED("PROCESSED", "已处理"),

    /**
     * 已关闭。
     */
    CLOSED("CLOSED", "已关闭");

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
        for (GisMarkerProcessStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 根据编码获取状态说明。
     *
     * @param code 状态编码
     * @return 状态说明
     */
    public static String getInfoByCode(String code) {
        for (GisMarkerProcessStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return item.getInfo();
            }
        }
        return code;
    }
}
