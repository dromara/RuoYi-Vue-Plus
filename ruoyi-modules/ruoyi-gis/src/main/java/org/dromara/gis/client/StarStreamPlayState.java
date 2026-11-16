package org.dromara.gis.client;

/**
 * 星流国标通道点火结果。
 *
 * @param channelId    通道 ID
 * @param deviceId     设备 ID
 * @param state        播放态：starting / playing / failed / offline
 * @param retryAfterMs 失败时的剩余冷却毫秒数，其它状态为空
 * @author Liu Hao
 */
public record StarStreamPlayState(String channelId, String deviceId, String state, Long retryAfterMs) {
}
