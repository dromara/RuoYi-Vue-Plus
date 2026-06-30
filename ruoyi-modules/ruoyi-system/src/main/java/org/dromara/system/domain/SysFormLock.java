package org.dromara.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.io.Serial;
import java.time.LocalDateTime;

/**
 * 表单编辑锁对象 sys_form_lock。
 *
 * @author Codex
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_form_lock")
public class SysFormLock extends BaseEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 锁ID。
     */
    @TableId(value = "lock_id")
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
