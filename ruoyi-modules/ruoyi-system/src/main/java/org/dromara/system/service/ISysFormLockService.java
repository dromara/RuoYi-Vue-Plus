package org.dromara.system.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.system.api.FormLockCleanService;
import org.dromara.system.api.FormLockService;
import org.dromara.system.domain.bo.SysFormLockAcquireBo;
import org.dromara.system.domain.bo.SysFormLockBo;
import org.dromara.system.domain.bo.SysFormLockHeartbeatBo;
import org.dromara.system.domain.bo.SysFormLockKickBo;
import org.dromara.system.domain.bo.SysFormLockReleaseBo;
import org.dromara.system.domain.vo.SysFormLockAcquireVo;
import org.dromara.system.domain.vo.SysFormLockVo;

/**
 * 表单编辑锁服务接口。
 *
 * @author Codex
 */
public interface ISysFormLockService extends FormLockCleanService, FormLockService {

    /**
     * 分页查询表单编辑锁。
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 表单编辑锁分页结果
     */
    PageResult<SysFormLockVo> queryPageList(SysFormLockBo bo, PageQuery pageQuery);

    /**
     * 查询表单编辑锁详情。
     *
     * @param lockId 锁ID
     * @return 表单编辑锁详情
     */
    SysFormLockVo queryById(Long lockId);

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
     * 检查当前登录用户是否仍持有指定业务编辑锁。
     *
     * @param bizType 业务类型
     * @param bizId   业务ID
     */
    void checkOwned(String bizType, String bizId);

    /**
     * 踢出指定表单编辑锁。
     *
     * @param lockId 锁ID
     * @param bo     踢出参数
     */
    void kick(Long lockId, SysFormLockKickBo bo);

}
