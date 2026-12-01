package org.dromara.gis.sl651.service;

/**
 * SL 651-2014 报文业务处理结果。
 *
 * @param response        协议响应字节，为空表示无需响应
 * @param closeConnection 是否关闭当前连接
 * @author Liu Hao
 */
public record GisSl651HandleResult(byte[] response, boolean closeConnection) {
}
