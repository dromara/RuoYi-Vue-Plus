package org.dromara.gis.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.List;

/**
 * GIS远程控制指令执行日志聚合视图对象。
 *
 * @author Liu Hao
 */
@Data
public class GisControlCommandExecuteLogsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 控制指令。 */
    private GisControlCommandVo command;

    /** 执行日志列表，按执行时间倒序，一次执行为一条日志。 */
    private List<GisControlCommandExecuteLogVo> logs;

    /** 是否已全部进入终态。 */
    private Boolean terminal;
}
