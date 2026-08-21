package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.service.cache.GisDeviceAccessConfigCacheService;
import org.springframework.stereotype.Component;

/**
 * HTTP设备接入配置解析器。
 *
 * @author Liu Hao
 */
@RequiredArgsConstructor
@Component
public class GisHttpDeviceAccessConfigResolver {

    private final GisDeviceAccessConfigCacheService accessConfigCacheService;

    /**
     * 按配置编号解析接入配置ID。
     *
     * @param configCode 配置编号
     * @return 接入配置ID
     */
    public Long resolveId(String configCode) {
        GisDeviceAccessConfigVo config = resolveConfig(configCode);
        return config == null ? null : config.getConfigId();
    }

    /**
     * 按配置编号解析接入配置。
     *
     * @param configCode 配置编号
     * @return 接入配置
     */
    public GisDeviceAccessConfigVo resolveConfig(String configCode) {
        return accessConfigCacheService.selectEnabledByConfigCodeAndProtocol(configCode, "HTTP");
    }
}
