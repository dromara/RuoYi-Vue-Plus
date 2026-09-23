package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.support.GisMetricValueConvertService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS设备指标配置Service测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisDeviceMetricConfigServiceImplTest.TestConfig.class)
class GisDeviceMetricConfigServiceImplTest {

    @Autowired
    private GisDeviceMetricConfigMapper metricConfigMapper;

    @Autowired
    private GisDeviceMetricConfigCacheService metricConfigCacheService;

    @Autowired
    private GisDeviceMetricConfigServiceImpl service;

    @BeforeEach
    void resetMock() {
        reset(metricConfigMapper, metricConfigCacheService);
    }

    @Test
    void insertAcceptsValidConvertExpression() {
        when(metricConfigMapper.existsByBrandModelAndMetricCode(anyString(), anyString(), anyString(), any()))
            .thenReturn(false);
        when(metricConfigMapper.insert(any(GisDeviceMetricConfig.class))).thenReturn(1);

        assertThatCode(() -> service.insertByBo(bo("value * 0.01"))).doesNotThrowAnyException();
    }

    @Test
    void insertRejectsInvalidConvertExpression() {
        assertThatThrownBy(() -> service.insertByBo(bo("value *")))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("指标换算表达式不合法");
    }

    @Test
    void updateStatusWritesOnlyStatusAndClearsCache() {
        when(metricConfigMapper.updateById(any(GisDeviceMetricConfig.class))).thenReturn(1);

        assertThat(service.updateStatus(9L, "1")).isTrue();

        ArgumentCaptor<GisDeviceMetricConfig> captor = ArgumentCaptor.forClass(GisDeviceMetricConfig.class);
        verify(metricConfigMapper).updateById(captor.capture());
        GisDeviceMetricConfig update = captor.getValue();
        assertThat(update.getMetricConfigId()).isEqualTo(9L);
        assertThat(update.getStatus()).isEqualTo("1");
        assertThat(update.getDeviceBrand()).isNull();
        assertThat(update.getDeviceModel()).isNull();
        assertThat(update.getMetricCode()).isNull();
        assertThat(update.getMetricName()).isNull();
        verify(metricConfigCacheService).clearAll();
    }

    @Test
    void updateStatusSkipsCacheClearWhenNothingUpdated() {
        when(metricConfigMapper.updateById(any(GisDeviceMetricConfig.class))).thenReturn(0);

        assertThat(service.updateStatus(9L, "0")).isFalse();
        verify(metricConfigCacheService, never()).clearAll();
    }

    @Test
    void updateStatusRejectsIllegalStatus() {
        assertThatThrownBy(() -> service.updateStatus(9L, "2"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("状态值不合法");
        verify(metricConfigMapper, never()).updateById(any(GisDeviceMetricConfig.class));
    }

    private GisDeviceMetricConfigBo bo(String convertExpr) {
        GisDeviceMetricConfigBo bo = new GisDeviceMetricConfigBo();
        bo.setDeviceBrand("FBOX");
        bo.setDeviceModel("PUMP");
        bo.setMetricCode("A_VOLTAGE");
        bo.setMetricName("A相电压");
        bo.setDataType("NUMBER");
        bo.setConvertExpr(convertExpr);
        return bo;
    }

    /**
     * 测试配置。
     */
    @Configuration
    static class TestConfig {

        /**
         * 指标配置Mapper。
         *
         * @return 指标配置Mapper
         */
        @Bean
        GisDeviceMetricConfigMapper metricConfigMapper() {
            return mock(GisDeviceMetricConfigMapper.class);
        }

        /**
         * 指标配置缓存服务。
         *
         * @return 指标配置缓存服务
         */
        @Bean
        GisDeviceMetricConfigCacheService metricConfigCacheService() {
            return mock(GisDeviceMetricConfigCacheService.class);
        }

        /**
         * 指标值SpEL换算服务。
         *
         * @return 换算服务
         */
        @Bean
        GisMetricValueConvertService metricValueConvertService() {
            return new GisMetricValueConvertService();
        }

        /**
         * 指标配置Service。
         *
         * @param metricConfigMapper       指标配置Mapper
         * @param metricConfigCacheService 指标配置缓存服务
         * @param metricValueConvertService 指标值SpEL换算服务
         * @return 指标配置Service
         */
        @Bean
        GisDeviceMetricConfigServiceImpl service(
            GisDeviceMetricConfigMapper metricConfigMapper,
            GisDeviceMetricConfigCacheService metricConfigCacheService,
            GisMetricValueConvertService metricValueConvertService
        ) {
            return new GisDeviceMetricConfigServiceImpl(
                metricConfigMapper, metricConfigCacheService, metricValueConvertService);
        }

        /**
         * Spring工具。
         *
         * @return Spring工具
         */
        @Bean
        static SpringUtils springUtils() {
            return new SpringUtils();
        }

        /**
         * MapStruct Plus转换器。
         *
         * @param applicationContext Spring上下文
         * @return 转换器
         */
        @Bean
        io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
            return new io.github.linpeilie.Converter(new GisTestConverterFactory());
        }
    }
}
