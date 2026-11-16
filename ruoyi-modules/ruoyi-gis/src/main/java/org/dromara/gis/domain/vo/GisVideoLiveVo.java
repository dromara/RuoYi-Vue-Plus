package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * 设备直播地址视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisVideoLiveVo implements Serializable {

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
     * 通道直播地址列表。
     */
    private List<ChannelLiveVo> channels;

    /**
     * 单路通道的直播地址。
     */
    @Data
    public static class ChannelLiveVo implements Serializable {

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
         * 应用名。
         */
        private String app;

        /**
         * 流名。
         */
        private String stream;

        /**
         * 点火后的播放态；未点火或点火失败时为空。
         */
        private String state;

        /**
         * state=failed 时的剩余冷却毫秒数。
         */
        private Long retryAfterMs;

        /**
         * 该通道签令牌失败时的原因；成功时为空。
         */
        private String error;

        /**
         * 拉流令牌过期时间。
         */
        private String tokenExpiresAt;

        /**
         * 三路播放地址。
         */
        private PlayUrlsVo urls;
    }

    /**
     * 三路播放地址。
     */
    @Data
    public static class PlayUrlsVo implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        /**
         * WebRTC（WHEP）地址。
         */
        private String webrtc;

        /**
         * WS-FLV 地址。
         */
        private String wsflv;

        /**
         * HTTP-FLV 地址。
         */
        private String httpflv;
    }
}
