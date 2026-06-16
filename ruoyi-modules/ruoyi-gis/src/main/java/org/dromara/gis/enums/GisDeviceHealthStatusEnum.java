package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS设备健康状态枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisDeviceHealthStatusEnum {

    /**
     * 在线。
     */
    ONLINE("ONLINE", "在线"),

    /**
     * 离线。
     */
    OFFLINE("OFFLINE", "离线"),

    /**
     * 异常。
     */
    ABNORMAL("ABNORMAL", "异常"),

    /**
     * 故障。
     */
    FAULT("FAULT", "故障");

    /**
     * 状态编码。
     */
    private final String code;

    /**
     * 状态说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 状态编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisDeviceHealthStatusEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
