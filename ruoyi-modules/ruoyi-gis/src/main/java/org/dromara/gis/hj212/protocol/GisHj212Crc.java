package org.dromara.gis.hj212.protocol;

import java.nio.charset.StandardCharsets;

/**
 * HJ212报文CRC16计算工具。
 *
 * @author Liu Hao
 */
public final class GisHj212Crc {

    private GisHj212Crc() {
    }

    /**
     * 按ASCII字节计算数据段CRC16并返回大写十六进制文本。
     *
     * @param dataSegment 不含帧头、长度、CRC和结束符的数据段
     * @return 四位大写十六进制CRC
     */
    public static String calculateHex(String dataSegment) {
        int crc = 0xFFFF;
        for (byte value : dataSegment.getBytes(StandardCharsets.US_ASCII)) {
            crc = (crc >>> 8) ^ (value & 0xFF);
            for (int bit = 0; bit < 8; bit++) {
                crc = (crc & 1) == 1 ? (crc >>> 1) ^ 0xA001 : crc >>> 1;
            }
        }
        return String.format("%04X", crc & 0xFFFF);
    }
}
