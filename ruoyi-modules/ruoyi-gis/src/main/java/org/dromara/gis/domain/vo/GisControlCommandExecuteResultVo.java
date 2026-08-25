package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * GIS远程控制指令同步执行结果视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisControlCommandExecuteResultVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 执行是否成功（收到设备回执）。 */
    private Boolean success;

    /** 消息唯一ID。 */
    private String messageId;

    /** 设备执行状态。 */
    private String executeStatus;

    /** 设备回执原因。 */
    private String reason;

    /** 设备原始回执报文。 */
    private String replyPayload;

    /** 回执时间。 */
    private LocalDateTime replyTime;
}
