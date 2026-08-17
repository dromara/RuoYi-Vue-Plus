package org.dromara.gis.hj212.service;

/**
 * HJ212报文业务处理结果。
 *
 * @param response 协议响应文本，为空表示无需响应
 * @param closeConnection 是否关闭当前连接
 * @author Liu Hao
 */
public record GisHj212HandleResult(String response, boolean closeConnection) {
}
