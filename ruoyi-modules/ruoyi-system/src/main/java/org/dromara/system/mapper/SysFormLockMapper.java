package org.dromara.system.mapper;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.dromara.common.mybatis.core.mapper.BaseMapperPlus;
import org.dromara.system.domain.SysFormLock;
import org.dromara.system.domain.vo.SysFormLockVo;

import java.time.LocalDateTime;

/**
 * 表单编辑锁数据层。
 *
 * @author Codex
 */
public interface SysFormLockMapper extends BaseMapperPlus<SysFormLock, SysFormLockVo> {

    /**
     * 按锁键查询锁记录。
     *
     * @param lockKey 锁键
     * @return 锁记录
     */
    default SysFormLock selectByLockKey(String lockKey) {
        return selectOne(Wrappers.lambdaQuery(SysFormLock.class).eq(SysFormLock::getLockKey, lockKey));
    }

    /**
     * 刷新指定拥有者的心跳和过期时间。
     *
     * @param lockKey       锁键
     * @param ownerUserId   持锁用户ID
     * @param ownerToken    持锁令牌
     * @param heartbeatTime 心跳时间
     * @param expireTime    过期时间
     * @param currentTime   当前时间，仅允许未过期锁续期
     * @return 更新条数
     */
    default int updateOwnedHeartbeat(String lockKey, Long ownerUserId, String ownerToken,
                                     LocalDateTime heartbeatTime, LocalDateTime expireTime,
                                     LocalDateTime currentTime) {
        return update(null, Wrappers.lambdaUpdate(SysFormLock.class)
            .eq(SysFormLock::getLockKey, lockKey)
            .eq(SysFormLock::getOwnerUserId, ownerUserId)
            .eq(SysFormLock::getOwnerToken, ownerToken)
            .ge(SysFormLock::getExpireTime, currentTime)
            .set(SysFormLock::getLastHeartbeatTime, heartbeatTime)
            .set(SysFormLock::getExpireTime, expireTime));
    }

    /**
     * 删除指定拥有者持有的锁。
     *
     * @param lockKey     锁键
     * @param ownerUserId 持锁用户ID
     * @param ownerToken  持锁令牌
     * @return 删除条数
     */
    default int deleteOwned(String lockKey, Long ownerUserId, String ownerToken) {
        return delete(Wrappers.lambdaQuery(SysFormLock.class)
            .eq(SysFormLock::getLockKey, lockKey)
            .eq(SysFormLock::getOwnerUserId, ownerUserId)
            .eq(SysFormLock::getOwnerToken, ownerToken));
    }

    /**
     * 按锁键删除已过期锁。
     *
     * @param lockKey 锁键
     * @param now     当前时间
     * @return 删除条数
     */
    default int deleteExpiredByLockKey(String lockKey, LocalDateTime now) {
        return delete(Wrappers.lambdaQuery(SysFormLock.class)
            .eq(SysFormLock::getLockKey, lockKey)
            .lt(SysFormLock::getExpireTime, now));
    }

    /**
     * 删除全部已过期锁。
     *
     * @param now 当前时间
     * @return 删除条数
     */
    default int deleteExpired(LocalDateTime now) {
        return delete(Wrappers.lambdaQuery(SysFormLock.class).lt(SysFormLock::getExpireTime, now));
    }
}
