package org.dromara.gis.sl651.protocol;

import java.time.LocalDateTime;

/**
 * SL 651-2014 图片报分包。
 *
 * @param centerAddress  中心地址
 * @param stationAddress 测站地址（10位十六进制字符串）
 * @param password       密码（十六进制字符串）
 * @param totalPackets   总包数
 * @param packetNo       当前分包号，从 1 开始
 * @param sequence       流水号，仅首包解析，后续包为 0
 * @param sendTime       发报时间，仅首包解析，后续包为 null
 * @param observeTime    观测时间，仅首包解析，后续包为 null
 * @param data           图片数据分片
 * @param lastPacket     是否末包
 * @param rawBytes       完整原始字节
 * @author Liu Hao
 */
public record GisSl651ImagePacket(int centerAddress, String stationAddress, String password,
                                  int totalPackets, int packetNo, int sequence,
                                  LocalDateTime sendTime, LocalDateTime observeTime,
                                  byte[] data, boolean lastPacket, byte[] rawBytes) {
}
