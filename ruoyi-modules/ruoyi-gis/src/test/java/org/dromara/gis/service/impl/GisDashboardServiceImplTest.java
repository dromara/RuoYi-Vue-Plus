package org.dromara.gis.service.impl;

import org.dromara.gis.domain.bo.GisDashboardQueryBo;
import org.dromara.gis.domain.vo.GisDashboardRealtimeEventVo;
import org.dromara.gis.domain.vo.GisDashboardSummaryVo;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisDeviceStatusLogMapper;
import org.dromara.gis.mapper.GisEmergencyPoolMapper;
import org.dromara.gis.mapper.GisMonitorDataHistoryMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.service.IGisDashboardService;
import org.dromara.gis.service.cache.GisDashboardCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

/**
 * GIS监测看板服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisDashboardServiceImplTest.TestConfig.class)
class GisDashboardServiceImplTest {

    @Autowired
    private GisMonitorDeviceMapper monitorDeviceMapper;

    @Autowired
    private GisWarningRecordMapper warningRecordMapper;

    @Autowired
    private GisMonitorDataHistoryMapper historyMapper;

    @Autowired
    private GisEmergencyPoolMapper emergencyPoolMapper;

    @Autowired
    private GisDeviceStatusLogMapper statusLogMapper;

    @Autowired
    private GisControlCommandMapper controlCommandMapper;

    @Autowired
    private IGisDashboardService service;

    @BeforeEach
    void resetMock() {
        reset(monitorDeviceMapper, warningRecordMapper, historyMapper, emergencyPoolMapper,
            statusLogMapper, controlCommandMapper);
    }

    @Test
    void summaryCalculatesDeviceAndWarningMetrics() {
        when(monitorDeviceMapper.countTotal(org.mockito.ArgumentMatchers.any())).thenReturn(10L);
        when(monitorDeviceMapper.countByHealthStatus(org.mockito.ArgumentMatchers.eq("ONLINE"), org.mockito.ArgumentMatchers.any())).thenReturn(7L);
        when(monitorDeviceMapper.countAbnormal(org.mockito.ArgumentMatchers.any())).thenReturn(2L);
        when(warningRecordMapper.countTotal(org.mockito.ArgumentMatchers.any())).thenReturn(5L);
        when(warningRecordMapper.countToday(org.mockito.ArgumentMatchers.any())).thenReturn(1L);
        when(warningRecordMapper.countUnhandled(org.mockito.ArgumentMatchers.any())).thenReturn(3L);
        when(historyMapper.sumMetricValue(org.mockito.ArgumentMatchers.eq("FLOW"), org.mockito.ArgumentMatchers.any())).thenReturn(128.5D);
        when(historyMapper.countExceededToday(org.mockito.ArgumentMatchers.any())).thenReturn(4L);
        when(emergencyPoolMapper.sumAvailableCapacity(org.mockito.ArgumentMatchers.any())).thenReturn(300.0D);

        GisDashboardSummaryVo result = service.summary(new GisDashboardQueryBo());

        assertThat(result.getDeviceTotal()).isEqualTo(10L);
        assertThat(result.getDeviceOnline()).isEqualTo(7L);
        assertThat(result.getDeviceOnlineRate()).isEqualTo(70.0D);
        assertThat(result.getWarningUnhandled()).isEqualTo(3L);
        assertThat(result.getTodayDrainageTotal()).isEqualTo(128.5D);
    }

    @Test
    void realtimeEventsMergesWarningsDeviceStatusAndControlCommands() {
        when(warningRecordMapper.selectRecentEvents(org.mockito.ArgumentMatchers.any())).thenReturn(List.of(event("WARNING", "预警触发")));
        when(statusLogMapper.selectRecentEvents(org.mockito.ArgumentMatchers.any())).thenReturn(List.of(event("DEVICE_STATUS", "设备状态")));
        when(controlCommandMapper.selectRecentEvents(org.mockito.ArgumentMatchers.any())).thenReturn(List.of(event("CONTROL_COMMAND", "控制指令")));

        List<GisDashboardRealtimeEventVo> result = service.realtimeEvents(new GisDashboardQueryBo());

        assertThat(result).hasSize(3);
        assertThat(result).extracting(GisDashboardRealtimeEventVo::getEventType)
            .contains("WARNING", "DEVICE_STATUS", "CONTROL_COMMAND");
    }

    private GisDashboardRealtimeEventVo event(String eventType, String title) {
        GisDashboardRealtimeEventVo event = new GisDashboardRealtimeEventVo();
        event.setEventType(eventType);
        event.setEventTitle(title);
        event.setEventTime(LocalDateTime.now());
        return event;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisMonitorDeviceMapper monitorDeviceMapper() {
            return mock(GisMonitorDeviceMapper.class);
        }

        @Bean
        GisWarningRecordMapper warningRecordMapper() {
            return mock(GisWarningRecordMapper.class);
        }

        @Bean
        GisMonitorDataHistoryMapper historyMapper() {
            return mock(GisMonitorDataHistoryMapper.class);
        }

        @Bean
        GisEmergencyPoolMapper emergencyPoolMapper() {
            return mock(GisEmergencyPoolMapper.class);
        }

        @Bean
        GisDeviceStatusLogMapper statusLogMapper() {
            return mock(GisDeviceStatusLogMapper.class);
        }

        @Bean
        GisControlCommandMapper controlCommandMapper() {
            return mock(GisControlCommandMapper.class);
        }

        @Bean
        IGisDashboardService dashboardService(GisMonitorDeviceMapper monitorDeviceMapper,
                                              GisWarningRecordMapper warningRecordMapper,
                                              GisMonitorDataHistoryMapper historyMapper,
                                              GisEmergencyPoolMapper emergencyPoolMapper,
                                              GisDeviceStatusLogMapper statusLogMapper,
                                              GisControlCommandMapper controlCommandMapper) {
            GisDashboardCacheService cacheService = new GisDashboardCacheService(
                monitorDeviceMapper,
                warningRecordMapper,
                historyMapper,
                emergencyPoolMapper,
                statusLogMapper,
                controlCommandMapper
            );
            return new GisDashboardServiceImpl(cacheService);
        }
    }
}
