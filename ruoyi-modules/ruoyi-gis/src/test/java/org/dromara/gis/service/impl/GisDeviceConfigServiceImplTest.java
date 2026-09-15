package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.SpringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.gis.domain.GisDeviceCollectTask;
import org.dromara.gis.domain.GisDeviceMetricConfig;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBo;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBoToGisDeviceAccessConfigMapper;
import org.dromara.gis.domain.bo.GisDeviceAccessConfigBoToGisDeviceAccessConfigMapperImpl;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBo;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBoToGisDeviceCollectTaskMapper;
import org.dromara.gis.domain.bo.GisDeviceCollectTaskBoToGisDeviceCollectTaskMapperImpl;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBo;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBoToGisDeviceMetricConfigMapper;
import org.dromara.gis.domain.bo.GisDeviceMetricConfigBoToGisDeviceMetricConfigMapperImpl;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceCollectTaskVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceCollectTaskMapper;
import org.dromara.gis.mapper.GisDeviceMetricConfigMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.pull.GisDevicePullExecutor;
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
import static org.mockito.Mockito.never;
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

    @Autowired
    private GisDevicePullExecutor pullExecutor;

    /**
     * 重置Mock。
     */
    @BeforeEach
    void resetMock() {
        reset(accessConfigMapper, metricConfigMapper, monitorDeviceMapper, collectTaskMapper, pullExecutor);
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

        Collection<GisDeviceMetricConfigVo> rows = metricConfigService.queryPageList(new GisDeviceMetricConfigBo(), new PageQuery()).getRows();

        assertThat(rows).singleElement().satisfies(item -> {
            assertThat(item.getDeviceBrand()).isEqualTo("SCJ");
            assertThat(item.getDeviceModel()).isEqualTo("RTU01");
        });
    }

    /**
     * 手动执行主动拉取任务时委托给执行器，并透传任务ID。
     */
    @Test
    void collectTaskRunOnceDelegatesToPullExecutorForPullTask() {
        GisDeviceCollectTask task = new GisDeviceCollectTask();
        task.setTaskId(10L);
        task.setTaskCode("TASK-001");
        task.setDeviceId(20L);
        task.setAccessConfigId(30L);
        task.setCollectMode("PULL");
        task.setEnabled("0");
        task.setStatus("0");
        when(collectTaskMapper.selectById(10L)).thenReturn(task);
        when(pullExecutor.executeTask(10L)).thenReturn(null);

        Boolean result = collectTaskService.runOnce(10L);

        assertThat(result).isTrue();
        verify(pullExecutor).executeTask(10L);
        verify(collectTaskMapper, never()).updateById(ArgumentMatchers.<GisDeviceCollectTask>any());
    }

    /**
     * 非主动拉取任务没有可调用的执行器，直接拒绝且不触发抓取。
     */
    @Test
    void collectTaskRunOnceRejectsNonPullTask() {
        GisDeviceCollectTask task = new GisDeviceCollectTask();
        task.setTaskId(11L);
        task.setTaskCode("TASK-002");
        task.setDeviceId(20L);
        task.setCollectMode("MANUAL");
        when(collectTaskMapper.selectById(11L)).thenReturn(task);

        assertThatThrownBy(() -> collectTaskService.runOnce(11L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("仅主动拉取采集任务支持手动执行");
        verify(pullExecutor, never()).executeTask(any());
    }

    /**
     * 任务不存在时保留既有异常语义。
     */
    @Test
    void collectTaskRunOnceRejectsMissingTask() {
        when(collectTaskMapper.selectById(12L)).thenReturn(null);

        assertThatThrownBy(() -> collectTaskService.runOnce(12L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备采集任务不存在");
        verify(pullExecutor, never()).executeTask(any());
    }

    /**
     * 执行器的异常原样抛出，由调用方感知采集失败。
     */
    @Test
    void collectTaskRunOncePropagatesExecutorFailure() {
        GisDeviceCollectTask task = new GisDeviceCollectTask();
        task.setTaskId(13L);
        task.setTaskCode("TASK-003");
        task.setDeviceId(20L);
        task.setCollectMode("PULL");
        when(collectTaskMapper.selectById(13L)).thenReturn(task);
        when(pullExecutor.executeTask(13L)).thenThrow(new ServiceException("设备采集任务不存在"));

        assertThatThrownBy(() -> collectTaskService.runOnce(13L))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备采集任务不存在");
    }

    /**
     * 采集任务列表把设备ID、接入配置ID换成可读名称。
     *
     * <p>运维在列表里要看到的是「这个任务采的是哪个站点」；
     * 裸 ID 需要再去别处查一次才能对上号。</p>
     */
    @Test
    void collectTaskPageReplacesDeviceAndAccessConfigIdsWithNames() {
        GisDeviceCollectTaskVo task = new GisDeviceCollectTaskVo();
        task.setTaskId(14L);
        task.setTaskCode("PULL_341124001");
        task.setDeviceId(20L);
        task.setAccessConfigId(30L);
        Page<GisDeviceCollectTaskVo> page = new Page<>();
        page.setRecords(List.of(task));
        page.setTotal(1);
        when(collectTaskMapper.selectVoPage(any(), any())).thenReturn(page);
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of(buildDeviceVo(20L, "全椒县开源水务有限公司-污水总排口")));
        when(accessConfigMapper.selectVoByIds(any())).thenReturn(List.of(buildAccessConfigVo(30L, "全椒县污染源在线监测平台-污水实时数据")));

        Collection<GisDeviceCollectTaskVo> rows = collectTaskService
            .queryPageList(new GisDeviceCollectTaskBo(),
                new PageQuery())
            .getRows();

        assertThat(rows).singleElement().satisfies(item -> {
            assertThat(item.getDeviceName()).isEqualTo("全椒县开源水务有限公司-污水总排口");
            assertThat(item.getAccessConfigName()).isEqualTo("全椒县污染源在线监测平台-污水实时数据");
        });
    }

    /**
     * 详情同样替换为名称，避免列表可读、详情又变回 ID。
     */
    @Test
    void collectTaskDetailReplacesDeviceAndAccessConfigIdsWithNames() {
        GisDeviceCollectTaskVo task = new GisDeviceCollectTaskVo();
        task.setTaskId(15L);
        task.setDeviceId(20L);
        task.setAccessConfigId(30L);
        when(collectTaskMapper.selectVoById(15L)).thenReturn(task);
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of(buildDeviceVo(20L, "全椒县清源水务有限公司-污水总排口")));
        when(accessConfigMapper.selectVoByIds(any())).thenReturn(List.of(buildAccessConfigVo(30L, "全椒县污染源在线监测平台-污水实时数据")));

        GisDeviceCollectTaskVo detail = collectTaskService.queryById(15L);

        assertThat(detail.getDeviceName()).isEqualTo("全椒县清源水务有限公司-污水总排口");
        assertThat(detail.getAccessConfigName()).isEqualTo("全椒县污染源在线监测平台-污水实时数据");
    }

    /**
     * 设备或接入配置已被删除时名称补不上，不能因此把整个查询拖挂。
     */
    @Test
    void collectTaskListToleratesMissingDeviceAndAccessConfig() {
        GisDeviceCollectTaskVo task = new GisDeviceCollectTaskVo();
        task.setTaskId(16L);
        task.setDeviceId(20L);
        task.setAccessConfigId(30L);
        Page<GisDeviceCollectTaskVo> page = new Page<>();
        page.setRecords(List.of(task));
        when(collectTaskMapper.selectVoPage(any(), any())).thenReturn(page);
        when(monitorDeviceMapper.selectVoByIds(any())).thenReturn(List.of());
        when(accessConfigMapper.selectVoByIds(any())).thenReturn(null);

        Collection<GisDeviceCollectTaskVo> rows = collectTaskService
            .queryPageList(new GisDeviceCollectTaskBo(),
                new PageQuery())
            .getRows();

        assertThat(rows).singleElement().satisfies(item -> {
            assertThat(item.getDeviceName()).isNull();
            assertThat(item.getAccessConfigName()).isNull();
        });
    }

    /**
     * 构建设备视图对象。
     *
     * @param deviceId   设备ID
     * @param deviceName 设备名称
     * @return 设备视图对象
     */
    private static GisMonitorDeviceVo buildDeviceVo(Long deviceId, String deviceName) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(deviceId);
        device.setDeviceName(deviceName);
        return device;
    }

    /**
     * 构建接入配置视图对象。
     *
     * @param configId   配置ID
     * @param configName 配置名称
     * @return 接入配置视图对象
     */
    private static GisDeviceAccessConfigVo buildAccessConfigVo(Long configId, String configName) {
        GisDeviceAccessConfigVo config = new GisDeviceAccessConfigVo();
        config.setConfigId(configId);
        config.setConfigName(configName);
        return config;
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
         * 主动拉取执行器。
         *
         * @return 执行器Mock
         */
        @Bean
        GisDevicePullExecutor pullExecutor() {
            return mock(GisDevicePullExecutor.class);
        }

        /**
         * 采集任务服务。
         *
         * @param collectTaskMapper   采集任务Mapper
         * @param pullExecutor        主动拉取执行器
         * @param monitorDeviceMapper 监测设备Mapper（补全设备名称）
         * @param accessConfigMapper  接入配置Mapper（补全接入配置名称）
         * @return 采集任务服务
         */
        @Bean
        GisDeviceCollectTaskServiceImpl collectTaskService(GisDeviceCollectTaskMapper collectTaskMapper,
                                                           GisDevicePullExecutor pullExecutor,
                                                           GisMonitorDeviceMapper monitorDeviceMapper,
                                                           GisDeviceAccessConfigMapper accessConfigMapper) {
            return new GisDeviceCollectTaskServiceImpl(collectTaskMapper, pullExecutor,
                monitorDeviceMapper, accessConfigMapper);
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
