package org.dromara.common.core.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * OSS扩展业务类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum OssExtBizTypeEnum {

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
    public static Optional<OssExtBizTypeEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.code.equals(code))
            .findFirst();
    }
}
