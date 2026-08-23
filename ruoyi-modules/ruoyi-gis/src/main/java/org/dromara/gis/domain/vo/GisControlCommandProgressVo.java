package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * GIS控制指令进度视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisControlCommandProgressVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 控制指令。 */
    private GisControlCommandVo command;
    /** 最新投递记录。 */
    private GisControlCommandOutboxVo outbox;
    /** 设备回执。 */
    private GisControlCommandReplyVo reply;
    /** 是否已经进入终态。 */
    private Boolean terminal;
}
