package org.dromara.gis.service.cache;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.CacheUtils;
import org.dromara.gis.constant.GisCacheNames;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * GIS设备指标配置缓存服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceMetricConfigCacheService {

    private final GisDeviceMetricConfigMapper metricConfigMapper;

    /**
     * 查询指定设备品牌型号的启用指标配置。
     *
     * @param device 监测设备
     * @return 启用指标配置
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_DEVICE_METRIC_CONFIG,
        key = "'brandModel:' + #device.deviceBrand + ':' + #device.deviceModel",
        condition = "#device != null && T(org.dromara.common.core.utils.StringUtils).isNotBlank(#device.deviceBrand) && T(org.dromara.common.core.utils.StringUtils).isNotBlank(#device.deviceModel)")
    public GisCacheListValue<GisDeviceMetricConfigVo> selectEnabledByDeviceBrandModel(GisMonitorDeviceVo device) {
        return GisCacheListValue.of(Optional.ofNullable(metricConfigMapper.selectEnabledByDeviceBrandModel(device)).orElse(List.of()));
    }

    /**
     * 查询指定品牌型号和指标编码的启用指标配置。
     *
     * @param brand      设备品牌
     * @param model      设备型号
     * @param metricCode 指标编码
     * @return 启用指标配置
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_DEVICE_METRIC_CONFIG,
        key = "'metric:' + #brand + ':' + #model + ':' + #metricCode",
        condition = "T(org.dromara.common.core.utils.StringUtils).isNotBlank(#brand) && T(org.dromara.common.core.utils.StringUtils).isNotBlank(#model) && T(org.dromara.common.core.utils.StringUtils).isNotBlank(#metricCode)")
    public GisDeviceMetricConfigVo selectEnabledByBrandModelAndMetricCode(String brand, String model, String metricCode) {
        if (StringUtils.isBlank(brand) || StringUtils.isBlank(model) || StringUtils.isBlank(metricCode)) {
            return null;
        }
        return metricConfigMapper.selectEnabledByBrandModelAndMetricCode(brand, model, metricCode);
    }

    /**
     * 清空设备指标配置缓存。
     */
    public void clearAll() {
        CacheUtils.clear(GisCacheNames.GIS_DEVICE_METRIC_CONFIG);
    }
}
