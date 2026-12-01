package org.dromara.gis.sl651.netty;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.gis.config.GisSl651Properties;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

import java.net.InetSocketAddress;

/**
 * SL 651-2014 TCP监听服务。
 *
 * @author Liu Hao
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GisSl651TcpServer implements SmartLifecycle {

    /**
     * 延后到常规Spring基础设施启动完成后绑定端口。
     */
    private static final int LIFECYCLE_PHASE = Integer.MAX_VALUE - 100;

    /**
     * SL651服务配置。
     */
    private final GisSl651Properties properties;

    /**
     * SL651连接处理器。
     */
    private final GisSl651ServerHandler serverHandler;

    /**
     * 连接接收线程组。
     */
    private EventLoopGroup bossGroup;

    /**
     * 网络IO线程组。
     */
    private EventLoopGroup workerGroup;

    /**
     * 业务执行线程组。
     */
    private DefaultEventExecutorGroup businessGroup;

    /**
     * TCP监听通道。
     */
    private Channel serverChannel;

    /**
     * 服务运行状态。
     */
    private volatile boolean running;

    /**
     * 启动SL651 TCP监听服务。
     */
    @Override
    public synchronized void start() {
        if (running || !properties.isEnabled()) {
            return;
        }
        bossGroup = new MultiThreadIoEventLoopGroup(properties.getBossThreads(), NioIoHandler.newFactory());
        workerGroup = new MultiThreadIoEventLoopGroup(properties.resolveWorkerThreads(), NioIoHandler.newFactory());
        businessGroup = new DefaultEventExecutorGroup(properties.resolveBusinessThreads());
        try {
            GisSl651ChannelInitializer initializer = new GisSl651ChannelInitializer(
                properties,
                businessGroup,
                () -> new GisSl651FrameDecoder(properties.getMaxFrameLength()),
                () -> serverHandler);
            ServerBootstrap bootstrap = new ServerBootstrap()
                .group(bossGroup, workerGroup)
                .channel(NioServerSocketChannel.class)
                .childHandler(initializer)
                .childOption(ChannelOption.TCP_NODELAY, true)
                .childOption(ChannelOption.SO_KEEPALIVE, true);
            ChannelFuture bindFuture = bootstrap.bind(properties.getBindAddress(), properties.getPort())
                .syncUninterruptibly();
            if (!bindFuture.isSuccess()) {
                throw new IllegalStateException("SL651 TCP服务绑定失败", bindFuture.cause());
            }
            serverChannel = bindFuture.channel();
            running = true;
            log.info("SL651 TCP服务已启动 bindAddress={}, port={}",
                properties.getBindAddress(), serverChannel.localAddress());
        } catch (Throwable exception) {
            shutdownResources();
            if (exception instanceof Error error) {
                throw error;
            }
            throw new IllegalStateException("SL651 TCP服务绑定失败", exception);
        }
    }

    /**
     * 停止SL651 TCP监听服务并释放线程组。
     */
    @Override
    public synchronized void stop() {
        shutdownResources();
    }

    /**
     * 停止服务后执行生命周期回调。
     *
     * @param callback 停止完成回调
     */
    @Override
    public void stop(Runnable callback) {
        stop();
        callback.run();
    }

    /**
     * 判断服务是否正在运行。
     *
     * @return true表示监听已成功绑定
     */
    @Override
    public boolean isRunning() {
        return running;
    }

    /**
     * 获取监听通道实际绑定端口。
     *
     * @return 实际绑定端口，未绑定时返回-1
     */
    public int getBoundPort() {
        Channel channel = serverChannel;
        return channel == null ? -1 : ((InetSocketAddress) channel.localAddress()).getPort();
    }

    /**
     * 判断是否随Spring容器自动启动。
     *
     * @return 固定为true
     */
    @Override
    public boolean isAutoStartup() {
        return true;
    }

    /**
     * 获取生命周期阶段。
     *
     * @return 延后启动阶段
     */
    @Override
    public int getPhase() {
        return LIFECYCLE_PHASE;
    }

    /**
     * 关闭监听通道和所有线程组。
     */
    private void shutdownResources() {
        running = false;
        if (serverChannel != null) {
            serverChannel.close().syncUninterruptibly();
            serverChannel = null;
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
        if (businessGroup != null) {
            businessGroup.shutdownGracefully();
        }
    }
}
