package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Arrays;

/**
 * GIS图层几何类型枚举。
 * <p>与 gis_layer.geometry_type 列及 gis_layer_geometry_type 字典取值一致。</p>
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisLayerGeometryTypeEnum {

    /**
     * 点。
     */
    POINT("POINT", "点"),

    /**
     * 线。
     */
    LINESTRING("LINESTRING", "线"),

    /**
     * 面。
     */
    POLYGON("POLYGON", "面");

    /**
     * 编码。
     */
    private final String code;

    /**
     * 描述。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        return Arrays.stream(values()).anyMatch(item -> item.getCode().equals(code));
    }
}
