package org.dromara.gis.sl651.protocol;

import java.time.LocalDateTime;

/**
 * SL 651-2014 原始帧。
 *
 * @param rawBytes      完整原始字节
 * @param centerAddress 中心地址
 * @param stationAddress 测站地址（10位十六进制字符串）
 * @param password      密码（十六进制字符串）
 * @param functionCode  功能码
 * @param dataLength    数据段长度
 * @param startMarker   数据段起始符
 * @param endMarker     数据段结束符
 * @param dataSegment   数据段
 * @param receiveTime   接收时间
 * @author Liu Hao
 */
public record GisSl651Frame(byte[] rawBytes, int centerAddress, String stationAddress, String password,
                            int functionCode, int dataLength, byte startMarker, byte endMarker,
                            byte[] dataSegment, LocalDateTime receiveTime) {
}
