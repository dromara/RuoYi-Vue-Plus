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
 * GIS控制指令Outbox对象 gis_control_command_outbox。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_control_command_outbox")
public class GisControlCommandOutbox extends BaseEntity {
    @Serial
    private static final long serialVersionUID = 1L;
    /** Outbox记录ID。 */
    @TableId(value = "outbox_id")
    private Long outboxId;
    /** 控制指令ID。 */
    private Long commandId;
    /** 设备ID。 */
    private Long deviceId;
    /** 消息唯一ID。 */
    private String messageId;
    /** 发布Topic。 */
    private String topic;
    /** 发布报文。 */
    private String payload;
    /** MQTT QoS等级。 */
    private Integer qos;
    /** 投递执行状态。 */
    private String executeStatus;
    /** 已重试次数。 */
    private Integer retryCount;
    /** 下次重试时间。 */
    private LocalDateTime nextRetryTime;
    /** 最近发布成功时间。 */
    private LocalDateTime publishedTime;
    /** 超时时间。 */
    private LocalDateTime timeoutTime;
    /** 最近一次错误信息。 */
    private String lastError;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
