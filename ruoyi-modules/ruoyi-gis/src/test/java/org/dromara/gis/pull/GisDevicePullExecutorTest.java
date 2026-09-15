package org.dromara.gis.pull;

import org.dromara.gis.domain.bo.GisMonitorDataWriteBo;
import org.dromara.gis.domain.vo.GisDeviceAccessConfigVo;
import org.dromara.gis.domain.vo.GisDeviceCollectTaskVo;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceCollectTaskMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisMonitorDataWriteService;
import org.dromara.gis.service.cache.GisCacheListValue;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 设备主动拉取执行器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisDevicePullExecutorTest {

    private static final long ACCESS_CONFIG_ID = 605L;

    private static final long TASK_ID_ONE = 301L;

    private static final long TASK_ID_TWO = 302L;

    private static final long DEVICE_ID_ONE = 201L;

    private static final long DEVICE_ID_TWO = 202L;

    private GisDeviceCollectTaskMapper collectTaskMapper;

    private GisDeviceAccessConfigMapper accessConfigMapper;

    private GisMonitorDeviceMapper monitorDeviceMapper;

    private GisDeviceMetricConfigCacheService metricConfigCacheService;

    private IGisMonitorDataWriteService writeService;

    private GisDevicePullExecutor executor;

    /**
     * 已登记的监测设备，供 {@code selectVoByIds} 替身按 ID 解析。
     *
     * <p>这些设备只登记一次、替身只 stub 一次：对同一个匹配器重复 stub 会让 Mockito
     * 在 {@code when(...)} 里执行上一个 Answer，于是构造替身的过程中就抛空指针。</p>
     */
    private final Map<Long, GisMonitorDeviceVo> registeredDevices = new LinkedHashMap<>();

    /**
     * 初始化被测执行器与替身适配器。
     */
    @BeforeEach
    void setUp() {
        registeredDevices.clear();
        collectTaskMapper = mock(GisDeviceCollectTaskMapper.class);
        accessConfigMapper = mock(GisDeviceAccessConfigMapper.class);
        monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
        metricConfigCacheService = mock(GisDeviceMetricConfigCacheService.class);
        writeService = mock(IGisMonitorDataWriteService.class);
        when(monitorDeviceMapper.selectVoByIds(any())).thenAnswer(invocation -> {
            Collection<Long> ids = invocation.getArgument(0);
            return ids.stream().map(registeredDevices::get).filter(Objects::nonNull).toList();
        });
        when(metricConfigCacheService.selectEnabledByDeviceBrandModel(any()))
            .thenReturn(GisCacheListValue.of(List.of(metric())));
    }

    /**
     * 同一接入配置下的多个任务只触发一次抓取，读数按设备编号扇出。
     *
     * <p>这是本设计要守住的核心约束：逐任务抓取会让 49 个站点变成 49 次请求/分钟。</p>
     */
    @Test
    void fetchesOncePerAccessConfigAndFansOutByDeviceCode() {
        CountingAdapter adapter = new CountingAdapter(List.of(
            reading("202_污水排口", "202", "污水排口", "25.06"),
            reading("201", "201", "污水总排口", "18.4")
        ));
        executor = buildExecutor(adapter);
        prepareGroup(2);

        int processed = executor.executeDueTasks();

        assertThat(processed).isEqualTo(2);
        assertThat(adapter.fetchCount).as("两个任务必须只抓一次").isEqualTo(1);
        assertThat(capturedDeviceIds()).as("两个设备各写入一次").containsExactly(DEVICE_ID_ONE, DEVICE_ID_TWO);
        verifyTaskResult(TASK_ID_ONE, "SUCCESS", 60);
        verifyTaskResult(TASK_ID_TWO, "SUCCESS", 60);
    }

    /**
     * 平台返回了未配置的站点时，受影响任务置为部分成功并记录未匹配站点。
     */
    @Test
    void reportsPartialSuccessForStationsWithoutDevice() {
        CountingAdapter adapter = new CountingAdapter(List.of(
            reading("201", "201", "污水总排口", "18.4"),
            reading("999_神秘排口", "999", "神秘排口", "1.0")
        ));
        executor = buildExecutor(adapter);
        prepareGroup(2);

        executor.executeDueTasks();

        verifyTaskResult(TASK_ID_ONE, "SUCCESS", 60);
        verifyTaskResult(TASK_ID_TWO, "PARTIAL_SUCCESS", 60);
        ArgumentCaptor<String> remark = ArgumentCaptor.forClass(String.class);
        verify(collectTaskMapper).updateCollectResult(eq(TASK_ID_TWO), any(), any(), eq("PARTIAL_SUCCESS"), remark.capture());
        assertThat(remark.getValue())
            .contains("平台响应中未包含该站点")
            .contains("999/神秘排口");
    }

    /**
     * 平台侧确定性故障不重试，全部任务置为失败且不写入任何数据。
     */
    @Test
    void marksAllTasksFailedOnPlatformErrorWithoutRetry() {
        CountingAdapter adapter = new CountingAdapter(List.of());
        adapter.error = new GisDevicePullPlatformException("平台返回错误页：该筛选组合不受支持或后端异常，重试无效");
        executor = buildExecutor(adapter);
        prepareGroup(2);

        executor.executeDueTasks();

        assertThat(adapter.fetchCount).as("平台故障不重试").isEqualTo(1);
        verifyTaskResult(TASK_ID_ONE, "FAILED", 60);
        verifyTaskResult(TASK_ID_TWO, "FAILED", 60);
        verifyNoInteractions(writeService);
    }

    /**
     * 协议未注册适配器时全部任务失败，并在备注中给出可排查的原因。
     */
    @Test
    void marksAllTasksFailedWhenProtocolHasNoAdapter() {
        CountingAdapter adapter = new CountingAdapter(List.of());
        executor = buildExecutor(adapter);
        GisDeviceAccessConfigVo config = prepareGroup(2);
        config.setProtocolType("MODBUS");

        executor.executeDueTasks();

        assertThat(adapter.fetchCount).isZero();
        ArgumentCaptor<String> remark = ArgumentCaptor.forClass(String.class);
        verify(collectTaskMapper).updateCollectResult(eq(TASK_ID_ONE), any(), any(), eq("FAILED"), remark.capture());
        assertThat(remark.getValue()).contains("未注册设备拉取适配器");
    }

    /**
     * 接入配置不存在时任务失败，不触发适配器。
     */
    @Test
    void marksTasksFailedWhenAccessConfigMissing() {
        CountingAdapter adapter = new CountingAdapter(List.of());
        executor = buildExecutor(adapter);
        when(collectTaskMapper.selectDuePullTasks(any())).thenReturn(List.of(task(TASK_ID_ONE, DEVICE_ID_ONE, 60)));
        when(accessConfigMapper.selectVoById(ACCESS_CONFIG_ID)).thenReturn(null);

        executor.executeDueTasks();

        assertThat(adapter.fetchCount).isZero();
        verifyTaskResult(TASK_ID_ONE, "FAILED", 60);
    }

    /**
     * 未指定接入配置的任务直接失败。
     */
    @Test
    void marksTasksFailedWhenAccessConfigNotConfigured() {
        CountingAdapter adapter = new CountingAdapter(List.of());
        executor = buildExecutor(adapter);
        GisDeviceCollectTaskVo task = task(TASK_ID_ONE, DEVICE_ID_ONE, 60);
        task.setAccessConfigId(null);
        when(collectTaskMapper.selectDuePullTasks(any())).thenReturn(List.of(task));

        executor.executeDueTasks();

        assertThat(adapter.fetchCount).isZero();
        verifyTaskResult(TASK_ID_ONE, "FAILED", 60);
    }

    /**
     * 手动执行单个任务时同样按接入配置抓取一次，并回写结果。
     */
    @Test
    void runsSingleTaskOnDemand() {
        CountingAdapter adapter = new CountingAdapter(List.of(reading("201", "201", "污水总排口", "18.4")));
        executor = buildExecutor(adapter);
        when(collectTaskMapper.selectVoById(TASK_ID_ONE)).thenReturn(task(TASK_ID_ONE, DEVICE_ID_ONE, 60));
        prepareAccessConfigAndDevice(DEVICE_ID_ONE, "201");

        GisDevicePullResult result = executor.executeTask(TASK_ID_ONE);

        assertThat(adapter.fetchCount).isEqualTo(1);
        assertThat(result.success()).isTrue();
        verifyTaskResult(TASK_ID_ONE, "SUCCESS", 60);
        verify(collectTaskMapper, never()).selectDuePullTasks(any());
    }

    /**
     * 采集时间为空时写入层按当前时间兜底，执行器仍照常写入。
     */
    @Test
    void writesReadingWithoutSampleTime() {
        CountingAdapter adapter = new CountingAdapter(List.of(
            new GisDevicePullReading(List.of("201"), "201", null, Map.of("污水流量(l/s)", "18.4"))
        ));
        executor = buildExecutor(adapter);
        prepareGroup(1);

        executor.executeDueTasks();

        ArgumentCaptor<GisMonitorDataWriteBo> bo = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(writeService).write(bo.capture());
        assertThat(bo.getValue().getCollectTime()).isNull();
        verifyTaskResult(TASK_ID_ONE, "SUCCESS", 60);
    }

    // ------------------------------------------------------------------ 装配

    /**
     * 构建被测执行器。
     *
     * @param adapter 替身适配器
     * @return 执行器
     */
    private GisDevicePullExecutor buildExecutor(IGisDevicePullAdapter adapter) {
        return new GisDevicePullExecutor(
            collectTaskMapper,
            accessConfigMapper,
            monitorDeviceMapper,
            metricConfigCacheService,
            new GisDevicePullAdapterRegistry(List.of(adapter)),
            writeService
        );
    }

    /**
     * 准备一个接入配置分组。
     *
     * @param taskCount 任务数量
     * @return 接入配置
     */
    private GisDeviceAccessConfigVo prepareGroup(int taskCount) {
        List<GisDeviceCollectTaskVo> tasks = new ArrayList<>();
        tasks.add(task(TASK_ID_ONE, DEVICE_ID_ONE, 60));
        registerDevice(DEVICE_ID_ONE, "201");
        if (taskCount > 1) {
            tasks.add(task(TASK_ID_TWO, DEVICE_ID_TWO, 60));
            registerDevice(DEVICE_ID_TWO, "202_污水排口");
        }
        when(collectTaskMapper.selectDuePullTasks(any())).thenReturn(tasks);
        return prepareAccessConfig();
    }

    /**
     * 准备接入配置与一台设备。
     *
     * @param deviceId   设备ID
     * @param deviceCode 设备编号
     * @return 接入配置
     */
    private GisDeviceAccessConfigVo prepareAccessConfigAndDevice(Long deviceId, String deviceCode) {
        registerDevice(deviceId, deviceCode);
        return prepareAccessConfig();
    }

    /**
     * 准备接入配置。
     *
     * @return 接入配置
     */
    private GisDeviceAccessConfigVo prepareAccessConfig() {
        GisDeviceAccessConfigVo config = new GisDeviceAccessConfigVo();
        config.setConfigId(ACCESS_CONFIG_ID);
        config.setConfigCode("JKQ_PMC_WATER_REALTIME");
        config.setProtocolType("PMC");
        config.setEndpointUrl("http://example.invalid:32000");
        when(accessConfigMapper.selectVoById(ACCESS_CONFIG_ID)).thenReturn(config);
        return config;
    }

    /**
     * 登记一台监测设备。
     *
     * @param deviceId   设备ID
     * @param deviceCode 设备编号
     */
    private void registerDevice(Long deviceId, String deviceCode) {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(deviceId);
        device.setDeviceCode(deviceCode);
        device.setDeviceBrand("QUANJIAO_EPB");
        device.setDeviceModel("PMC_PLATFORM");
        registeredDevices.put(deviceId, device);
    }

    /**
     * 构建采集任务。
     *
     * @param taskId          任务ID
     * @param deviceId        设备ID
     * @param collectInterval 采集间隔秒数
     * @return 采集任务
     */
    private GisDeviceCollectTaskVo task(Long taskId, Long deviceId, int collectInterval) {
        GisDeviceCollectTaskVo task = new GisDeviceCollectTaskVo();
        task.setTaskId(taskId);
        task.setTaskCode("PULL_TASK_" + taskId);
        task.setTaskName("污水实时-" + deviceId);
        task.setDeviceId(deviceId);
        task.setAccessConfigId(ACCESS_CONFIG_ID);
        task.setCollectMode("PULL");
        task.setCollectInterval(collectInterval);
        task.setEnabled("0");
        task.setStatus("0");
        return task;
    }

    /**
     * 构建指标配置。
     *
     * @return 指标配置
     */
    private GisDeviceMetricConfigVo metric() {
        GisDeviceMetricConfigVo metric = new GisDeviceMetricConfigVo();
        metric.setMetricConfigId(101L);
        metric.setMetricCode("FLOW");
        metric.setMetricName("污水流量");
        metric.setSourceField("污水流量(l/s)");
        metric.setUnit("l/s");
        metric.setDisplayOrder(1);
        metric.setStatus("0");
        metric.setDeviceBrand("QUANJIAO_EPB");
        metric.setDeviceModel("PMC_PLATFORM");
        return metric;
    }

    /**
     * 构建站点读数。
     *
     * @param qualifiedCode 「企业编码_排放口」形式
     * @param corpCode      企业编码
     * @param outlet        排放口
     * @param value         流量值
     * @return 站点读数
     */
    private GisDevicePullReading reading(String qualifiedCode, String corpCode, String outlet, String value) {
        return new GisDevicePullReading(
            List.of(qualifiedCode, corpCode),
            corpCode + "/" + outlet,
            LocalDateTime.of(2026, 9, 15, 10, 54),
            Map.of("污水流量(l/s)", value)
        );
    }

    /**
     * 取写入请求中的设备ID。
     *
     * @return 设备ID列表
     */
    private List<Long> capturedDeviceIds() {
        ArgumentCaptor<GisMonitorDataWriteBo> captor = ArgumentCaptor.forClass(GisMonitorDataWriteBo.class);
        verify(writeService, times(2)).write(captor.capture());
        return captor.getAllValues().stream().map(GisMonitorDataWriteBo::getDeviceId).toList();
    }

    /**
     * 校验任务回写结果：状态正确，且下次采集时间按采集间隔推进。
     *
     * @param taskId   任务ID
     * @param status   期望状态
     * @param interval 期望采集间隔秒数
     */
    private void verifyTaskResult(Long taskId, String status, int interval) {
        ArgumentCaptor<String> statusCaptor = ArgumentCaptor.forClass(String.class);
        verify(collectTaskMapper).updateCollectResult(eq(taskId), any(LocalDateTime.class), any(LocalDateTime.class),
            statusCaptor.capture(), any());
        assertThat(statusCaptor.getValue()).isEqualTo(status);

        ArgumentCaptor<LocalDateTime> lastCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        ArgumentCaptor<LocalDateTime> nextCaptor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(collectTaskMapper).updateCollectResult(eq(taskId), lastCaptor.capture(), nextCaptor.capture(), any(), any());
        assertThat(Duration.between(lastCaptor.getValue(), nextCaptor.getValue()).getSeconds())
            .as("下次采集时间按 collect_interval 推进")
            .isEqualTo(interval);
        assertThat(lastCaptor.getValue()).isNotNull();
    }

    /**
     * 记录抓取次数并返回预设读数的适配器替身。
     */
    private static final class CountingAdapter implements IGisDevicePullAdapter {

        private final List<GisDevicePullReading> readings;

        private int fetchCount;

        private RuntimeException error;

        /**
         * 构建替身适配器。
         *
         * @param readings 预设读数
         */
        private CountingAdapter(List<GisDevicePullReading> readings) {
            this.readings = readings;
        }

        @Override
        public String code() {
            return "PMC";
        }

        @Override
        public String name() {
            return "测试适配器";
        }

        @Override
        public List<GisDevicePullReading> fetch(GisDevicePullContext context) {
            fetchCount++;
            if (error != null) {
                throw error;
            }
            return readings;
        }
    }
}
