package org.dromara.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 系统业务编码日期格式枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum SysBusinessCodeDateFormatEnum {

    /**
     * 年月日。
     */
    YYYYMMDD("yyyyMMdd"),

    /**
     * 年-月-日。
     */
    YYYY_MM_DD("yyyy-MM-dd"),

    /**
     * 年月。
     */
    YYYYMM("yyyyMM"),

    /**
     * 年。
     */
    YYYY("yyyy"),

    /**
     * 两位年年月日。
     */
    YYMMDD("yyMMdd"),

    /**
     * 年月日时分秒。
     */
    YYYYMMDDHHMMSS("yyyyMMddHHmmss");

    /**
     * 日期格式。
     */
    private final String format;

    /**
     * 判断日期格式是否合法。
     *
     * @param format 日期格式
     * @return true 表示合法
     */
    public static boolean isValid(String format) {
        for (SysBusinessCodeDateFormatEnum item : values()) {
            if (item.getFormat().equals(format)) {
                return true;
            }
        }
        return false;
    }
}
