package org.dromara.gis.service.impl;

import org.dromara.gis.domain.GisNotificationLog;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.GisWarningRecord;
import org.dromara.gis.domain.vo.GisWarningRuleVo;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisNotificationLogMapper;
import org.dromara.gis.mapper.GisWarningRecordMapper;
import org.dromara.gis.mapper.GisWarningRuleMapper;
import org.dromara.gis.service.cache.GisWarningRuleCacheService;
import org.dromara.gis.service.support.GisMonitorTargetContext;
import org.dromara.gis.service.support.GisMonitorTargetResolveService;
import org.dromara.gis.service.support.GisWarningContentTemplateRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS设备状态预警评估服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisDeviceStatusWarningEvaluateServiceImplTest.TestConfig.class)
class GisDeviceStatusWarningEvaluateServiceImplTest {

    @Autowired
    private GisWarningRuleMapper ruleMapper;

    @Autowired
    private GisMonitorDeviceMapper monitorDeviceMapper;

    @Autowired
    private GisWarningRecordMapper recordMapper;

    @Autowired
    private GisNotificationLogMapper notificationLogMapper;

    @Autowired
    private GisMonitorTargetResolveService targetResolveService;

    @Autowired
    private GisDeviceStatusWarningEvaluateServiceImpl service;

    /**
     * 重置Mock。
     */
    @BeforeEach
    void resetMock() {
        reset(ruleMapper, monitorDeviceMapper, recordMapper, notificationLogMapper, targetResolveService);
    }

    /**
     * 设备从在线变为离线时创建一次离线预警。
     */
    @Test
    void handleDeviceOfflineCreatesWarningOnceForOfflineEvent() {
        LocalDateTime now = LocalDateTime.of(2026, 7, 22, 10, 0);
        GisWarningRuleVo rule = new GisWarningRuleVo();
        rule.setRuleId(9L);
        rule.setRuleName("设备离线预警");
        rule.setRuleScope("DEVICE_STATUS");
        rule.setConditionType("OFFLINE");
        rule.setDurationMinutes(5);
        rule.setWarningLevel("LEVEL_2");
        rule.setWarningType("DEVICE_OFFLINE");
        rule.setContentTemplate("设备({deviceCode})于{triggerTime}离线，最近上报时间：{lastCollectTime}");
        GisMonitorDevice device = new GisMonitorDevice();
        device.setDeviceId(10L);
        device.setDeviceCode("8026030684");
        device.setDeviceName("COD监测仪");
        device.setDeptId(100L);
        device.setLastCollectTime(now.minusMinutes(6));
        GisMonitorTargetContext target = new GisMonitorTargetContext("OUTFALL", 1001L, "1WS68", "片区5管井编号", 2001L, "和桥镇");

        when(ruleMapper.selectEnabledDeviceStatusRules("OFFLINE")).thenReturn(List.of(rule));
        when(targetResolveService.resolveByDeviceId(10L)).thenReturn(target);
        when(recordMapper.insert(ArgumentMatchers.<GisWarningRecord>any())).thenAnswer(invocation -> {
            GisWarningRecord record = invocation.getArgument(0);
            record.setWarningId(900L);
            return 1;
        });
        when(notificationLogMapper.insert(ArgumentMatchers.<GisNotificationLog>any())).thenReturn(1);

        int created = service.handleDeviceOffline(device, now);

        assertThat(created).isEqualTo(1);
        verify(monitorDeviceMapper, never()).selectDevicesLastCollectBefore(ArgumentMatchers.any());
        verify(recordMapper, never()).selectOpenDeviceStatusWarning(ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any(), ArgumentMatchers.any());
        verify(recordMapper).insert(ArgumentMatchers.<GisWarningRecord>argThat(record ->
            "DEVICE_OFFLINE".equals(record.getWarningType())
                && record.getMetricCode() == null
                && "OFFLINE".equals(record.getMetricValue())
                && Long.valueOf(2001L).equals(record.getEnterpriseId())
                && record.getWarningContent().contains("设备(8026030684)于2026-07-22 10:00离线")
        ));
    }

    /**
     * 设备恢复在线时关闭未闭环离线预警。
     */
    @Test
    void handleDeviceOnlineClosesOpenOfflineWarnings() {
        LocalDateTime recoverTime = LocalDateTime.of(2026, 7, 22, 10, 10);
        GisWarningRecord open = new GisWarningRecord();
        open.setWarningId(900L);
        open.setTriggerCount(2);
        when(recordMapper.selectOpenOfflineWarningsByDeviceId(10L)).thenReturn(List.of(open));
        when(recordMapper.updateById(ArgumentMatchers.<GisWarningRecord>any())).thenReturn(1);

        int closed = service.handleDeviceOnline(10L, recoverTime);

        assertThat(closed).isEqualTo(1);
        verify(recordMapper).updateById(ArgumentMatchers.<GisWarningRecord>argThat(update ->
            Long.valueOf(900L).equals(update.getWarningId())
                && "CLOSED".equals(update.getWarningStatus())
                && recoverTime.equals(update.getCloseTime())
                && "设备恢复在线自动关闭".equals(update.getRemark())
        ));
    }

    /**
     * 测试配置。
     */
    @Configuration
    static class TestConfig {

        /**
         * 预警规则Mapper。
         *
         * @return 预警规则Mapper
         */
        @Bean
        GisWarningRuleMapper ruleMapper() {
            return mock(GisWarningRuleMapper.class);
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
         * 预警记录Mapper。
         *
         * @return 预警记录Mapper
         */
        @Bean
        GisWarningRecordMapper recordMapper() {
            return mock(GisWarningRecordMapper.class);
        }

        /**
         * 通知日志Mapper。
         *
         * @return 通知日志Mapper
         */
        @Bean
        GisNotificationLogMapper notificationLogMapper() {
            return mock(GisNotificationLogMapper.class);
        }

        /**
         * 设备业务归属解析服务。
         *
         * @return 设备业务归属解析服务
         */
        @Bean
        GisMonitorTargetResolveService targetResolveService() {
            return mock(GisMonitorTargetResolveService.class);
        }

        /**
         * 预警内容模板渲染器。
         *
         * @return 预警内容模板渲染器
         */
        @Bean
        GisWarningContentTemplateRenderer templateRenderer() {
            return new GisWarningContentTemplateRenderer();
        }

        /**
         * 设备状态预警评估服务。
         *
         * @param ruleMapper 预警规则Mapper
         * @param recordMapper 预警记录Mapper
         * @param notificationLogMapper 通知日志Mapper
         * @param targetResolveService 设备业务归属解析服务
         * @param templateRenderer 预警内容模板渲染器
         * @return 设备状态预警评估服务
         */
        @Bean
        GisDeviceStatusWarningEvaluateServiceImpl service(
            GisWarningRuleMapper ruleMapper,
            GisWarningRecordMapper recordMapper,
            GisNotificationLogMapper notificationLogMapper,
            GisMonitorTargetResolveService targetResolveService,
            GisWarningContentTemplateRenderer templateRenderer
        ) {
            return new GisDeviceStatusWarningEvaluateServiceImpl(
                new GisWarningRuleCacheService(ruleMapper),
                recordMapper,
                notificationLogMapper,
                targetResolveService,
                templateRenderer
            );
        }
    }
}
