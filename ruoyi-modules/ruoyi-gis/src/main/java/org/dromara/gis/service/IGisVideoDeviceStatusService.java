package org.dromara.gis.service;

import org.dromara.gis.domain.GisMonitorDevice;

/**
 * 视频设备在线状态服务。
 *
 * @author Liu Hao
 */
public interface IGisVideoDeviceStatusService {

    /**
     * 按星流通道列表刷新视频设备的在线状态。
     *
     * <p>判定口径：星流返回该设备的通道列表**非空**，且其中**至少一路**在线，
     * 设备即为在线；否则离线。星流不可达时不改动状态，避免一次网络抖动
     * 把所有摄像机刷成离线。</p>
     *
     * @return 状态发生变化的设备数量
     */
    int refreshOnlineStatus();

    /**
     * 按星流通道列表刷新单台视频设备的在线状态。
     *
     * @param device 视频设备
     * @return 是否刷新成功
     */
    boolean refreshOnlineStatus(GisMonitorDevice device);
}
