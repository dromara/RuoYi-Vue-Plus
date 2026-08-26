package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS管线节点是否满水枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisPipelineFullWaterEnum {

    /**
     * 满水。
     */
    FULL("FULL", "满水"),

    /**
     * 不满水。
     */
    NOT_FULL("NOT_FULL", "不满水");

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
        return fromCode(code).isPresent();
    }

    /**
     * 根据编码查询是否满水状态。
     *
     * @param code 类型编码
     * @return 是否满水状态
     */
    public static Optional<GisPipelineFullWaterEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.getCode().equals(code))
            .findFirst();
    }
}
