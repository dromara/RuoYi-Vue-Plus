package org.dromara.gis.pull.pmc;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 基于 Spring {@link RestTemplate} 的平台会话实现。
 *
 * <p>三件事用到了 RestTemplate 之外的显式处理，都是这个站点逼出来的：</p>
 *
 * <ol>
 *   <li><b>不跟随重定向</b>：登录成功的判据是 302 与其 {@code Set-Cookie}，
 *       默认跟随重定向就会把这两样东西吃掉。这里用一个把
 *       {@code setInstanceFollowRedirects(false)} 打开的请求工厂来关掉它。</li>
 *   <li><b>自带 Cookie</b>：{@code .ASPXAUTH} 必须显式带回去。RestTemplate
 *       没有内置 Cookie 容器，而引入 Apache HttpClient 只为拿一个 Cookie 容器
 *       不划算，因此这里维护一个最小 Cookie 表（只存 name=value）。</li>
 *   <li><b>按响应声明的编码解码</b>：RestTemplate 的字符串转换器在响应未声明
 *       {@code charset} 时会退回 ISO-8859-1，中文会乱码；这里改为读 {@code byte[]}
 *       后按 {@code Content-Type} 的 charset 解码，未声明时用 UTF-8 并在出现替换字符时
 *       回退 GB18030。</li>
 * </ol>
 *
 * @author Liu Hao
 */
@Slf4j
@Component
public class GisPmcRestTemplateHttpSession implements GisPmcHttpSession {

    /**
     * 请求头时间格式，ASP.NET 与 IIS 使用 RFC 1123。
     */
    private static final DateTimeFormatter HTTP_DATE = DateTimeFormatter.RFC_1123_DATE_TIME;

    /**
     * 未声明编码时的兜底编码。
     */
    private static final Charset DEFAULT_CHARSET = StandardCharsets.UTF_8;

    /**
     * UTF-8 解码出现替换字符时的回退编码，覆盖老政务站的 GBK 系列编码。
     */
    private static final Charset FALLBACK_CHARSET = Charset.forName("GB18030");

    private static final String USER_AGENT =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    /**
     * 最小 Cookie 表。会话是共享的，因此所有操作串行化。
     */
    private final Map<String, String> cookies = new LinkedHashMap<>();

    /**
     * 发起 GET 请求。
     *
     * @param url            完整地址
     * @param timeoutSeconds 超时秒数
     * @return 响应
     */
    @Override
    public synchronized GisPmcHttpResponse get(String url, int timeoutSeconds) {
        return exchange(url, HttpMethod.GET, null, timeoutSeconds);
    }

    /**
     * 发起表单 POST 请求，不跟随重定向。
     *
     * @param url            完整地址
     * @param form           表单字段
     * @param timeoutSeconds 超时秒数
     * @return 响应
     */
    @Override
    public synchronized GisPmcHttpResponse postForm(String url, Map<String, String> form, int timeoutSeconds) {
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        if (form != null) {
            form.forEach(body::add);
        }
        return exchange(url, HttpMethod.POST, body, timeoutSeconds);
    }

    /**
     * 清空会话 Cookie。
     */
    @Override
    public synchronized void reset() {
        cookies.clear();
    }

    /**
     * 发起一次请求。
     *
     * @param url            完整地址
     * @param method         请求方法
     * @param form           表单内容，GET 时为 null
     * @param timeoutSeconds 超时秒数
     * @return 响应
     */
    private GisPmcHttpResponse exchange(String url, HttpMethod method, MultiValueMap<String, String> form,
                                        int timeoutSeconds) {
        RestTemplate restTemplate = buildRestTemplate(timeoutSeconds);
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.USER_AGENT, USER_AGENT);
        if (!cookies.isEmpty()) {
            headers.set(HttpHeaders.COOKIE, cookieHeader());
        }
        HttpEntity<?> request = form == null ? new HttpEntity<>(headers) : new HttpEntity<>(form, headers);
        try {
            ResponseEntity<byte[]> response = restTemplate.exchange(url, method, request, byte[].class);
            return toResult(response.getStatusCode().value(), response.getHeaders(), response.getBody());
        } catch (RestClientResponseException e) {
            // 平台返回 4xx/5xx 时不要把异常抛给上层：状态码本身就是判据
            return toResult(e.getStatusCode().value(), e.getResponseHeaders(), e.getResponseBodyAsByteArray());
        }
    }

    /**
     * 构建本次请求使用的 RestTemplate。
     *
     * <p>超时来自接入配置，因而是逐请求的，请求工厂也就逐请求创建。</p>
     *
     * @param timeoutSeconds 超时秒数
     * @return RestTemplate
     */
    private RestTemplate buildRestTemplate(int timeoutSeconds) {
        int millis = Math.max(timeoutSeconds, 1) * 1000;
        SimpleClientHttpRequestFactory factory = new RedirectlessRequestFactory();
        factory.setConnectTimeout(millis);
        factory.setReadTimeout(millis);
        return new RestTemplate(factory);
    }

    /**
     * 组装响应结果并更新 Cookie。
     *
     * @param statusCode 状态码
     * @param headers    响应头
     * @param body       响应正文
     * @return 响应
     */
    private GisPmcHttpResponse toResult(int statusCode, HttpHeaders headers, byte[] body) {
        storeCookies(headers);
        return new GisPmcHttpResponse(
            statusCode,
            headers == null ? "" : StringUtils.defaultString(headers.getFirst(HttpHeaders.LOCATION)),
            decodeBody(body, headers),
            parseServerTime(headers)
        );
    }

    /**
     * 拼接 Cookie 请求头。
     *
     * @return Cookie 请求头
     */
    private String cookieHeader() {
        StringBuilder builder = new StringBuilder();
        cookies.forEach((name, value) -> {
            if (!builder.isEmpty()) {
                builder.append("; ");
            }
            builder.append(name).append('=').append(value);
        });
        return builder.toString();
    }

    /**
     * 记录响应下发的 Cookie。
     *
     * @param headers 响应头
     */
    private void storeCookies(HttpHeaders headers) {
        if (headers == null) {
            return;
        }
        List<String> setCookies = headers.get(HttpHeaders.SET_COOKIE);
        if (setCookies == null || setCookies.isEmpty()) {
            return;
        }
        for (String raw : setCookies) {
            if (StringUtils.isBlank(raw)) {
                continue;
            }
            String pair = raw.split(";", 2)[0].trim();
            int separator = pair.indexOf('=');
            if (separator <= 0) {
                continue;
            }
            String name = pair.substring(0, separator).trim();
            String value = pair.substring(separator + 1).trim();
            if (isExpired(raw)) {
                cookies.remove(name);
            } else if (!value.isEmpty()) {
                cookies.put(name, value);
            }
        }
    }

    /**
     * 判断 Set-Cookie 是否表示立即失效。
     *
     * @param raw 原始 Set-Cookie 头
     * @return true 表示失效
     */
    private boolean isExpired(String raw) {
        String lower = raw.toLowerCase(Locale.ROOT);
        return lower.contains("max-age=0") || lower.contains("expires=thu, 01 jan 1970");
    }

    /**
     * 按响应声明的编码解码正文。
     *
     * @param body    正文
     * @param headers 响应头
     * @return 解码结果
     */
    private String decodeBody(byte[] body, HttpHeaders headers) {
        if (body == null || body.length == 0) {
            return "";
        }
        MediaType contentType = headers == null ? null : headers.getContentType();
        Charset declared = contentType == null ? null : contentType.getCharset();
        if (declared != null) {
            return new String(body, declared);
        }
        String decoded = new String(body, DEFAULT_CHARSET);
        if (decoded.indexOf('\uFFFD') < 0) {
            return decoded;
        }
        log.debug("平台响应未声明编码且 UTF-8 解出替换字符，回退 {}", FALLBACK_CHARSET);
        return new String(body, FALLBACK_CHARSET);
    }

    /**
     * 解析响应头里的平台时间。
     *
     * @param headers 响应头
     * @return 平台本地时间，缺失或不可解析时返回 null
     */
    private LocalDateTime parseServerTime(HttpHeaders headers) {
        if (headers == null) {
            return null;
        }
        String value = headers.getFirst(HttpHeaders.DATE);
        if (StringUtils.isBlank(value)) {
            return null;
        }
        try {
            return OffsetDateTime.parse(value, HTTP_DATE)
                .atZoneSameInstant(ZoneId.systemDefault())
                .toLocalDateTime();
        } catch (RuntimeException e) {
            log.debug("无法解析平台响应头时间：{}", value);
            return null;
        }
    }

    /**
     * 关闭重定向跟随的请求工厂。
     */
    private static final class RedirectlessRequestFactory extends SimpleClientHttpRequestFactory {

        /**
         * 关闭 HttpURLConnection 的自动重定向。
         *
         * @param connection 连接
         * @param httpMethod 请求方法
         * @throws IOException 设置失败时抛出
         */
        @Override
        protected void prepareConnection(HttpURLConnection connection, String httpMethod) throws IOException {
            super.prepareConnection(connection, httpMethod);
            connection.setInstanceFollowRedirects(false);
        }
    }
}
