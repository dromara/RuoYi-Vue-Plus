package org.dromara.gis.hj212.netty;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.embedded.EmbeddedChannel;
import org.dromara.gis.hj212.protocol.GisHj212Crc;
import org.dromara.gis.hj212.protocol.GisHj212Frame;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * GIS HJ212 TCP报文拆包测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisHj212FrameDecoderTest {

    /**
     * 校验半包到齐前不会发出业务帧。
     */
    @Test
    void keepsHalfPacketUntilRemainingBytesArrive() {
        EmbeddedChannel channel = new EmbeddedChannel(new GisHj212FrameDecoder(8192));
        String raw = validFrame("QN=1;ST=32;CN=2011;PW=1;MN=A;Flag=0;CP=&&DataTime=20260817120000&&");
        byte[] bytes = raw.getBytes(StandardCharsets.US_ASCII);

        try {
            assertThat(channel.writeInbound(Unpooled.wrappedBuffer(bytes, 0, 9))).isFalse();
            assertThat((Object) channel.readInbound()).isNull();

            assertThat(channel.writeInbound(Unpooled.wrappedBuffer(bytes, 9, bytes.length - 9))).isTrue();
            GisHj212Frame frame = channel.readInbound();
            assertThat(frame.rawContent()).isEqualTo(raw);
            assertThat((Object) channel.readInbound()).isNull();
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /**
     * 校验一次写入的两个粘连帧按原顺序发出。
     */
    @Test
    void decodesTwoStickyFramesInOrder() {
        EmbeddedChannel channel = new EmbeddedChannel(new GisHj212FrameDecoder(8192));
        String first = validFrame("QN=1;ST=32;CN=2011;PW=1;MN=A;Flag=0;CP=&&DataTime=20260817120000&&");
        String second = validFrame("QN=2;ST=32;CN=2011;PW=1;MN=B;Flag=0;CP=&&DataTime=20260817120100&&");

        try {
            assertThat(channel.writeInbound(asciiBuffer(first + second))).isTrue();

            assertThat(((GisHj212Frame) channel.readInbound()).rawContent()).isEqualTo(first);
            assertThat(((GisHj212Frame) channel.readInbound()).rawContent()).isEqualTo(second);
            assertThat((Object) channel.readInbound()).isNull();
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /**
     * 校验帧头前噪声被丢弃且不污染业务帧。
     */
    @Test
    void discardsNoiseBeforeFrameHeader() {
        EmbeddedChannel channel = new EmbeddedChannel(new GisHj212FrameDecoder(8192));
        String raw = validFrame("QN=1;ST=32;CN=2011;PW=1;MN=A;Flag=0;CP=&&DataTime=20260817120000&&");

        try {
            assertThat(channel.writeInbound(asciiBuffer("NOISE\r\n" + raw))).isTrue();

            assertThat(((GisHj212Frame) channel.readInbound()).rawContent()).isEqualTo(raw);
            assertThat((Object) channel.readInbound()).isNull();
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /**
     * 校验完整帧后紧跟的半帧会保留到下一次写入。
     */
    @Test
    void keepsCompleteFrameAndNextPartialFrame() {
        EmbeddedChannel channel = new EmbeddedChannel(new GisHj212FrameDecoder(8192));
        String first = validFrame("QN=1;ST=32;CN=2011;PW=1;MN=A;Flag=0;CP=&&DataTime=20260817120000&&");
        String second = validFrame("QN=2;ST=32;CN=2011;PW=1;MN=B;Flag=0;CP=&&DataTime=20260817120100&&");
        byte[] secondBytes = second.getBytes(StandardCharsets.US_ASCII);

        try {
            assertThat(channel.writeInbound(asciiBuffer(first + second.substring(0, 7)))).isTrue();
            assertThat(((GisHj212Frame) channel.readInbound()).rawContent()).isEqualTo(first);
            assertThat((Object) channel.readInbound()).isNull();

            assertThat(channel.writeInbound(Unpooled.wrappedBuffer(secondBytes, 7, secondBytes.length - 7))).isTrue();
            assertThat(((GisHj212Frame) channel.readInbound()).rawContent()).isEqualTo(second);
            assertThat((Object) channel.readInbound()).isNull();
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /**
     * 校验非十进制长度字段被拒绝。
     */
    @Test
    void rejectsNonNumericLength() {
        EmbeddedChannel channel = new EmbeddedChannel(new GisHj212FrameDecoder(8192));

        try {
            assertThatThrownBy(() -> channel.writeInbound(asciiBuffer("##00A1QN=1;CN=2011FFFF\r\n")))
                .isInstanceOfSatisfying(GisHj212FrameDecodeException.class, exception -> {
                    assertThat(exception).hasMessage("报文长度字段不是4位十进制数字");
                    assertThat(exception.isCloseConnection()).isFalse();
                });
            assertThat((Object) channel.readInbound()).isNull();
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /**
     * 校验非法长度帧不会吞掉同批到达的下一条合法帧。
     */
    @Test
    void keepsNextFrameAfterNonNumericLength() {
        EmbeddedChannel channel = new EmbeddedChannel(new GisHj212FrameDecoder(8192));
        String invalid = "##00A1INVALID";
        String valid = validFrame("QN=2;ST=32;CN=2011;PW=1;MN=B;Flag=0;CP=&&DataTime=20260817120100&&");

        try {
            assertThatThrownBy(() -> channel.writeInbound(asciiBuffer(invalid + valid)))
                .isInstanceOfSatisfying(GisHj212FrameDecodeException.class, exception ->
                    assertThat(exception.getRawContent()).isEqualTo(invalid));

            assertThat(channel.writeInbound(asciiBuffer("#"))).isTrue();
            assertThat(((GisHj212Frame) channel.readInbound()).rawContent()).isEqualTo(valid);
            assertThat((Object) channel.readInbound()).isNull();
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /**
     * 校验声明长度超过上限时立即拒绝并要求关闭连接。
     */
    @Test
    void rejectsOversizeFrame() {
        EmbeddedChannel channel = new EmbeddedChannel(new GisHj212FrameDecoder(32));

        try {
            assertThatThrownBy(() -> channel.writeInbound(asciiBuffer("##0033")))
                .isInstanceOfSatisfying(GisHj212FrameDecodeException.class, exception -> {
                    assertThat(exception).hasMessage("报文数据段超过最大长度");
                    assertThat(exception.isCloseConnection()).isTrue();
                });
            assertThat((Object) channel.readInbound()).isNull();
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /**
     * 校验结束符错误的完整帧不会进入业务队列。
     */
    @Test
    void rejectsMissingCrLfWithoutEmittingBusinessFrame() {
        EmbeddedChannel channel = new EmbeddedChannel(new GisHj212FrameDecoder(8192));
        String valid = validFrame("QN=1;ST=32;CN=2011;PW=1;MN=A;Flag=0;CP=&&DataTime=20260817120000&&");
        String invalid = valid.substring(0, valid.length() - 2) + "XX";

        try {
            assertThatThrownBy(() -> channel.writeInbound(asciiBuffer(invalid)))
                .isInstanceOfSatisfying(GisHj212FrameDecodeException.class, exception -> {
                    assertThat(exception).hasMessage("报文结束符不是CRLF");
                    assertThat(exception.getRawContent()).isEqualTo(invalid);
                });
            assertThat((Object) channel.readInbound()).isNull();
        } finally {
            channel.finishAndReleaseAll();
        }
    }

    /**
     * 构造有效HJ212帧。
     *
     * @param dataSegment 数据段
     * @return 完整帧
     */
    private String validFrame(String dataSegment) {
        return "##" + String.format("%04d", dataSegment.length()) + dataSegment
            + GisHj212Crc.calculateHex(dataSegment) + "\r\n";
    }

    /**
     * 构造ASCII缓冲区。
     *
     * @param content 文本内容
     * @return Netty缓冲区
     */
    private ByteBuf asciiBuffer(String content) {
        return Unpooled.copiedBuffer(content, StandardCharsets.US_ASCII);
    }
}
