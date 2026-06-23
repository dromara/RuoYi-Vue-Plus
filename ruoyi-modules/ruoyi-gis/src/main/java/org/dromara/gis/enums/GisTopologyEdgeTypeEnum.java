package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS轻量拓扑关系类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisTopologyEdgeTypeEnum {

    /**
     * 上游。
     */
    UPSTREAM("UPSTREAM", "上游"),

    /**
     * 下游。
     */
    DOWNSTREAM("DOWNSTREAM", "下游"),

    /**
     * 接入。
     */
    CONNECT_TO("CONNECT_TO", "接入"),

    /**
     * 排向。
     */
    DRAIN_TO("DRAIN_TO", "排向"),

    /**
     * 关联。
     */
    RELATED("RELATED", "关联");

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
        for (GisTopologyEdgeTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 根据编码获取类型说明。
     *
     * @param code 类型编码
     * @return 类型说明
     */
    public static String getInfoByCode(String code) {
        for (GisTopologyEdgeTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return item.getInfo();
            }
        }
        return code;
    }
}
