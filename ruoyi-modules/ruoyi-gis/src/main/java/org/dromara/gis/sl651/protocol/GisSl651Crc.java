package org.dromara.gis.sl651.protocol;

/**
 * SL 651-2014 CRC-16/MODBUS 校验工具。
 *
 * @author Liu Hao
 */
public final class GisSl651Crc {

    private static final int POLYNOMIAL = 0xA001;

    private static final int INITIAL_VALUE = 0xFFFF;

    private GisSl651Crc() {
    }

    /**
     * 计算 CRC-16/MODBUS。
     *
     * @param data   字节数组
     * @param offset 起始下标
     * @param length 计算长度
     * @return 16 位 CRC
     */
    public static int calculate(byte[] data, int offset, int length) {
        if (data == null || offset < 0 || length < 0 || offset + length > data.length) {
            throw new IllegalArgumentException("CRC计算范围越界");
        }
        int crc = INITIAL_VALUE;
        for (int i = offset; i < offset + length; i++) {
            crc ^= (data[i] & 0xFF);
            for (int j = 0; j < 8; j++) {
                if ((crc & 0x0001) == 1) {
                    crc = (crc >>> 1) ^ POLYNOMIAL;
                } else {
                    crc >>>= 1;
                }
            }
        }
        return crc & 0xFFFF;
    }

    /**
     * 计算 CRC 并返回大写十六进制字符串。
     *
     * @param data   字节数组
     * @param offset 起始下标
     * @param length 计算长度
     * @return 四位大写十六进制字符串
     */
    public static String calculateHex(byte[] data, int offset, int length) {
        return String.format("%04X", calculate(data, offset, length));
    }

    /**
     * 将字节数组转换为大写十六进制字符串。
     *
     * @param data 字节数组
     * @return 十六进制字符串
     */
    public static String toHex(byte[] data) {
        if (data == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder(data.length * 2);
        for (byte item : data) {
            builder.append(String.format("%02X", item & 0xFF));
        }
        return builder.toString();
    }

    /**
     * 将指定范围的字节数组转换为大写十六进制字符串。
     *
     * @param data   字节数组
     * @param offset 起始下标
     * @param length 长度
     * @return 十六进制字符串
     */
    public static String toHex(byte[] data, int offset, int length) {
        if (data == null || offset < 0 || length < 0 || offset + length > data.length) {
            return "";
        }
        byte[] copy = new byte[length];
        System.arraycopy(data, offset, copy, 0, length);
        return toHex(copy);
    }

    /**
     * 将大写十六进制字符串解析为字节数组。
     *
     * @param hex 十六进制字符串
     * @return 字节数组
     */
    public static byte[] fromHex(String hex) {
        if (hex == null || hex.length() % 2 != 0) {
            throw new IllegalArgumentException("十六进制字符串长度必须为偶数");
        }
        byte[] result = new byte[hex.length() / 2];
        for (int i = 0; i < result.length; i++) {
            result[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return result;
    }
}
