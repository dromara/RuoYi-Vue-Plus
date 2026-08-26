package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisDeviceCollectTask;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBo;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBoToGisDeviceAccessConfigMapper;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBoToGisDeviceAccessConfigMapperImpl;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBoToGisDeviceCollectTaskMapper;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBoToGisDeviceCollectTaskMapperImpl;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBoToGisDeviceMetricConfigMapper;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBoToGisDeviceMetricConfigMapperImpl;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceCollectTaskMapper;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.cache.GisDeviceAccessConfigCacheService;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.support.GisMetricValueConvertService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.Collection;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS三期设备配置服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisDeviceConfigServiceImplTest.TestConfig.class)
class GisDeviceConfigServiceImplTest {

    @Autowired
    private GisDeviceAccessConfigMapper accessConfigMapper;

    @Autowired
    private GisDeviceMetricConfigMapper metricConfigMapper;

    @Autowired
    private GisMonitorDeviceMapper monitorDeviceMapper;

    @Autowired
    private GisDeviceCollectTaskMapper collectTaskMapper;

    @Autowired
    private GisDeviceAccessConfigServiceImpl accessConfigService;

    @Autowired
    private GisDeviceMetricConfigServiceImpl metricConfigService;

    @Autowired
    private GisDeviceCollectTaskServiceImpl collectTaskService;

    /**
     * 重置Mock。
     */
    @BeforeEach
    void resetMock() {
        reset(accessConfigMapper, metricConfigMapper, monitorDeviceMapper, collectTaskMapper);
    }

    /**
     * 接入配置拒绝重复编号和非法协议。
     */
    @Test
    void accessConfigRejectsDuplicateCodeAndInvalidProtocol() {
        GisDeviceAccessConfigBo bo = new GisDeviceAccessConfigBo();
        bo.setConfigCode("AC-001");
        bo.setConfigName("测试HTTP平台");
        bo.setAccessMode("PLATFORM");
        bo.setProtocolType("BAD");
        bo.setAuthType("NONE");
        bo.setEnabled("0");
        bo.setStatus("0");

        assertThatThrownBy(() -> accessConfigService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("协议类型不合法");

        bo.setProtocolType("HTTP");
        when(accessConfigMapper.existsByConfigCode("AC-001", null)).thenReturn(true);

        assertThatThrownBy(() -> accessConfigService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("接入配置编号已存在");
    }

    /**
     * 指标配置拒绝非法数值范围和重复指标编码。
     */
    @Test
    void metricConfigRejectsInvalidRangeAndDuplicateMetric() {
        GisDeviceMetricConfigBo bo = new GisDeviceMetricConfigBo();
        bo.setDeviceBrand("SCJ");
        bo.setDeviceModel("RTU01");
        bo.setMetricCode("FLOW");
        bo.setMetricName("瞬时流量");
        bo.setDataType("NUMBER");
        bo.setMinValue(100D);
        bo.setMaxValue(10D);
        bo.setWarningEnabled("1");
        bo.setStatus("0");

        assertThatThrownBy(() -> metricConfigService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("最大合法值不能小于最小合法值");

        bo.setMinValue(0D);
        when(metricConfigMapper.existsByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW", null)).thenReturn(true);

        assertThatThrownBy(() -> metricConfigService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("同一品牌型号下指标编码已存在");
    }

    /**
     * 指标配置默认记录历史数据。
     */
    @Test
    void metricConfigDefaultsHistoryEnabledToYes() {
        GisDeviceMetricConfigBo bo = validMetricConfigBo();
        when(metricConfigMapper.existsByBrandModelAndMetricCode("SCJ", "RTU01", "FLOW", null)).thenReturn(false);
        when(metricConfigMapper.insert(any(GisDeviceMetricConfig.class))).thenAnswer(invocation -> {
            GisDeviceMetricConfig entity = invocation.getArgument(0);
            assertThat(entity.getHistoryEnabled()).isEqualTo("0");
            return 1;
        });

        assertThat(metricConfigService.insertByBo(bo)).isTrue();
    }

    /**
     * 指标配置拒绝非法历史记录状态。
     */
    @Test
    void metricConfigRejectsInvalidHistoryEnabled() {
        GisDeviceMetricConfigBo bo = validMetricConfigBo();
        bo.setHistoryEnabled("2");

        assertThatThrownBy(() -> metricConfigService.insertByBo(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("状态值不合法");
    }

    /**
     * 构造合法指标配置。
     *
     * @return 指标配置
     */
    private GisDeviceMetricConfigBo validMetricConfigBo() {
        GisDeviceMetricConfigBo bo = new GisDeviceMetricConfigBo();
        bo.setDeviceBrand("SCJ");
        bo.setDeviceModel("RTU01");
        bo.setMetricCode("FLOW");
        bo.setMetricName("瞬时流量");
        bo.setDataType("NUMBER");
        bo.setWarningEnabled("1");
        bo.setStatus("0");
        return bo;
    }

    /**
     * 指标配置分页按品牌型号返回，不再补齐设备对象和接入配置对象。
     */
    @Test
    void metricConfigPageUsesBrandModelScopeOnly() {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricConfigId(1L);
        metric.setDeviceBrand("SCJ");
        metric.setDeviceModel("RTU01");
        Page<GisDeviceMetricConfigVo> page = new Page<>();
        page.setRecords(List.of(metric));
        page.setTotal(1);
        when(metricConfigMapper.selectVoPage(any(), any())).thenReturn(page);

        Collection<GisDeviceMetricConfigVo> rows = metricConfigService.queryPageList(new GisDeviceMetricConfigBo(), new org.dromara.common.mybatis.core.page.PageQuery()).getRows();

        assertThat(rows).singleElement().satisfies(item -> {
            assertThat(item.getDeviceBrand()).isEqualTo("SCJ");
            assertThat(item.getDeviceModel()).isEqualTo("RTU01");
        });
    }

    /**
     * 无真实设备阶段手动执行采集任务只记录未执行结果。
     */
    @Test
    void collectTaskRunOnceRecordsNotExecutedWhenRealDeviceIsUnavailable() {
        GisDeviceCollectTask task = new GisDeviceCollectTask();
        task.setTaskId(10L);
        task.setTaskCode("TASK-001");
        task.setDeviceId(20L);
        task.setAccessConfigId(30L);
        task.setEnabled("0");
        task.setStatus("0");

        when(collectTaskMapper.selectById(10L)).thenReturn(task);
        when(collectTaskMapper.updateById(ArgumentMatchers.<GisDeviceCollectTask>any())).thenReturn(1);

        Boolean result = collectTaskService.runOnce(10L);

        assertThat(result).isTrue();
        verify(collectTaskMapper).updateById(ArgumentMatchers.<GisDeviceCollectTask>argThat(update ->
            "NOT_EXECUTED".equals(update.getLastResultStatus())
                && update.getLastCollectTime() != null
                && update.getNextCollectTime() != null
        ));
    }

    /**
     * 测试配置。
     */
    @Configuration
    static class TestConfig {

        /**
         * 接入配置Mapper。
         *
         * @return 接入配置Mapper
         */
        @Bean
        GisDeviceAccessConfigMapper accessConfigMapper() {
            return mock(GisDeviceAccessConfigMapper.class);
        }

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
         * 采集任务Mapper。
         *
         * @return 采集任务Mapper
         */
        @Bean
        GisDeviceCollectTaskMapper collectTaskMapper() {
            return mock(GisDeviceCollectTaskMapper.class);
        }

        /**
         * 接入配置缓存服务。
         *
         * @return 接入配置缓存服务
         */
        @Bean
        GisDeviceAccessConfigCacheService accessConfigCacheService() {
            return mock(GisDeviceAccessConfigCacheService.class);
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
         * 接入配置服务。
         *
         * @param accessConfigMapper 接入配置Mapper
         * @param accessConfigCacheService 接入配置缓存服务
         * @return 接入配置服务
         */
        @Bean
        GisDeviceAccessConfigServiceImpl accessConfigService(
            GisDeviceAccessConfigMapper accessConfigMapper,
            GisDeviceAccessConfigCacheService accessConfigCacheService
        ) {
            return new GisDeviceAccessConfigServiceImpl(accessConfigMapper, accessConfigCacheService);
        }

        /**
         * 指标配置服务。
         *
         * @param metricConfigMapper 指标配置Mapper
         * @param metricConfigCacheService 指标配置缓存服务
         * @param metricValueConvertService 指标值SpEL换算服务
         * @return 指标配置服务
         */
        @Bean
        GisDeviceMetricConfigServiceImpl metricConfigService(
            GisDeviceMetricConfigMapper metricConfigMapper,
            GisDeviceMetricConfigCacheService metricConfigCacheService,
            GisMetricValueConvertService metricValueConvertService
        ) {
            return new GisDeviceMetricConfigServiceImpl(
                metricConfigMapper, metricConfigCacheService, metricValueConvertService);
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
         * 监测设备Mapper。
         *
         * @return 监测设备Mapper
         */
        @Bean
        GisMonitorDeviceMapper monitorDeviceMapper() {
            return mock(GisMonitorDeviceMapper.class);
        }

        /**
         * 采集任务服务。
         *
         * @param collectTaskMapper 采集任务Mapper
         * @return 采集任务服务
         */
        @Bean
        GisDeviceCollectTaskServiceImpl collectTaskService(GisDeviceCollectTaskMapper collectTaskMapper) {
            return new GisDeviceCollectTaskServiceImpl(collectTaskMapper);
        }

        /**
         * 接入配置转换器。
         *
         * @return 接入配置转换器
         */
        @Bean
        GisDeviceAccessConfigBoToGisDeviceAccessConfigMapper accessConfigBoMapper() {
            return new GisDeviceAccessConfigBoToGisDeviceAccessConfigMapperImpl();
        }

        /**
         * 指标配置转换器。
         *
         * @return 指标配置转换器
         */
        @Bean
        GisDeviceMetricConfigBoToGisDeviceMetricConfigMapper metricConfigBoMapper() {
            return new GisDeviceMetricConfigBoToGisDeviceMetricConfigMapperImpl();
        }

        /**
         * 采集任务转换器。
         *
         * @return 采集任务转换器
         */
        @Bean
        GisDeviceCollectTaskBoToGisDeviceCollectTaskMapper collectTaskBoMapper() {
            return new GisDeviceCollectTaskBoToGisDeviceCollectTaskMapperImpl();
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
