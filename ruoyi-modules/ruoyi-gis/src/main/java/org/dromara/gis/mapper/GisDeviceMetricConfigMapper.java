package org.dromara.gis.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.apache.ibatis.annotations.Mapper;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;

import java.util.List;

/**
 * GIS设备指标配置Mapper接口。
 *
 * @author Liu Hao
 */
@Mapper
public interface GisDeviceMetricConfigMapper extends BaseMapperPlus<GisDeviceMetricConfig, GisDeviceMetricConfigVo> {

    /**
     * 判断同一品牌型号下指标编码是否存在。
     *
     * @param deviceBrand 设备品牌
     * @param deviceModel 设备型号
     * @param metricCode 指标编码
     * @param excludeId 排除的指标配置ID
     * @return true 表示存在
     */
    default boolean existsByBrandModelAndMetricCode(String deviceBrand, String deviceModel, String metricCode, Long excludeId) {
        return exists(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceBrand, deviceBrand)
            .eq(GisDeviceMetricConfig::getDeviceModel, deviceModel)
            .eq(GisDeviceMetricConfig::getMetricCode, metricCode)
            .ne(excludeId != null, GisDeviceMetricConfig::getMetricConfigId, excludeId));
    }

    /**
     * 查询启用的设备指标配置。
     *
     * @param deviceBrand 设备品牌
     * @param deviceModel 设备型号
     * @param metricCode 指标编码
     * @return 设备指标配置
     */
    default GisDeviceMetricConfigVo selectEnabledByBrandModelAndMetricCode(String deviceBrand, String deviceModel, String metricCode) {
        if (StringUtils.isBlank(deviceBrand) || StringUtils.isBlank(deviceModel) || StringUtils.isBlank(metricCode)) {
            return null;
        }
        return selectVoOne(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceBrand, deviceBrand)
            .eq(GisDeviceMetricConfig::getDeviceModel, deviceModel)
            .eq(GisDeviceMetricConfig::getMetricCode, metricCode)
            .eq(GisDeviceMetricConfig::getStatus, "0"));
    }

    /**
     * 查询指定品牌型号下启用的指标配置。
     *
     * @param device 监测设备
     * @return 指标配置列表
     */
    default List<GisDeviceMetricConfigVo> selectEnabledByDeviceBrandModel(GisMonitorDeviceVo device) {
        if (device == null || StringUtils.isBlank(device.getDeviceBrand()) || StringUtils.isBlank(device.getDeviceModel())) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceBrand, device.getDeviceBrand())
            .eq(GisDeviceMetricConfig::getDeviceModel, device.getDeviceModel())
            .eq(GisDeviceMetricConfig::getStatus, "0")
            .orderByAsc(GisDeviceMetricConfig::getDisplayOrder)
            .orderByAsc(GisDeviceMetricConfig::getMetricConfigId));
    }
}
