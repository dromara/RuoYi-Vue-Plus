package org.dromara.gis.sl651.protocol;

import java.time.DateTimeException;
import java.time.LocalDateTime;

/**
 * SL 651-2014 BCD 编解码工具。
 *
 * @author Liu Hao
 */
public final class GisSl651Bcd {

    private GisSl651Bcd() {
    }

    /**
     * 将指定范围的 BCD 字节解析为无符号整数。
     *
     * @param data   字节数组
     * @param offset 起始下标
     * @param length 字节长度
     * @return 无符号整数
     */
    public static long decodeToLong(byte[] data, int offset, int length) {
        checkRange(data, offset, length);
        long value = 0L;
        for (int i = 0; i < length; i++) {
            int current = data[offset + i] & 0xFF;
            int high = current >>> 4;
            int low = current & 0x0F;
            if (high > 9 || low > 9) {
                throw new IllegalArgumentException("BCD字节不是合法十进制数字");
            }
            value = value * 100L + high * 10L + low;
        }
        return value;
    }

    /**
     * 将指定范围的 BCD 字节解析为时间。
     *
     * <p>5 字节格式为 YYMMDDHHmm，6 字节格式为 YYMMDDHHmmss。</p>
     *
     * @param data   字节数组
     * @param offset 起始下标
     * @param length 字节长度，只允许 5 或 6
     * @return 时间
     */
    public static LocalDateTime decodeDateTime(byte[] data, int offset, int length) {
        if (length != 5 && length != 6) {
            throw new IllegalArgumentException("BCD时间长度只允许5或6字节");
        }
        long value = decodeToLong(data, offset, length);
        String text = String.format("%0" + (length * 2) + "d", value);
        int year = 2000 + Integer.parseInt(text.substring(0, 2));
        int month = Integer.parseInt(text.substring(2, 4));
        int day = Integer.parseInt(text.substring(4, 6));
        int hour = Integer.parseInt(text.substring(6, 8));
        int minute = Integer.parseInt(text.substring(8, 10));
        int second = length == 6 ? Integer.parseInt(text.substring(10, 12)) : 0;
        try {
            return LocalDateTime.of(year, month, day, hour, minute, second);
        } catch (DateTimeException exception) {
            throw new IllegalArgumentException("BCD时间不是合法时间", exception);
        }
    }

    /**
     * 将无符号整数编码为指定长度的 BCD 字节。
     *
     * @param value  无符号整数
     * @param length 字节长度
     * @return BCD 字节
     */
    public static byte[] encode(long value, int length) {
        if (value < 0) {
            throw new IllegalArgumentException("BCD编码值不能为负数");
        }
        if (length <= 0) {
            throw new IllegalArgumentException("BCD编码长度必须大于0");
        }
        String text = String.format("%0" + (length * 2) + "d", value);
        if (text.length() > length * 2) {
            throw new IllegalArgumentException("BCD编码值超出指定长度");
        }
        byte[] result = new byte[length];
        for (int i = 0; i < length; i++) {
            int high = text.charAt(i * 2) - '0';
            int low = text.charAt(i * 2 + 1) - '0';
            if (high < 0 || high > 9 || low < 0 || low > 9) {
                throw new IllegalArgumentException("BCD编码值不是十进制数字");
            }
            result[i] = (byte) ((high << 4) | low);
        }
        return result;
    }

    /**
     * 将时间编码为 BCD 字节。
     *
     * @param time   时间
     * @param length 5 表示到分钟，6 表示到秒
     * @return BCD 字节
     */
    public static byte[] encodeDateTime(LocalDateTime time, int length) {
        if (time == null) {
            throw new IllegalArgumentException("BCD时间不能为空");
        }
        if (length != 5 && length != 6) {
            throw new IllegalArgumentException("BCD时间长度只允许5或6字节");
        }
        String text = String.format("%02d%02d%02d%02d%02d",
            time.getYear() % 100, time.getMonthValue(), time.getDayOfMonth(),
            time.getHour(), time.getMinute());
        if (length == 6) {
            text = text + String.format("%02d", time.getSecond());
        }
        byte[] result = new byte[length];
        for (int i = 0; i < length; i++) {
            int high = text.charAt(i * 2) - '0';
            int low = text.charAt(i * 2 + 1) - '0';
            result[i] = (byte) ((high << 4) | low);
        }
        return result;
    }

    /**
     * 校验字节范围。
     *
     * @param data   字节数组
     * @param offset 起始下标
     * @param length 字节长度
     */
    private static void checkRange(byte[] data, int offset, int length) {
        if (data == null || offset < 0 || length <= 0 || offset + length > data.length) {
            throw new IllegalArgumentException("BCD字节范围越界");
        }
    }
}
