package org.dromara.system.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.enums.PushSourceEnum;
import org.dromara.common.core.enums.PushTypeEnum;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.query.QueryBuilder;
import org.dromara.system.api.MessageService;
import org.dromara.system.api.domain.PushPayloadDTO;
import org.dromara.system.api.model.LoginUser;
import org.dromara.system.domain.SysFormLock;
import org.dromara.system.domain.bo.SysFormLockAcquireBo;
import org.dromara.system.domain.bo.SysFormLockBo;
import org.dromara.system.domain.bo.SysFormLockHeartbeatBo;
import org.dromara.system.domain.bo.SysFormLockKickBo;
import org.dromara.system.domain.bo.SysFormLockReleaseBo;
import org.dromara.system.domain.vo.SysFormLockAcquireVo;
import org.dromara.system.domain.vo.SysFormLockVo;
import org.dromara.system.mapper.SysFormLockMapper;
import org.dromara.system.service.ISysFormLockService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 表单编辑锁服务实现。
 *
 * @author Codex
 */
@RequiredArgsConstructor
@Service
public class SysFormLockServiceImpl implements ISysFormLockService {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final long LOCK_TTL_SECONDS = 120L;
    private static final String FORM_LOCK_KICKED_ACTION = "FORM_LOCK_KICKED";
    private static final String KICK_MESSAGE = "管理员已结束你对该数据的编辑";
    private static final String DEFAULT_KICK_REASON = "管理员强制释放编辑锁";

    private final SysFormLockMapper formLockMapper;
    private final MessageService messageService;

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResult<SysFormLockVo> queryPageList(SysFormLockBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<SysFormLock> lqw = buildQueryWrapper(bo);
        Page<SysFormLockVo> result = formLockMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(result.getRecords(), result.getTotal());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SysFormLockVo queryById(Long lockId) {
        return formLockMapper.selectVoById(lockId);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public SysFormLockAcquireVo acquire(SysFormLockAcquireBo bo) {
        String lockKey = buildLockKey(bo.getBizType(), bo.getBizId());
        LockOwner owner = currentOwner();
        LocalDateTime now = LocalDateTime.now();
        SysFormLock current = formLockMapper.selectByLockKey(lockKey);
        if (current == null) {
            return createLock(bo, lockKey, now, owner);
        }
        if (!isExpired(current, now)) {
            if (isOwnedBy(current, owner)) {
                return refreshOwnedHeartbeat(lockKey, owner, now, current);
            }
            return buildAcquireVo(false, lockKey, current);
        }
        formLockMapper.deleteExpiredByLockKey(lockKey, now);
        SysFormLock retried = formLockMapper.selectByLockKey(lockKey);
        if (retried == null) {
            return createLock(bo, lockKey, now, owner);
        }
        if (!isExpired(retried, now) && isOwnedBy(retried, owner)) {
            return refreshOwnedHeartbeat(lockKey, owner, now, retried);
        }
        return buildAcquireVo(false, lockKey, retried);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void heartbeat(SysFormLockHeartbeatBo bo) {
        String lockKey = buildLockKey(bo.getBizType(), bo.getBizId());
        LockOwner owner = currentOwner();
        LocalDateTime now = LocalDateTime.now();
        int updated = formLockMapper.updateOwnedHeartbeat(lockKey, owner.userId(), owner.token(),
            now, now.plusSeconds(LOCK_TTL_SECONDS), now);
        if (updated <= 0) {
            throw new ServiceException("编辑锁已失效，请重新进入编辑");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void release(SysFormLockReleaseBo bo) {
        String lockKey = buildLockKey(bo.getBizType(), bo.getBizId());
        LockOwner owner = currentOwner();
        formLockMapper.deleteOwned(lockKey, owner.userId(), owner.token());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public boolean checkOwned(SysFormLockHeartbeatBo bo) {
        String lockKey = buildLockKey(bo.getBizType(), bo.getBizId());
        LockOwner owner = currentOwner();
        SysFormLock current = formLockMapper.selectByLockKey(lockKey);
        return current != null
            && !isExpired(current, LocalDateTime.now())
            && isOwnedBy(current, owner);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void checkOwned(String bizType, String bizId) {
        SysFormLockHeartbeatBo bo = new SysFormLockHeartbeatBo();
        bo.setBizType(bizType);
        bo.setBizId(bizId);
        if (!checkOwned(bo)) {
            throw new ServiceException("编辑锁已失效，请重新进入编辑");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void kick(Long lockId, SysFormLockKickBo bo) {
        if (lockId == null) {
            throw new ServiceException("锁ID不能为空");
        }
        SysFormLock lock = formLockMapper.selectById(lockId);
        if (lock == null) {
            throw new ServiceException("编辑锁不存在或已释放");
        }
        if (formLockMapper.deleteById(lockId) <= 0) {
            throw new ServiceException("编辑锁不存在或已释放");
        }
        String reason = bo == null ? null : bo.getReason();
        PushPayloadDTO payload = PushPayloadDTO.of(
            PushTypeEnum.MESSAGE,
            PushSourceEnum.BACKEND,
            KICK_MESSAGE,
            Map.of(
                "action", FORM_LOCK_KICKED_ACTION,
                "lockKey", lock.getLockKey(),
                "bizType", lock.getBizType(),
                "bizId", lock.getBizId(),
                "reason", StringUtils.defaultIfBlank(reason, DEFAULT_KICK_REASON)
            )
        );
        messageService.publishMessage(List.of(lock.getOwnerUserId()), payload);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int cleanExpiredLocks() {
        return formLockMapper.deleteExpired(LocalDateTime.now());
    }

    /**
     * 构造表单编辑锁查询条件。
     *
     * @param bo 查询条件
     * @return 查询包装器
     */
    private LambdaQueryWrapper<SysFormLock> buildQueryWrapper(SysFormLockBo bo) {
        SysFormLockBo query = bo == null ? new SysFormLockBo() : bo;
        return QueryBuilder.lambda(SysFormLock.class)
            .eqIfPresent(SysFormLock::getLockId, query.getLockId())
            .eqIfText(SysFormLock::getLockKey, query.getLockKey())
            .eqIfText(SysFormLock::getBizType, query.getBizType())
            .eqIfText(SysFormLock::getBizId, query.getBizId())
            .likeIfText(SysFormLock::getBizName, query.getBizName())
            .eqIfPresent(SysFormLock::getOwnerUserId, query.getOwnerUserId())
            .likeIfText(SysFormLock::getOwnerUserName, query.getOwnerUserName())
            .likeIfText(SysFormLock::getOwnerNickName, query.getOwnerNickName())
            .eqIfText(SysFormLock::getStatus, query.getStatus())
            .orderByDesc(SysFormLock::getLockedTime)
            .build();
    }

    /**
     * 创建新的锁记录。
     *
     * @param bo      申请参数
     * @param lockKey 锁键
     * @param now     当前时间
     * @return 申请结果
     */
    private SysFormLockAcquireVo createLock(SysFormLockAcquireBo bo, String lockKey, LocalDateTime now, LockOwner owner) {
        SysFormLock entity = new SysFormLock();
        entity.setLockKey(lockKey);
        entity.setBizType(bo.getBizType());
        entity.setBizId(bo.getBizId());
        entity.setBizName(bo.getBizName());
        entity.setOwnerUserId(owner.userId());
        entity.setOwnerUserName(owner.userName());
        entity.setOwnerNickName(owner.nickName());
        entity.setOwnerDeptId(owner.deptId());
        entity.setOwnerDeptName(owner.deptName());
        entity.setOwnerToken(owner.token());
        entity.setClientKey(owner.clientKey());
        entity.setIpaddr(bo.getIpaddr());
        entity.setBrowser(bo.getBrowser());
        entity.setOs(bo.getOs());
        entity.setLockedTime(now);
        entity.setLastHeartbeatTime(now);
        entity.setExpireTime(now.plusSeconds(LOCK_TTL_SECONDS));
        entity.setStatus(STATUS_ACTIVE);
        try {
            formLockMapper.insert(entity);
        } catch (DuplicateKeyException e) {
            return handleConcurrentAcquire(lockKey, now, owner, e);
        }
        return buildAcquireVo(true, lockKey, entity);
    }

    /**
     * 并发创建同一锁时，唯一键冲突应转换为业务上的锁占用结果。
     *
     * @param lockKey 锁键
     * @param now     当前时间
     * @param owner   当前用户上下文
     * @param cause   重复键异常
     * @return 申请结果
     */
    private SysFormLockAcquireVo handleConcurrentAcquire(String lockKey, LocalDateTime now, LockOwner owner,
                                                         DuplicateKeyException cause) {
        SysFormLock current = formLockMapper.selectByLockKey(lockKey);
        if (current == null) {
            throw cause;
        }
        if (!isExpired(current, now) && isOwnedBy(current, owner)) {
            return refreshOwnedHeartbeat(lockKey, owner, now, current);
        }
        return buildAcquireVo(false, lockKey, current);
    }

    /**
     * 刷新本人持有锁的心跳信息。
     *
     * @param lockKey     锁键
     * @param ownerUserId 持锁用户ID
     * @param ownerToken  持锁令牌
     * @param now         当前时间
     * @param current     当前锁记录
     * @return 刷新后的申请结果
     */
    private SysFormLockAcquireVo refreshOwnedHeartbeat(String lockKey, LockOwner owner, LocalDateTime now,
                                                       SysFormLock current) {
        LocalDateTime refreshedExpireTime = now.plusSeconds(LOCK_TTL_SECONDS);
        int updated = formLockMapper.updateOwnedHeartbeat(lockKey, owner.userId(), owner.token(),
            now, refreshedExpireTime, now);
        if (updated <= 0) {
            throw new ServiceException("编辑锁已失效，请重新进入编辑");
        }
        current.setLastHeartbeatTime(now);
        current.setExpireTime(refreshedExpireTime);
        return buildAcquireVo(true, lockKey, current);
    }

    /**
     * 组装申请结果。
     *
     * @param locked  是否获取成功
     * @param lockKey 锁键
     * @param lock    锁记录
     * @return 申请结果
     */
    private SysFormLockAcquireVo buildAcquireVo(boolean locked, String lockKey, SysFormLock lock) {
        SysFormLockAcquireVo vo = new SysFormLockAcquireVo();
        vo.setLocked(locked);
        vo.setLockKey(lockKey);
        if (lock != null) {
            vo.setOwnerUserId(lock.getOwnerUserId());
            vo.setOwnerUserName(lock.getOwnerUserName());
            vo.setOwnerNickName(lock.getOwnerNickName());
            vo.setBizName(lock.getBizName());
            vo.setExpireTime(lock.getExpireTime());
        }
        return vo;
    }

    /**
     * 判断锁是否已过期。
     *
     * @param lock 锁记录
     * @param now  当前时间
     * @return 是否过期
     */
    private boolean isExpired(SysFormLock lock, LocalDateTime now) {
        return lock.getExpireTime() == null || lock.getExpireTime().isBefore(now);
    }

    /**
     * 判断是否为同一持锁人。
     *
     * @param lock         锁记录
     * @param owner        当前用户上下文
     * @return 是否同一持锁人
     */
    private boolean isOwnedBy(SysFormLock lock, LockOwner owner) {
        return lock != null
            && owner.userId() != null
            && owner.userId().equals(lock.getOwnerUserId())
            && StringUtils.equals(owner.token(), lock.getOwnerToken());
    }

    /**
     * 构建锁键。
     *
     * @param bizType 业务类型
     * @param bizId   业务ID
     * @return 锁键
     */
    private String buildLockKey(String bizType, String bizId) {
        if (StringUtils.isBlank(bizType) || StringUtils.isBlank(bizId)) {
            throw new ServiceException("业务类型和业务ID不能为空");
        }
        return bizType + ":" + bizId;
    }

    /**
     * 获取当前登录用户作为唯一可信持锁上下文。
     *
     * @return 持锁用户上下文
     */
    private LockOwner currentOwner() {
        Long userId = LoginHelper.getUserId();
        String token = StpUtil.getTokenValue();
        if (userId == null || StringUtils.isBlank(token)) {
            throw new ServiceException("登录状态已失效，请重新登录");
        }
        LoginUser loginUser = LoginHelper.getLoginUser();
        return new LockOwner(
            userId,
            LoginHelper.getUsername(),
            loginUser == null ? null : loginUser.getNickname(),
            LoginHelper.getDeptId(),
            LoginHelper.getDeptName(),
            token,
            loginUser == null ? null : loginUser.getClientKey()
        );
    }

    /**
     * 当前请求持锁人上下文。
     */
    private record LockOwner(Long userId, String userName, String nickName, Long deptId, String deptName,
                             String token, String clientKey) {
    }
}
