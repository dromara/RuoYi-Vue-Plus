package org.dromara.system.api;

/**
 * 表单编辑锁跨模块服务契约。
 *
 * @author Liu Hao
 */
public interface FormLockService {

    /**
     * 检查当前登录用户是否仍持有指定业务编辑锁。
     *
     * @param bizType 业务类型
     * @param bizId   业务ID
     */
    void checkOwned(String bizType, String bizId);
}
