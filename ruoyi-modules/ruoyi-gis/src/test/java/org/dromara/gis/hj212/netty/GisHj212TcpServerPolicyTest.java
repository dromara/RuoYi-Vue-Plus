package org.dromara.gis.hj212.netty;

import io.netty.channel.MultiThreadIoEventLoopGroup;
import io.netty.util.concurrent.EventExecutorGroup;
import org.dromara.gis.config.GisHj212Properties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.SmartLifecycle;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Modifier;
import java.net.InetSocketAddress;
import java.net.ServerSocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

/**
 * HJ212 TCP服务生命周期策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHj212TcpServerPolicyTest {

    @Test
    void implementsPublicSmartLifecycleContract() throws NoSuchMethodException {
        assertThat(SmartLifecycle.class).isAssignableFrom(GisHj212TcpServer.class);
        assertThat(Modifier.isPublic(GisHj212TcpServer.class.getDeclaredMethod("start").getModifiers())).isTrue();
        assertThat(Modifier.isPublic(GisHj212TcpServer.class.getDeclaredMethod("stop").getModifiers())).isTrue();
        assertThat(Modifier.isPublic(GisHj212TcpServer.class.getDeclaredMethod("getBoundPort").getModifiers())).isTrue();
    }

    @Test
    void disabledPropertiesDoNotBindServer() {
        GisHj212Properties properties = new GisHj212Properties();
        properties.setEnabled(false);
        GisHj212TcpServer server = new GisHj212TcpServer(properties, mock(GisHj212ServerHandler.class));

        server.start();

        assertThat(server.isRunning()).isFalse();
        assertThat(server.getBoundPort()).isEqualTo(-1);
        assertThat(ReflectionTestUtils.getField(server, "serverChannel")).isNull();
    }

    @Test
    void bindFailureStopsApplicationStartup() throws Exception {
        try (ServerSocket occupiedPort = new ServerSocket()) {
            occupiedPort.bind(new InetSocketAddress("127.0.0.1", 0));
            GisHj212Properties properties = new GisHj212Properties();
            properties.setEnabled(true);
            properties.setBindAddress("127.0.0.1");
            properties.setPort(occupiedPort.getLocalPort());
            properties.setBossThreads(1);
            properties.setWorkerThreads(1);
            properties.setBusinessThreads(1);
            GisHj212TcpServer server = new GisHj212TcpServer(properties, mock(GisHj212ServerHandler.class));

            assertThatThrownBy(server::start)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("HJ212 TCP服务绑定失败");

            assertThat(server.isRunning()).isFalse();
            assertThat(group(server, "bossGroup").isShuttingDown()).isTrue();
            assertThat(group(server, "workerGroup").isShuttingDown()).isTrue();
            assertThat(group(server, "businessGroup").isShuttingDown()).isTrue();
        }
    }

    @Test
    void usesNetty42NioIoEventLoopGroups() {
        GisHj212Properties properties = new GisHj212Properties();
        properties.setEnabled(true);
        properties.setBindAddress("127.0.0.1");
        properties.setPort(0);
        properties.setBossThreads(1);
        properties.setWorkerThreads(1);
        properties.setBusinessThreads(1);
        GisHj212TcpServer server = new GisHj212TcpServer(properties, mock(GisHj212ServerHandler.class));

        try {
            server.start();

            assertThat(group(server, "bossGroup")).isExactlyInstanceOf(MultiThreadIoEventLoopGroup.class);
            assertThat(group(server, "workerGroup")).isExactlyInstanceOf(MultiThreadIoEventLoopGroup.class);
        } finally {
            server.stop();
        }
    }

    private EventExecutorGroup group(GisHj212TcpServer server, String fieldName) {
        return (EventExecutorGroup) ReflectionTestUtils.getField(server, fieldName);
    }
}
