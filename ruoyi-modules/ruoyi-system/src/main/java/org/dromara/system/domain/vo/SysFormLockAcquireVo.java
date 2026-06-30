package org.dromara.system.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 表单编辑锁申请结果对象。
 *
 * @author Codex
 */
@Data
public class SysFormLockAcquireVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 是否获取成功。
     */
    private Boolean locked;

    /**
     * 锁键。
     */
    private String lockKey;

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
     * 业务名称。
     */
    private String bizName;

    /**
     * 锁过期时间。
     */
    private LocalDateTime expireTime;
}
