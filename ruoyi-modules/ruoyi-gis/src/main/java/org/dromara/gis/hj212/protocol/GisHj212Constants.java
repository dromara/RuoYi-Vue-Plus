package org.dromara.gis.hj212.protocol;

import java.util.Set;

/**
 * HJ 212-2017协议常量。
 *
 * @author Liu Hao
 */
public final class GisHj212Constants {

    /**
     * 报文头。
     */
    public static final String FRAME_HEADER = "##";

    /**
     * 报文结束符。
     */
    public static final String FRAME_TERMINATOR = "\r\n";

    /**
     * 实时数据命令。
     */
    public static final String CN_REALTIME = "2011";

    /**
     * 分钟数据命令。
     */
    public static final String CN_MINUTE = "2051";

    /**
     * 小时数据命令。
     */
    public static final String CN_HOUR = "2061";

    /**
     * 日数据命令。
     */
    public static final String CN_DAY = "2031";

    /**
     * 请求应答命令。
     */
    public static final String CN_REQUEST_RESPONSE = "9014";

    /**
     * 可由协议编解码器识别的命令集合。
     */
    public static final Set<String> DECODE_COMMANDS = Set.of(CN_REALTIME, CN_MINUTE, CN_HOUR, CN_DAY,
        CN_REQUEST_RESPONSE);

    private GisHj212Constants() {
    }
}
