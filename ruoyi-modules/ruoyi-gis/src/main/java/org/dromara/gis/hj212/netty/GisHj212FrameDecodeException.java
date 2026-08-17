package org.dromara.gis.hj212.netty;

import io.netty.handler.codec.DecoderException;

/**
 * HJ212 TCP帧边界解析异常。
 *
 * @author Liu Hao
 */
public class GisHj212FrameDecodeException extends DecoderException {

    /** 序列化版本号。 */
    private static final long serialVersionUID = 1L;

    /**
     * 发生异常时已经收集到的原始内容。
     */
    private final String rawContent;

    /**
     * 是否应关闭当前连接。
     */
    private final boolean closeConnection;

    /**
     * 创建帧解析异常。
     *
     * @param rawContent 原始内容
     * @param errorMessage 错误描述
     * @param closeConnection 是否关闭连接
     */
    public GisHj212FrameDecodeException(String rawContent, String errorMessage, boolean closeConnection) {
        super(errorMessage);
        this.rawContent = rawContent;
        this.closeConnection = closeConnection;
    }

    /**
     * 获取原始内容。
     *
     * @return 原始内容
     */
    public String getRawContent() {
        return rawContent;
    }

    /**
     * 判断是否应关闭连接。
     *
     * @return true表示关闭连接
     */
    public boolean isCloseConnection() {
        return closeConnection;
    }
}
