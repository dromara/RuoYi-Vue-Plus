package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS管网与节点归属信息枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisPipelineOwnerTypeEnum {

    /**
     * 市政。
     */
    MUNICIPAL("MUNICIPAL", "市政");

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
     * 根据编码查询归属信息类型。
     *
     * @param code 类型编码
     * @return 归属信息类型
     */
    public static Optional<GisPipelineOwnerTypeEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.getCode().equals(code))
            .findFirst();
    }
}
