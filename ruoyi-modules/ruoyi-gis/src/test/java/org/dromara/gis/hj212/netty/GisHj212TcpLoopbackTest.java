package org.dromara.gis.hj212.netty;

import org.dromara.gis.config.GisHj212Properties;
import org.dromara.gis.hj212.protocol.GisHj212Crc;
import org.dromara.gis.hj212.protocol.GisHj212Frame;
import org.dromara.gis.hj212.protocol.GisHj212Message;
import org.dromara.gis.hj212.protocol.GisHj212ProtocolCodec;
import org.dromara.gis.hj212.service.GisHj212HandleResult;
import org.dromara.gis.hj212.service.IGisHj212UploadService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * HJ212真实TCP回环测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHj212TcpLoopbackTest {

    /** 协议编解码器。 */
    private final GisHj212ProtocolCodec codec = new GisHj212ProtocolCodec();

    /** TCP监听服务。 */
    private GisHj212TcpServer server;

    /** 监听地址。 */
    private InetSocketAddress address;

    /** 启动随机端口TCP服务。 */
    @BeforeEach
    void setUp() {
        GisHj212Properties properties = new GisHj212Properties();
        properties.setEnabled(true);
        properties.setBindAddress("127.0.0.1");
        properties.setPort(0);
        properties.setBossThreads(1);
        properties.setWorkerThreads(1);
        properties.setBusinessThreads(1);
        properties.setIdleTimeoutSeconds(30);
        server = new GisHj212TcpServer(properties, new GisHj212ServerHandler(new LoopbackUploadService()));
        server.start();
        address = new InetSocketAddress("127.0.0.1", server.getBoundPort());
    }

    /** 停止TCP服务并释放测试资源。 */
    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop();
        }
    }

    /** 验证拆分发送的半包能够恢复并返回有效应答。 */
    @Test
    void acceptsSplitFrameAndReturnsValidResponse() throws Exception {
        String request = frame("20260817123000000");

        try (Socket socket = connect()) {
            OutputStream output = socket.getOutputStream();
            output.write(request.substring(0, 10).getBytes(StandardCharsets.US_ASCII));
            output.flush();
            output.write(request.substring(10).getBytes(StandardCharsets.US_ASCII));
            output.flush();

            GisHj212Message response = decode(readFrame(socket));
            assertThat(response.cn()).isEqualTo("9014");
            assertThat(response.cp()).contains("QnRtn=1");
        }
    }

    /** 验证一次写入的两个粘连帧能够分别返回应答。 */
    @Test
    void acceptsTwoStickyFramesAndReturnsTwoResponses() throws Exception {
        try (Socket socket = connect()) {
            OutputStream output = socket.getOutputStream();
            output.write((frame("20260817123000001") + frame("20260817123000002"))
                .getBytes(StandardCharsets.US_ASCII));
            output.flush();

            GisHj212Message first = decode(readFrame(socket));
            GisHj212Message second = decode(readFrame(socket));
            assertThat(first.cn()).isEqualTo("9014");
            assertThat(first.qn()).isEqualTo("20260817123000001");
            assertThat(first.cp()).contains("QnRtn=1");
            assertThat(second.cn()).isEqualTo("9014");
            assertThat(second.qn()).isEqualTo("20260817123000002");
            assertThat(second.cp()).contains("QnRtn=1");
        }
    }

    /** 验证超长坏连接关闭后，下一条连接仍能正常处理。 */
    @Test
    void oneBadConnectionDoesNotBreakNextConnection() throws Exception {
        try (Socket badSocket = connect()) {
            badSocket.getOutputStream().write("##9999".getBytes(StandardCharsets.US_ASCII));
            badSocket.getOutputStream().flush();
        }

        try (Socket healthySocket = connect()) {
            healthySocket.getOutputStream().write(frame("20260817123000003")
                .getBytes(StandardCharsets.US_ASCII));
            healthySocket.getOutputStream().flush();
            GisHj212Message response = decode(readFrame(healthySocket));
            assertThat(response.cn()).isEqualTo("9014");
            assertThat(response.qn()).isEqualTo("20260817123000003");
            assertThat(response.cp()).contains("QnRtn=1");
        }
    }

    /** 验证生命周期停止后不再接受新的TCP连接。 */
    @Test
    void stopsListeningAfterLifecycleStop() throws Exception {
        int boundPort = server.getBoundPort();
        server.stop();

        assertThat(server.isRunning()).isFalse();
        assertThat(connectionFailureWithin(boundPort, 2000)).isInstanceOf(ConnectException.class);
    }

    /** 创建连接并设置读超时。 */
    private Socket connect() throws IOException {
        Socket socket = new Socket();
        socket.connect(address, 2000);
        socket.setSoTimeout(2000);
        return socket;
    }

    /** 在截止时间内等待操作系统拒绝新的连接。 */
    private IOException connectionFailureWithin(int port, long timeoutMillis) throws InterruptedException {
        long deadline = System.nanoTime() + timeoutMillis * 1_000_000L;
        while (System.nanoTime() < deadline) {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress("127.0.0.1", port), 100);
            } catch (IOException exception) {
                return exception;
            }
            Thread.sleep(10);
        }
        return null;
    }

    /** 读取一个以CRLF结尾的完整应答帧。 */
    private String readFrame(Socket socket) throws IOException {
        InputStream input = socket.getInputStream();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        int previous = -1;
        int current;
        while ((current = input.read()) >= 0) {
            output.write(current);
            if (previous == '\r' && current == '\n') {
                return output.toString(StandardCharsets.US_ASCII);
            }
            previous = current;
        }
        throw new IOException("未读取到完整HJ212应答帧");
    }

    /** 解码完整应答帧。 */
    private GisHj212Message decode(String raw) {
        String data = raw.substring(6, raw.length() - 6);
        String crc = raw.substring(raw.length() - 6, raw.length() - 2);
        return codec.decode(new GisHj212Frame(raw, data, crc, LocalDateTime.now()));
    }

    /** 构造需要应答的实时上报帧。 */
    private String frame(String qn) {
        String data = "QN=" + qn + ";ST=32;CN=2011;PW=;MN=HJ212-001;Flag=5;"
            + "CP=&&DataTime=20260817123000;w01001-Rtd=1.2&&";
        return "##" + String.format("%04d", data.length()) + data
            + GisHj212Crc.calculateHex(data) + "\r\n";
    }

    /** 仅替代数据库业务边界，保留真实协议和Netty网络链路。 */
    private final class LoopbackUploadService implements IGisHj212UploadService {

        /** 处理一帧并返回生产协议组件生成的应答。 */
        @Override
        public GisHj212HandleResult handle(GisHj212Frame frame) {
            GisHj212Message request = codec.decode(frame);
            return new GisHj212HandleResult(codec.encodeRequestResponse(request, 1), false);
        }

        /** 回环测试不需要持久化网络层失败帧。 */
        @Override
        public void recordFrameFailure(String rawContent, String errorMessage, LocalDateTime receiveTime) {
            // 测试只验证坏连接隔离，失败落库由业务单测覆盖。
        }
    }
}
