package org.dromara.gis.service.cache;

import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS设备接入配置缓存服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDeviceAccessConfigCacheServiceTest {

    @Test
    void resolveEnabledHttpConfigIdDelegatesToMapper() {
        GisDeviceAccessConfigMapper accessConfigMapper = mock(GisDeviceAccessConfigMapper.class);
        GisDeviceAccessConfigCacheService cacheService = new GisDeviceAccessConfigCacheService(accessConfigMapper);
        GisDeviceAccessConfigVo config = new GisDeviceAccessConfigVo();
        config.setConfigId(100L);
        when(accessConfigMapper.selectEnabledByConfigCode("HTTP_GENERIC_JSON")).thenReturn(config);

        Long configId = cacheService.resolveEnabledHttpConfigId("HTTP_GENERIC_JSON");

        assertThat(configId).isEqualTo(100L);
        verify(accessConfigMapper).selectEnabledByConfigCode("HTTP_GENERIC_JSON");
    }

    @Test
    void resolveEnabledHttpConfigIdReturnsNullWhenCodeBlank() {
        GisDeviceAccessConfigMapper accessConfigMapper = mock(GisDeviceAccessConfigMapper.class);
        GisDeviceAccessConfigCacheService cacheService = new GisDeviceAccessConfigCacheService(accessConfigMapper);

        Long configId = cacheService.resolveEnabledHttpConfigId(" ");

        assertThat(configId).isNull();
        verify(accessConfigMapper, never()).selectEnabledByConfigCode(" ");
    }
}
