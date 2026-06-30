package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 表单编辑锁申请对象。
 *
 * @author Codex
 */
@Data
public class SysFormLockAcquireBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 业务类型。
     */
    private String bizType;

    /**
     * 业务ID。
     */
    private String bizId;

    /**
     * 业务名称。
     */
    private String bizName;

    /**
     * 持锁用户ID。
     */
    private Long ownerUserId;

    /**
     * 持锁用户名。
     */
    private String ownerUserName;

    /**
     * 持锁用户昵称。
     */
    private String ownerNickName;

    /**
     * 持锁会话令牌。
     */
    private String ownerToken;
}
