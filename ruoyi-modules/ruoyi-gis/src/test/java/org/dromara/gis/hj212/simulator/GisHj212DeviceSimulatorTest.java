package org.dromara.gis.hj212.simulator;

import org.dromara.gis.hj212.protocol.GisHj212Message;
import org.dromara.gis.hj212.protocol.GisHj212MetricValue;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * HJ212独立设备模拟器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHj212DeviceSimulatorTest {

    /**
     * 校验未传参数时使用本地开发默认值。
     */
    @Test
    void usesLocalDevelopmentDefaults() {
        GisHj212DeviceSimulator.Config config = GisHj212DeviceSimulator.parseArgs(new String[0]);

        assertThat(config.host()).isEqualTo("127.0.0.1");
        assertThat(config.port()).isEqualTo(9021);
        assertThat(config.mn()).isEqualTo("HJ212-001");
        assertThat(config.pw()).isEqualTo("123456789");
        assertThat(config.intervalSeconds()).isEqualTo(5);
    }

    /**
     * 校验命令行参数按约定顺序覆盖默认值。
     */
    @Test
    void parsesExplicitConnectionAndDeviceArguments() {
        GisHj212DeviceSimulator.Config config = GisHj212DeviceSimulator.parseArgs(
            new String[]{"192.168.1.10", "19021", "DEVICE-008", "secret", "3"});

        assertThat(config.host()).isEqualTo("192.168.1.10");
        assertThat(config.port()).isEqualTo(19021);
        assertThat(config.mn()).isEqualTo("DEVICE-008");
        assertThat(config.pw()).isEqualTo("secret");
        assertThat(config.intervalSeconds()).isEqualTo(3);
    }

    /**
     * 校验端口和上报间隔必须处于有效范围。
     */
    @Test
    void rejectsInvalidPortAndInterval() {
        assertThatThrownBy(() -> GisHj212DeviceSimulator.parseArgs(
            new String[]{"127.0.0.1", "0"}))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("port");
        assertThatThrownBy(() -> GisHj212DeviceSimulator.parseArgs(
            new String[]{"127.0.0.1", "9021", "HJ212-001", "", "0"}))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("intervalSeconds");
    }

    /**
     * 校验实时上报帧包含动态时间、两个指标和有效CRC。
     */
    @Test
    void buildsValidRealtimeReportFrame() {
        GisHj212DeviceSimulator.Config config =
            new GisHj212DeviceSimulator.Config("127.0.0.1", 9021, "HJ212-001", "123456", 5);

        String raw = GisHj212DeviceSimulator.buildRealtimeFrame(
            config, LocalDateTime.of(2026, 8, 17, 18, 30, 45, 123_000_000), 7.23, 1.25);
        GisHj212Message message = GisHj212DeviceSimulator.decodeResponse(raw);

        assertThat(raw).startsWith("##").endsWith("\r\n");
        assertThat(message.qn()).isEqualTo("20260817183045123");
        assertThat(message.st()).isEqualTo("32");
        assertThat(message.cn()).isEqualTo("2011");
        assertThat(message.pw()).isEqualTo("123456");
        assertThat(message.mn()).isEqualTo("HJ212-001");
        assertThat(message.collectTime()).isEqualTo(LocalDateTime.of(2026, 8, 17, 18, 30, 45));
        assertThat(message.metrics()).containsExactly(
            new GisHj212MetricValue("w01018", "Rtd", "7.23"),
            new GisHj212MetricValue("w21003", "Rtd", "1.25")
        );
    }

    /**
     * 校验服务端成功应答可解析出请求编号和返回码。
     */
    @Test
    void decodesSuccessfulRequestResponse() {
        String raw = "##0094QN=20260817123000000;ST=91;CN=9014;PW=;MN=HJ212-001;Flag=0;"
            + "CP=&&QN=20260817123000000;QnRtn=1&&2800\r\n";

        GisHj212Message response = GisHj212DeviceSimulator.decodeResponse(raw);

        assertThat(response.cn()).isEqualTo("9014");
        assertThat(response.qn()).isEqualTo("20260817123000000");
        assertThat(response.cp()).contains("QnRtn=1");
    }

    /**
     * 校验读取应答必须等待完整CRLF结束符。
     */
    @Test
    void readsResponseUntilCrLf() throws Exception {
        String response = "##0094QN=20260817123000000;ST=91;CN=9014;PW=;MN=HJ212-001;Flag=0;"
            + "CP=&&QN=20260817123000000;QnRtn=1&&6559\r\n";
        try (ServerSocket server = new ServerSocket(0)) {
            Thread writer = new Thread(() -> sendSplitResponse(server, response));
            writer.start();
            try (Socket client = new Socket("127.0.0.1", server.getLocalPort())) {
                String actual = GisHj212DeviceSimulator.readFrame(client.getInputStream());
                assertThat(actual).isEqualTo(response);
            }
            writer.join(2000);
            assertThat(writer.isAlive()).isFalse();
        }
    }

    /**
     * 分两次写入应答，模拟网络半包。
     *
     * @param server TCP服务端
     * @param response 完整应答
     */
    private void sendSplitResponse(ServerSocket server, String response) {
        try (Socket socket = server.accept(); OutputStream output = socket.getOutputStream()) {
            byte[] bytes = response.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
            output.write(bytes, 0, bytes.length - 1);
            output.flush();
            Thread.sleep(50);
            output.write(bytes[bytes.length - 1]);
            output.flush();
        } catch (IOException | InterruptedException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
