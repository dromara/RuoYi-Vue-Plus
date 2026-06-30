package org.dromara.system.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.system.domain.SysFormLock;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 表单编辑锁视图对象。
 *
 * @author Codex
 */
@Data
@AutoMapper(target = SysFormLock.class)
public class SysFormLockVo implements Serializable {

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
     * 持锁部门ID。
     */
    private Long ownerDeptId;

    /**
     * 持锁部门名称。
     */
    private String ownerDeptName;

    /**
     * 持锁会话令牌。
     */
    private String ownerToken;

    /**
     * 客户端标识。
     */
    private String clientKey;

    /**
     * IP地址。
     */
    private String ipaddr;

    /**
     * 浏览器。
     */
    private String browser;

    /**
     * 操作系统。
     */
    private String os;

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
}
