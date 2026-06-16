package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.enums.GisCommonStatusEnum;

/**
 * GIS主数据校验辅助。
 *
 * @author Liu Hao
 */
final class GisValidationSupport {

    private GisValidationSupport() {
    }

    /**
     * 校验通用状态值。
     *
     * @param status 状态值
     */
    static void validStatus(String status) {
        if (StringUtils.isNotBlank(status) && !GisCommonStatusEnum.isValid(status)) {
            throw new ServiceException("状态值不合法");
        }
    }

    /**
     * 校验经纬度必须成对填写且范围合法。
     *
     * @param longitude 经度
     * @param latitude  纬度
     */
    static void validCoordinate(Double longitude, Double latitude) {
        if ((longitude == null) != (latitude == null)) {
            throw new ServiceException("经纬度必须同时填写");
        }
        if (longitude != null && (longitude < -180D || longitude > 180D)) {
            throw new ServiceException("经度范围必须在-180到180之间");
        }
        if (latitude != null && (latitude < -90D || latitude > 90D)) {
            throw new ServiceException("纬度范围必须在-90到90之间");
        }
    }

    /**
     * 校验数值不能为负数。
     *
     * @param value     数值
     * @param fieldName 字段名称
     */
    static void validNonNegative(Double value, String fieldName) {
        if (value != null && value < 0D) {
            throw new ServiceException(fieldName + "不能为负数");
        }
    }

    /**
     * 校验整数不能为负数。
     *
     * @param value     整数
     * @param fieldName 字段名称
     */
    static void validNonNegative(Integer value, String fieldName) {
        if (value != null && value < 0) {
            throw new ServiceException(fieldName + "不能为负数");
        }
    }
}
