package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisControlCommandReply;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/** GIS控制指令回执业务对象。 @author Liu Hao */
@Data
@AutoMapper(target = GisControlCommandReply.class, reverseConvertGenerate = false)
public class GisControlCommandReplyBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    /** 回执ID。 */ @NotNull(message = "回执ID不能为空", groups = EditGroup.class) private Long replyId;
    /** 控制指令ID。 */ private Long commandId;
    /** 设备ID。 */ private Long deviceId;
    /** 消息唯一ID。 */ private String messageId;
    /** 回执Topic。 */ private String topic;
    /** 原始回执报文。 */ private String payload;
    /** 执行状态。 */ private String executeStatus;
    /** 失败原因。 */ private String reason;
    /** 回执时间。 */ private LocalDateTime replyTime;
}
