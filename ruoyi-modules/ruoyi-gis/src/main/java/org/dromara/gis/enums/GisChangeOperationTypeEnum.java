package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS业务变更操作类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisChangeOperationTypeEnum {

    /**
     * 新增。
     */
    INSERT("INSERT", "新增"),

    /**
     * 修改。
     */
    UPDATE("UPDATE", "修改"),

    /**
     * 删除。
     */
    DELETE("DELETE", "删除"),

    /**
     * 启用。
     */
    ENABLE("ENABLE", "启用"),

    /**
     * 禁用。
     */
    DISABLE("DISABLE", "禁用"),

    /**
     * 导入。
     */
    IMPORT("IMPORT", "导入"),

    /**
     * 导出。
     */
    EXPORT("EXPORT", "导出");

    /**
     * 操作编码。
     */
    private final String code;

    /**
     * 操作说明。
     */
    private final String info;
}
