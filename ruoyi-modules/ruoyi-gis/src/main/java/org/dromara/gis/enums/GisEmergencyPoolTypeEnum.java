package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS应急池类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisEmergencyPoolTypeEnum {

    /**
     * 企业应急池。
     */
    ENTERPRISE("enterprise", "企业应急池"),

    /**
     * 公共应急池。
     */
    PUBLIC("public", "公共应急池");

    /**
     * 应急池类型编码。
     */
    private final String code;

    /**
     * 应急池类型说明。
     */
    private final String info;
}
