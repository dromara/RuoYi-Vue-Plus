package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS资料归档关联对象类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisArchiveTargetTypeEnum {

    /**
     * 企业。
     */
    ENTERPRISE("enterprise", "企业"),

    /**
     * 排口。
     */
    OUTFALL("outfall", "排口"),

    /**
     * 应急池。
     */
    EMERGENCY_POOL("emergency_pool", "应急池");

    /**
     * 关联对象类型编码。
     */
    private final String code;

    /**
     * 关联对象类型说明。
     */
    private final String info;
}
