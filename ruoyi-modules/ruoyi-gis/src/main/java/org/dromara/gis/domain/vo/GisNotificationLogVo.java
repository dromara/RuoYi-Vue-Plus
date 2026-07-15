package org.dromara.gis.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.gis.domain.GisNotificationLog;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS通知日志视图对象 gis_notification_log。
 *
 * @author Liu Hao
 */
@Data
@AutoMapper(target = GisNotificationLog.class)
public class GisNotificationLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 通知日志ID。 */
    private Long notificationId;
    /** 业务类型。 */
    private String bizType;
    /** 业务ID。 */
    private Long bizId;
    /** 通知渠道。 */
    private String notifyChannel;
    /** 接收人。 */
    private String receiver;
    /** 通知内容。 */
    private String content;
    /** 发送状态。 */
    private String sendStatus;
    /** 发送时间。 */
    private LocalDateTime sendTime;
    /** 错误信息。 */
    private String errorMessage;
    /** 备注。 */
    private String remark;
}
