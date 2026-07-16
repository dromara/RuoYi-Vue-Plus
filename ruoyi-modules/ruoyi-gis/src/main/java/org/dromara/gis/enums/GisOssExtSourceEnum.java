package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS OSS扩展来源枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisOssExtSourceEnum {

    /**
     * GIS业务。
     */
    GIS("gis", "GIS业务");

    /**
     * 编码。
     */
    private final String code;

    /**
     * 描述。
     */
    private final String info;

    /**
     * 根据编码查询来源。
     *
     * @param code 编码
     * @return 来源
     */
    public static Optional<GisOssExtSourceEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .findFirst();
    }
}
