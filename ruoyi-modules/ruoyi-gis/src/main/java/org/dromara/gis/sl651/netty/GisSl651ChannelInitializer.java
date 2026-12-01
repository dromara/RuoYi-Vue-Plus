package org.dromara.gis.sl651.netty;

import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.socket.SocketChannel;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import org.dromara.gis.config.GisSl651Properties;

import java.util.function.Supplier;

/**
 * SL 651-2014 TCP连接处理链初始化器。
 *
 * @author Liu Hao
 */
public class GisSl651ChannelInitializer extends ChannelInitializer<SocketChannel> {

    /**
     * SL651服务配置。
     */
    private final GisSl651Properties properties;

    /**
     * 业务执行线程组。
     */
    private final DefaultEventExecutorGroup businessGroup;

    /**
     * 帧拆包器提供器。
     */
    private final Supplier<GisSl651FrameDecoder> frameDecoderProvider;

    /**
     * 连接处理器提供器。
     */
    private final Supplier<GisSl651ServerHandler> serverHandlerProvider;

    /**
     * 创建连接处理链初始化器。
     *
     * @param properties            SL651服务配置
     * @param businessGroup         业务执行线程组
     * @param frameDecoderProvider  帧拆包器提供器
     * @param serverHandlerProvider 连接处理器提供器
     */
    public GisSl651ChannelInitializer(GisSl651Properties properties,
                                      DefaultEventExecutorGroup businessGroup,
                                      Supplier<GisSl651FrameDecoder> frameDecoderProvider,
                                      Supplier<GisSl651ServerHandler> serverHandlerProvider) {
        this.properties = properties;
        this.businessGroup = businessGroup;
        this.frameDecoderProvider = frameDecoderProvider;
        this.serverHandlerProvider = serverHandlerProvider;
    }

    /**
     * 初始化新连接的空闲检测、拆包和业务处理链。
     *
     * @param channel 新连接通道
     */
    @Override
    protected void initChannel(SocketChannel channel) {
        ChannelPipeline pipeline = channel.pipeline();
        pipeline.addLast("idle", new IdleStateHandler(properties.getIdleTimeoutSeconds(), 0, 0));
        pipeline.addLast("frameDecoder", frameDecoderProvider.get());
        pipeline.addLast(businessGroup, "businessHandler", serverHandlerProvider.get());
    }
}
