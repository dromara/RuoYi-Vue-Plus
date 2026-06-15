package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS弹窗展示类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisPopupDisplayTypeEnum {

    /**
     * 标签页。
     */
    TAB("tab", "标签页"),

    /**
     * 分组。
     */
    GROUP("group", "分组"),

    /**
     * 字段。
     */
    FIELD("field", "字段"),

    /**
     * 懒加载表格。
     */
    LAZY_TABLE("lazy_table", "懒加载表格"),

    /**
     * 上下游拓扑。
     */
    TOPOLOGY("topology", "上下游拓扑");

    /**
     * 展示类型编码。
     */
    private final String code;

    /**
     * 展示类型说明。
     */
    private final String info;
}
