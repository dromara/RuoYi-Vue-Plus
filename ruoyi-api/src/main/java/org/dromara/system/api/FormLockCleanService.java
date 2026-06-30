package org.dromara.system.api;

/**
 * 表单编辑锁清理服务契约。
 *
 * @author Codex
 */
public interface FormLockCleanService {

    /**
     * 清理已过期锁。
     *
     * @return 删除数量
     */
    int cleanExpiredLocks();
}
