package org.dromara.gis.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * GIS视频平台类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum GisVideoPlatformTypeEnum {

    /**
     * GB28181。
     */
    GB28181("GB28181", "GB28181"),

    /**
     * 海康平台。
     */
    HIKVISION("HIKVISION", "海康平台"),

    /**
     * 大华平台。
     */
    DAHUA("DAHUA", "大华平台"),

    /**
     * 直播流。
     */
    STREAM_URL("STREAM_URL", "直播流"),

    /**
     * 其他。
     */
    OTHER("OTHER", "其他");

    /**
     * 平台编码。
     */
    private final String code;

    /**
     * 平台说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 平台编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (GisVideoPlatformTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
