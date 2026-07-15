package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS设备采集模式枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeviceCollectModeEnum {

    /**
     * 主动拉取。
     */
    PULL("PULL", "主动拉取"),

    /**
     * 被动订阅。
     */
    SUBSCRIBE("SUBSCRIBE", "被动订阅"),

    /**
     * 手工录入。
     */
    MANUAL("MANUAL", "手工录入"),

    /**
     * Excel导入。
     */
    IMPORT("IMPORT", "Excel导入"),

    /**
     * 模拟数据。
     */
    SIMULATE("SIMULATE", "模拟数据");

    /**
     * 模式编码。
     */
    private final String code;

    /**
     * 模式说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 模式编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisDeviceCollectModeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
