package org.dromara.gis.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.client.StarStreamClient;
import org.dromara.gis.client.StarStreamException;
import org.dromara.gis.client.StarStreamGbChannel;
import org.dromara.gis.client.StarStreamPlayback;
import org.dromara.gis.client.StarStreamPlayState;
import org.dromara.gis.client.StarStreamPlayToken;
import org.dromara.gis.config.StarStreamProperties;
import org.dromara.gis.domain.GisMonitorDevice;
import org.dromara.gis.domain.vo.GisVideoChannelListVo;
import org.dromara.gis.domain.vo.GisVideoLiveVo;
import org.dromara.gis.mapper.GisMonitorDeviceMapper;
import org.dromara.gis.service.IGisVideoLiveService;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 视频直播服务实现。
 *
 * <p>设备编号即国标设备 ID；通道列表实时取自星流，不在本地维护第二份。
 * 通道列表与播放地址拆成两个动作：列表不带令牌、不点火，只有真正要播某一路时
 * 才点火并签发绑定该路的拉流令牌。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class GisVideoLiveServiceImpl implements IGisVideoLiveService {

    /**
     * 视频设备类型编码。
     */
    private static final String DEVICE_TYPE_VIDEO = "VIDEO";

    /**
     * 等待流起来时的轮询间隔（毫秒）。
     */
    private static final long WARMUP_POLL_INTERVAL_MS = 500L;

    /**
     * 令牌提前失效的缓冲时间（秒），避免拿到即将过期的令牌。
     */
    private static final long TOKEN_EXPIRY_BUFFER_SECONDS = 300L;

    /**
     * 拉流令牌缓存，key 为 app + '|' + stream。
     */
    private final Map<String, CachedToken> tokenCache = new ConcurrentHashMap<>();

    private final GisMonitorDeviceMapper monitorDeviceMapper;
    private final StarStreamClient starStreamClient;
    private final StarStreamProperties properties;

    /**
     * 查询设备下的星流视频通道列表。
     *
     * @param deviceId 监测设备主键
     * @return 设备与通道列表
     */
    @Override
    public GisVideoChannelListVo queryDeviceChannels(Long deviceId) {
        DeviceContext context = resolveDevice(deviceId);

        GisVideoChannelListVo vo = new GisVideoChannelListVo();
        vo.setDeviceId(context.device().getDeviceId());
        vo.setDeviceCode(context.gbDeviceId());
        vo.setDeviceName(context.device().getDeviceName());
        List<GisVideoChannelListVo.ChannelItemVo> channels = new ArrayList<>();
        try {
            for (StarStreamGbChannel channel : starStreamClient.listGbChannels(context.gbDeviceId())) {
                GisVideoChannelListVo.ChannelItemVo item = new GisVideoChannelListVo.ChannelItemVo();
                item.setChannelCode(channel.id());
                item.setChannelName(channel.name());
                item.setStatus(channel.status());
                item.setState(channel.state());
                item.setViewers(channel.viewers());
                channels.add(item);
            }
        } catch (StarStreamException e) {
            throw new ServiceException(starStreamMessage(e), e);
        }
        vo.setChannels(channels);
        return vo;
    }

    /**
     * 查询设备下某一路通道的直播地址。
     *
     * <p>通道必须属于该设备：先按设备编号取星流通道列表再按通道 ID 匹配，
     * 避免用 A 设备的设备主键 + B 设备的通道 ID 拼出越权地址。</p>
     *
     * @param deviceId    监测设备主键
     * @param channelCode 国标通道 ID
     * @return 该通道的三路播放地址
     */
    @Override
    public GisVideoLiveVo queryChannelLive(Long deviceId, String channelCode) {
        if (StringUtils.isBlank(channelCode)) {
            throw new ServiceException("通道编码不能为空");
        }
        DeviceContext context = resolveDevice(deviceId);
        StarStreamGbChannel channel = findChannel(context.gbDeviceId(), channelCode);

        String app = StringUtils.blankToDefault(properties.getApp(), "gb28181");
        String stream = pendingStream(context.gbDeviceId(), channel.id());
        WarmupResult warmup = warmup(channel, warmupDeadline());

        GisVideoLiveVo vo = new GisVideoLiveVo();
        vo.setDeviceId(context.device().getDeviceId());
        vo.setDeviceCode(context.gbDeviceId());
        vo.setDeviceName(context.device().getDeviceName());
        vo.setChannelCode(channel.id());
        vo.setChannelName(channel.name());
        vo.setApp(app);
        vo.setStream(stream);
        vo.setState(warmup.state());
        vo.setRetryAfterMs(warmup.retryAfterMs());
        try {
            StarStreamPlayToken token = issueToken(app, stream);
            vo.setTokenExpiresAt(token.expiresAt());
            vo.setUrls(buildUrls(app, stream, token.token()));
        } catch (StarStreamException e) {
            log.warn("星流签令牌失败: channel={}, msg={}", channel.id(), e.getMessage());
            vo.setError(starStreamMessage(e));
        }
        return vo;
    }

    /**
     * 从星流通道列表里定位指定通道。
     *
     * @param gbDeviceId  国标设备 ID
     * @param channelCode 国标通道 ID
     * @return 星流通道
     */
    private StarStreamGbChannel findChannel(String gbDeviceId, String channelCode) {
        try {
            for (StarStreamGbChannel channel : starStreamClient.listGbChannels(gbDeviceId)) {
                if (channelCode.equals(channel.id())) {
                    return channel;
                }
            }
        } catch (StarStreamException e) {
            throw new ServiceException(starStreamMessage(e), e);
        }
        throw new ServiceException("该设备下不存在此视频通道：" + channelCode);
    }

    /**
     * 校验设备并取出国标设备 ID。
     *
     * @param deviceId 监测设备主键
     * @return 设备上下文
     */
    private DeviceContext resolveDevice(Long deviceId) {
        GisMonitorDevice device = monitorDeviceMapper.selectById(deviceId);
        if (device == null) {
            throw new ServiceException("监测设备不存在");
        }
        if (!isVideoDevice(device.getDeviceType())) {
            throw new ServiceException("该设备不是视频设备");
        }
        if (!"0".equals(device.getStatus())) {
            throw new ServiceException("视频设备已禁用");
        }
        String gbDeviceId = StringUtils.trim(device.getDeviceCode());
        if (StringUtils.isBlank(gbDeviceId)) {
            throw new ServiceException("设备编号未配置，无法定位星流设备");
        }
        validConfig();
        return new DeviceContext(device, gbDeviceId);
    }

    /**
     * 签发或复用拉流令牌。
     *
     * <p>令牌绑定 app + stream，有效期通常 12 小时；同一路流重复打开播放器时
     * 直接复用缓存，既省星流配额也省一次网络往返。</p>
     *
     * @param app    应用名
     * @param stream 流名
     * @return 拉流令牌
     */
    private StarStreamPlayToken issueToken(String app, String stream) {
        String cacheKey = app + "|" + stream;
        CachedToken cached = tokenCache.get(cacheKey);
        if (cached != null && cached.valid()) {
            return cached.token();
        }
        StarStreamPlayToken token = starStreamClient.issuePlayToken(app, stream);
        Instant expiresAt = parseExpiry(token.expiresAt());
        if (expiresAt != null) {
            tokenCache.put(cacheKey, new CachedToken(token, expiresAt));
        }
        return token;
    }

    /**
     * 解析令牌过期时间。
     *
     * @param expiresAt RFC3339 时间
     * @return 过期时刻；解析失败时为空
     */
    private Instant parseExpiry(String expiresAt) {
        if (StringUtils.isBlank(expiresAt)) {
            return null;
        }
        try {
            return OffsetDateTime.parse(expiresAt).toInstant();
        } catch (DateTimeParseException e) {
            log.warn("星流令牌过期时间无法解析: {}", expiresAt);
            return null;
        }
    }

    /**
     * 尽力点火；失败不影响地址返回。
     *
     * @param channel        星流通道
     * @param warmupDeadline 等待流起来的截止时刻
     * @return 播放态
     */
    private WarmupResult warmup(StarStreamGbChannel channel, long warmupDeadline) {
        if ("OFFLINE".equalsIgnoreCase(channel.status())) {
            return new WarmupResult("offline", null);
        }
        if ("playing".equalsIgnoreCase(channel.state())) {
            return new WarmupResult("playing", null);
        }
        if (!Boolean.TRUE.equals(properties.getWarmupEnabled())) {
            return new WarmupResult(null, null);
        }
        try {
            StarStreamPlayState playState = starStreamClient.playChannel(channel.id());
            if (playState == null) {
                return new WarmupResult(null, null);
            }
            if (!"starting".equalsIgnoreCase(playState.state())) {
                return new WarmupResult(playState.state(), playState.retryAfterMs());
            }
            return awaitPlaying(channel.id(), playState.state(), warmupDeadline);
        } catch (StarStreamException e) {
            log.warn("星流点火失败，保留地址返回: channel={}, msg={}", channel.id(), e.getMessage());
            return new WarmupResult(null, null);
        }
    }

    /**
     * 点火后短暂等待流真正起来，避免调用方立刻拉流时撞上冷启动失败。
     *
     * @param channelId     通道 ID
     * @param fallbackState 点火返回的初始状态
     * @param deadline      等待流起来的截止时刻
     * @return 最终播放态
     */
    private WarmupResult awaitPlaying(String channelId, String fallbackState, long deadline) {
        if (System.currentTimeMillis() >= deadline) {
            return new WarmupResult(fallbackState, null);
        }
        String state = fallbackState;
        Long retryAfterMs = null;
        while (isWarming(state) && System.currentTimeMillis() < deadline) {
            if (!sleep(WARMUP_POLL_INTERVAL_MS)) {
                break;
            }
            try {
                StarStreamPlayback playback = starStreamClient.getChannelPlayback(channelId);
                state = playback.state();
                retryAfterMs = playback.retryAfterMs();
            } catch (StarStreamException e) {
                log.warn("查询星流播放态失败: channel={}, msg={}", channelId, e.getMessage());
                break;
            }
        }
        return new WarmupResult(state, retryAfterMs);
    }

    /**
     * 判断播放态是否还在起流过程中。
     *
     * <p>实测点火后第一次查 playback 可能返回 {@code idle}（命令已入队、流还没出现），
     * 下一轮才变 {@code playing}；所以 idle/unknown 也要继续等，不能一见到就收工。</p>
     *
     * @param state 播放态
     * @return true 表示还应继续轮询
     */
    private boolean isWarming(String state) {
        return state == null
            || "starting".equalsIgnoreCase(state)
            || "idle".equalsIgnoreCase(state)
            || "unknown".equalsIgnoreCase(state);
    }

    /**
     * 短暂休眠。
     *
     * @param millis 毫秒
     * @return false 表示线程被中断
     */
    private boolean sleep(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * 计算等待流起来的截止时刻。
     *
     * @return 截止时刻（毫秒时间戳）
     */
    private long warmupDeadline() {
        if (!Boolean.TRUE.equals(properties.getWarmupEnabled())) {
            return System.currentTimeMillis();
        }
        int waitMs = properties.getWarmupWaitMs() == null ? 0 : properties.getWarmupWaitMs();
        return System.currentTimeMillis() + Math.max(waitMs, 0);
    }

    /**
     * 拼三路播放地址。
     *
     * @param app    应用名
     * @param stream 流名
     * @param token  拉流令牌
     * @return 三路地址
     */
    private GisVideoLiveVo.PlayUrlsVo buildUrls(String app, String stream, String token) {
        String base = trimTrailingSlash(StringUtils.trim(properties.getBaseUrl()));
        String wsBase = toWsBase(base);
        String encodedApp = UriUtils.encodePathSegment(app, StandardCharsets.UTF_8);
        String encodedStream = UriUtils.encodePathSegment(stream, StandardCharsets.UTF_8);
        // URLEncoder 会把令牌里的 '+' 编成 %2B；UriUtils.encodeQueryParam 会留下 '+'，
        // 而服务端 url.ParseQuery 会把未转义的 '+' 解成空格，导致令牌校验失败。
        String encodedToken = URLEncoder.encode(token, StandardCharsets.UTF_8);
        String queryApp = URLEncoder.encode(app, StandardCharsets.UTF_8);
        String queryStream = URLEncoder.encode(stream, StandardCharsets.UTF_8);

        GisVideoLiveVo.PlayUrlsVo urls = new GisVideoLiveVo.PlayUrlsVo();
        urls.setWebrtc(base + "/rtc/v1/whep/?app=" + queryApp
            + "&stream=" + queryStream
            + "&t=" + encodedToken);
        urls.setWsflv(wsBase + "/api/v1/media/streams/" + encodedApp + "/" + encodedStream
            + "/wsflv.flv?t=" + encodedToken);
        urls.setHttpflv(base + "/" + encodedApp + "/" + encodedStream + ".flv?t=" + encodedToken);
        return urls;
    }

    /**
     * 国标流名：设备 ID + 下划线 + 通道 ID。
     *
     * @param gbDeviceId 国标设备 ID
     * @param channelId  国标通道 ID
     * @return 流名
     */
    private String pendingStream(String gbDeviceId, String channelId) {
        return gbDeviceId + "_" + channelId;
    }

    /**
     * 校验星流连接配置。
     */
    private void validConfig() {
        if (!Boolean.TRUE.equals(properties.getEnabled())
            || StringUtils.isBlank(properties.getBaseUrl())
            || StringUtils.isBlank(properties.getApiKey())) {
            throw new ServiceException("星流视频服务未配置");
        }
    }

    /**
     * 判断设备类型是否含视频。
     *
     * @param deviceType 设备类型，多个用逗号分隔
     * @return true 表示是视频设备
     */
    private boolean isVideoDevice(String deviceType) {
        if (StringUtils.isBlank(deviceType)) {
            return false;
        }
        for (String type : deviceType.split(StringUtils.SEPARATOR)) {
            if (DEVICE_TYPE_VIDEO.equals(type.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 把星流异常转成可读的 ServiceException 文案。
     *
     * @param e 星流异常
     * @return 错误文案
     */
    private String starStreamMessage(StarStreamException e) {
        String message;
        if (e.getCode() == 401 || e.getCode() == 403) {
            message = "星流开放接口鉴权失败，请检查 API Key 与 scope：" + e.getMessage();
        } else if (e.getCode() == 429) {
            message = "星流接口限流，请稍后重试：" + e.getMessage();
        } else {
            message = "星流接口调用失败：" + e.getMessage();
        }
        if (StringUtils.isNotBlank(e.getRequestId())) {
            message += "（request_id=" + e.getRequestId() + "）";
        }
        return message;
    }

    /**
     * 去掉基址末尾的斜杠。
     *
     * @param base 基址
     * @return 无尾斜杠的基址
     */
    private String trimTrailingSlash(String base) {
        String value = base;
        while (value != null && value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    /**
     * 把 http(s) 基址换成 ws(s)。
     *
     * @param base HTTP 基址
     * @return WebSocket 基址
     */
    private String toWsBase(String base) {
        if (base != null && base.startsWith("https://")) {
            return "wss://" + base.substring("https://".length());
        }
        if (base != null && base.startsWith("http://")) {
            return "ws://" + base.substring("http://".length());
        }
        return base;
    }

    /**
     * 校验通过的设备上下文。
     *
     * @param device    监测设备
     * @param gbDeviceId 国标设备 ID
     */
    private record DeviceContext(GisMonitorDevice device, String gbDeviceId) {
    }

    /**
     * 点火结果。
     *
     * @param state        播放态
     * @param retryAfterMs 失败时的剩余冷却毫秒数
     */
    private record WarmupResult(String state, Long retryAfterMs) {
    }

    /**
     * 缓存的拉流令牌。
     *
     * @param token     令牌
     * @param expiresAt 过期时刻
     */
    private record CachedToken(StarStreamPlayToken token, Instant expiresAt) {

        /**
         * 是否仍在安全可用期内。
         *
         * @return true 表示可复用
         */
        boolean valid() {
            return expiresAt.isAfter(Instant.now().plusSeconds(TOKEN_EXPIRY_BUFFER_SECONDS));
        }
    }
}
