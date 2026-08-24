package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS排水户类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisEnterpriseTypeEnum {

    /** 公司排水户。 */
    COMPANY("COMPANY", "公司"),

    /** 小区排水户。 */
    RESIDENTIAL("RESIDENTIAL", "小区"),

    /** 公建排水户。 */
    PUBLIC("PUBLIC", "公建");

    private final String code;
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 类型编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisEnterpriseTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return true;
            }
        }
        return false;
    }
}
