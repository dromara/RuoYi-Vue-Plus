package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.GisDeviceAccessConfig;
import org.dromara.gis.domain.GisDeviceCollectTask;
import org.dromara.gis.domain.GisVideoChannel;
import org.dromara.gis.mapper.GisDeviceAccessConfigMapper;
import org.dromara.gis.mapper.GisDeviceCollectTaskMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.mapper.GisVideoChannelMapper;
import org.dromara.gis.pull.GisDevicePullExecutor;
import org.dromara.gis.service.cache.GisDeviceAccessConfigCacheService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * GIS设备类模块状态修改测试：开关只提交主键与状态，不应被全量必填校验拦截。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisCrudUpdateStatusTest {

    private final GisDeviceAccessConfigMapper accessConfigMapper = mock(GisDeviceAccessConfigMapper.class);
    private final GisDeviceAccessConfigCacheService accessConfigCacheService = mock(GisDeviceAccessConfigCacheService.class);
    private final GisDeviceCollectTaskMapper collectTaskMapper = mock(GisDeviceCollectTaskMapper.class);
    private final GisDevicePullExecutor pullExecutor = mock(GisDevicePullExecutor.class);
    private final GisMonitorDeviceMapper monitorDeviceMapper = mock(GisMonitorDeviceMapper.class);
    private final GisVideoChannelMapper videoChannelMapper = mock(GisVideoChannelMapper.class);

    private final GisDeviceAccessConfigServiceImpl accessConfigService =
        new GisDeviceAccessConfigServiceImpl(accessConfigMapper, accessConfigCacheService);
    private final GisDeviceCollectTaskServiceImpl collectTaskService =
        new GisDeviceCollectTaskServiceImpl(collectTaskMapper, pullExecutor, monitorDeviceMapper, accessConfigMapper);
    private final GisVideoChannelServiceImpl videoChannelService =
        new GisVideoChannelServiceImpl(videoChannelMapper);

    @AfterEach
    void resetMocks() {
        reset(accessConfigMapper, accessConfigCacheService, collectTaskMapper, videoChannelMapper,
            pullExecutor, monitorDeviceMapper);
    }

    @Test
    void accessConfigUpdateStatusWritesOnlyStatusAndClearsCache() {
        when(accessConfigMapper.updateById(any(GisDeviceAccessConfig.class))).thenReturn(1);

        assertThat(accessConfigService.updateStatus(11L, "1")).isTrue();

        ArgumentCaptor<GisDeviceAccessConfig> captor = ArgumentCaptor.forClass(GisDeviceAccessConfig.class);
        verify(accessConfigMapper).updateById(captor.capture());
        GisDeviceAccessConfig update = captor.getValue();
        assertThat(update.getConfigId()).isEqualTo(11L);
        assertThat(update.getStatus()).isEqualTo("1");
        assertThat(update.getConfigCode()).isNull();
        assertThat(update.getConfigName()).isNull();
        verify(accessConfigCacheService).clearAll();
    }

    @Test
    void accessConfigUpdateStatusRejectsIllegalStatus() {
        assertThatThrownBy(() -> accessConfigService.updateStatus(11L, "2"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("状态值不合法");
        verify(accessConfigMapper, never()).updateById(any(GisDeviceAccessConfig.class));
        verify(accessConfigCacheService, never()).clearAll();
    }

    @Test
    void collectTaskUpdateStatusWritesOnlyStatus() {
        when(collectTaskMapper.updateById(any(GisDeviceCollectTask.class))).thenReturn(1);

        assertThat(collectTaskService.updateStatus(12L, "1")).isTrue();

        ArgumentCaptor<GisDeviceCollectTask> captor = ArgumentCaptor.forClass(GisDeviceCollectTask.class);
        verify(collectTaskMapper).updateById(captor.capture());
        GisDeviceCollectTask update = captor.getValue();
        assertThat(update.getTaskId()).isEqualTo(12L);
        assertThat(update.getStatus()).isEqualTo("1");
        assertThat(update.getTaskCode()).isNull();
        assertThat(update.getTaskName()).isNull();
    }

    @Test
    void collectTaskUpdateStatusRejectsIllegalStatus() {
        assertThatThrownBy(() -> collectTaskService.updateStatus(12L, "YES"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("状态值不合法");
        verify(collectTaskMapper, never()).updateById(any(GisDeviceCollectTask.class));
    }

    @Test
    void videoChannelUpdateStatusWritesOnlyStatus() {
        when(videoChannelMapper.updateById(any(GisVideoChannel.class))).thenReturn(1);

        assertThat(videoChannelService.updateStatus(13L, "1")).isTrue();

        ArgumentCaptor<GisVideoChannel> captor = ArgumentCaptor.forClass(GisVideoChannel.class);
        verify(videoChannelMapper).updateById(captor.capture());
        GisVideoChannel update = captor.getValue();
        assertThat(update.getChannelId()).isEqualTo(13L);
        assertThat(update.getStatus()).isEqualTo("1");
        assertThat(update.getChannelCode()).isNull();
        assertThat(update.getChannelName()).isNull();
    }

    @Test
    void videoChannelUpdateStatusRejectsIllegalStatus() {
        assertThatThrownBy(() -> videoChannelService.updateStatus(13L, "2"))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("状态值不合法");
        verify(videoChannelMapper, never()).updateById(any(GisVideoChannel.class));
    }
}
