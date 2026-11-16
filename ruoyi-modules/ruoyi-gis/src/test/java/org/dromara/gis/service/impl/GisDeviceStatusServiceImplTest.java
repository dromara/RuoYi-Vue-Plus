package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisDeviceStatusLog;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.mapper.GisDeviceStatusLogMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisDeviceStatusWarningEvaluateService;
import org.dromara.system.api.BusinessCodeService;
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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

/**
 * GIS设备状态服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisDeviceStatusServiceImplTest.TestConfig.class)
class GisDeviceStatusServiceImplTest {

    @Autowired
    private GisMonitorDeviceMapper monitorDeviceMapper;

    @Autowired
    private GisDeviceStatusLogMapper statusLogMapper;

    @Autowired
    private IGisDeviceStatusWarningEvaluateService deviceStatusWarningEvaluateService;

    @Autowired
    private GisMonitorDeviceServiceImpl service;

    /**
     * 重置Mock。
     */
    @BeforeEach
    void resetMock() {
        reset(monitorDeviceMapper, statusLogMapper, deviceStatusWarningEvaluateService);
    }

    /**
     * 人工标记设备健康状态时同步写状态日志。
     */
    @Test
    void markHealthStatusUpdatesDeviceAndWritesStatusLog() {
        GisMonitorDevice device = new GisMonitorDevice();
        device.setDeviceId(10L);
        device.setHealthStatus("ONLINE");
        when(monitorDeviceMapper.selectById(10L)).thenReturn(device);
        when(monitorDeviceMapper.updateById(org.mockito.ArgumentMatchers.<GisMonitorDevice>any())).thenReturn(1);
        when(statusLogMapper.insert(org.mockito.ArgumentMatchers.<GisDeviceStatusLog>any())).thenReturn(1);

        Boolean result = service.markHealthStatus(10L, "FAULT", "现场人工标记故障");

        assertThat(result).isTrue();
        verify(monitorDeviceMapper).updateById(org.mockito.ArgumentMatchers.<GisMonitorDevice>argThat(update -> "FAULT".equals(update.getHealthStatus())));
        verify(statusLogMapper).insert(org.mockito.ArgumentMatchers.<GisDeviceStatusLog>argThat(log ->
            "ONLINE".equals(log.getBeforeStatus())
                && "FAULT".equals(log.getAfterStatus())
                && "现场人工标记故障".equals(log.getChangeReason())
        ));
    }

    /**
     * 设备长时间未上报时刷新为离线。
     */
    @Test
    void refreshHealthStatusMarksOfflineWhenLastCollectTimeExpired() {
        GisMonitorDevice device = new GisMonitorDevice();
        device.setDeviceId(10L);
        device.setHealthStatus("ONLINE");
        device.setLastCollectTime(LocalDateTime.now().minusMinutes(61));
        when(monitorDeviceMapper.selectById(10L)).thenReturn(device);
        when(monitorDeviceMapper.updateById(org.mockito.ArgumentMatchers.<GisMonitorDevice>any())).thenReturn(1);
        when(statusLogMapper.insert(org.mockito.ArgumentMatchers.<GisDeviceStatusLog>any())).thenReturn(1);

        Boolean result = service.refreshHealthStatus(10L);

        assertThat(result).isTrue();
        verify(monitorDeviceMapper).updateById(org.mockito.ArgumentMatchers.<GisMonitorDevice>argThat(update -> "OFFLINE".equals(update.getHealthStatus())));
    }

    /**
     * 设备超过二十分钟未上报时刷新为离线。
     */
    @Test
    void refreshHealthStatusMarksOfflineAfterSixtyMinutesWithoutMonitorData() {
        GisMonitorDevice device = new GisMonitorDevice();
        device.setDeviceId(10L);
        device.setHealthStatus("ONLINE");
        device.setLastCollectTime(LocalDateTime.now().minusMinutes(61));
        when(monitorDeviceMapper.selectById(10L)).thenReturn(device);
        when(monitorDeviceMapper.updateById(org.mockito.ArgumentMatchers.<GisMonitorDevice>any())).thenReturn(1);
        when(statusLogMapper.insert(org.mockito.ArgumentMatchers.<GisDeviceStatusLog>any())).thenReturn(1);

        Boolean result = service.refreshHealthStatus(10L);

        assertThat(result).isTrue();
        verify(monitorDeviceMapper).updateById(org.mockito.ArgumentMatchers.<GisMonitorDevice>argThat(update -> "OFFLINE".equals(update.getHealthStatus())));
        verify(deviceStatusWarningEvaluateService).handleDeviceOffline(org.mockito.ArgumentMatchers.same(device), any(LocalDateTime.class));
    }

    /**
     * 批量刷新只更新健康状态发生变化的设备并写状态日志。
     */
    @Test
    void refreshAllHealthStatusUpdatesOnlyChangedDevices() {
        GisMonitorDevice changed = new GisMonitorDevice();
        changed.setDeviceId(10L);
        changed.setHealthStatus("ONLINE");
        changed.setLastCollectTime(LocalDateTime.now().minusMinutes(61));
        GisMonitorDevice unchangedOffline = new GisMonitorDevice();
        unchangedOffline.setDeviceId(11L);
        unchangedOffline.setHealthStatus("OFFLINE");
        unchangedOffline.setLastCollectTime(LocalDateTime.now().minusMinutes(61));
        GisMonitorDevice unchangedOnline = new GisMonitorDevice();
        unchangedOnline.setDeviceId(12L);
        unchangedOnline.setHealthStatus("ONLINE");
        unchangedOnline.setLastCollectTime(LocalDateTime.now().minusSeconds(20));
        when(monitorDeviceMapper.selectAllForHealthStatusRefresh()).thenReturn(List.of(changed, unchangedOffline, unchangedOnline));
        when(monitorDeviceMapper.updateHealthStatusByIdWithoutDataPermission(10L, "OFFLINE")).thenReturn(1);
        when(statusLogMapper.insert(org.mockito.ArgumentMatchers.<GisDeviceStatusLog>any())).thenReturn(1);

        int result = service.refreshAllHealthStatus();

        assertThat(result).isEqualTo(1);
        verify(deviceStatusWarningEvaluateService).handleDeviceOffline(org.mockito.ArgumentMatchers.same(changed), any(LocalDateTime.class));
        verify(deviceStatusWarningEvaluateService, never()).handleDeviceOffline(org.mockito.ArgumentMatchers.same(unchangedOffline), any(LocalDateTime.class));
        verify(monitorDeviceMapper).updateHealthStatusByIdWithoutDataPermission(10L, "OFFLINE");
        verify(monitorDeviceMapper, never()).updateHealthStatusByIdWithoutDataPermission(11L, "OFFLINE");
        verify(monitorDeviceMapper, never()).updateHealthStatusByIdWithoutDataPermission(12L, "ONLINE");
        verify(statusLogMapper).insert(org.mockito.ArgumentMatchers.<GisDeviceStatusLog>argThat(log ->
            Long.valueOf(10L).equals(log.getDeviceId())
                && "ONLINE".equals(log.getBeforeStatus())
                && "OFFLINE".equals(log.getAfterStatus())
                && "系统定时刷新设备健康状态".equals(log.getChangeReason())
        ));
    }

    /**
     * 批量刷新设备恢复在线时关闭离线预警。
     */
    @Test
    void refreshAllHealthStatusClosesOfflineWarningsWhenDeviceBackOnline() {
        GisMonitorDevice recovered = new GisMonitorDevice();
        recovered.setDeviceId(10L);
        recovered.setHealthStatus("OFFLINE");
        recovered.setLastCollectTime(LocalDateTime.now());
        when(monitorDeviceMapper.selectAllForHealthStatusRefresh()).thenReturn(List.of(recovered));
        when(monitorDeviceMapper.updateHealthStatusByIdWithoutDataPermission(10L, "ONLINE")).thenReturn(1);
        when(statusLogMapper.insert(org.mockito.ArgumentMatchers.<GisDeviceStatusLog>any())).thenReturn(1);
        when(deviceStatusWarningEvaluateService.handleDeviceOnline(org.mockito.ArgumentMatchers.eq(10L), any(LocalDateTime.class))).thenReturn(1);

        int result = service.refreshAllHealthStatus();

        assertThat(result).isEqualTo(1);
        verify(monitorDeviceMapper).updateHealthStatusByIdWithoutDataPermission(10L, "ONLINE");
        verify(deviceStatusWarningEvaluateService).handleDeviceOnline(org.mockito.ArgumentMatchers.eq(10L), any(LocalDateTime.class));
    }

    /**
     * 人工标记拒绝非法健康状态。
     */
    @Test
    void markHealthStatusRejectsInvalidStatus() {
        assertThatThrownBy(() -> service.markHealthStatus(10L, "BAD", "状态测试"))
            .isInstanceOf(ServiceException.class)
            .hasMessage("设备健康状态不合法");
    }

    /**
     * 测试配置。
     */
    @Configuration
    static class TestConfig {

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
         * 设备绑定Mapper。
         *
         * @return 设备绑定Mapper
         */
        @Bean
        org.dromara.gis.mapper.GisDeviceBindMapper deviceBindMapper() {
            return mock(org.dromara.gis.mapper.GisDeviceBindMapper.class);
        }

        /**
         * 设备状态日志Mapper。
         *
         * @return 设备状态日志Mapper
         */
        @Bean
        GisDeviceStatusLogMapper statusLogMapper() {
            return mock(GisDeviceStatusLogMapper.class);
        }

        /**
         * 业务编号服务。
         *
         * @return 业务编号服务
         */
        @Bean
        BusinessCodeService businessCodeService() {
            return mock(BusinessCodeService.class);
        }

        /**
         * 设备状态预警评估服务。
         *
         * @return 设备状态预警评估服务
         */
        @Bean
        IGisDeviceStatusWarningEvaluateService deviceStatusWarningEvaluateService() {
            return mock(IGisDeviceStatusWarningEvaluateService.class);
        }

        /**
         * 监测设备服务。
         *
         * @param monitorDeviceMapper 监测设备Mapper
         * @param deviceBindMapper 设备绑定Mapper
         * @param accessConfigMapper 接入配置Mapper
         * @param businessCodeService 业务编号服务
         * @param statusLogMapper 状态日志Mapper
         * @param relationResponseAssembler 响应关联对象补全组件
         * @return 监测设备服务
         */
        @Bean
        GisMonitorDeviceServiceImpl service(
            GisMonitorDeviceMapper monitorDeviceMapper,
            org.dromara.gis.mapper.GisDeviceBindMapper deviceBindMapper,
            org.dromara.gis.mapper.GisDeviceAccessConfigMapper accessConfigMapper,
            BusinessCodeService businessCodeService,
            GisDeviceStatusLogMapper statusLogMapper,
            GisRelationResponseAssembler relationResponseAssembler,
            IGisDeviceStatusWarningEvaluateService deviceStatusWarningEvaluateService
        ) {
            return new GisMonitorDeviceServiceImpl(
                monitorDeviceMapper,
                deviceBindMapper,
                accessConfigMapper,
                businessCodeService,
                statusLogMapper,
                relationResponseAssembler,
                deviceStatusWarningEvaluateService,
                mock(org.dromara.gis.mapper.GisTopologyEdgeMapper.class),
                mock(org.dromara.gis.mapper.GisEnterpriseMapper.class),
                mock(org.dromara.gis.service.IGisVideoDeviceStatusService.class)
            );
        }

        /**
         * 接入配置Mapper。
         *
         * @return 接入配置Mapper
         */
        @Bean
        org.dromara.gis.mapper.GisDeviceAccessConfigMapper accessConfigMapper() {
            return mock(org.dromara.gis.mapper.GisDeviceAccessConfigMapper.class);
        }

        /**
         * 响应关联对象补全组件。
         *
         * @return 响应关联对象补全组件
         */
        @Bean
        GisRelationResponseAssembler relationResponseAssembler() {
            return mock(GisRelationResponseAssembler.class);
        }
    }
}
