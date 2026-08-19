package org.dromara.gis.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * GIS MQTT入站消息日志对象 gis_mqtt_message_log。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_mqtt_message_log")
public class GisMqttMessageLog extends BaseEntity {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 消息日志ID。 */
    @TableId(value = "message_log_id")
    private Long messageLogId;
    /** 关联监测设备ID。 */
    private Long deviceId;
    /** 入站消息唯一ID。 */
    private String messageId;
    /** 消息Topic。 */
    private String topic;
    /** 消息类型。 */
    private String messageType;
    /** 原始消息载荷。 */
    private String payload;
    /** 载荷字节数。 */
    private Integer payloadSize;
    /** 消息处理状态。 */
    private String processStatus;
    /** 处理失败原因。 */
    private String errorMessage;
    /** 消息接收时间。 */
    private LocalDateTime receiveTime;
    /** 逻辑删除标志。 */
    @TableLogic
    private String delFlag;
}
