package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisVideoChannel;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS视频通道视图对象 gis_video_channel。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisVideoChannel.class)
public class GisVideoChannelVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 通道ID。 */
    private Long channelId;
    /** 设备ID。 */
    private Long deviceId;
    /** 通道编码。 */
    private String channelCode;
    /** 通道名称。 */
    private String channelName;
    /** 平台类型。 */
    private String platformType;
    /** 播放流地址。 */
    private String streamUrl;
    /** 是否支持录像回放，0是，1否。 */
    private String recordSupported;
    /** 是否支持云台控制，0是，1否。 */
    private String ptzSupported;
    /** 状态，0启用，1禁用。 */
    private String status;
    /** 备注。 */
    private String remark;
}
