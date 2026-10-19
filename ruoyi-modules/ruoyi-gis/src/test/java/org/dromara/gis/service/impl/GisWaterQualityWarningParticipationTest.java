package org.dromara.gis.service.impl;

import org.dromara.gis.domain.GisMonitorDataLatest;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisWaterQualityWarningState;
import org.dromara.gis.domain.param.GisWaterQualityAlgorithmParams;
import org.dromara.gis.domain.vo.GisDeviceMetricConfigVo;
import org.dromara.gis.mapper.GisMonitorDataLatestMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisNotificationLogMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.mapper.GisWaterQualityThresholdMapper;
import org.dromara.gis.mapper.GisWaterQualityWarningStateMapper;
import org.dromara.gis.service.IGisWarningPopupService;
import org.dromara.gis.service.IGisWaterQualityThresholdService;
import org.dromara.gis.service.IGisWaterQualityWarningParamService;
import org.dromara.gis.service.cache.GisDeviceMetricConfigCacheService;
import org.dromara.gis.service.cache.GisWarningRuleCacheService;
import org.dromara.gis.service.support.GisWarningContentTemplateRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 水质报警评估的指标参与预警开关测试。
 *
 * <p>覆盖两条要求：指标配置为「不参与预警」时既不产出预警记录、也不驱动提示窗，
 * 同时把评估游标推进到当前时刻，避免重新启用后回算停用期的数据；
 * 没有指标配置时保持原有的参与行为。</p>
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisWaterQualityWarningParticipationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 19, 12, 0);

    private final GisWarningRuleCacheService ruleCacheService = mock(GisWarningRuleCacheService.class);
    private final IGisWaterQualityThresholdService thresholdService = mock(IGisWaterQualityThresholdService.class);
    private final IGisWaterQualityWarningParamService paramService = mock(IGisWaterQualityWarningParamService.class);
    private final GisMonitorDataLatestMapper latestMapper = mock(GisMonitorDataLatestMapper.class);
    private final GisMonitorDeviceMapper deviceMapper = mock(GisMonitorDeviceMapper.class);
    private final GisDeviceMetricConfigCacheService metricConfigCacheService =
        mock(GisDeviceMetricConfigCacheService.class);
    private final GisWaterQualityThresholdMapper thresholdMapper = mock(GisWaterQualityThresholdMapper.class);
    private final GisWaterQualityWarningStateMapper stateMapper = mock(GisWaterQualityWarningStateMapper.class);
    private final GisWarningRecordMapper recordMapper = mock(GisWarningRecordMapper.class);
    private final GisNotificationLogMapper notificationLogMapper = mock(GisNotificationLogMapper.class);
    private final GisTdengineMonitorDataHistoryStore historyStore = mock(GisTdengineMonitorDataHistoryStore.class);
    private final GisWarningContentTemplateRenderer templateRenderer = mock(GisWarningContentTemplateRenderer.class);
    private final IGisWarningPopupService warningPopupService = mock(IGisWarningPopupService.class);

    private GisWaterQualityWarningServiceImpl service;

    /**
     * 构造被测服务。
     */
    @BeforeEach
    void setUp() {
        service = new GisWaterQualityWarningServiceImpl(
            ruleCacheService,
            thresholdService,
            paramService,
            latestMapper,
            deviceMapper,
            metricConfigCacheService,
            thresholdMapper,
            stateMapper,
            recordMapper,
            notificationLogMapper,
            historyStore,
            templateRenderer,
            warningPopupService
        );
        GisWaterQualityAlgorithmParams params = mock(GisWaterQualityAlgorithmParams.class);
        when(params.resetIntervalHours()).thenReturn(0);
        when(paramService.effectiveParams()).thenReturn(params);
        stubCandidateDevice();
    }

    /**
     * 指标不参与预警时不产出预警与提示窗，并推进评估游标。
     */
    @Test
    void disabledMetricProducesNoWarningsOrPopupsAndAdvancesCursor() {
        when(metricConfigCacheService.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "COD"))
            .thenReturn(config("1"));
        when(metricConfigCacheService.selectEnabledByBrandModelAndMetricCode("SCJ", "RTU01", "CONDUCTIVITY"))
            .thenReturn(config("1"));
        when(stateMapper.selectByDeviceAndMetric(anyLong(), anyString())).thenReturn(List.of());

        int evaluated = service.evaluateOnce(NOW);

        assertThat(evaluated).isEqualTo(1);
        verify(stateMapper, times(2)).insert(ArgumentMatchers.<GisWaterQualityWarningState>argThat(
            state -> NOW.equals(state.getLastEvalTime())));
        verifyNoInteractions(historyStore, recordMapper, notificationLogMapper, warningPopupService,
            thresholdService, ruleCacheService);
        verify(latestMapper, never()).selectByDeviceIdAndMetricCode(anyLong(), anyString());
    }

    /**
     * 没有指标配置时按参与预警处理，照常加载评估窗口。
     */
    @Test
    void missingMetricConfigKeepsWarningEvaluation() {
        when(metricConfigCacheService.selectEnabledByBrandModelAndMetricCode(anyString(), anyString(), anyString()))
            .thenReturn(null);
        when(latestMapper.selectByDeviceIdAndMetricCode(anyLong(), anyString()))
            .thenReturn(new GisMonitorDataLatest());
        when(stateMapper.selectByDeviceAndMetric(anyLong(), anyString())).thenReturn(List.of());
        when(historyStore.queryDeviceHistory(anyString(), anyString(), isNull(), any(LocalDateTime.class),
            any(LocalDateTime.class), eq(0), ArgumentMatchers.anyInt())).thenReturn(List.of());

        service.evaluateOnce(NOW);

        verify(historyStore, times(2)).queryDeviceHistory(eq("DEV-001"), anyString(), isNull(),
            any(LocalDateTime.class), eq(NOW), eq(0), ArgumentMatchers.anyInt());
        verifyNoInteractions(recordMapper, notificationLogMapper, warningPopupService);
    }

    /**
     * 桩定候选设备与两个水质指标的最新数据。
     */
    private void stubCandidateDevice() {
        GisMonitorDataLatest codPair = new GisMonitorDataLatest();
        codPair.setDeviceId(10L);
        codPair.setMetricCode("COD");
        GisMonitorDataLatest conductivityPair = new GisMonitorDataLatest();
        conductivityPair.setDeviceId(10L);
        conductivityPair.setMetricCode("CONDUCTIVITY");
        when(latestMapper.selectMetricPairs(anyList())).thenReturn(List.of(codPair, conductivityPair));

        GisMonitorDevice device = new GisMonitorDevice();
        device.setDeviceId(10L);
        device.setDeviceCode("DEV-001");
        device.setDeviceBrand("SCJ");
        device.setDeviceModel("RTU01");
        when(deviceMapper.selectMonitorDevicesByIds(anyList())).thenReturn(List.of(device));
    }

    /**
     * 构造指标配置。
     *
     * @param warningEnabled 是否参与预警
     * @return 指标配置
     */
    private GisDeviceMetricConfigVo config(String warningEnabled) {
        GisDeviceMetricConfigVo config = new GisDeviceMetricConfigVo();
        config.setWarningEnabled(warningEnabled);
        return config;
    }
}
