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
 * GIS控制指令设备回执对象 gis_control_command_reply。
 *
 * @author Liu Hao
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("gis_control_command_reply")
public class GisControlCommandReply extends BaseEntity {
    @Serial
    private static final long serialVersionUID = 1L;
    /** 回执ID。 */
    @TableId(value = "reply_id")
    private Long replyId;
    /** 控制指令ID。 */
    private Long commandId;
    /** 设备ID。 */
    private Long deviceId;
    /** 消息唯一ID。 */
    private String messageId;
    /** 回执Topic。 */
    private String topic;
    /** 原始回执报文。 */
    private String payload;
    /** 设备执行状态。 */
    private String executeStatus;
    /** 设备失败原因。 */
    private String reason;
    /** 业务响应码。 */
    private String responseCode;
    /** 回执时间。 */
    private LocalDateTime replyTime;
    /** 删除标志。 */
    @TableLogic
    private String delFlag;
}
