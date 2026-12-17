package org.dromara.common.encrypt.filter;

import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.dromara.common.encrypt.utils.EncryptUtils;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * 加密响应参数包装类
 *
 * @author Michelle.Chung
 */
public class EncryptResponseBodyWrapper extends HttpServletResponseWrapper {

    private static final Charset RESPONSE_CHARSET = StandardCharsets.UTF_8;

    private final ByteArrayOutputStream byteArrayOutputStream;
    private final ServletOutputStream servletOutputStream;
    private PrintWriter printWriter;

    /**
     * 构造加密响应包装器。
     *
     * @param response 原始响应
     * @throws IOException 创建输出流异常
     */
    public EncryptResponseBodyWrapper(HttpServletResponse response) throws IOException {
        super(response);
        this.byteArrayOutputStream = new ByteArrayOutputStream();
        this.servletOutputStream = this.getOutputStream();
    }

    /**
     * 返回缓存响应内容的字符输出器。
     *
     * @return 字符输出器
     */
    @Override
    public PrintWriter getWriter() {
        if (printWriter == null) {
            printWriter = new PrintWriter(new OutputStreamWriter(byteArrayOutputStream, RESPONSE_CHARSET));
        }
        return printWriter;
    }

    /**
     * 刷新缓存的响应输出流和字符输出器。
     *
     * @throws IOException IO 异常
     */
    @Override
    public void flushBuffer() throws IOException {
        if (servletOutputStream != null) {
            servletOutputStream.flush();
        }
        if (printWriter != null) {
            printWriter.flush();
        }
    }

    /**
     * 重置已缓存的响应内容。
     */
    @Override
    public void reset() {
        byteArrayOutputStream.reset();
    }

    /**
     * 重置已缓存的响应缓冲区。
     */
    @Override
    public void resetBuffer() {
        byteArrayOutputStream.reset();
    }

    /**
     * 获取已缓存的响应字节。
     *
     * @return 响应字节数组
     * @throws IOException 刷新响应缓冲异常
     */
    public byte[] getResponseData() throws IOException {
        flushBuffer();
        return byteArrayOutputStream.toByteArray();
    }

    /**
     * 获取已缓存的响应内容。
     *
     * @return 响应文本
     * @throws IOException 刷新响应缓冲异常
     */
    public String getContent() throws IOException {
        flushBuffer();
        return byteArrayOutputStream.toString(RESPONSE_CHARSET);
    }

    /**
     * 获取加密内容
     *
     * @param servletResponse response
     * @param aesPassword     SM4 密钥
     * @return 加密内容
     * @throws IOException
     */
    public String getEncryptContent(HttpServletResponse servletResponse, String aesPassword) throws IOException {
        servletResponse.setCharacterEncoding(RESPONSE_CHARSET.name());
        // 获取原始内容
        String originalBody = this.getContent();
        // 对内容进行加密
        String encryptContent = EncryptUtils.encryptBySm4(originalBody, aesPassword);
        servletResponse.setContentLengthLong(encryptContent.getBytes(RESPONSE_CHARSET).length);
        return encryptContent;
    }

    /**
     * 返回缓存响应内容的二进制输出流。
     *
     * @return 响应输出流
     */
    @Override
    public ServletOutputStream getOutputStream() throws IOException {
        return new ServletOutputStream() {
            /**
             * 判断响应输出流是否可写。
             *
             * @return 固定为 true
             */
            @Override
            public boolean isReady() {
                return true;
            }

            /**
             * 设置异步写入监听器。
             *
             * @param writeListener 写入监听器
             */
            @Override
            public void setWriteListener(WriteListener writeListener) {

            }

            /**
             * 写入单个字节到响应缓存。
             *
             * @param b 待写入字节
             * @throws IOException IO 异常
             */
            @Override
            public void write(int b) throws IOException {
                byteArrayOutputStream.write(b);
            }

            /**
             * 写入字节数组到响应缓存。
             *
             * @param b 待写入字节数组
             * @throws IOException IO 异常
             */
            @Override
            public void write(byte[] b) throws IOException {
                byteArrayOutputStream.write(b);
            }

            /**
             * 写入字节数组片段到响应缓存。
             *
             * @param b 待写入字节数组
             * @param off 起始偏移量
             * @param len 写入长度
             * @throws IOException IO 异常
             */
            @Override
            public void write(byte[] b, int off, int len) throws IOException {
                byteArrayOutputStream.write(b, off, len);
            }
        };
    }

}
