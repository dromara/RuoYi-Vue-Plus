package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS用户标注可见范围枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMarkerVisibleScopeEnum {

    /**
     * 本人。
     */
    SELF("self", "本人"),

    /**
     * 同企业。
     */
    ENTERPRISE("enterprise", "同企业"),

    /**
     * 全平台。
     */
    PLATFORM("platform", "全平台");

    /**
     * 可见范围编码。
     */
    private final String code;

    /**
     * 可见范围说明。
     */
    private final String info;
}
