package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS弹窗数据来源枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisPopupDataSourceEnum {

    /**
     * 静态配置。
     */
    STATIC("static", "静态配置"),

    /**
     * 基础信息。
     */
    BASIC_INFO("basic_info", "基础信息"),

    /**
     * 懒加载接口。
     */
    LAZY_URL("lazy_url", "懒加载接口");

    /**
     * 数据来源编码。
     */
    private final String code;

    /**
     * 数据来源说明。
     */
    private final String info;
}
