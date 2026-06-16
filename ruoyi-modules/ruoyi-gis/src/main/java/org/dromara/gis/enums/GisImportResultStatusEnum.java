package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS导入结果状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisImportResultStatusEnum {

    /**
     * 成功。
     */
    SUCCESS("SUCCESS", "成功"),

    /**
     * 失败。
     */
    FAIL("FAIL", "失败");

    /**
     * 状态编码。
     */
    private final String code;

    /**
     * 状态说明。
     */
    private final String info;
}
