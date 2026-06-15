package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS用户标注处理状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMarkerStatusEnum {

    /**
     * 待处理。
     */
    PENDING("pending", "待处理"),

    /**
     * 处理中。
     */
    PROCESSING("processing", "处理中"),

    /**
     * 已处理。
     */
    HANDLED("handled", "已处理"),

    /**
     * 已关闭。
     */
    CLOSED("closed", "已关闭");

    /**
     * 处理状态编码。
     */
    private final String code;

    /**
     * 处理状态说明。
     */
    private final String info;
}
