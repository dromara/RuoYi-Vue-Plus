package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisControlCommandOutbox;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/** GIS控制指令Outbox视图对象。 @author Liu Hao */
@Data
@AutoMapper(target = GisControlCommandOutbox.class)
public class GisControlCommandOutboxVo implements Serializable {
    @Serial private static final long serialVersionUID = 1L;
    /** Outbox记录ID。 */ private Long outboxId;
    /** 控制指令ID。 */ private Long commandId;
    /** 设备ID。 */ private Long deviceId;
    /** 协议类型。 */ private String protocolType;
    /** 控制协议适配器编码。 */ private String adapterCode;
    /** 接入配置ID。 */ private Long accessConfigId;
    /** 控制指令认证状态。 */ private String authStatus;
    /** 消息唯一ID。 */ private String messageId;
    /** 请求关联ID。 */ private String correlationId;
    /** 协议请求端点。 */ private String endpoint;
    /** 协议请求元数据。 */ private String requestMeta;
    /** 协议请求载荷。 */ private String requestPayload;
    /** 发布Topic。 */ private String topic;
    /** 发布报文。 */ private String payload;
    /** QoS等级。 */ private Integer qos;
    /** 执行状态。 */ private String executeStatus;
    /** 重试次数。 */ private Integer retryCount;
    /** 下次重试时间。 */ private LocalDateTime nextRetryTime;
    /** 发布时间。 */ private LocalDateTime publishedTime;
    /** 超时时间。 */ private LocalDateTime timeoutTime;
    /** 最近错误。 */ private String lastError;
}
