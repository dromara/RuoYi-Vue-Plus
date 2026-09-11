package org.dromara.system.enums;

import org.dromara.common.core.exception.ServiceException;

/**
 * OSS 文件引用状态筛选枚举。
 *
 * @author Liu Hao
 */
public enum OssRefStatusEnum {

    /**
     * 全部文件，与现状行为一致。
     */
    ALL,

    /**
     * 仅已被业务引用的文件。
     */
    REFERENCED,

    /**
     * 仅无任何业务引用的游离文件。
     */
    UNREFERENCED;

    /**
     * 解析引用状态，空值视为 {@link #ALL}。
     *
     * @param code 前端传入的引用状态
     * @return 引用状态
     */
    public static OssRefStatusEnum fromCode(String code) {
        if (code == null || code.isBlank()) {
            return ALL;
        }
        for (OssRefStatusEnum value : values()) {
            if (value.name().equalsIgnoreCase(code.trim())) {
                return value;
            }
        }
        throw new ServiceException("引用状态参数不正确");
    }
}
