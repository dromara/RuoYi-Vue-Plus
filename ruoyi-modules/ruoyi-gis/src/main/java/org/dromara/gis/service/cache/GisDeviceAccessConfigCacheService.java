package org.dromara.gis.service.cache;

import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.CacheUtils;
import org.dromara.gis.constant.GisCacheNames;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * GIS设备接入配置缓存服务。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Service
public class GisDeviceAccessConfigCacheService {

    private final GisDeviceAccessConfigMapper accessConfigMapper;

    /**
     * 按配置编号解析启用的HTTP接入配置ID。
     *
     * @param configCode 配置编号
     * @return 接入配置ID
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_DEVICE_ACCESS_CONFIG, key = "#configCode",
        condition = "T(org.dromara.common.core.utils.StringUtils).isNotBlank(#configCode)")
    public Long resolveEnabledHttpConfigId(String configCode) {
        if (StringUtils.isBlank(configCode)) {
            return null;
        }
        GisDeviceAccessConfigVo config = accessConfigMapper.selectEnabledByConfigCode(configCode);
        return config == null ? null : config.getConfigId();
    }

    /**
     * 清空设备接入配置缓存。
     */
    public void clearAll() {
        CacheUtils.clear(GisCacheNames.GIS_DEVICE_ACCESS_CONFIG);
    }
}
