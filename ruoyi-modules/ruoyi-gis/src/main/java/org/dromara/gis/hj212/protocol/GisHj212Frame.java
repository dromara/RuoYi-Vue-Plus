package org.dromara.gis.hj212.protocol;

import java.time.LocalDateTime;

/**
 * HJ212完整报文帧。
 *
 * @param rawContent 完整原始报文
 * @param dataSegment 数据段
 * @param crc CRC文本
 * @param receiveTime 接收时间
 * @author Liu Hao
 */
public record GisHj212Frame(String rawContent, String dataSegment, String crc, LocalDateTime receiveTime) {
}
