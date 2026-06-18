package org.dromara.gis.service.impl;

import io.github.linpeilie.Converter;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisMapLayerConfig;
import org.dromara.gis.domain.bo.GisMapLayerConfigBo;
import org.dromara.gis.mapper.GisMapLayerConfigMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS地图图层配置服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisMapLayerConfigServiceImplTest.TestConfig.class)
class GisMapLayerConfigServiceImplTest {

    @jakarta.annotation.Resource
    private GisMapLayerConfigMapper layerConfigMapper;

    @jakarta.annotation.Resource
    private GisMapLayerConfigServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(layerConfigMapper);
    }

    @Test
    void insertRejectsDuplicateLayerCode() {
        GisMapLayerConfigBo bo = buildBo();
        when(layerConfigMapper.existsByLayerCode("enterprise", null)).thenReturn(true);

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("图层编码已存在");

        verify(layerConfigMapper, never()).insert(any(GisMapLayerConfig.class));
    }

    @Test
    void insertRejectsUnsupportedLayerType() {
        GisMapLayerConfigBo bo = buildBo();
        bo.setLayerType("RASTER");

        assertThatThrownBy(() -> service.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("图层类型不正确");
    }

    @Test
    void updateStatusRejectsInvalidStatus() {
        assertThatThrownBy(() -> service.updateStatus(1L, "9"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("状态值不合法");
    }

    private GisMapLayerConfigBo buildBo() {
        GisMapLayerConfigBo bo = new GisMapLayerConfigBo();
        bo.setLayerCode("enterprise");
        bo.setLayerName("企业/排水户");
        bo.setLayerType("POINT");
        bo.setBizType("ENTERPRISE");
        bo.setDefaultVisible("1");
        bo.setColor("#2f80ed");
        bo.setSortOrder(1);
        bo.setStatus("0");
        return bo;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMapLayerConfigMapper layerConfigMapper() {
            return mock(GisMapLayerConfigMapper.class);
        }

        @Bean
        GisMapLayerConfigServiceImpl gisMapLayerConfigService(GisMapLayerConfigMapper layerConfigMapper) {
            return new GisMapLayerConfigServiceImpl(layerConfigMapper);
        }

        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        @Bean
        Converter converter() {
            return new Converter(new GisTestConverterFactory());
        }
    }
}
