package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;
import java.util.Optional;

/**
 * SHP 导入方式枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisImportModeEnum {

    /**
     * 仅导入数据（写业务库，不发布图层）。
     */
    IMPORT("IMPORT", "仅导入数据"),

    /**
     * 仅发布图层（发布 GeoServer，不写业务库）。
     */
    PUBLISH("PUBLISH", "仅发布图层"),

    /**
     * 导入并发布（默认）。
     */
    IMPORT_PUBLISH("IMPORT_PUBLISH", "导入并发布");

    /**
     * 类型编码。
     */
    private final String code;

    /**
     * 类型说明。
     */
    private final String info;

    /**
     * 根据编码查询导入方式，未匹配时返回默认值（导入并发布）。
     *
     * @param code 类型编码
     * @return 导入方式枚举
     */
    public static GisImportModeEnum resolveOrDefault(String code) {
        return Arrays.stream(values())
            .filter(item -> item.getCode().equalsIgnoreCase(code))
            .findFirst()
            .orElse(IMPORT_PUBLISH);
    }

    /**
     * 根据编码查询导入方式。
     *
     * @param code 类型编码
     * @return 导入方式枚举
     */
    public static Optional<GisImportModeEnum> fromCode(String code) {
        return Arrays.stream(values())
            .filter(item -> item.getCode().equalsIgnoreCase(code))
            .findFirst();
    }
}
