package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 表单编辑锁踢出请求对象。
 *
 * @author Codex
 */
@Data
public class SysFormLockKickBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 踢出原因。
     */
    private String reason;
}
