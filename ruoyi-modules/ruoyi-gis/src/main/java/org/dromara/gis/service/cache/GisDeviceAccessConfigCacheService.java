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
     * 按配置编号和协议查询启用的接入配置。
     *
     * @param configCode 配置编号
     * @param protocolType 协议类型
     * @return 接入配置
     */
    @Cacheable(cacheNames = GisCacheNames.GIS_DEVICE_ACCESS_CONFIG, key = "#protocolType + ':' + #configCode",
        condition = "T(org.dromara.common.core.utils.StringUtils).isNotBlank(#configCode) && "
            + "T(org.dromara.common.core.utils.StringUtils).isNotBlank(#protocolType)")
    public GisDeviceAccessConfigVo selectEnabledByConfigCodeAndProtocol(String configCode, String protocolType) {
        if (StringUtils.isBlank(configCode) || StringUtils.isBlank(protocolType)) {
            return null;
        }
        return accessConfigMapper.selectEnabledByConfigCodeAndProtocol(configCode, protocolType);
    }

    /**
     * 按配置编号解析启用的HTTP接入配置ID。
     *
     * @param configCode 配置编号
     * @return 接入配置ID
     */
    public Long resolveEnabledHttpConfigId(String configCode) {
        if (StringUtils.isBlank(configCode)) {
            return null;
        }
        GisDeviceAccessConfigVo config = selectEnabledByConfigCodeAndProtocol(configCode, "HTTP");
        return config == null ? null : config.getConfigId();
    }

    /**
     * 清空设备接入配置缓存。
     */
    public void clearAll() {
        CacheUtils.clear(GisCacheNames.GIS_DEVICE_ACCESS_CONFIG);
    }
}
