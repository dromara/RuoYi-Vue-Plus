package org.dromara.gis.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.gis.domain.GisMqttMessageLog;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/** GIS MQTT入站消息日志业务对象。 @author Liu Hao */
@Data
@AutoMapper(target = GisMqttMessageLog.class, reverseConvertGenerate = false)
public class GisMqttMessageLogBo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    /** 消息日志ID。 */ @NotNull(message = "消息日志ID不能为空", groups = EditGroup.class) private Long messageLogId;
    /** 设备ID。 */ private Long deviceId;
    /** 消息唯一ID。 */ private String messageId;
    /** Topic。 */ private String topic;
    /** 消息类型。 */ private String messageType;
    /** 原始载荷。 */ private String payload;
    /** 载荷字节数。 */ private Integer payloadSize;
    /** 处理状态。 */ private String processStatus;
    /** 错误信息。 */ private String errorMessage;
    /** 接收时间。 */ private LocalDateTime receiveTime;
    /** 查询参数。 */ private Map<String, Object> params = new HashMap<>();
}
