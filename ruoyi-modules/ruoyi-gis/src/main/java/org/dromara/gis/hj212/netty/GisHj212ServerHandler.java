package org.dromara.gis.hj212.netty;

import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.hj212.protocol.GisHj212Frame;
import org.dromara.gis.hj212.service.GisHj212HandleResult;
import org.dromara.gis.hj212.service.IGisHj212UploadService;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

/**
 * HJ212 TCP连接业务处理器。
 *
 * @author Liu Hao
 */
@Slf4j
@Component
@ChannelHandler.Sharable
@RequiredArgsConstructor
public class GisHj212ServerHandler extends SimpleChannelInboundHandler<GisHj212Frame> {

    /** HJ212上传业务服务。 */
    private final IGisHj212UploadService uploadService;

    /**
     * 处理完整HJ212报文帧。
     *
     * @param context 通道上下文
     * @param frame 完整报文帧
     */
    @Override
    protected void channelRead0(ChannelHandlerContext context, GisHj212Frame frame) {
        GisHj212HandleResult result = uploadService.handle(frame);
        boolean hasResponse = result.response() != null && !result.response().isBlank();
        if (hasResponse) {
            var writeFuture = context.writeAndFlush(
                Unpooled.copiedBuffer(result.response(), StandardCharsets.US_ASCII));
            if (result.closeConnection()) {
                writeFuture.addListener(ChannelFutureListener.CLOSE);
            }
        } else if (result.closeConnection()) {
            context.close();
        }
    }

    /**
     * 关闭读空闲连接。
     *
     * @param context 通道上下文
     * @param event 用户事件
     * @throws Exception 事件传播异常
     */
    @Override
    public void userEventTriggered(ChannelHandlerContext context, Object event) throws Exception {
        if (event == IdleStateEvent.READER_IDLE_STATE_EVENT) {
            context.close();
            return;
        }
        super.userEventTriggered(context, event);
    }

    /**
     * 记录当前连接异常并按异常策略关闭连接。
     *
     * @param context 通道上下文
     * @param cause 异常
     */
    @Override
    public void exceptionCaught(ChannelHandlerContext context, Throwable cause) {
        if (cause instanceof GisHj212FrameDecodeException decodeException) {
            recordDecodeFailure(decodeException);
            log.warn("HJ212连接异常 remoteAddress={}, exception={}, message={}",
                context.channel().remoteAddress(), cause.getClass().getSimpleName(), sanitizeMessage(cause.getMessage()));
            if (decodeException.isCloseConnection()) {
                context.close();
            }
            return;
        }
        log.warn("HJ212连接异常 remoteAddress={}, exception={}, message={}",
            context.channel().remoteAddress(), cause.getClass().getSimpleName(), sanitizeMessage(cause.getMessage()));
        context.close();
    }

    /**
     * 保存网络层无法解码的失败帧，避免记录失败影响连接清理。
     *
     * @param exception 帧解析异常
     */
    private void recordDecodeFailure(GisHj212FrameDecodeException exception) {
        try {
            uploadService.recordFrameFailure(exception.getRawContent(), exception.getMessage(), LocalDateTime.now());
        } catch (RuntimeException recordException) {
            log.error("HJ212失败帧保存异常 exception={}, message={}",
                recordException.getClass().getSimpleName(), sanitizeMessage(recordException.getMessage()));
        }
    }

    /**
     * 脱敏异常消息中的密码字段。
     *
     * @param message 原始异常消息
     * @return 脱敏后的异常消息
     */
    private String sanitizeMessage(String message) {
        if (message == null) {
            return "";
        }
        return message
            .replaceAll("(?i)(PW\\s*=\\s*)[^;,}&\\]]+", "$1***")
            .replaceAll("(?i)(\\\"password\\\"\\s*:\\s*\\\")[^\\\"]*", "$1***");
    }
}
