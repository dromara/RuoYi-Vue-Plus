package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisVideoChannel;

import java.io.Serial;
import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * GIS视频通道业务对象 gis_video_channel。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisVideoChannel.class, reverseConvertGenerate = false)
public class GisVideoChannelBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 通道ID。 */
    @NotNull(message = "通道ID不能为空", groups = {EditGroup.class})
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
    /** 查询参数。 */
    private Map<String, Object> params = new HashMap<>();
}
