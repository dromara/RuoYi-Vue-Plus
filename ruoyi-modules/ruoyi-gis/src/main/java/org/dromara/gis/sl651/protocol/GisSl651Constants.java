package org.dromara.gis.sl651.protocol;

/**
 * SL 651-2014 协议常量。
 *
 * @author Liu Hao
 */
public final class GisSl651Constants {

    /**
     * 帧起始字节。
     */
    public static final int FRAME_FLAG = 0x7E;

    /**
     * 固定基础头长度（含两个起始字节）。
     */
    public static final int BASE_HEADER_LENGTH = 13;

    /**
     * 定时报功能码。
     */
    public static final int FUNCTION_TIMING = 0x32;

    /**
     * 图片报功能码。
     */
    public static final int FUNCTION_IMAGE = 0x36;

    /**
     * 定时报应答功能码。
     */
    public static final int FUNCTION_TIMING_ACK = 0x8008;

    /**
     * 图片报应答功能码。
     */
    public static final int FUNCTION_IMAGE_ACK = 0x800B;

    /**
     * 定时报数据段起始符。
     */
    public static final int START_TIMING = 0x02;

    /**
     * 图片报数据段起始符。
     */
    public static final int START_IMAGE = 0x16;

    /**
     * 定时报结束符。
     */
    public static final int END_TIMING = 0x03;

    /**
     * 图片报普通结束符。
     */
    public static final int END_IMAGE = 0x17;

    /**
     * 定时报应答结束符。
     */
    public static final int END_TIMING_ACK = 0x04;

    /**
     * 图片报应答结束符。
     */
    public static final int END_IMAGE_ACK = 0x06;

    /**
     * 定时报数据段最小长度。
     */
    public static final int TIMING_MIN_DATA_LENGTH = 23;

    /**
     * 图片报首包扩展头长度。
     */
    public static final int IMAGE_FIRST_HEADER_LENGTH = 28;

    /**
     * 单个图片包最大数据字节数。
     */
    public static final int IMAGE_PACKET_MAX_BYTES = 512;

    /**
     * 图片报告最大分包数。
     */
    public static final int IMAGE_MAX_PACKETS = 4095;

    /**
     * 默认中心地址。
     */
    public static final String DEFAULT_CENTER_ADDRESS = "01";

    private GisSl651Constants() {
    }
}
