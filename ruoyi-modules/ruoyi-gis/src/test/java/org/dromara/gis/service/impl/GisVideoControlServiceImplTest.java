package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisControlCommand;
import org.dromara.gis.domain.GisVideoChannel;
import org.dromara.gis.domain.bo.GisControlCommandBo;
import org.dromara.gis.domain.vo.GisControlCommandVo;
import org.dromara.gis.domain.vo.GisDeviceControlActionVo;
import org.dromara.gis.domain.vo.GisMonitorDeviceVo;
import org.dromara.gis.control.adapter.GisDeviceControlAdapterRegistry;
import org.dromara.gis.control.adapter.GisDeviceControlRequest;
import org.dromara.gis.mapper.GisControlCommandMapper;
import org.dromara.gis.mapper.GisControlCommandOutboxMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisVideoChannelMapper;
import org.dromara.gis.service.IGisControlCommandService;
import org.dromara.gis.service.IGisVideoChannelService;
import org.dromara.gis.service.GisDeviceControlActionResolver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS视频通道和控制指令服务测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
@SpringJUnitConfig(GisVideoControlServiceImplTest.TestConfig.class)
class GisVideoControlServiceImplTest {

    @Autowired
    private GisVideoChannelMapper videoChannelMapper;

    @Autowired
    private GisControlCommandMapper controlCommandMapper;

    @Autowired
    private GisMonitorDeviceMapper monitorDeviceMapper;

    @Autowired
    private IGisVideoChannelService videoChannelService;

    @Autowired
    private IGisControlCommandService controlCommandService;

    @BeforeEach
    void resetMock() {
        reset(videoChannelMapper, controlCommandMapper, monitorDeviceMapper);
    }

    @Test
    void getPlayUrlReturnsConfiguredStreamUrl() {
        GisVideoChannel channel = new GisVideoChannel();
        channel.setChannelId(10L);
        channel.setStreamUrl("rtsp://127.0.0.1/live/001");
        channel.setStatus("0");
        when(videoChannelMapper.selectById(10L)).thenReturn(channel);

        String url = videoChannelService.getPlayUrl(10L);

        assertThat(url).isEqualTo("rtsp://127.0.0.1/live/001");
    }

    @Test
    void sendExistingControlCommandRecordsPendingWithoutRealDeviceDispatch() {
        GisControlCommand existing = new GisControlCommand();
        existing.setCommandId(100L);
        existing.setCommandCode("CTRL-VIDEO-100");
        existing.setDeviceId(20L);
        existing.setTargetType("MONITOR_DEVICE");
        existing.setTargetId(20L);
        existing.setActionCode("VIDEO_RESET_CUSTOM");
        existing.setCommandPayload("{\"reason\":\"test\"}");
        existing.setAuthStatus("PASSED");
        when(monitorDeviceMapper.selectVoById(20L)).thenReturn(enabledDevice());
        when(controlCommandMapper.selectById(100L)).thenReturn(existing);
        when(controlCommandMapper.updateById(org.mockito.ArgumentMatchers.<GisControlCommand>any())).thenReturn(1);

        GisControlCommandVo result = controlCommandService.send(100L);

        assertThat(result.getExecuteStatus()).isEqualTo("PENDING");
        assertThat(result.getAuthStatus()).isEqualTo("PASSED");
        verify(controlCommandMapper).updateById(org.mockito.ArgumentMatchers.<GisControlCommand>argThat(command ->
            command.getCommandCode() != null
                && "VIDEO_RESET_CUSTOM".equals(command.getCommandType())
                && "PENDING".equals(command.getExecuteStatus())
        ));
    }

    @Test
    void precheckRejectsOfflineDevice() {
        GisControlCommandBo bo = new GisControlCommandBo();
        bo.setDeviceId(20L);
        bo.setCommandType("RESET");
        GisMonitorDeviceVo device = enabledDevice();
        device.setHealthStatus("OFFLINE");
        when(monitorDeviceMapper.selectVoById(20L)).thenReturn(device);

        assertThatThrownBy(() -> controlCommandService.precheck(bo))
            .isInstanceOf(ServiceException.class)
            .hasMessage("离线或故障设备不允许远程控制");
    }

    private GisMonitorDeviceVo enabledDevice() {
        GisMonitorDeviceVo device = new GisMonitorDeviceVo();
        device.setDeviceId(20L);
        device.setStatus("0");
        device.setHealthStatus("ONLINE");
        return device;
    }

    @Configuration
    static class TestConfig {

        @Bean
        GisVideoChannelMapper videoChannelMapper() {
            return mock(GisVideoChannelMapper.class);
        }

        @Bean
        GisControlCommandMapper controlCommandMapper() {
            return mock(GisControlCommandMapper.class);
        }

        @Bean
        GisMonitorDeviceMapper monitorDeviceMapper() {
            return mock(GisMonitorDeviceMapper.class);
        }

        @Bean
        GisControlCommandOutboxMapper controlCommandOutboxMapper() {
            return mock(GisControlCommandOutboxMapper.class);
        }

        @Bean
        GisDeviceControlActionResolver actionResolver() {
            GisDeviceControlActionResolver resolver = mock(GisDeviceControlActionResolver.class);
            GisDeviceControlActionVo action = new GisDeviceControlActionVo();
            action.setActionCode("VIDEO_RESET_CUSTOM");
            action.setAdapterCode("VIDEO_TEST");
            action.setEndpointTemplate("video/test");
            action.setRequestTemplate("{\"reason\":\"test\"}");
            when(resolver.resolve(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.eq("VIDEO_RESET_CUSTOM")))
                .thenReturn(action);
            return resolver;
        }

        @Bean
        GisDeviceControlAdapterRegistry controlAdapterRegistry() {
            GisDeviceControlAdapterRegistry registry = mock(GisDeviceControlAdapterRegistry.class);
            when(registry.prepare(org.mockito.ArgumentMatchers.eq("VIDEO_TEST"), org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any()))
                .thenAnswer(invocation -> {
                    GisDeviceControlActionVo action = invocation.getArgument(2);
                    GisMonitorDeviceVo device = invocation.getArgument(1);
                    String correlationId = invocation.getArgument(4);
                    return new GisDeviceControlRequest(device, action.getActionCode(), action.getAdapterCode(), "{}",
                        correlationId, "video/test", "{}", "{\"reason\":\"test\"}", 30);
                });
            return registry;
        }

        @Bean
        IGisVideoChannelService videoChannelService(GisVideoChannelMapper videoChannelMapper) {
            return new GisVideoChannelServiceImpl(videoChannelMapper);
        }

        @Bean
        IGisControlCommandService controlCommandService(GisControlCommandMapper controlCommandMapper,
                                                        GisControlCommandOutboxMapper controlCommandOutboxMapper,
                                                        GisMonitorDeviceMapper monitorDeviceMapper) {
            return new GisControlCommandServiceImpl(controlCommandMapper, controlCommandOutboxMapper,
                monitorDeviceMapper, actionResolver(), controlAdapterRegistry(), null);
        }
    }
}
