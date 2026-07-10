package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
/**
 * 管网流量方向枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisPipelineFlowDirectionEnum {
    /**
     * 雨水排口。
     */
    WITH("1", "顺"),

    /**
     * 污水排口。
     */
    AGAINST("0", "逆");

    /**
     * 类型编码。
     */
    private final String code;

    /**
     * 类型说明。
     */
    private final String info;

}
