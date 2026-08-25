package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS远程控制指令单次执行日志视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisControlCommandExecuteLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 本次执行的Outbox投递记录。 */
    private GisControlCommandOutboxVo outbox;

    /** 本次执行关联的设备回执。 */
    private GisControlCommandReplyVo reply;
}
