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

    /**
     * 校验通用查询按协议和配置编号委托Mapper。
     */
    @Test
    void selectEnabledByConfigCodeAndProtocolDelegatesToMapper() {
        GisDeviceAccessConfigMapper accessConfigMapper = mock(GisDeviceAccessConfigMapper.class);
        GisDeviceAccessConfigCacheService cacheService = new GisDeviceAccessConfigCacheService(accessConfigMapper);
        GisDeviceAccessConfigVo config = new GisDeviceAccessConfigVo();
        when(accessConfigMapper.selectEnabledByConfigCodeAndProtocol("HJ212_2017_TCP", "HJ212"))
            .thenReturn(config);

        GisDeviceAccessConfigVo result = cacheService.selectEnabledByConfigCodeAndProtocol(
            "HJ212_2017_TCP", "HJ212");

        assertThat(result).isSameAs(config);
        verify(accessConfigMapper).selectEnabledByConfigCodeAndProtocol("HJ212_2017_TCP", "HJ212");
    }

    /**
     * 校验协议或配置编号为空时不访问Mapper。
     */
    @Test
    void selectEnabledByConfigCodeAndProtocolReturnsNullWhenArgumentsBlank() {
        GisDeviceAccessConfigMapper accessConfigMapper = mock(GisDeviceAccessConfigMapper.class);
        GisDeviceAccessConfigCacheService cacheService = new GisDeviceAccessConfigCacheService(accessConfigMapper);

        assertThat(cacheService.selectEnabledByConfigCodeAndProtocol(" ", "HJ212")).isNull();
        assertThat(cacheService.selectEnabledByConfigCodeAndProtocol("HJ212_2017_TCP", " ")).isNull();

        verify(accessConfigMapper, never()).selectEnabledByConfigCodeAndProtocol(" ", "HJ212");
        verify(accessConfigMapper, never()).selectEnabledByConfigCodeAndProtocol("HJ212_2017_TCP", " ");
    }

    /**
     * 校验HTTP兼容方法仍返回启用配置ID。
     */
    @Test
    void resolveEnabledHttpConfigIdDelegatesToMapper() {
        GisDeviceAccessConfigMapper accessConfigMapper = mock(GisDeviceAccessConfigMapper.class);
        GisDeviceAccessConfigCacheService cacheService = new GisDeviceAccessConfigCacheService(accessConfigMapper);
        GisDeviceAccessConfigVo config = new GisDeviceAccessConfigVo();
        config.setConfigId(100L);
        when(accessConfigMapper.selectEnabledByConfigCodeAndProtocol("HTTP_GENERIC_JSON", "HTTP"))
            .thenReturn(config);

        Long configId = cacheService.resolveEnabledHttpConfigId("HTTP_GENERIC_JSON");

        assertThat(configId).isEqualTo(100L);
        verify(accessConfigMapper).selectEnabledByConfigCodeAndProtocol("HTTP_GENERIC_JSON", "HTTP");
    }

    /**
     * 校验HTTP兼容方法在配置编号为空时不访问Mapper。
     */
    @Test
    void resolveEnabledHttpConfigIdReturnsNullWhenCodeBlank() {
        GisDeviceAccessConfigMapper accessConfigMapper = mock(GisDeviceAccessConfigMapper.class);
        GisDeviceAccessConfigCacheService cacheService = new GisDeviceAccessConfigCacheService(accessConfigMapper);

        Long configId = cacheService.resolveEnabledHttpConfigId(" ");

        assertThat(configId).isNull();
        verify(accessConfigMapper, never()).selectEnabledByConfigCodeAndProtocol(" ", "HTTP");
    }
}
