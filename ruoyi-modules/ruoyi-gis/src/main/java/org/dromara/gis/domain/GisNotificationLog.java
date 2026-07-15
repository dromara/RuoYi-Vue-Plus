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
 * GIS通知日志对象 gis_notification_log。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_notification_log")
public class GisNotificationLog extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 通知日志ID。 */
    @TableId(value = "notification_id")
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
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
