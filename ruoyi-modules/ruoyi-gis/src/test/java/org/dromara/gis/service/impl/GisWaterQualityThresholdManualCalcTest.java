package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisWaterQualityThreshold;
import org.dromara.gis.domain.bo.GisWaterQualityThresholdManualCalcBo;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.vo.GisWaterQualityThresholdManualCalcResultVo;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisWaterQualityThresholdMapper;
import org.dromara.gis.mapper.GisWaterQualityThresholdSampleMapper;
import org.dromara.gis.service.IGisWaterQualityWarningParamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

/**
 * 阈值手动计算服务测试。
 *
 * <p>守住入参校验、设备范围展开与「手动计算落库 calc_mode=MANUAL」三件事。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class GisWaterQualityThresholdManualCalcTest {

    @Mock
    private GisWaterQualityThresholdMapper thresholdMapper;
    @Mock
    private GisWaterQualityThresholdSampleMapper sampleMapper;
    @Mock
    private GisMonitorDataLatestMapper latestMapper;
    @Mock
    private GisMonitorDeviceMapper deviceMapper;
    @Mock
    private GisTdengineMonitorDataHistoryStore historyStore;
    @Mock
    private IGisWaterQualityWarningParamService paramService;

    private GisWaterQualityThresholdServiceImpl service;

    /**
     * 组装被测服务，绕过 Spring 直接注入 mock 依赖。
     */
    @BeforeEach
    void setUp() {
        service = new GisWaterQualityThresholdServiceImpl(thresholdMapper, sampleMapper, latestMapper,
            deviceMapper, historyStore, paramService);
        when(paramService.effectiveParams()).thenReturn(GisWaterQualityAlgorithmParams.defaults());
    }

    /**
     * 指定设备与指标时按给定窗口计算并写入手动计算标记。
     */
    @Test
    void manualCalcUsesGivenWindowAndMarksManual() {
        GisMonitorDevice device = device(1L, "DEV-1");
        when(deviceMapper.selectMonitorDevicesByIds(anyList())).thenReturn(List.of(device));
        when(historyStore.queryDeviceHistory(anyString(), anyString(), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(List.of());

        LocalDateTime begin = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 1, 31, 0, 0);
        GisWaterQualityThresholdManualCalcResultVo result = service.manualCalculate(
            bo(List.of(1L), "COD", begin, end));

        assertThat(result.getDeviceCount()).isEqualTo(1);
        assertThat(result.getCombinationCount()).isEqualTo(1);
        assertThat(result.getSuccessCount()).isEqualTo(1);
        assertThat(result.getFailureCount()).isZero();

        ArgumentCaptor<GisWaterQualityThreshold> captor = ArgumentCaptor.forClass(GisWaterQualityThreshold.class);
        verify(thresholdMapper).insert(captor.capture());
        GisWaterQualityThreshold saved = captor.getValue();
        assertThat(saved.getCalcMode()).isEqualTo("MANUAL");
        assertThat(saved.getWindowStart()).isEqualTo(begin);
        assertThat(saved.getWindowEnd()).isEqualTo(end);
        assertThat(saved.getCalcTime()).isAfterOrEqualTo(result.getCalcTime());
    }

    /**
     * 未指定设备时展开全部候选设备。
     */
    @Test
    void manualCalcExpandsCandidateDevicesWhenDeviceIdsBlank() {
        GisMonitorDataLatest pair = new GisMonitorDataLatest();
        pair.setDeviceId(1L);
        when(latestMapper.selectMetricPairs(anyList())).thenReturn(List.of(pair));
        when(deviceMapper.selectMonitorDevicesByIds(anyList())).thenReturn(List.of(device(1L, "DEV-1")));
        when(historyStore.queryDeviceHistory(anyString(), anyString(), any(), any(), any(), anyInt(), anyInt()))
            .thenReturn(List.of());

        GisWaterQualityThresholdManualCalcResultVo result = service.manualCalculate(
            bo(null, "COD", LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 31, 0, 0)));

        assertThat(result.getDeviceCount()).isEqualTo(1);
        assertThat(result.getSuccessCount()).isEqualTo(1);
    }

    /**
     * 开始时间不早于结束时间时拒绝。
     */
    @Test
    void manualCalcRejectsInvalidWindow() {
        LocalDateTime moment = LocalDateTime.of(2026, 1, 1, 0, 0);
        assertThatThrownBy(() -> service.manualCalculate(bo(List.of(1L), "COD", moment, moment)))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("开始时间必须早于结束时间");
    }

    /**
     * 时间跨度超过上限时拒绝。
     */
    @Test
    void manualCalcRejectsTooLongWindow() {
        assertThatThrownBy(() -> service.manualCalculate(bo(List.of(1L), "COD",
            LocalDateTime.of(2024, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0))))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("时间跨度不能超过");
    }

    /**
     * 时间跨度上限来自算法参数表，改参数即生效（不再依赖 application.yml）。
     */
    @Test
    void manualCalcHonorsConfiguredWindowLimit() {
        Map<String, Double> stored = new HashMap<>();
        stored.put(GisWaterQualityAlgorithmParams.KEY_MANUAL_CALC_MAX_WINDOW_DAYS, 10D);
        when(paramService.effectiveParams()).thenReturn(GisWaterQualityAlgorithmParams.of(stored));

        assertThatThrownBy(() -> service.manualCalculate(bo(List.of(1L), "COD",
            LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 2, 1, 0, 0))))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("时间跨度不能超过 10 天");
    }

    /**
     * 设备数上限来自算法参数表，改参数即生效。
     */
    @Test
    void manualCalcHonorsConfiguredDeviceLimit() {
        Map<String, Double> stored = new HashMap<>();
        stored.put(GisWaterQualityAlgorithmParams.KEY_MANUAL_CALC_MAX_DEVICES, 1D);
        when(paramService.effectiveParams()).thenReturn(GisWaterQualityAlgorithmParams.of(stored));
        when(deviceMapper.selectMonitorDevicesByIds(anyList()))
            .thenReturn(List.of(device(1L, "DEV-1"), device(2L, "DEV-2")));

        assertThatThrownBy(() -> service.manualCalculate(bo(List.of(1L, 2L), "COD",
            LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 31, 0, 0))))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("设备数不能超过 1 台");
    }

    /**
     * 不支持的指标编码时拒绝。
     */
    @Test
    void manualCalcRejectsUnsupportedMetric() {
        assertThatThrownBy(() -> service.manualCalculate(bo(List.of(1L), "PH",
            LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 31, 0, 0))))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("不支持的指标编码");
    }

    /**
     * 构造设备。
     *
     * @param id 设备ID
     * @param code 设备编码
     * @return 设备
     */
    private static GisMonitorDevice device(Long id, String code) {
        GisMonitorDevice device = new GisMonitorDevice();
        device.setDeviceId(id);
        device.setDeviceCode(code);
        return device;
    }

    /**
     * 构造手动计算入参。
     *
     * @param deviceIds 设备ID集合
     * @param metricCode 指标编码
     * @param begin 开始时间
     * @param end 结束时间
     * @return 入参
     */
    private static GisWaterQualityThresholdManualCalcBo bo(List<Long> deviceIds, String metricCode,
                                                           LocalDateTime begin, LocalDateTime end) {
        GisWaterQualityThresholdManualCalcBo bo = new GisWaterQualityThresholdManualCalcBo();
        bo.setDeviceIds(deviceIds);
        bo.setMetricCode(metricCode);
        bo.setBeginTime(begin);
        bo.setEndTime(end);
        return bo;
    }
}
