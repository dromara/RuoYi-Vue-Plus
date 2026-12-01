package org.dromara.gis.sl651.protocol;

import io.netty.handler.codec.DecoderException;

/**
 * SL 651-2014 帧解码异常。
 *
 * @author Liu Hao
 */
public class GisSl651FrameDecodeException extends DecoderException {

    /**
     * 原始报文十六进制内容。
     */
    private final String rawContent;

    /**
     * 是否需要关闭连接。
     */
    private final boolean closeConnection;

    /**
     * 创建帧解码异常。
     *
     * @param rawContent     原始报文十六进制内容
     * @param errorMessage   错误说明
     * @param closeConnection 是否需要关闭连接
     */
    public GisSl651FrameDecodeException(String rawContent, String errorMessage, boolean closeConnection) {
        super(errorMessage);
        this.rawContent = rawContent;
        this.closeConnection = closeConnection;
    }

    /**
     * 获取原始报文十六进制内容。
     *
     * @return 原始报文十六进制内容
     */
    public String getRawContent() {
        return rawContent;
    }

    /**
     * 是否关闭连接。
     *
     * @return true 表示关闭连接
     */
    public boolean isCloseConnection() {
        return closeConnection;
    }
}
