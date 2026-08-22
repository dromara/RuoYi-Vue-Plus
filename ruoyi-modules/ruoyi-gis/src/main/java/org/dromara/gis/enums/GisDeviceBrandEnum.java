package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS设备品牌枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeviceBrandEnum {

    /** FBOX设备品牌。 */
    FLEXEM("FLEXEM", "FBOX");

    private final String code;
    private final String info;
}
