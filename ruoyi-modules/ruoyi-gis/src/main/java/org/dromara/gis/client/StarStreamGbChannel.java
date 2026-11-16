package org.dromara.gis.client;

/**
 * 星流国标通道。
 *
 * @param id       通道 ID（20 位国标编号）
 * @param deviceId 设备 ID（20 位国标编号）
 * @param name     通道名称
 * @param status   设备在线状态
 * @param state    播放态
 * @param viewers  使用方数量
 * @author Liu Hao
 */
public record StarStreamGbChannel(String id, String deviceId, String name, String status, String state, int viewers) {
}
