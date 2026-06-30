package org.dromara.system.domain.bo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 表单编辑锁心跳对象。
 *
 * @author Codex
 */
@Data
public class SysFormLockHeartbeatBo implements Serializable {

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
     * 持锁用户ID。
     */
    private Long ownerUserId;

    /**
     * 持锁会话令牌。
     */
    private String ownerToken;
}
