package org.dromara.gis.hj212.netty;

import io.netty.handler.codec.DecoderException;
import lombok.Getter;

import java.io.Serial;

/**
 * HJ212 TCP帧边界解析异常。
 *
 * @author Liu Hao
 */
@Getter
public class GisHj212FrameDecodeException extends DecoderException {

    /**
     * 序列化版本号。
     */
    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 发生异常时已经收集到的原始内容。
     *
     */
    private final String rawContent;

    /**
     * 是否应关闭当前连接。
     */
    private final boolean closeConnection;

    /**
     * 创建帧解析异常。
     *
     * @param rawContent      原始内容
     * @param errorMessage    错误描述
     * @param closeConnection 是否关闭连接
     */
    public GisHj212FrameDecodeException(String rawContent, String errorMessage, boolean closeConnection) {
        super(errorMessage);
        this.rawContent = rawContent;
        this.closeConnection = closeConnection;
    }

}
