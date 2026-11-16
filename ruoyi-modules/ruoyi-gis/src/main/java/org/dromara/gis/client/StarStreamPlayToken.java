package org.dromara.gis.client;

/**
 * 星流拉流令牌。
 *
 * @param token     令牌明文
 * @param app       应用名
 * @param name      流名
 * @param expiresAt 过期时间（RFC3339 / UTC）
 * @author Liu Hao
 */
public record StarStreamPlayToken(String token, String app, String name, String expiresAt) {
}
