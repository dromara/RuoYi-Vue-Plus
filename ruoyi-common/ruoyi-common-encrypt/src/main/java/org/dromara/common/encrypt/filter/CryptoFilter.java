package org.dromara.common.encrypt.filter;

import cn.hutool.core.util.ObjectUtil;
import jakarta.servlet.*;
import cn.hutool.crypto.SmUtil;
import org.springframework.web.server.ResponseStatusException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.dromara.common.core.constant.HttpStatus;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.encrypt.annotation.ApiEncrypt;
import org.dromara.common.encrypt.properties.ApiDecryptProperties;
import org.springframework.http.HttpMethod;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.HandlerExecutionChain;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.io.IOException;


/**
 * Crypto 过滤器
 *
 * @author wdhcr
 */
public class CryptoFilter implements Filter {
    private final ApiDecryptProperties properties;
    private final RequestMappingHandlerMapping requestMappingHandlerMapping;
    private final HandlerExceptionResolver handlerExceptionResolver;

    /**
     * 构造加解密过滤器。
     *
     * @param properties                   API 解密配置
     * @param requestMappingHandlerMapping 请求映射处理器
     * @param handlerExceptionResolver     异常处理器
     */
    public CryptoFilter(ApiDecryptProperties properties,
                        RequestMappingHandlerMapping requestMappingHandlerMapping,
                        HandlerExceptionResolver handlerExceptionResolver) {
        if (properties.getMaxBodyBytes() <= 0 || properties.getMaxBodyBytes() == Integer.MAX_VALUE) {
            throw new IllegalArgumentException("请求体大小限制无效");
        }
        this.properties = properties;
        this.requestMappingHandlerMapping = requestMappingHandlerMapping;
        this.handlerExceptionResolver = handlerExceptionResolver;
        if (StringUtils.isBlank(properties.getPrivateKey())) {
            throw new IllegalArgumentException("SM2请求解密私钥不能为空");
        }
        try {
            SmUtil.sm2(properties.getPrivateKey(), null).sign(new byte[]{1});
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException("SM2 私钥配置无效", ex);
        }
    }

    /**
     * 根据接口注解与请求头执行请求解密和响应加密。
     *
     * @param request  原始请求
     * @param response 原始响应
     * @param chain    过滤器链
     * @throws IOException      IO 异常
     * @throws ServletException Servlet 异常
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest servletRequest = (HttpServletRequest) request;
        HttpServletResponse servletResponse = (HttpServletResponse) response;
        // 获取加密注解
        ApiEncrypt apiEncrypt = this.getApiEncryptAnnotation(servletRequest);
        boolean responseFlag = apiEncrypt != null && apiEncrypt.response();
        String header = servletRequest.getHeader(properties.getHeaderFlag());
        boolean body = HttpMethod.POST.matches(servletRequest.getMethod()) || HttpMethod.PUT.matches(servletRequest.getMethod());
        if (StringUtils.isBlank(header)) {
            if (responseFlag || (body && apiEncrypt != null && apiEncrypt.request())) {
                reject(servletResponse, 403, "缺少加密请求头");
                return;
            }
            chain.doFilter(request, response);
            return;
        }
        ApiPacket packet;
        try {
            if (!body && !HttpMethod.GET.matches(servletRequest.getMethod())) {
                throw new IllegalArgumentException();
            }
            String target = servletRequest.getRequestURI().substring(servletRequest.getContextPath().length());
            if (servletRequest.getQueryString() != null) {
                target += "?" + servletRequest.getQueryString();
            }
            boolean encrypted = body && !"plain".equals(servletRequest.getHeader("X-Body-Mode"));
            if (body && !encrypted && apiEncrypt != null && apiEncrypt.request()) {
                throw new IllegalArgumentException();
            }
            int limit = properties.getMaxBodyBytes();
            if (servletRequest.getContentLengthLong() > limit) {
                reject(servletResponse, 413, "请求体过大");
                return;
            }
            byte[] input = servletRequest.getInputStream().readNBytes(limit + 1);
            if (input.length > limit) {
                reject(servletResponse, 413, "请求体过大");
                return;
            }
            if (!body && input.length != 0) {
                throw new IllegalArgumentException();
            }
            packet = new ApiPacket(header, properties.getPrivateKey(), servletRequest.getMethod(), target,
                input, encrypted);
        } catch (ResponseStatusException rejected) {
            reject(servletResponse, rejected.getStatusCode().value(), rejected.getReason());
            return;
        } catch (RuntimeException invalid) {
            reject(servletResponse, 400, "请求认证失败");
            return;
        }
        ServletRequest wrapped = body ? new DecryptRequestBodyWrapper(servletRequest, packet.body()) : request;
        if (!responseFlag) {
            chain.doFilter(wrapped, response);
            return;
        }
        servletResponse.setHeader("Cache-Control", "no-store");
        EncryptResponseBodyWrapper output = new EncryptResponseBodyWrapper(servletResponse);
        chain.doFilter(wrapped, output);
        String result = packet.seal(output.getContent());
        servletResponse.setContentType("text/plain;charset=UTF-8");
        servletResponse.setContentLength(result.length());
        servletResponse.getWriter().write(result);
    }

    /**
     * 获取 ApiEncrypt 注解
     *
     * @param servletRequest 当前请求
     * @return API 加密注解
     */
    private ApiEncrypt getApiEncryptAnnotation(HttpServletRequest servletRequest) {
        // 获取注解
        try {
            HandlerExecutionChain mappingHandler = requestMappingHandlerMapping.getHandler(servletRequest);
            if (ObjectUtil.isNotNull(mappingHandler)) {
                Object handler = mappingHandler.getHandler();
                if (ObjectUtil.isNotNull(handler)) {
                    // 从handler获取注解
                    if (handler instanceof HandlerMethod handlerMethod) {
                        return handlerMethod.getMethodAnnotation(ApiEncrypt.class);
                    }
                }
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }

    /**
     * 销毁过滤器。
     */
    @Override
    public void destroy() {
    }
    /**
     * 返回统一错误，避免向客户端暴露底层密码异常。
     */
    private void reject(HttpServletResponse response, int code, String message) throws IOException {
        response.setStatus(code);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":" + code + ",\"msg\":\"" + message + "\"}");
    }
}
