package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;

/**
 * GIS视频通道对象 gis_video_channel。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_video_channel")
public class GisVideoChannel extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 通道ID。 */
    @TableId(value = "channel_id")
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
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
