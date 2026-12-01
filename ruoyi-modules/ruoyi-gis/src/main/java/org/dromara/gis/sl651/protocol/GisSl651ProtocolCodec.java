package org.dromara.gis.sl651.protocol;

import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * SL 651-2014 定时报与图片报编解码器。
 *
 * @author Liu Hao
 */
@Component
public class GisSl651ProtocolCodec {

    private static final int F1 = 0xF1;

    private static final int F0 = 0xF0;

    private static final int F3 = 0xF3;

    /**
     * 解析定时报。
     *
     * @param frame 原始帧
     * @return 定时报消息
     */
    public GisSl651TimingMessage decodeTiming(GisSl651Frame frame) {
        if (frame == null || frame.functionCode() != GisSl651Constants.FUNCTION_TIMING) {
            throw new GisSl651ProtocolException(1, "不是SL651定时报");
        }
        if (frame.startMarker() != GisSl651Constants.START_TIMING
            || frame.endMarker() != GisSl651Constants.END_TIMING) {
            throw new GisSl651ProtocolException(1, "SL651定时报起始符或结束符不正确");
        }
        byte[] data = frame.dataSegment();
        if (data == null || data.length < GisSl651Constants.TIMING_MIN_DATA_LENGTH) {
            throw new GisSl651ProtocolException(1, "SL651定时报数据段长度不足");
        }
        int sequence = readUnsignedShort(data, 0);
        LocalDateTime sendTime = GisSl651Bcd.decodeDateTime(data, 2, 6);
        requireMarker(data, 8, F1, "SL651定时报缺少F1F1分隔符");
        String stationAddress = GisSl651Crc.toHex(data, 10, 5);
        if (!stationAddress.equalsIgnoreCase(frame.stationAddress())) {
            throw new GisSl651ProtocolException(1, "SL651定时报测站地址与帧头不一致");
        }
        requireMarker(data, 16, F0, "SL651定时报缺少F0F0分隔符");
        LocalDateTime observeTime = GisSl651Bcd.decodeDateTime(data, 18, 5);
        List<GisSl651MetricValue> metrics = parseMetrics(data, 23);
        return new GisSl651TimingMessage(frame.centerAddress(), frame.stationAddress(), frame.password(),
            sequence, sendTime, observeTime, metrics, frame.rawBytes());
    }

    /**
     * 解析图片报分包。
     *
     * @param frame 原始帧
     * @return 图片分包
     */
    public GisSl651ImagePacket decodeImage(GisSl651Frame frame) {
        if (frame == null || frame.functionCode() != GisSl651Constants.FUNCTION_IMAGE) {
            throw new GisSl651ProtocolException(1, "不是SL651图片报");
        }
        if (frame.startMarker() != GisSl651Constants.START_IMAGE
            || (frame.endMarker() != GisSl651Constants.END_IMAGE
            && frame.endMarker() != GisSl651Constants.END_TIMING)) {
            throw new GisSl651ProtocolException(1, "SL651图片报起始符或结束符不正确");
        }
        byte[] data = frame.dataSegment();
        if (data == null || data.length < 3) {
            throw new GisSl651ProtocolException(1, "SL651图片报数据段长度不足");
        }
        int countField = ((data[0] & 0xFF) << 16) | ((data[1] & 0xFF) << 8) | (data[2] & 0xFF);
        int totalPackets = (countField >>> 12) & 0x0FFF;
        int packetNo = countField & 0x0FFF;
        if (totalPackets <= 0 || totalPackets > GisSl651Constants.IMAGE_MAX_PACKETS) {
            throw new GisSl651ProtocolException(1, "SL651图片报总包数不合法");
        }
        if (packetNo <= 0 || packetNo > totalPackets) {
            throw new GisSl651ProtocolException(1, "SL651图片报分包号不合法");
        }
        boolean lastPacket = frame.endMarker() == GisSl651Constants.END_TIMING;
        if (lastPacket != (packetNo == totalPackets)) {
            throw new GisSl651ProtocolException(1, "SL651图片报结束符与分包号不匹配");
        }
        int sequence = 0;
        LocalDateTime sendTime = null;
        LocalDateTime observeTime = null;
        int payloadOffset = 3;
        if (packetNo == 1) {
            if (data.length < GisSl651Constants.IMAGE_FIRST_HEADER_LENGTH) {
                throw new GisSl651ProtocolException(1, "SL651图片报首包扩展头长度不足");
            }
            sequence = readUnsignedShort(data, 3);
            sendTime = GisSl651Bcd.decodeDateTime(data, 5, 6);
            requireMarker(data, 11, F1, "SL651图片报缺少F1F1分隔符");
            String dataStation = GisSl651Crc.toHex(data, 13, 5);
            if (!dataStation.equalsIgnoreCase(frame.stationAddress())) {
                throw new GisSl651ProtocolException(1, "SL651图片报测站地址与帧头不一致");
            }
            requireMarker(data, 19, F0, "SL651图片报缺少F0F0分隔符");
            observeTime = GisSl651Bcd.decodeDateTime(data, 21, 5);
            requireMarker(data, 26, F3, "SL651图片报缺少F3F3图片分隔符");
            payloadOffset = GisSl651Constants.IMAGE_FIRST_HEADER_LENGTH;
        }
        byte[] payload = Arrays.copyOfRange(data, payloadOffset, data.length);
        if (payload.length == 0 || payload.length > GisSl651Constants.IMAGE_PACKET_MAX_BYTES) {
            throw new GisSl651ProtocolException(1, "SL651图片报分片长度不合法");
        }
        return new GisSl651ImagePacket(frame.centerAddress(), frame.stationAddress(), frame.password(),
            totalPackets, packetNo, sequence, sendTime, observeTime, payload, lastPacket, frame.rawBytes());
    }

    /**
     * 编码定时报应答 0x8008。
     *
     * @param message      定时报消息
     * @param responseTime 应答发报时间
     * @return 完整应答字节
     */
    public byte[] encodeTimingAck(GisSl651TimingMessage message, LocalDateTime responseTime) {
        ByteArrayOutputStream output = new ByteArrayOutputStream(25);
        writeAckPrefix(output, message.centerAddress(), message.stationAddress(), message.password());
        output.write(GisSl651Constants.FUNCTION_TIMING);
        writeUnsignedShort(output, GisSl651Constants.FUNCTION_TIMING_ACK);
        output.write(GisSl651Constants.START_TIMING);
        writeUnsignedShort(output, message.sequence());
        output.writeBytes(GisSl651Bcd.encodeDateTime(responseTime, 6));
        output.write(GisSl651Constants.END_TIMING_ACK);
        appendCrc(output);
        return output.toByteArray();
    }

    /**
     * 编码定时报应答 0x8008，使用平台当前时间。
     *
     * @param message 定时报消息
     * @return 完整应答字节
     */
    public byte[] encodeTimingAck(GisSl651TimingMessage message) {
        return encodeTimingAck(message, LocalDateTime.now());
    }

    /**
     * 编码图片报应答 0x800B。
     *
     * @param packet       图片分包
     * @param sequence     图片报流水号
     * @param responseTime 应答发报时间
     * @return 完整应答字节
     */
    public byte[] encodeImageAck(GisSl651ImagePacket packet, int sequence, LocalDateTime responseTime) {
        ByteArrayOutputStream output = new ByteArrayOutputStream(28);
        writeAckPrefix(output, packet.centerAddress(), packet.stationAddress(), packet.password());
        output.write(GisSl651Constants.FUNCTION_IMAGE);
        writeUnsignedShort(output, GisSl651Constants.FUNCTION_IMAGE_ACK);
        output.write(GisSl651Constants.START_IMAGE);
        writeCountField(output, packet.totalPackets(), packet.packetNo());
        writeUnsignedShort(output, sequence);
        output.writeBytes(GisSl651Bcd.encodeDateTime(responseTime, 6));
        output.write(GisSl651Constants.END_IMAGE_ACK);
        appendCrc(output);
        return output.toByteArray();
    }

    /**
     * 编码图片报应答 0x800B，使用平台当前时间。
     *
     * @param packet   图片分包
     * @param sequence 图片报流水号
     * @return 完整应答字节
     */
    public byte[] encodeImageAck(GisSl651ImagePacket packet, int sequence) {
        return encodeImageAck(packet, sequence, LocalDateTime.now());
    }

    /**
     * 解析定时报中的标识符/数据对。
     *
     * @param data   定时报数据段
     * @param offset 起始下标
     * @return 指标列表
     */
    private List<GisSl651MetricValue> parseMetrics(byte[] data, int offset) {
        List<GisSl651MetricValue> metrics = new ArrayList<>();
        int position = offset;
        while (position < data.length) {
            if (position + 2 > data.length) {
                throw new GisSl651ProtocolException(1, "SL651定时报指标标识符不完整");
            }
            String identifier = GisSl651Crc.toHex(data, position, 2);
            MetricSpec spec = metricSpec(identifier);
            int valueOffset = position + 2;
            if (valueOffset + spec.length() > data.length) {
                throw new GisSl651ProtocolException(1, "SL651定时报指标数据不完整:" + identifier);
            }
            long rawValue = GisSl651Bcd.decodeToLong(data, valueOffset, spec.length());
            String value = BigDecimal.valueOf(rawValue).movePointLeft(spec.scale()).toPlainString();
            metrics.add(new GisSl651MetricValue(identifier, Long.toString(rawValue), value, spec.unit()));
            position = valueOffset + spec.length();
        }
        return metrics;
    }

    /**
     * 获取标识符对应的数据长度、换算比例和单位。
     *
     * @param identifier 标识符
     * @return 指标定义
     */
    private MetricSpec metricSpec(String identifier) {
        return switch (identifier) {
            case "3923" -> new MetricSpec(4, 3, "m");
            case "371B" -> new MetricSpec(3, 3, "m/s");
            case "272B" -> new MetricSpec(5, 3, "m3/s");
            case "6030" -> new MetricSpec(6, 0, "m3");
            case "3812" -> new MetricSpec(2, 2, "V");
            default -> throw new GisSl651ProtocolException(6, "不支持的SL651标识符:" + identifier);
        };
    }

    /**
     * 校验两个连续分隔符。
     *
     * @param data    数据段
     * @param offset  起始下标
     * @param marker  分隔符首字节
     * @param message 异常说明
     */
    private void requireMarker(byte[] data, int offset, int marker, String message) {
        if (offset + 1 >= data.length
            || (data[offset] & 0xFF) != marker
            || (data[offset + 1] & 0xFF) != marker) {
            throw new GisSl651ProtocolException(1, message);
        }
    }

    /**
     * 读取无符号 short。
     *
     * @param data   字节数组
     * @param offset 起始下标
     * @return 无符号 short
     */
    private int readUnsignedShort(byte[] data, int offset) {
        if (offset + 1 >= data.length) {
            throw new GisSl651ProtocolException(1, "SL651报文长度不足");
        }
        return ((data[offset] & 0xFF) << 8) | (data[offset + 1] & 0xFF);
    }

    /**
     * 写入帧前缀：7E7E + 中心地址 + 测站地址 + 密码。
     *
     * @param output         输出流
     * @param centerAddress  中心地址
     * @param stationAddress 测站地址
     * @param password       密码
     */
    private void writeAckPrefix(ByteArrayOutputStream output, int centerAddress,
                                String stationAddress, String password) {
        output.write(GisSl651Constants.FRAME_FLAG);
        output.write(GisSl651Constants.FRAME_FLAG);
        output.writeBytes(requireHex(stationAddress, 5, "测站地址"));
        output.write(centerAddress & 0xFF);
        output.writeBytes(requireHex(password, 2, "密码"));
    }

    /**
     * 写入 3 字节总包数/分包号。
     *
     * @param output      输出流
     * @param totalPackets 总包数
     * @param packetNo    分包号
     */
    private void writeCountField(ByteArrayOutputStream output, int totalPackets, int packetNo) {
        int value = ((totalPackets & 0x0FFF) << 12) | (packetNo & 0x0FFF);
        output.write((value >>> 16) & 0xFF);
        output.write((value >>> 8) & 0xFF);
        output.write(value & 0xFF);
    }

    /**
     * 写入无符号 short。
     *
     * @param output 输出流
     * @param value  无符号 short
     */
    private void writeUnsignedShort(ByteArrayOutputStream output, int value) {
        output.write((value >>> 8) & 0xFF);
        output.write(value & 0xFF);
    }

    /**
     * 追加 CRC。
     *
     * @param output 输出流
     */
    private void appendCrc(ByteArrayOutputStream output) {
        byte[] data = output.toByteArray();
        int crc = GisSl651Crc.calculate(data, 0, data.length);
        output.write((crc >>> 8) & 0xFF);
        output.write(crc & 0xFF);
    }

    /**
     * 解析固定长度十六进制字段。
     *
     * @param value  十六进制值
     * @param length 期望字节长度
     * @param name   字段名
     * @return 字节数组
     */
    private byte[] requireHex(String value, int length, String name) {
        if (value == null || value.length() != length * 2) {
            throw new GisSl651ProtocolException(1, "SL651" + name + "长度不正确");
        }
        try {
            return GisSl651Crc.fromHex(value);
        } catch (IllegalArgumentException exception) {
            throw new GisSl651ProtocolException(1, "SL651" + name + "不是合法十六进制", exception);
        }
    }

    /**
     * 指标定义。
     *
     * @param length 数据字节长度
     * @param scale  小数位数
     * @param unit   单位
     */
    private record MetricSpec(int length, int scale, String unit) {
    }
}
