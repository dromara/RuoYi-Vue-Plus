package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS排水节点类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisPipelineNodeTypeEnum {

    /**
     * 检查井。
     */
    INSPECTION_WELL("INSPECTION_WELL", "检查井"),

    /**
     * 雨水井。
     */
    RAIN_WELL("RAIN_WELL", "雨水井"),

    /**
     * 污水井。
     */
    SEWAGE_WELL("SEWAGE_WELL", "污水井"),

    /**
     * 管网端点。
     */
    PIPELINE_ENDPOINT("PIPELINE_ENDPOINT", "管网端点"),

    /**
     * 其他节点。
     */
    OTHER("OTHER", "其他");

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
        for (GisPipelineNodeTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
