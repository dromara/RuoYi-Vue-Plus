package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS排水户等级枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDrainageUserLevelEnum {

    /**
     * 一般排水户。
     */
    NORMAL("NORMAL", "一般"),

    /**
     * 重点排水户。
     */
    KEY("KEY", "重点");

    /**
     * 等级编码。
     */
    private final String code;

    /**
     * 等级说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 等级编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        return fromCode(code).isPresent();
    }

    /**
     * 根据编码查询排水户等级。
     *
     * @param code 等级编码
     * @return 排水户等级
     */
    public static Optional<GisDrainageUserLevelEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.getCode().equals(code))
            .findFirst();
    }
}
