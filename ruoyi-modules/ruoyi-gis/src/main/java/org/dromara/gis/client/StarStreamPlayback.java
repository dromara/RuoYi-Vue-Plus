package org.dromara.gis.client;

/**
 * 星流单通道播放态。
 *
 * @param state        播放态
 * @param retryAfterMs 失败时的剩余冷却毫秒数
 * @author Liu Hao
 */
public record StarStreamPlayback(String state, Long retryAfterMs) {
}
