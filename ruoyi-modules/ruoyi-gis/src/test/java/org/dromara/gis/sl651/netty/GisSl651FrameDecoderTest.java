package org.dromara.gis.sl651.netty;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import org.dromara.gis.sl651.protocol.GisSl651Crc;
import org.dromara.gis.sl651.protocol.GisSl651Frame;
import org.dromara.gis.sl651.protocol.GisSl651FrameDecodeException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * SL 651-2014 帧解码器测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisSl651FrameDecoderTest {

    private static final String TIMING_HEX =
        "7E7E0100000000010000320035020016230719134029F1F1000000000148F0F0"
            + "2307191340392300001234371B005678272B000000556660300000000077883812120003294D";

    @Test
    void shouldDecodeTimingFrame() {
        EmbeddedChannel channel = new EmbeddedChannel(new GisSl651FrameDecoder(8192));
        assertThat(channel.writeInbound(Unpooled.wrappedBuffer(GisSl651Crc.fromHex(TIMING_HEX)))).isTrue();
        GisSl651Frame frame = channel.readInbound();

        assertThat(frame).isNotNull();
        assertThat(frame.functionCode()).isEqualTo(0x32);
        assertThat(frame.centerAddress()).isEqualTo(1);
        assertThat(frame.stationAddress()).isEqualTo("0000000001");
        assertThat(frame.password()).isEqualTo("0000");
        assertThat(frame.dataLength()).isEqualTo(53);
        assertThat(frame.startMarker()).isEqualTo((byte) 0x02);
        assertThat(frame.endMarker()).isEqualTo((byte) 0x03);
        assertThat(frame.rawBytes()).hasSize(70);
        channel.finishAndReleaseAll();
    }

    @Test
    void shouldDecodeSplitFrame() {
        byte[] bytes = GisSl651Crc.fromHex(TIMING_HEX);
        EmbeddedChannel channel = new EmbeddedChannel(new GisSl651FrameDecoder(8192));
        assertThat(channel.writeInbound(Unpooled.wrappedBuffer(bytes, 0, 10))).isFalse();
        ByteBuf second = Unpooled.wrappedBuffer(bytes, 10, bytes.length - 10);
        assertThat(channel.writeInbound(second)).isTrue();
        GisSl651Frame frame = channel.readInbound();
        assertThat(frame).isNotNull();
        assertThat(frame.rawBytes()).hasSize(70);
        channel.finishAndReleaseAll();
    }

    @Test
    void shouldDecodeMultipleFramesAndSkipNoise() {
        byte[] bytes = GisSl651Crc.fromHex(TIMING_HEX);
        byte[] buffer = new byte[bytes.length * 2 + 3];
        buffer[0] = 0x11;
        buffer[1] = 0x22;
        buffer[2] = 0x33;
        System.arraycopy(bytes, 0, buffer, 3, bytes.length);
        System.arraycopy(bytes, 0, buffer, 3 + bytes.length, bytes.length);
        EmbeddedChannel channel = new EmbeddedChannel(new GisSl651FrameDecoder(8192));
        assertThat(channel.writeInbound(Unpooled.wrappedBuffer(buffer))).isTrue();
        assertThat(channel.<GisSl651Frame>readInbound()).isNotNull();
        assertThat(channel.<GisSl651Frame>readInbound()).isNotNull();
        assertThat((Object) channel.readInbound()).isNull();
        channel.finishAndReleaseAll();
    }

    @Test
    void shouldRejectInvalidCrc() {
        byte[] bytes = GisSl651Crc.fromHex(TIMING_HEX);
        bytes[bytes.length - 1] = (byte) (bytes[bytes.length - 1] ^ 0xFF);
        EmbeddedChannel channel = new EmbeddedChannel(new GisSl651FrameDecoder(8192));
        assertThatThrownBy(() -> channel.writeInbound(Unpooled.wrappedBuffer(bytes)))
            .isInstanceOf(GisSl651FrameDecodeException.class)
            .hasMessageContaining("CRC");
    }

    @Test
    void shouldRejectOversizedDataLength() {
        byte[] header = GisSl651Crc.fromHex("7E7E01000000000100003220010203");
        EmbeddedChannel channel = new EmbeddedChannel(new GisSl651FrameDecoder(100));
        assertThatThrownBy(() -> channel.writeInbound(Unpooled.wrappedBuffer(header)))
            .isInstanceOf(GisSl651FrameDecodeException.class)
            .hasMessageContaining("最大长度");
    }
}
