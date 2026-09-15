package org.dromara.gis.pull.pmc;

import java.time.LocalDateTime;

/**
 * 平台 HTTP 响应。
 *
 * @param statusCode 状态码
 * @param location   重定向目标，无则返回空串
 * @param body       响应正文
 * @param serverTime 响应头 {@code Date} 解析出的平台时间，缺失或不可解析时为 null
 * @author Liu Hao
 */
public record GisPmcHttpResponse(int statusCode, String location, String body, LocalDateTime serverTime) {
}
