package org.dromara.gis.sl651.protocol;

import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import org.dromara.gis.sl651.netty.GisSl651FrameDecoder;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * SL 651-2014 编解码测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisSl651ProtocolCodecTest {

    private final GisSl651ProtocolCodec codec = new GisSl651ProtocolCodec();

    @Test
    void shouldDecodeSampleTimingReport() {
        String hex = "7E7E0100000000010000320035020016230719134029F1F1000000000148F0F0"
            + "2307191340392300001234371B005678272B000000556660300000000077883812120003294D";
        GisSl651Frame frame = decodeOne(hex);
        GisSl651TimingMessage message = codec.decodeTiming(frame);

        assertThat(message.sequence()).isEqualTo(22);
        assertThat(message.sendTime()).isEqualTo(LocalDateTime.of(2023, 7, 19, 13, 40, 29));
        assertThat(message.observeTime()).isEqualTo(LocalDateTime.of(2023, 7, 19, 13, 40));
        assertThat(message.metrics()).extracting(GisSl651MetricValue::identifier)
            .containsExactly("3923", "371B", "272B", "6030", "3812");
        assertThat(message.metrics()).extracting(GisSl651MetricValue::value)
            .containsExactly("1.234", "5.678", "5.566", "7788", "12.00");
    }

    @Test
    void shouldEncodeSampleTimingAck() {
        String hex = "7E7E0100000000010000320035020016230719134029F1F1000000000148F0F0"
            + "2307191340392300001234371B005678272B000000556660300000000077883812120003294D";
        GisSl651TimingMessage message = codec.decodeTiming(decodeOne(hex));
        byte[] ack = codec.encodeTimingAck(message, LocalDateTime.of(2023, 7, 19, 13, 40, 29));

        assertThat(GisSl651Crc.toHex(ack)).isEqualTo("7E7E000000000101000032800802001623071913402904AA36");
    }

    @Test
    void shouldDecodeImagePacketsAndAssemblePayload() {
        byte[] firstPayload = new byte[512];
        firstPayload[0] = (byte) 0xFF;
        firstPayload[1] = (byte) 0xD8;
        firstPayload[510] = (byte) 0xFF;
        firstPayload[511] = (byte) 0xD9;
        byte[] first = buildImageFrame(1, 2, 79, true, firstPayload, false);
        byte[] secondPayload = new byte[340];
        byte[] second = buildImageFrame(2, 2, 0, false, secondPayload, true);

        GisSl651ImagePacket firstPacket = codec.decodeImage(decodeOne(GisSl651Crc.toHex(first)));
        GisSl651ImagePacket secondPacket = codec.decodeImage(decodeOne(GisSl651Crc.toHex(second)));

        assertThat(firstPacket.packetNo()).isEqualTo(1);
        assertThat(firstPacket.totalPackets()).isEqualTo(2);
        assertThat(firstPacket.sequence()).isEqualTo(79);
        assertThat(firstPacket.data()).hasSize(512);
        assertThat(firstPacket.lastPacket()).isFalse();
        assertThat(secondPacket.packetNo()).isEqualTo(2);
        assertThat(secondPacket.lastPacket()).isTrue();
        assertThat(secondPacket.data()).hasSize(340);
    }

    @Test
    void shouldRejectInvalidCrc() {
        byte[] frame = buildTimingFrame();
        frame[frame.length - 1] = (byte) (frame[frame.length - 1] ^ 0xFF);
        assertThatThrownBy(() -> decodeOne(GisSl651Crc.toHex(frame)))
            .isInstanceOf(org.dromara.gis.sl651.protocol.GisSl651FrameDecodeException.class)
            .hasMessageContaining("CRC");
    }

    /**
     * 解码单帧。
     *
     * @param hex 帧十六进制
     * @return 帧对象
     */
    private GisSl651Frame decodeOne(String hex) {
        EmbeddedChannel channel = new EmbeddedChannel(new GisSl651FrameDecoder(8192));
        assertThat(channel.writeInbound(Unpooled.wrappedBuffer(GisSl651Crc.fromHex(hex)))).isTrue();
        GisSl651Frame frame = channel.readInbound();
        channel.finishAndReleaseAll();
        return frame;
    }

    /**
     * 构造定时报测试帧。
     *
     * @return 帧字节
     */
    private byte[] buildTimingFrame() {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        writeShort(data, 22);
        data.writeBytes(GisSl651Bcd.encodeDateTime(LocalDateTime.of(2023, 7, 19, 13, 40, 29), 6));
        data.write(0xF1);
        data.write(0xF1);
        data.writeBytes(GisSl651Crc.fromHex("0000000001"));
        data.write(0x48);
        data.write(0xF0);
        data.write(0xF0);
        data.writeBytes(GisSl651Bcd.encodeDateTime(LocalDateTime.of(2023, 7, 19, 13, 40), 5));
        data.writeBytes(GisSl651Crc.fromHex("392300001234"));
        data.writeBytes(GisSl651Crc.fromHex("38121200"));
        return buildFrame(0x32, 1, "0000000001", "0000", 0x02, 0x03, data.toByteArray());
    }

    /**
     * 构造图片报测试帧。
     *
     * @param packetNo     分包号
     * @param totalPackets 总包数
     * @param sequence     流水号
     * @param first        是否首包
     * @param payload      图片分片
     * @param last         是否末包
     * @return 帧字节
     */
    private byte[] buildImageFrame(int packetNo, int totalPackets, int sequence, boolean first,
                                   byte[] payload, boolean last) {
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        int count = ((totalPackets & 0x0FFF) << 12) | (packetNo & 0x0FFF);
        data.write((count >>> 16) & 0xFF);
        data.write((count >>> 8) & 0xFF);
        data.write(count & 0xFF);
        if (first) {
            writeShort(data, sequence);
            data.writeBytes(GisSl651Bcd.encodeDateTime(LocalDateTime.of(2023, 7, 19, 17, 35, 28), 6));
            data.write(0xF1);
            data.write(0xF1);
            data.writeBytes(GisSl651Crc.fromHex("0000000001"));
            data.write(0x48);
            data.write(0xF0);
            data.write(0xF0);
            data.writeBytes(GisSl651Bcd.encodeDateTime(LocalDateTime.of(2023, 7, 19, 17, 35), 5));
            data.write(0xF3);
            data.write(0xF3);
        }
        data.writeBytes(payload);
        return buildFrame(0x36, 1, "0000000001", "0000", 0x16, last ? 0x03 : 0x17, data.toByteArray());
    }

    /**
     * 构造通用帧。
     *
     * @param function 功能码
     * @param center   中心地址
     * @param station  测站地址
     * @param password 密码
     * @param start    起始符
     * @param end      结束符
     * @param data     数据段
     * @return 帧字节
     */
    private byte[] buildFrame(int function, int center, String station, String password,
                              int start, int end, byte[] data) {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        output.write(0x7E);
        output.write(0x7E);
        output.write(center);
        output.writeBytes(GisSl651Crc.fromHex(station));
        output.writeBytes(GisSl651Crc.fromHex(password));
        output.write(function);
        writeShort(output, data.length);
        output.write(start);
        output.writeBytes(data);
        output.write(end);
        int crc = GisSl651Crc.calculate(output.toByteArray(), 0, output.size());
        output.write((crc >>> 8) & 0xFF);
        output.write(crc & 0xFF);
        return output.toByteArray();
    }

    /**
     * 写入无符号 short。
     *
     * @param output 输出流
     * @param value  值
     */
    private void writeShort(ByteArrayOutputStream output, int value) {
        output.write((value >>> 8) & 0xFF);
        output.write(value & 0xFF);
    }
}
