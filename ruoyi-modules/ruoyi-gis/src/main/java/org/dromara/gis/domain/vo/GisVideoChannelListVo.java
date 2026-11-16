package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 设备视频通道列表视图对象。
 *
 * <p>只描述设备与通道本身，不包含播放地址与令牌——地址按单通道另行获取。</p>
 *
 * @author Liu Hao
 */
@Data
public class GisVideoChannelListVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 设备主键。
     */
    private Long deviceId;

    /**
     * 设备编号（国标设备 ID）。
     */
    private String deviceCode;

    /**
     * 设备名称。
     */
    private String deviceName;

    /**
     * 通道列表。
     */
    private List<ChannelItemVo> channels;

    /**
     * 单个视频通道。
     */
    @Data
    public static class ChannelItemVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * 国标通道 ID。
         */
        private String channelCode;

        /**
         * 通道名称。
         */
        private String channelName;

        /**
         * 设备在线状态：ONLINE / OFFLINE。
         */
        private String status;

        /**
         * 播放态：idle / starting / playing / failed / offline / unknown。
         */
        private String state;

        /**
         * 当前使用方数量。
         */
        private Integer viewers;
    }
}
