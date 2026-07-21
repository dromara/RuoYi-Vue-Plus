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
     * 判断同一设备类型下指标编码是否存在。
     *
     * @param deviceType 设备类型
     * @param metricCode 指标编码
     * @param excludeId 排除的指标配置ID
     * @return true 表示存在
     */
    default boolean existsByDeviceTypeAndMetricCode(
        String deviceType,
        String metricCode,
        Long deviceId,
        Long accessConfigId,
        String deviceBrand,
        String deviceModel,
        Long excludeId
    ) {
        return exists(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceType, deviceType)
            .eq(GisDeviceMetricConfig::getMetricCode, metricCode)
            .eq(deviceId != null, GisDeviceMetricConfig::getDeviceId, deviceId)
            .isNull(deviceId == null, GisDeviceMetricConfig::getDeviceId)
            .eq(accessConfigId != null, GisDeviceMetricConfig::getAccessConfigId, accessConfigId)
            .isNull(accessConfigId == null, GisDeviceMetricConfig::getAccessConfigId)
            .eq(StringUtils.isNotBlank(deviceBrand), GisDeviceMetricConfig::getDeviceBrand, deviceBrand)
            .isNull(StringUtils.isBlank(deviceBrand), GisDeviceMetricConfig::getDeviceBrand)
            .eq(StringUtils.isNotBlank(deviceModel), GisDeviceMetricConfig::getDeviceModel, deviceModel)
            .isNull(StringUtils.isBlank(deviceModel), GisDeviceMetricConfig::getDeviceModel)
            .ne(excludeId != null, GisDeviceMetricConfig::getMetricConfigId, excludeId));
    }

    /**
     * 查询启用的设备指标配置。
     *
     * @param deviceType 设备类型
     * @param metricCode 指标编码
     * @return 设备指标配置
     */
    default GisDeviceMetricConfigVo selectEnabledByDeviceTypeAndMetricCode(String deviceType, String metricCode) {
        return selectVoOne(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceType, deviceType)
            .eq(GisDeviceMetricConfig::getMetricCode, metricCode)
            .eq(GisDeviceMetricConfig::getStatus, "0"));
    }

    /**
     * 查询指定设备类型下启用的指标配置。
     *
     * @param deviceType 设备类型
     * @return 指标配置列表
     */
    default List<GisDeviceMetricConfigVo> selectEnabledByDeviceType(String deviceType) {
        return selectVoList(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceType, deviceType)
            .eq(GisDeviceMetricConfig::getStatus, "0")
            .orderByAsc(GisDeviceMetricConfig::getDisplayOrder)
            .orderByAsc(GisDeviceMetricConfig::getMetricConfigId));
    }

    /**
     * 查询当前设备作用域下启用的指标配置。
     *
     * @param device 监测设备
     * @param accessConfigId 接入配置ID
     * @return 指标配置列表
     */
    default List<GisDeviceMetricConfigVo> selectEnabledByDeviceScope(GisMonitorDeviceVo device, Long accessConfigId) {
        if (device == null || StringUtils.isBlank(device.getDeviceType())) {
            return List.of();
        }
        return selectVoList(Wrappers.lambdaQuery(GisDeviceMetricConfig.class)
            .eq(GisDeviceMetricConfig::getDeviceType, device.getDeviceType())
            .and(wrapper -> {
                wrapper.isNull(GisDeviceMetricConfig::getDeviceId);
                if (device.getDeviceId() != null) {
                    wrapper.or().eq(GisDeviceMetricConfig::getDeviceId, device.getDeviceId());
                }
            })
            .and(wrapper -> {
                wrapper.isNull(GisDeviceMetricConfig::getAccessConfigId);
                if (accessConfigId != null) {
                    wrapper.or().eq(GisDeviceMetricConfig::getAccessConfigId, accessConfigId);
                }
            })
            .and(wrapper -> {
                wrapper.isNull(GisDeviceMetricConfig::getDeviceBrand);
                if (StringUtils.isNotBlank(device.getDeviceBrand())) {
                    wrapper.or().eq(GisDeviceMetricConfig::getDeviceBrand, device.getDeviceBrand());
                }
            })
            .and(wrapper -> {
                wrapper.isNull(GisDeviceMetricConfig::getDeviceModel);
                if (StringUtils.isNotBlank(device.getDeviceModel())) {
                    wrapper.or().eq(GisDeviceMetricConfig::getDeviceModel, device.getDeviceModel());
                }
            })
            .eq(GisDeviceMetricConfig::getStatus, "0")
            .orderByAsc(GisDeviceMetricConfig::getDisplayOrder)
            .orderByAsc(GisDeviceMetricConfig::getMetricConfigId));
    }
}
