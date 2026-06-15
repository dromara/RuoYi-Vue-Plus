package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS资料可见范围枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisArchiveVisibleScopeEnum {

    /**
     * 企业可见。
     */
    ENTERPRISE("enterprise", "企业可见"),

    /**
     * 内部可见。
     */
    INTERNAL("internal", "内部可见"),

    /**
     * 全部可见。
     */
    ALL("all", "全部可见");

    /**
     * 可见范围编码。
     */
    private final String code;

    /**
     * 可见范围说明。
     */
    private final String info;
}
