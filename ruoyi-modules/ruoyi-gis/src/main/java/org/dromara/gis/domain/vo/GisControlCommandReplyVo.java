package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisControlCommandReply;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/** GIS控制指令回执视图对象。 @author Liu Hao */
@Data
@AutoMapper(target = GisControlCommandReply.class)
public class GisControlCommandReplyVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    /** 回执ID。 */ private Long replyId;
    /** 控制指令ID。 */ private Long commandId;
    /** 设备ID。 */ private Long deviceId;
    /** 消息唯一ID。 */ private String messageId;
    /** 回执Topic。 */ private String topic;
    /** 原始回执报文。 */ private String payload;
    /** 执行状态。 */ private String executeStatus;
    /** 失败原因。 */ private String reason;
    /** 响应码。 */ private String responseCode;
    /** 回执时间。 */ private LocalDateTime replyTime;
}
