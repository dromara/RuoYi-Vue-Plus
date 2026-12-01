package org.dromara.gis.sl651.netty;

import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.ByteToMessageDecoder;
import org.dromara.gis.sl651.protocol.GisSl651Constants;
import org.dromara.gis.sl651.protocol.GisSl651Crc;
import org.dromara.gis.sl651.protocol.GisSl651Frame;
import org.dromara.gis.sl651.protocol.GisSl651FrameDecodeException;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * SL 651-2014 二进制帧解码器。
 *
 * <p>帧格式：7E7E + 中心地址(1B) + 测站地址(5B) + 密码(2B) + 功能码(1B) +
 * 数据段长度(2B) + 起始符(1B) + 数据段 + 结束符(1B) + CRC(2B)。</p>
 *
 * @author Liu Hao
 */
public class GisSl651FrameDecoder extends ByteToMessageDecoder {

    private final int maxFrameLength;

    /**
     * 创建帧解码器。
     *
     * @param maxFrameLength 单帧最大数据段长度
     */
    public GisSl651FrameDecoder(int maxFrameLength) {
        this.maxFrameLength = maxFrameLength;
    }

    /**
     * 解码 SL651 帧，支持半包、粘包、连续多帧和前置噪声。
     *
     * @param context 通道上下文
     * @param input   输入缓冲区
     * @param output  解码结果
     */
    @Override
    protected void decode(ChannelHandlerContext context, ByteBuf input, List<Object> output) {
        while (true) {
            discardNoise(input);
            if (input.readableBytes() < 2) {
                return;
            }
            if (input.getByte(input.readerIndex()) != GisSl651Constants.FRAME_FLAG
                || input.getByte(input.readerIndex() + 1) != GisSl651Constants.FRAME_FLAG) {
                input.skipBytes(1);
                continue;
            }
            if (input.readableBytes() < GisSl651Constants.BASE_HEADER_LENGTH + 2) {
                return;
            }
            int baseIndex = input.readerIndex();
            int functionCode = input.getUnsignedByte(baseIndex + 10);
            if (functionCode != GisSl651Constants.FUNCTION_TIMING
                && functionCode != GisSl651Constants.FUNCTION_IMAGE) {
                input.skipBytes(1);
                continue;
            }
            int dataLength = input.getUnsignedShort(baseIndex + 11);
            if (dataLength <= 0) {
                throw new GisSl651FrameDecodeException("", "SL651报文数据段长度不合法", true);
            }
            if (dataLength > maxFrameLength) {
                throw new GisSl651FrameDecodeException("", "SL651报文数据段超过最大长度", true);
            }
            int totalLength = GisSl651Constants.BASE_HEADER_LENGTH + 1 + dataLength + 1 + 2;
            if (input.readableBytes() < totalLength) {
                return;
            }
            byte[] rawBytes = new byte[totalLength];
            input.getBytes(baseIndex, rawBytes);
            byte startMarker = rawBytes[GisSl651Constants.BASE_HEADER_LENGTH];
            byte endMarker = rawBytes[GisSl651Constants.BASE_HEADER_LENGTH + 1 + dataLength];
            if (!isValidMarker(functionCode, startMarker, endMarker)) {
                input.skipBytes(1);
                continue;
            }
            int expectedCrc = ((rawBytes[totalLength - 2] & 0xFF) << 8) | (rawBytes[totalLength - 1] & 0xFF);
            int actualCrc = GisSl651Crc.calculate(rawBytes, 0, totalLength - 2);
            if (expectedCrc != actualCrc) {
                throw new GisSl651FrameDecodeException(GisSl651Crc.toHex(rawBytes),
                    "SL651报文CRC校验失败", true);
            }
            int centerAddress = rawBytes[2] & 0xFF;
            String stationAddress = GisSl651Crc.toHex(rawBytes, 3, 5);
            String password = GisSl651Crc.toHex(rawBytes, 8, 2);
            byte[] dataSegment = Arrays.copyOfRange(rawBytes, GisSl651Constants.BASE_HEADER_LENGTH + 1,
                GisSl651Constants.BASE_HEADER_LENGTH + 1 + dataLength);
            output.add(new GisSl651Frame(rawBytes, centerAddress, stationAddress, password, functionCode,
                dataLength, startMarker, endMarker, dataSegment, LocalDateTime.now()));
            input.skipBytes(totalLength);
        }
    }

    /**
     * 丢弃帧起始符之前的噪声字节，同时保留可能的半个起始符。
     *
     * @param input 输入缓冲区
     */
    private void discardNoise(ByteBuf input) {
        while (input.readableBytes() >= 2) {
            if (input.getByte(input.readerIndex()) == GisSl651Constants.FRAME_FLAG
                && input.getByte(input.readerIndex() + 1) == GisSl651Constants.FRAME_FLAG) {
                return;
            }
            input.skipBytes(1);
        }
    }

    /**
     * 校验功能码对应的起始符和结束符。
     *
     * @param functionCode 功能码
     * @param startMarker  起始符
     * @param endMarker    结束符
     * @return 是否合法
     */
    private boolean isValidMarker(int functionCode, byte startMarker, byte endMarker) {
        int start = startMarker & 0xFF;
        int end = endMarker & 0xFF;
        if (functionCode == GisSl651Constants.FUNCTION_TIMING) {
            return start == GisSl651Constants.START_TIMING && end == GisSl651Constants.END_TIMING;
        }
        return start == GisSl651Constants.START_IMAGE
            && (end == GisSl651Constants.END_IMAGE || end == GisSl651Constants.END_TIMING);
    }
}
