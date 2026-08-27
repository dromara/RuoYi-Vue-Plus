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
    /** 协议类型。 */
    private String protocolType;
    /** 控制协议适配器编码。 */
    private String adapterCode;
    /** 动作配置ID快照。 */
    private Long actionConfigId;
    /** 动作编码快照。 */
    private String actionCode;
    /** 回执规则快照。 */
    private String replyRule;
    /** 是否需要状态确认快照，0是，1否。 */
    private String stateConfirmationRequired;
    /** 状态确认规则表达式快照。 */
    private String stateConfirmationRule;
    /** 状态确认适配器编码快照。 */
    private String stateConfirmationAdapterCode;
    /** 状态确认开始时间。 */
    private LocalDateTime stateConfirmationStartedTime;
    /** 状态确认完成时间。 */
    private LocalDateTime stateConfirmationTime;
    /** 状态确认结果说明。 */
    private String stateConfirmationResult;
    /** 接入配置ID。 */
    private Long accessConfigId;
    /** 控制指令认证状态。 */
    private String authStatus;
    /** 消息唯一ID。 */
    private String messageId;
    /** 请求关联ID。 */
    private String correlationId;
    /** 协议请求端点。 */
    private String endpoint;
    /** 协议请求元数据。 */
    private String requestMeta;
    /** 协议请求载荷。 */
    private String requestPayload;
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
