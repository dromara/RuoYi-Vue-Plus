package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS管网施工方式枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisPipelineConstructionMethodEnum {

    /**
     * 明挖。
     */
    OPEN_CUT("OPEN_CUT", "明挖"),

    /**
     * 顶管。
     */
    PIPE_JACKING("PIPE_JACKING", "顶管"),

    /**
     * 拖拉管。
     */
    DIRECTIONAL_DRILLING("DIRECTIONAL_DRILLING", "拖拉管");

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
     * 根据编码查询施工方式。
     *
     * @param code 类型编码
     * @return 施工方式
     */
    public static Optional<GisPipelineConstructionMethodEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.getCode().equals(code))
            .findFirst();
    }
}
