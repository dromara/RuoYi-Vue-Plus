package org.dromara.gis.service.impl;

import org.dromara.gis.client.StarStreamClient;
import org.dromara.gis.client.StarStreamException;
import org.dromara.gis.client.StarStreamGbChannel;
import org.dromara.gis.config.StarStreamProperties;
import org.dromara.gis.domain.GisDeviceStatusLog;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.mapper.GisDeviceStatusLogMapper;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisDeviceStatusWarningEvaluateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 视频设备在线状态服务测试。
 *
 * @author Liu Hao
 */
class GisVideoDeviceStatusServiceImplTest {

    private static final String GB_DEVICE_ID = "34020000001320000012";
    private static final String GB_CHANNEL_ID = "34020000001320000001";

    private GisMonitorDeviceMapper deviceMapper;
    private GisDeviceStatusLogMapper statusLogMapper;
    private StarStreamClient client;
    private StarStreamProperties properties;
    private IGisDeviceStatusWarningEvaluateService warningService;
    private GisVideoDeviceStatusServiceImpl service;

    @BeforeEach
    void setUp() {
        deviceMapper = mock(GisMonitorDeviceMapper.class);
        statusLogMapper = mock(GisDeviceStatusLogMapper.class);
        client = mock(StarStreamClient.class);
        warningService = mock(IGisDeviceStatusWarningEvaluateService.class);
        properties = new StarStreamProperties();
        properties.setEnabled(true);
        properties.setBaseUrl("http://36.152.16.106:60011");
        properties.setApiKey("test-api-key");
        service = new GisVideoDeviceStatusServiceImpl(
            deviceMapper, statusLogMapper, client, properties, warningService);
    }

    @Test
    void marksOnlineWhenAnyChannelOnline() {
        GisMonitorDevice device = videoDevice("OFFLINE");
        when(deviceMapper.selectVideoDevicesForStatusRefresh()).thenReturn(List.of(device));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(
            channel("OFFLINE"), channel("ONLINE")));
        when(deviceMapper.updateHealthStatusByIdWithoutDataPermission(1L, "ONLINE")).thenReturn(1);

        int changed = service.refreshOnlineStatus();

        assertThat(changed).isEqualTo(1);
        verify(deviceMapper).updateHealthStatusByIdWithoutDataPermission(1L, "ONLINE");
        verify(statusLogMapper).insert(org.mockito.ArgumentMatchers.<GisDeviceStatusLog>argThat(log ->
            "OFFLINE".equals(log.getBeforeStatus())
                && "ONLINE".equals(log.getAfterStatus())
                && "系统定时按星流通道刷新视频设备状态".equals(log.getChangeReason())));
        verify(warningService).handleDeviceOnline(eq(1L), any(LocalDateTime.class));
    }

    @Test
    void marksOfflineWhenAllChannelsOffline() {
        GisMonitorDevice device = videoDevice("ONLINE");
        when(deviceMapper.selectVideoDevicesForStatusRefresh()).thenReturn(List.of(device));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel("OFFLINE")));
        when(deviceMapper.updateHealthStatusByIdWithoutDataPermission(1L, "OFFLINE")).thenReturn(1);

        int changed = service.refreshOnlineStatus();

        assertThat(changed).isEqualTo(1);
        verify(deviceMapper).updateHealthStatusByIdWithoutDataPermission(1L, "OFFLINE");
        verify(warningService).handleDeviceOffline(eq(device), any(LocalDateTime.class));
    }

    @Test
    void marksOfflineWhenChannelListEmpty() {
        GisMonitorDevice device = videoDevice("ONLINE");
        when(deviceMapper.selectVideoDevicesForStatusRefresh()).thenReturn(List.of(device));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of());
        when(deviceMapper.updateHealthStatusByIdWithoutDataPermission(1L, "OFFLINE")).thenReturn(1);

        int changed = service.refreshOnlineStatus();

        assertThat(changed).isEqualTo(1);
        verify(deviceMapper).updateHealthStatusByIdWithoutDataPermission(1L, "OFFLINE");
    }

    @Test
    void keepsStatusWhenStarStreamUnavailable() {
        GisMonitorDevice device = videoDevice("ONLINE");
        when(deviceMapper.selectVideoDevicesForStatusRefresh()).thenReturn(List.of(device));
        when(client.listGbChannels(GB_DEVICE_ID))
            .thenThrow(new StarStreamException(502, "星流服务不可达", null));

        int changed = service.refreshOnlineStatus();

        assertThat(changed).isZero();
        verify(deviceMapper, never()).updateHealthStatusByIdWithoutDataPermission(anyLong(), any());
        verify(statusLogMapper, never()).insert(any(GisDeviceStatusLog.class));
    }

    @Test
    void marksOfflineWhenDeviceCodeBlank() {
        GisMonitorDevice device = videoDevice("ONLINE");
        device.setDeviceCode(" ");
        when(deviceMapper.selectVideoDevicesForStatusRefresh()).thenReturn(List.of(device));
        when(deviceMapper.updateHealthStatusByIdWithoutDataPermission(1L, "OFFLINE")).thenReturn(1);

        int changed = service.refreshOnlineStatus();

        assertThat(changed).isEqualTo(1);
        verify(client, never()).listGbChannels(any());
        verify(deviceMapper).updateHealthStatusByIdWithoutDataPermission(1L, "OFFLINE");
    }

    @Test
    void skipsUpdateWhenStatusUnchanged() {
        GisMonitorDevice device = videoDevice("ONLINE");
        when(deviceMapper.selectVideoDevicesForStatusRefresh()).thenReturn(List.of(device));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel("ONLINE")));

        int changed = service.refreshOnlineStatus();

        assertThat(changed).isZero();
        verify(deviceMapper, never()).updateHealthStatusByIdWithoutDataPermission(anyLong(), any());
        verify(statusLogMapper, never()).insert(any(GisDeviceStatusLog.class));
    }

    @Test
    void skipsAllWhenStarStreamNotConfigured() {
        properties.setApiKey(" ");

        int changed = service.refreshOnlineStatus();

        assertThat(changed).isZero();
        verify(deviceMapper, never()).selectVideoDevicesForStatusRefresh();
    }

    @Test
    void singleDeviceRefreshUsesChannelList() {
        GisMonitorDevice device = videoDevice("OFFLINE");
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel("ONLINE")));
        when(deviceMapper.updateHealthStatusByIdWithoutDataPermission(1L, "ONLINE")).thenReturn(1);

        boolean refreshed = service.refreshOnlineStatus(device);

        assertThat(refreshed).isTrue();
        verify(deviceMapper).updateHealthStatusByIdWithoutDataPermission(1L, "ONLINE");
    }

    @Test
    void singleDeviceRefreshRejectsNull() {
        assertThat(service.refreshOnlineStatus((GisMonitorDevice) null)).isFalse();
        verify(deviceMapper, never()).updateHealthStatusByIdWithoutDataPermission(anyLong(), any());
    }

    private GisMonitorDevice videoDevice(String healthStatus) {
        GisMonitorDevice device = new GisMonitorDevice();
        device.setDeviceId(1L);
        device.setDeviceCode(GB_DEVICE_ID);
        device.setDeviceName("点位1摄像机");
        device.setDeviceType("VIDEO");
        device.setStatus("0");
        device.setHealthStatus(healthStatus);
        return device;
    }

    private StarStreamGbChannel channel(String status) {
        return new StarStreamGbChannel(GB_CHANNEL_ID, GB_DEVICE_ID, "点位1", status, "idle", 0);
    }
}
