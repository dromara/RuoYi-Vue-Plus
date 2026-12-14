package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 当前用户消息查询业务对象
 *
 * @author AprilWind
 */
@Data
public class SysMessageQueryBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 消息分类：system、notice 或 workflow
     */
    private String category;
}
