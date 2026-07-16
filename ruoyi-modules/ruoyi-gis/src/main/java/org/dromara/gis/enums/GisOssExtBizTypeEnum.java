package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS OSS扩展业务类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisOssExtBizTypeEnum {

    /**
     * GIS通用附件。
     */
    GIS_ATTACHMENT("gis_attachment", "GIS通用附件");

    /**
     * 编码。
     */
    private final String code;

    /**
     * 描述。
     */
    private final String info;

    /**
     * 根据编码查询业务类型。
     *
     * @param code 编码
     * @return 业务类型
     */
    public static Optional<GisOssExtBizTypeEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .findFirst();
    }
}
