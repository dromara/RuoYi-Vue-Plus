package org.dromara.system.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 系统业务编码段类型枚举。
 *
 * @author Liu Hao
 */
@Getter
@AllArgsConstructor
public enum SysBusinessCodeSegmentTypeEnum {

    /**
     * 随机码。
     */
    RANDOM("RANDOM", "随机码"),

    /**
     * 常量。
     */
    CONSTANT("CONSTANT", "常量"),

    /**
     * 系统日期。
     */
    SYSTEM_DATE("SYSTEM_DATE", "系统日期"),

    /**
     * 业务对象字段。
     */
    BUSINESS_FIELD("BUSINESS_FIELD", "业务对象字段"),

    /**
     * 流水号。
     */
    SEQUENCE("SEQUENCE", "流水号");

    /**
     * 类型编码。
     */
    private final String code;

    /**
     * 类型说明。
     */
    private final String info;

    /**
     * 判断编码是否合法。
     *
     * @param code 类型编码
     * @return true 表示合法
     */
    public static boolean isValid(String code) {
        for (SysBusinessCodeSegmentTypeEnum item : values()) {
            if (item.getCode().equals(code)) {
                return true;
            }
        }
        return false;
    }
}
