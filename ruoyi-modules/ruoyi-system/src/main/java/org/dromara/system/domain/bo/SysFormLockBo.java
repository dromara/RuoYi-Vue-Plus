package org.dromara.system.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.system.domain.SysFormLock;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 表单编辑锁业务对象。
 *
 * @author Codex
 */
@Data
@AutoMapper(target = SysFormLock.class, reverseConvertGenerate = false)
public class SysFormLockBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 锁ID。
     */
    private Long lockId;

    /**
     * 锁键。
     */
    private String lockKey;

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

    /**
     * 加锁时间。
     */
    private LocalDateTime lockedTime;

    /**
     * 最近心跳时间。
     */
    private LocalDateTime lastHeartbeatTime;

    /**
     * 过期时间。
     */
    private LocalDateTime expireTime;

    /**
     * 锁状态。
     */
    private String status;

    /**
     * 请求参数。
     */
    private Map<String, Object> params = new HashMap<>();
}
