package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS预警规则范围枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisWarningRuleScopeEnum {

    /**
     * 指标数据。
     */
    METRIC_DATA("METRIC_DATA", "指标数据"),

    /**
     * 设备状态。
     */
    DEVICE_STATUS("DEVICE_STATUS", "设备状态");

    /**
     * 编码。
     */
    private final String code;

    /**
     * 说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisWarningRuleScopeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
