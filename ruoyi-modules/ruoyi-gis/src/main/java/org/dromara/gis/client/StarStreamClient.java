package org.dromara.gis.client;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.gis.config.StarStreamProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 星流开放接口客户端。
 *
 * <p>只封装本系统用到的四个端点：列国标通道、点火、查询播放态、签拉流令牌。
 * 星流所有响应的 HTTP 状态码恒为 200，成败看响应体 {@code code}，因此错误统一从响应体解析。</p>
 *
 * @author Liu Hao
 */
@Slf4j
@Component
public class StarStreamClient {

    /**
     * JSON 解析器。
     */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /**
     * 列通道的最大翻页数，防止星流返回异常 total 时死循环。
     */
    private static final int MAX_PAGES = 20;

    private final StarStreamProperties properties;
    private final RestTemplate restTemplate;

    /**
     * 构造客户端，按配置创建带超时的 RestTemplate。
     *
     * @param properties 星流配置
     */
    @Autowired
    public StarStreamClient(StarStreamProperties properties) {
        this(properties, buildRestTemplate(properties));
    }

    /**
     * 测试用构造。
     *
     * @param properties   星流配置
     * @param restTemplate 外部传入的 RestTemplate
     */
    StarStreamClient(StarStreamProperties properties, RestTemplate restTemplate) {
        this.properties = properties;
        this.restTemplate = restTemplate;
    }

    /**
     * 查询某台国标设备下的通道列表。
     *
     * @param gbDeviceId 国标设备 ID（20 位）
     * @return 通道列表；没有通道时返回空列表
     */
    public List<StarStreamGbChannel> listGbChannels(String gbDeviceId) {
        List<StarStreamGbChannel> channels = new ArrayList<>();
        int pageSize = properties.getPageSize() == null || properties.getPageSize() < 1
            ? 100 : properties.getPageSize();
        for (int page = 1; page <= MAX_PAGES; page++) {
            Map<String, Object> query = new LinkedHashMap<>();
            query.put("device_id", gbDeviceId);
            query.put("pageSize", pageSize);
            query.put("pageNum", page);
            JsonNode data = get("/openapi/v1/gb/channels", query);
            JsonNode rows = data.path("rows");
            if (!rows.isArray() || rows.isEmpty()) {
                break;
            }
            for (JsonNode row : rows) {
                String id = row.path("id").asText(null);
                if (StringUtils.isBlank(id)) {
                    continue;
                }
                channels.add(new StarStreamGbChannel(
                    id,
                    row.path("device_id").asText(null),
                    row.path("name").asText(null),
                    row.path("status").asText(null),
                    row.path("state").asText(null),
                    row.path("viewers").asInt(0)));
            }
            long total = data.path("total").asLong(channels.size());
            if (channels.size() >= total) {
                break;
            }
        }
        return channels;
    }

    /**
     * 签发一枚绑定 app + stream 的拉流令牌。
     *
     * @param app  应用名
     * @param name 流名
     * @return 拉流令牌
     */
    public StarStreamPlayToken issuePlayToken(String app, String name) {
        JsonNode data = post("/openapi/v1/streams/play-token", Map.of("app", app, "name", name));
        String token = data.path("token").asText(null);
        if (StringUtils.isBlank(token)) {
            throw new StarStreamException(502, "星流未返回拉流令牌", null);
        }
        return new StarStreamPlayToken(
            token,
            data.path("app").asText(app),
            data.path("name").asText(name),
            data.path("expires_at").asText(null));
    }

    /**
     * 幂等触发一路国标通道点播。
     *
     * @param channelId 国标通道 ID
     * @return 点火后的播放态
     */
    public StarStreamPlayState playChannel(String channelId) {
        URI uri = channelUri(channelId).pathSegment("play").build().encode().toUri();
        JsonNode data = exchange(uri, HttpMethod.POST, null);
        return new StarStreamPlayState(
            data.path("channel_id").asText(channelId),
            data.path("device_id").asText(null),
            data.path("state").asText(null),
            retryAfterMs(data));
    }

    /**
     * 查询单通道的精确播放态。
     *
     * @param channelId 国标通道 ID
     * @return 播放态
     */
    public StarStreamPlayback getChannelPlayback(String channelId) {
        URI uri = channelUri(channelId).pathSegment("playback").build().encode().toUri();
        JsonNode data = exchange(uri, HttpMethod.GET, null);
        return new StarStreamPlayback(data.path("state").asText(null), retryAfterMs(data));
    }

    /**
     * 发送 GET 请求。
     *
     * @param path  接口路径
     * @param query 查询参数
     * @return data 节点
     */
    private JsonNode get(String path, Map<String, ?> query) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(baseUrl()).path(path);
        query.forEach(builder::queryParam);
        return exchange(builder.build().encode().toUri(), HttpMethod.GET, null);
    }

    /**
     * 发送 POST 请求。
     *
     * @param path 接口路径
     * @param body 请求体，可为 null
     * @return data 节点
     */
    private JsonNode post(String path, Object body) {
        URI uri = UriComponentsBuilder.fromUriString(baseUrl()).path(path).build().encode().toUri();
        return exchange(uri, HttpMethod.POST, body);
    }

    /**
     * 拼国标通道端点的前缀，通道 ID 交给 build().encode() 只编码一次。
     *
     * @param channelId 通道 ID
     * @return URI 构造器
     */
    private UriComponentsBuilder channelUri(String channelId) {
        return UriComponentsBuilder.fromUriString(baseUrl())
            .pathSegment("openapi", "v1", "gb", "channels", channelId);
    }

    /**
     * 从响应 data 里取失败冷却毫秒数。
     *
     * @param data 响应 data
     * @return 冷却毫秒数；没有该字段时为空
     */
    private Long retryAfterMs(JsonNode data) {
        JsonNode value = data.path("retry_after_ms");
        return value.isNumber() ? value.asLong() : null;
    }

    /**
     * 发送请求并解析星流统一响应信封。
     *
     * @param uri    请求地址
     * @param method 请求方法
     * @param body   请求体
     * @return data 节点
     */
    private JsonNode exchange(URI uri, HttpMethod method, Object body) {
        String apiKey = StringUtils.trim(properties.getApiKey());
        if (StringUtils.isBlank(apiKey)) {
            throw new StarStreamException(401, "星流开放接口密钥未配置", null);
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(apiKey);
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        if (body != null) {
            headers.setContentType(MediaType.APPLICATION_JSON);
        }
        try {
            ResponseEntity<String> response = restTemplate.exchange(
                uri, method, new HttpEntity<>(body, headers), String.class);
            String raw = response.getBody();
            if (StringUtils.isBlank(raw)) {
                throw new StarStreamException(502, "星流响应为空", null);
            }
            JsonNode root = OBJECT_MAPPER.readTree(raw);
            int code = root.path("code").asInt(-1);
            if (code != 0) {
                String message = root.path("msg").asText("请求失败");
                String requestId = root.path("data").path("request_id").asText(null);
                throw new StarStreamException(code, message, requestId);
            }
            return root.path("data");
        } catch (StarStreamException e) {
            throw e;
        } catch (RestClientException e) {
            log.warn("星流接口调用失败: {}", e.getMessage());
            throw new StarStreamException(502, "星流服务不可达：" + e.getMessage(), null);
        } catch (JsonProcessingException e) {
            throw new StarStreamException(502, "星流响应解析失败", null);
        }
    }

    /**
     * 取出去掉尾部斜杠的服务基址。
     *
     * @return 服务基址
     */
    private String baseUrl() {
        String base = StringUtils.trim(properties.getBaseUrl());
        if (StringUtils.isBlank(base)) {
            throw new StarStreamException(500, "星流服务地址未配置", null);
        }
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    /**
     * 创建带连接与读取超时的 RestTemplate。
     *
     * @param properties 星流配置
     * @return RestTemplate
     */
    private static RestTemplate buildRestTemplate(StarStreamProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(timeout(properties.getConnectTimeoutMs(), 3000)));
        factory.setReadTimeout(Duration.ofMillis(timeout(properties.getReadTimeoutMs(), 5000)));
        return new RestTemplate(factory);
    }

    /**
     * 超时兜底。
     *
     * @param value        配置值
     * @param defaultValue 默认值
     * @return 毫秒数
     */
    private static long timeout(Integer value, long defaultValue) {
        return value == null || value < 1 ? defaultValue : value;
    }
}
