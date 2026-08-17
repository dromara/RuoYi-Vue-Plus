package org.dromara.gis.hj212.netty;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import org.dromara.gis.hj212.protocol.GisHj212Frame;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

/**
 * HJ212 TCP长连接帧拆包器。
 *
 * @author Liu Hao
 */
public class GisHj212FrameDecoder extends ByteToMessageDecoder {

    /** HJ212帧头字节。 */
    private static final byte FRAME_HEADER_BYTE = '#';

    /** 回车字节。 */
    private static final byte CARRIAGE_RETURN = '\r';

    /** 换行字节。 */
    private static final byte LINE_FEED = '\n';

    /** 帧头长度。 */
    private static final int HEADER_LENGTH = 2;

    /** 数据段长度字段长度。 */
    private static final int LENGTH_FIELD_LENGTH = 4;

    /** CRC字段长度。 */
    private static final int CRC_LENGTH = 4;

    /** 帧结束符长度。 */
    private static final int TERMINATOR_LENGTH = 2;

    /** 数据段最大长度。 */
    private final int maxFrameLength;

    /**
     * 创建HJ212帧拆包器。
     *
     * @param maxFrameLength 数据段最大长度
     */
    public GisHj212FrameDecoder(int maxFrameLength) {
        if (maxFrameLength <= 0) {
            throw new IllegalArgumentException("maxFrameLength必须大于0");
        }
        this.maxFrameLength = maxFrameLength;
    }

    /**
     * 从累积缓冲区拆出完整HJ212帧。
     *
     * @param context Netty通道上下文
     * @param input 累积输入缓冲区
     * @param output 解码输出列表
     */
    @Override
    protected void decode(ChannelHandlerContext context, ByteBuf input, List<Object> output) {
        while (input.isReadable()) {
            int frameStart = findFrameHeader(input);
            if (frameStart < 0) {
                discardNoiseAndRetainTrailingHash(input);
                return;
            }
            if (frameStart > input.readerIndex()) {
                input.readerIndex(frameStart);
            }
            if (input.readableBytes() < HEADER_LENGTH + LENGTH_FIELD_LENGTH) {
                return;
            }

            int dataLength = parseDataLength(input, frameStart);
            if (dataLength <= 0) {
                throw recoverableLengthException(input, frameStart, "报文数据段长度必须大于0");
            }
            if (dataLength > maxFrameLength) {
                String rawContent = readableAscii(input, frameStart, input.writerIndex());
                input.readerIndex(input.writerIndex());
                throw new GisHj212FrameDecodeException(rawContent, "报文数据段超过最大长度", true);
            }

            int totalLength = HEADER_LENGTH + LENGTH_FIELD_LENGTH + dataLength + CRC_LENGTH + TERMINATOR_LENGTH;
            if (input.readableBytes() < totalLength) {
                return;
            }

            int frameEnd = frameStart + totalLength;
            if (input.getByte(frameEnd - 2) != CARRIAGE_RETURN || input.getByte(frameEnd - 1) != LINE_FEED) {
                String rawContent = readableAscii(input, frameStart, frameEnd);
                input.readerIndex(frameEnd);
                throw new GisHj212FrameDecodeException(rawContent, "报文结束符不是CRLF", false);
            }

            String rawContent = readableAscii(input, frameStart, frameEnd);
            int dataStart = frameStart + HEADER_LENGTH + LENGTH_FIELD_LENGTH;
            String dataSegment = readableAscii(input, dataStart, dataStart + dataLength);
            String crc = readableAscii(input, dataStart + dataLength, dataStart + dataLength + CRC_LENGTH);
            input.readerIndex(frameEnd);
            output.add(new GisHj212Frame(rawContent, dataSegment, crc, LocalDateTime.now()));
        }
    }

    /**
     * 搜索下一个连续帧头。
     *
     * @param input 输入缓冲区
     * @return 帧头位置，不存在时返回-1
     */
    private int findFrameHeader(ByteBuf input) {
        return findFrameHeader(input, input.readerIndex());
    }

    /**
     * 从指定位置搜索下一个连续帧头。
     *
     * @param input 输入缓冲区
     * @param start 搜索起始位置
     * @return 帧头位置，不存在时返回-1
     */
    private int findFrameHeader(ByteBuf input, int start) {
        int end = input.writerIndex() - 1;
        for (int index = start; index < end; index++) {
            if (input.getByte(index) == FRAME_HEADER_BYTE && input.getByte(index + 1) == FRAME_HEADER_BYTE) {
                return index;
            }
        }
        return -1;
    }

    /**
     * 丢弃噪声并保留可能属于半包帧头的单个#。
     *
     * @param input 输入缓冲区
     */
    private void discardNoiseAndRetainTrailingHash(ByteBuf input) {
        int writerIndex = input.writerIndex();
        if (input.getByte(writerIndex - 1) == FRAME_HEADER_BYTE) {
            input.readerIndex(writerIndex - 1);
        } else {
            input.readerIndex(writerIndex);
        }
    }

    /**
     * 解析四位十进制数据段长度。
     *
     * @param input 输入缓冲区
     * @param frameStart 帧头位置
     * @return 数据段长度
     */
    private int parseDataLength(ByteBuf input, int frameStart) {
        int lengthStart = frameStart + HEADER_LENGTH;
        int length = 0;
        for (int index = 0; index < LENGTH_FIELD_LENGTH; index++) {
            byte value = input.getByte(lengthStart + index);
            if (value < '0' || value > '9') {
                throw recoverableLengthException(input, frameStart, "报文长度字段不是4位十进制数字");
            }
            length = length * 10 + value - '0';
        }
        return length;
    }

    /**
     * 构造可恢复的长度异常并将读取位置推进到下一帧头。
     *
     * @param input 输入缓冲区
     * @param frameStart 异常帧起始位置
     * @param errorMessage 错误描述
     * @return 帧解析异常
     */
    private GisHj212FrameDecodeException recoverableLengthException(ByteBuf input, int frameStart,
                                                                    String errorMessage) {
        int nextFrameStart = findFrameHeader(input, frameStart + HEADER_LENGTH);
        if (nextFrameStart >= 0) {
            input.readerIndex(nextFrameStart);
        } else {
            discardNoiseAndRetainTrailingHash(input);
            nextFrameStart = input.readerIndex();
        }
        String rawContent = readableAscii(input, frameStart, nextFrameStart);
        return new GisHj212FrameDecodeException(rawContent, errorMessage, false);
    }

    /**
     * 读取ASCII片段。
     *
     * @param input 输入缓冲区
     * @param start 起始位置
     * @param end 结束位置
     * @return ASCII文本
     */
    private String readableAscii(ByteBuf input, int start, int end) {
        return input.toString(start, end - start, StandardCharsets.US_ASCII);
    }
}
