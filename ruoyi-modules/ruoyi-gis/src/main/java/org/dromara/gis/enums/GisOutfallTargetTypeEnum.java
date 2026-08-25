package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

/**
 * GIS排口所属对象类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisOutfallTargetTypeEnum {

    /** 河道。 */
    RIVER("RIVER", "河道"),

    /** 公建。 */
    PUBLIC("PUBLIC", "公建"),

    /** 小区。 */
    RESIDENTIAL("RESIDENTIAL", "小区"),

    /** 企业。 */
    COMPANY("COMPANY", "企业");

    /**
     * 类型编码。
     */
    private final String code;

    /**
     * 类型说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 类型编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisOutfallTargetTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断是否为企业类所属对象（企业、公建、小区共用排水户数据）。
     *
     * @param code 类型编码
     * @return true 表示企业类
     */
    public static boolean isEnterpriseType(String code) {
        return PUBLIC.getCode().equals(code)
            || RESIDENTIAL.getCode().equals(code)
            || COMPANY.getCode().equals(code);
    }

    /**
     * 获取企业类所属对象编码集合。
     *
     * @return 企业类编码集合
     */
    public static List<String> enterpriseCodes() {
        return List.of(COMPANY.getCode(), PUBLIC.getCode(), RESIDENTIAL.getCode());
    }
}
