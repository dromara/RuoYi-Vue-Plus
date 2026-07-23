package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.dromara.common.core.utils.StringUtils;

/**
 * GIS监测数据时间粒度枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisMonitorDataTimeTypeEnum {

    /**
     * 分钟值。
     */
    MINUTE("MINUTE", "分钟值"),

    /**
     * 小时值。
     */
    HOUR("HOUR", "小时值"),

    /**
     * 日均值。
     */
    DAY("DAY", "日均值");

    /**
     * 类型编码。
     */
    private final String code;

    /**
     * 类型说明。
     */
    private final String info;

    /**
     * 解析时间粒度，空值和未知值默认按分钟值处理。
     *
     * @param code 类型编码
     * @return 时间粒度
     */
    public static GisMonitorDataTimeTypeEnum parse(String code) {
        if (StringUtils.isBlank(code)) {
            return MINUTE;
        }
        for (GisMonitorDataTimeTypeEnum item : values()) {
            if (item.getCode().equalsIgnoreCase(code)) {
                return item;
            }
        }
        return MINUTE;
    }
}
