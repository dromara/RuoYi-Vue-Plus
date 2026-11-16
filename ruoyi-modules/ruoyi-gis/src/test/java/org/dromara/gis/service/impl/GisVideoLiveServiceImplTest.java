package org.dromara.gis.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.client.StarStreamClient;
import org.dromara.gis.client.StarStreamException;
import org.dromara.gis.client.StarStreamGbChannel;
import org.dromara.gis.client.StarStreamPlayback;
import org.dromara.gis.client.StarStreamPlayState;
import org.dromara.gis.client.StarStreamPlayToken;
import org.dromara.gis.config.StarStreamProperties;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.vo.GisVideoLiveVo;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 设备直播地址服务测试。
 *
 * @author Liu Hao
 */
class GisVideoLiveServiceImplTest {

    private static final String GB_DEVICE_ID = "34020000001110000001";
    private static final String GB_CHANNEL_ID = "34020000001320000001";
    private static final String STREAM = GB_DEVICE_ID + "_" + GB_CHANNEL_ID;

    private GisMonitorDeviceMapper deviceMapper;
    private StarStreamClient client;
    private StarStreamProperties properties;
    private GisVideoLiveServiceImpl service;

    @BeforeEach
    void setUp() {
        deviceMapper = mock(GisMonitorDeviceMapper.class);
        client = mock(StarStreamClient.class);
        properties = new StarStreamProperties();
        properties.setEnabled(true);
        properties.setBaseUrl("http://36.152.16.106:60011");
        properties.setApiKey("ssk_test");
        properties.setApp("gb28181");
        properties.setWarmupEnabled(true);
        properties.setWarmupWaitMs(0);
        service = new GisVideoLiveServiceImpl(deviceMapper, client, properties);
    }

    @Test
    void buildsThreeUrlsWithToken() {
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel()));
        when(client.playChannel(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayState(GB_CHANNEL_ID, GB_DEVICE_ID, "starting", null));
        when(client.issuePlayToken("gb28181", STREAM))
            .thenReturn(new StarStreamPlayToken("jwt-token", "gb28181", STREAM, "2026-11-17T04:30:00Z"));

        GisVideoLiveVo vo = service.queryDeviceLive(1L);

        assertThat(vo.getDeviceId()).isEqualTo(1L);
        assertThat(vo.getDeviceCode()).isEqualTo(GB_DEVICE_ID);
        assertThat(vo.getChannels()).hasSize(1);
        GisVideoLiveVo.ChannelLiveVo channel = vo.getChannels().get(0);
        assertThat(channel.getChannelCode()).isEqualTo(GB_CHANNEL_ID);
        assertThat(channel.getChannelName()).isEqualTo("前门");
        assertThat(channel.getStream()).isEqualTo(STREAM);
        assertThat(channel.getState()).isEqualTo("starting");
        assertThat(channel.getTokenExpiresAt()).isEqualTo("2026-11-17T04:30:00Z");
        assertThat(channel.getUrls().getWebrtc())
            .isEqualTo("http://36.152.16.106:60011/rtc/v1/whep/?app=gb28181&stream=" + STREAM + "&t=jwt-token");
        assertThat(channel.getUrls().getWsflv())
            .isEqualTo("ws://36.152.16.106:60011/api/v1/media/streams/gb28181/" + STREAM + "/wsflv.flv?t=jwt-token");
        assertThat(channel.getUrls().getHttpflv())
            .isEqualTo("http://36.152.16.106:60011/gb28181/" + STREAM + ".flv?t=jwt-token");
        verify(client).playChannel(GB_CHANNEL_ID);
    }

    @Test
    void httpsBaseUsesWss() {
        properties.setBaseUrl("https://starstream.example.com");
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel()));
        when(client.playChannel(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayState(GB_CHANNEL_ID, GB_DEVICE_ID, "starting", null));
        when(client.issuePlayToken("gb28181", STREAM))
            .thenReturn(new StarStreamPlayToken("jwt-token", "gb28181", STREAM, "2026-11-17T04:30:00Z"));

        GisVideoLiveVo vo = service.queryDeviceLive(1L);

        assertThat(vo.getChannels().get(0).getUrls().getWsflv())
            .startsWith("wss://starstream.example.com/api/v1/media/streams/gb28181/");
    }

    @Test
    void emptyChannelsReturnEmptyList() {
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of());

        GisVideoLiveVo vo = service.queryDeviceLive(1L);

        assertThat(vo.getChannels()).isEmpty();
    }

    @Test
    void warmupFailureStillReturnsUrls() {
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel()));
        when(client.playChannel(GB_CHANNEL_ID))
            .thenThrow(new StarStreamException(500, "enqueue failed", "rid-warmup"));
        when(client.issuePlayToken("gb28181", STREAM))
            .thenReturn(new StarStreamPlayToken("jwt-token", "gb28181", STREAM, "2026-11-17T04:30:00Z"));

        GisVideoLiveVo vo = service.queryDeviceLive(1L);

        GisVideoLiveVo.ChannelLiveVo channel = vo.getChannels().get(0);
        assertThat(channel.getState()).isNull();
        assertThat(channel.getUrls().getHttpflv()).contains("/gb28181/" + STREAM + ".flv");
    }

    @Test
    void rejectsNonVideoDevice() {
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("FLOW"));

        assertThatThrownBy(() -> service.queryDeviceLive(1L))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("不是视频设备");
    }

    @Test
    void rejectsDisabledDevice() {
        GisMonitorDevice device = videoDevice("VIDEO");
        device.setStatus("1");
        when(deviceMapper.selectById(1L)).thenReturn(device);

        assertThatThrownBy(() -> service.queryDeviceLive(1L))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("已禁用");
    }

    @Test
    void rejectsBlankDeviceCode() {
        GisMonitorDevice device = videoDevice("VIDEO");
        device.setDeviceCode(" ");
        when(deviceMapper.selectById(1L)).thenReturn(device);

        assertThatThrownBy(() -> service.queryDeviceLive(1L))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("设备编号未配置");
    }

    @Test
    void wrapsStarStreamErrorWithRequestId() {
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID))
            .thenThrow(new StarStreamException(403, "insufficient scope", "rid-403"));

        assertThatThrownBy(() -> service.queryDeviceLive(1L))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("insufficient scope")
            .hasMessageContaining("rid-403");
    }

    @Test
    void encodesTokenQueryChars() {
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel()));
        when(client.playChannel(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayState(GB_CHANNEL_ID, GB_DEVICE_ID, "playing", null));
        when(client.issuePlayToken("gb28181", STREAM))
            .thenReturn(new StarStreamPlayToken("a+b/c=", "gb28181", STREAM, "2026-11-17T04:30:00Z"));

        GisVideoLiveVo vo = service.queryDeviceLive(1L);

        String encodedToken = URLEncoder.encode("a+b/c=", StandardCharsets.UTF_8);
        assertThat(vo.getChannels().get(0).getUrls().getWebrtc()).endsWith("&t=" + encodedToken);
        assertThat(vo.getChannels().get(0).getUrls().getWsflv()).endsWith("?t=" + encodedToken);
        assertThat(vo.getChannels().get(0).getUrls().getHttpflv()).endsWith("?t=" + encodedToken);
        assertThat(encodedToken).contains("%2B").doesNotContain("+");
    }

    @Test
    void offlineChannelSkipsWarmup() {
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(
            new StarStreamGbChannel(GB_CHANNEL_ID, GB_DEVICE_ID, "前门", "OFFLINE", "idle", 0)));
        when(client.issuePlayToken("gb28181", STREAM))
            .thenReturn(new StarStreamPlayToken("jwt-token", "gb28181", STREAM, "2026-11-17T04:30:00Z"));

        GisVideoLiveVo vo = service.queryDeviceLive(1L);

        assertThat(vo.getChannels().get(0).getState()).isEqualTo("offline");
        assertThat(vo.getChannels().get(0).getUrls()).isNotNull();
        verify(client, never()).playChannel(GB_CHANNEL_ID);
    }

    @Test
    void channelFailureDoesNotAbortOthers() {
        String secondChannelId = "34020000001320000002";
        String secondStream = GB_DEVICE_ID + "_" + secondChannelId;
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(
            channel(),
            new StarStreamGbChannel(secondChannelId, GB_DEVICE_ID, "后门", "ONLINE", "idle", 0)));
        when(client.playChannel(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayState(GB_CHANNEL_ID, GB_DEVICE_ID, "starting", null));
        when(client.playChannel(secondChannelId))
            .thenReturn(new StarStreamPlayState(secondChannelId, GB_DEVICE_ID, "starting", null));
        when(client.issuePlayToken("gb28181", STREAM))
            .thenThrow(new StarStreamException(429, "rate limit exceeded", "rid-429"));
        when(client.issuePlayToken("gb28181", secondStream))
            .thenReturn(new StarStreamPlayToken("jwt-2", "gb28181", secondStream, "2026-11-17T04:30:00Z"));

        GisVideoLiveVo vo = service.queryDeviceLive(1L);

        assertThat(vo.getChannels()).hasSize(2);
        assertThat(vo.getChannels().get(0).getError()).contains("rate limit exceeded").contains("rid-429");
        assertThat(vo.getChannels().get(0).getUrls()).isNull();
        assertThat(vo.getChannels().get(1).getUrls().getHttpflv()).contains("jwt-2");
    }

    @Test
    void waitsUntilPlaying() {
        properties.setWarmupWaitMs(2000);
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel()));
        when(client.playChannel(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayState(GB_CHANNEL_ID, GB_DEVICE_ID, "starting", null));
        when(client.getChannelPlayback(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayback("playing", null));
        when(client.issuePlayToken("gb28181", STREAM))
            .thenReturn(new StarStreamPlayToken("jwt-token", "gb28181", STREAM, "2026-11-17T04:30:00Z"));

        GisVideoLiveVo vo = service.queryDeviceLive(1L);

        assertThat(vo.getChannels().get(0).getState()).isEqualTo("playing");
        verify(client).getChannelPlayback(GB_CHANNEL_ID);
    }

    @Test
    void keepsPollingAfterTransientIdle() {
        properties.setWarmupWaitMs(3000);
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel()));
        when(client.playChannel(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayState(GB_CHANNEL_ID, GB_DEVICE_ID, "starting", null));
        when(client.getChannelPlayback(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayback("idle", null))
            .thenReturn(new StarStreamPlayback("playing", null));
        when(client.issuePlayToken("gb28181", STREAM))
            .thenReturn(new StarStreamPlayToken("jwt-token", "gb28181", STREAM, "2026-11-17T04:30:00Z"));

        GisVideoLiveVo vo = service.queryDeviceLive(1L);

        assertThat(vo.getChannels().get(0).getState()).isEqualTo("playing");
        verify(client, times(2)).getChannelPlayback(GB_CHANNEL_ID);
    }

    @Test
    void reusesCachedToken() {
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel()));
        when(client.playChannel(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayState(GB_CHANNEL_ID, GB_DEVICE_ID, "playing", null));
        when(client.issuePlayToken("gb28181", STREAM))
            .thenReturn(new StarStreamPlayToken("jwt-token", "gb28181", STREAM, "2099-01-01T00:00:00Z"));

        service.queryDeviceLive(1L);
        service.queryDeviceLive(1L);

        verify(client, times(1)).issuePlayToken("gb28181", STREAM);
    }

    @Test
    void warmupTimeoutKeepsStarting() {
        properties.setWarmupWaitMs(600);
        when(deviceMapper.selectById(1L)).thenReturn(videoDevice("VIDEO"));
        when(client.listGbChannels(GB_DEVICE_ID)).thenReturn(List.of(channel()));
        when(client.playChannel(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayState(GB_CHANNEL_ID, GB_DEVICE_ID, "starting", null));
        when(client.getChannelPlayback(GB_CHANNEL_ID))
            .thenReturn(new StarStreamPlayback("starting", null));
        when(client.issuePlayToken("gb28181", STREAM))
            .thenReturn(new StarStreamPlayToken("jwt-token", "gb28181", STREAM, "2026-11-17T04:30:00Z"));

        GisVideoLiveVo vo = service.queryDeviceLive(1L);

        assertThat(vo.getChannels().get(0).getState()).isEqualTo("starting");
    }

    private GisMonitorDevice videoDevice(String deviceType) {
        GisMonitorDevice device = new GisMonitorDevice();
        device.setDeviceId(1L);
        device.setDeviceName("东门摄像机");
        device.setDeviceCode(GB_DEVICE_ID);
        device.setDeviceType(deviceType);
        device.setStatus("0");
        return device;
    }

    private StarStreamGbChannel channel() {
        return new StarStreamGbChannel(GB_CHANNEL_ID, GB_DEVICE_ID, "前门", "ONLINE", "idle", 0);
    }
}
