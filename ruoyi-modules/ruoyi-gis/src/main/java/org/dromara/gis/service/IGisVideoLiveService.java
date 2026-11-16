package org.dromara.gis.service;

import org.dromara.gis.domain.vo.GisVideoLiveVo;

/**
 * 视频直播地址服务。
 *
 * @author Liu Hao
 */
public interface IGisVideoLiveService {

    /**
     * 查询设备下所有视频通道的直播地址。
     *
     * @param deviceId 监测设备主键
     * @return 设备与通道直播地址
     */
    GisVideoLiveVo queryDeviceLive(Long deviceId);
}
