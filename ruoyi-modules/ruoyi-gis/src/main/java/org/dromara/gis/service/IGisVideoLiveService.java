package org.dromara.gis.service;

import org.dromara.gis.domain.vo.GisVideoChannelListVo;
import org.dromara.gis.domain.vo.GisVideoLiveVo;

/**
 * 视频直播服务。
 *
 * @author Liu Hao
 */
public interface IGisVideoLiveService {

    /**
     * 查询设备下的星流视频通道列表。
     *
     * @param deviceId 监测设备主键
     * @return 设备与通道列表
     */
    GisVideoChannelListVo queryDeviceChannels(Long deviceId);

    /**
     * 查询设备下某一路通道的直播地址。
     *
     * @param deviceId    监测设备主键
     * @param channelCode 国标通道 ID
     * @return 该通道的三路播放地址
     */
    GisVideoLiveVo queryChannelLive(Long deviceId, String channelCode);
}
