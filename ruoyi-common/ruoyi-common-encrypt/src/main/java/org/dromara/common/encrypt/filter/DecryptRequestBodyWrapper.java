package org.dromara.common.encrypt.filter;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.dromara.common.core.constant.Constants;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Enumeration;

/**
 * 构建可重复读取输入流的请求包装器，缓存请求体以支持多次读取。
 *
 * @author ruoyi
 */
public class DecryptRequestBodyWrapper extends HttpServletRequestWrapper {
    /**
     * 请求体字节数据。
     */
    private final byte[] body;

    /**
     * 使用指定的请求体和媒体类型。
     *
     * @param request 原始请求
     * @param body 请求体字节
     */
    public DecryptRequestBodyWrapper(HttpServletRequest request, byte[] body) throws IOException {
        super(request);
        this.body = body;
        request.setCharacterEncoding(Constants.UTF8);
    }

    @Override
    public String getContentType() {
        return MediaType.APPLICATION_JSON_VALUE;
    }

    @Override
    public String getHeader(String name) {
        return HttpHeaders.CONTENT_TYPE.equalsIgnoreCase(name) ? getContentType() : super.getHeader(name);
    }

    @Override
    public Enumeration<String> getHeaders(String name) {
        if (HttpHeaders.CONTENT_TYPE.equalsIgnoreCase(name)) {
            return Collections.enumeration(Collections.singleton(getContentType()));
        }
        return super.getHeaders(name);
    }

    @Override
    public String getCharacterEncoding() {
        return Constants.UTF8;
    }

    @Override
    public int getContentLength() {
        return body.length;
    }

    @Override
    public long getContentLengthLong() {
        return body.length;
    }

    /**
     * 基于缓存的请求体构造字符读取器。
     *
     * @return 可重复读取的字符流
     * @throws IOException IO 异常
     */
    @Override
    public BufferedReader getReader() throws IOException {
        return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
    }

    /**
     * 返回基于缓存请求体重新生成的输入流。
     *
     * @return 可重复读取的输入流
     * @throws IOException IO 异常
     */
    @Override
    public ServletInputStream getInputStream() throws IOException {
        final ByteArrayInputStream bais = new ByteArrayInputStream(body);
        return new ServletInputStream() {
            /**
             * 读取缓存请求体的下一个字节。
             *
             * @return 下一个字节
             * @throws IOException IO 异常
             */
            @Override
            public int read() throws IOException {
                return bais.read();
            }

            /**
             * 返回缓存请求体剩余可读字节数。
             *
             * @return 剩余字节数
             * @throws IOException IO 异常
             */
            @Override
            public int available() throws IOException {
                return bais.available();
            }

            /**
             * 判断缓存请求体是否已读取完毕。
             *
             * @return 是否读取完毕
             */
            @Override
            public boolean isFinished() {
                return bais.available() == 0;
            }

            /**
             * 判断输入流是否可读。
             *
             * @return 固定为 true
             */
            @Override
            public boolean isReady() {
                return true;
            }

            /**
             * 设置异步读取监听器。
             *
             * @param readListener 读取监听器
             */
            @Override
            public void setReadListener(ReadListener readListener) {

            }
        };
    }
}
