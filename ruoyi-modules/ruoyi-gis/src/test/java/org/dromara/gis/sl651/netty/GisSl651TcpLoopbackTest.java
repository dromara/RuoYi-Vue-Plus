package org.dromara.gis.sl651.netty;

import org.dromara.gis.config.GisSl651Properties;
import org.dromara.gis.sl651.protocol.GisSl651Crc;
import org.dromara.gis.sl651.protocol.GisSl651Frame;
import org.dromara.gis.sl651.service.GisSl651HandleResult;
import org.dromara.gis.sl651.service.IGisSl651UploadService;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * SL 651-2014 TCP服务回环测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisSl651TcpLoopbackTest {

    private static final String TIMING_HEX =
        "7E7E0100000000010000320035020016230719134029F1F1000000000148F0F0"
            + "2307191340392300001234371B005678272B000000556660300000000077883812120003294D";

    private static final String TIMING_ACK_HEX =
        "7E7E000000000101000032800802001623071913402904AA36";

    @Test
    void shouldStartOnRandomPortAndReplyAck() throws Exception {
        IGisSl651UploadService uploadService = mock(IGisSl651UploadService.class);
        when(uploadService.handle(any(GisSl651Frame.class)))
            .thenReturn(new GisSl651HandleResult(GisSl651Crc.fromHex(TIMING_ACK_HEX), false));

        GisSl651Properties properties = new GisSl651Properties();
        properties.setEnabled(true);
        properties.setBindAddress("127.0.0.1");
        properties.setPort(0);

        GisSl651TcpServer server = new GisSl651TcpServer(properties, new GisSl651ServerHandler(uploadService));
        try {
            server.start();
            assertThat(server.isRunning()).isTrue();
            int port = server.getBoundPort();
            assertThat(port).isPositive();

            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress("127.0.0.1", port), (int) Duration.ofSeconds(3).toMillis());
                socket.setSoTimeout((int) Duration.ofSeconds(3).toMillis());
                OutputStream output = socket.getOutputStream();
                output.write(GisSl651Crc.fromHex(TIMING_HEX));
                output.flush();

                InputStream input = socket.getInputStream();
                byte[] ack = input.readNBytes(25);
                assertThat(GisSl651Crc.toHex(ack)).isEqualTo(TIMING_ACK_HEX);
            }
        } finally {
            server.stop();
        }
    }
}
