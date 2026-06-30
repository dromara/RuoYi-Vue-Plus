package org.dromara.system.service;

import org.dromara.system.domain.bo.SysFormLockAcquireBo;
import org.dromara.system.domain.bo.SysFormLockHeartbeatBo;
import org.dromara.system.domain.bo.SysFormLockReleaseBo;
import org.dromara.system.domain.vo.SysFormLockAcquireVo;

/**
 * 表单编辑锁服务接口。
 *
 * @author Codex
 */
public interface ISysFormLockService {

    /**
     * 申请表单编辑锁。
     *
     * @param bo 申请参数
     * @return 申请结果
     */
    SysFormLockAcquireVo acquire(SysFormLockAcquireBo bo);

    /**
     * 刷新表单编辑锁心跳。
     *
     * @param bo 心跳参数
     */
    void heartbeat(SysFormLockHeartbeatBo bo);

    /**
     * 释放表单编辑锁。
     *
     * @param bo 释放参数
     */
    void release(SysFormLockReleaseBo bo);

    /**
     * 检查当前用户是否仍持有锁。
     *
     * @param bo 心跳参数
     * @return 是否持有
     */
    boolean checkOwned(SysFormLockHeartbeatBo bo);

    /**
     * 清理已过期锁。
     *
     * @return 删除数量
     */
    int cleanExpiredLocks();
}
