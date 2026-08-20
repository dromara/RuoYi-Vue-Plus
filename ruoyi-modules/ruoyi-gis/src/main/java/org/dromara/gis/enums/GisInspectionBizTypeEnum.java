package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * GIS检测记录关联对象类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisInspectionBizTypeEnum {

    /** 管网。 */
    PIPELINE("PIPELINE", "管网"),

    /** 管网节点。 */
    PIPELINE_NODE("PIPELINE_NODE", "管网节点");

    /** 编码。 */
    private final String code;

    /** 描述。 */
    private final String info;

    /**
     * 根据编码查询检测对象类型。
     *
     * @param code 编码
     * @return 检测对象类型
     */
    public static Optional<GisInspectionBizTypeEnum> fromCode(String code) {
        return Arrays.stream(values()).filter(item -> item.code.equals(code)).findFirst();
    }
}
