package org.dromara.system.service;

import cn.dev33.satoken.stp.StpUtil;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.enums.PushSourceEnum;
import org.dromara.common.core.enums.PushTypeEnum;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.api.MessageService;
import org.dromara.system.api.domain.PushPayloadDTO;
import org.dromara.system.domain.SysFormLock;
import org.dromara.system.domain.bo.SysFormLockAcquireBo;
import org.dromara.system.domain.bo.SysFormLockHeartbeatBo;
import org.dromara.system.domain.bo.SysFormLockKickBo;
import org.dromara.system.domain.bo.SysFormLockReleaseBo;
import org.dromara.system.domain.vo.SysFormLockAcquireVo;
import org.dromara.system.mapper.SysFormLockMapper;
import org.dromara.system.service.impl.SysFormLockServiceImpl;
import org.dromara.system.api.model.LoginUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("local")
@Tag("dev")
class SysFormLockServiceImplTest {

    private SysFormLockMapper mapper;
    private MessageService messageService;
    private SysFormLockServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(SysFormLockMapper.class, RETURNS_DEEP_STUBS);
        messageService = mock(MessageService.class);
        service = new SysFormLockServiceImpl(mapper, messageService);
    }

    @Test
    void acquireCreatesLockWithCurrentLoginContextWhenFree() {
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(null);
        when(mapper.insert(org.mockito.ArgumentMatchers.<SysFormLock>any())).thenReturn(1);

        SysFormLockAcquireVo result;
        try (var loginHelper = mockStatic(LoginHelper.class);
             var stpUtil = mockStatic(StpUtil.class)) {
            mockCurrentLogin(loginHelper, stpUtil, 1L, "token-1");

            result = service.acquire(acquireBo("gis:enterprise", "1001", "测试企业"));
        }

        assertThat(result.getLocked()).isTrue();
        assertThat(result.getLockKey()).isEqualTo("gis:enterprise:1001");
        ArgumentCaptor<SysFormLock> captor = ArgumentCaptor.forClass(SysFormLock.class);
        verify(mapper).insert(captor.capture());
        assertThat(captor.getValue().getOwnerUserId()).isEqualTo(1L);
        assertThat(captor.getValue().getOwnerUserName()).isEqualTo("user1");
        assertThat(captor.getValue().getOwnerNickName()).isEqualTo("用户1");
        assertThat(captor.getValue().getOwnerDeptId()).isEqualTo(100L);
        assertThat(captor.getValue().getOwnerDeptName()).isEqualTo("研发一部");
        assertThat(captor.getValue().getClientKey()).isEqualTo("client-1");
        assertThat(captor.getValue().getIpaddr()).isEqualTo("127.0.0.1");
        assertThat(captor.getValue().getBrowser()).isEqualTo("Chrome");
        assertThat(captor.getValue().getOs()).isEqualTo("macOS");
        assertThat(captor.getValue().getExpireTime()).isAfter(captor.getValue().getLockedTime());
    }

    @Test
    void acquireRejectsOtherOwnerWhenNotExpired() {
        SysFormLock lock = activeLock(2L, "other-token", LocalDateTime.now().plusMinutes(1));
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(lock);

        SysFormLockAcquireVo result;
        try (var loginHelper = mockStatic(LoginHelper.class);
             var stpUtil = mockStatic(StpUtil.class)) {
            mockCurrentLogin(loginHelper, stpUtil, 1L, "token-1");

            result = service.acquire(acquireBo("gis:enterprise", "1001", "测试企业"));
        }

        assertThat(result.getLocked()).isFalse();
        assertThat(result.getOwnerNickName()).isEqualTo("用户2");
        verify(mapper, never()).insert(org.mockito.ArgumentMatchers.<SysFormLock>any());
    }

    @Test
    void acquireRefreshesSameUserSameToken() {
        LocalDateTime originalExpireTime = LocalDateTime.now().plusSeconds(30);
        SysFormLock lock = activeLock(1L, "token-1", originalExpireTime);
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(lock);
        when(mapper.updateOwnedHeartbeat(eq("gis:enterprise:1001"), eq(1L), eq("token-1"), any(), any(), any())).thenReturn(1);

        SysFormLockAcquireVo result;
        try (var loginHelper = mockStatic(LoginHelper.class);
             var stpUtil = mockStatic(StpUtil.class)) {
            mockCurrentLogin(loginHelper, stpUtil, 1L, "token-1");

            result = service.acquire(acquireBo("gis:enterprise", "1001", "测试企业"));
        }

        assertThat(result.getLocked()).isTrue();
        assertThat(result.getExpireTime()).isAfter(originalExpireTime);
        verify(mapper).updateOwnedHeartbeat(eq("gis:enterprise:1001"), eq(1L), eq("token-1"), any(), any(), any());
    }

    @Test
    void acquireDeletesExpiredLockAndRetriesInsert() {
        SysFormLock expired = activeLock(2L, "other-token", LocalDateTime.now().minusSeconds(1));
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(expired).thenReturn(null);
        when(mapper.deleteExpiredByLockKey(eq("gis:enterprise:1001"), any())).thenReturn(1);
        when(mapper.insert(org.mockito.ArgumentMatchers.<SysFormLock>any())).thenReturn(1);

        SysFormLockAcquireVo result;
        try (var loginHelper = mockStatic(LoginHelper.class);
             var stpUtil = mockStatic(StpUtil.class)) {
            mockCurrentLogin(loginHelper, stpUtil, 1L, "token-1");

            result = service.acquire(acquireBo("gis:enterprise", "1001", "测试企业"));
        }

        assertThat(result.getLocked()).isTrue();
        verify(mapper).deleteExpiredByLockKey(eq("gis:enterprise:1001"), any());
    }

    @Test
    void acquireIgnoresSpoofedOwnerFieldsFromClient() {
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(null);
        when(mapper.insert(org.mockito.ArgumentMatchers.<SysFormLock>any())).thenReturn(1);
        SysFormLockAcquireBo bo = acquireBo("gis:enterprise", "1001", "测试企业");

        try (var loginHelper = mockStatic(LoginHelper.class);
             var stpUtil = mockStatic(StpUtil.class)) {
            mockCurrentLogin(loginHelper, stpUtil, 1L, "token-1");

            service.acquire(bo);
        }

        ArgumentCaptor<SysFormLock> captor = ArgumentCaptor.forClass(SysFormLock.class);
        verify(mapper).insert(captor.capture());
        assertThat(captor.getValue().getOwnerUserId()).isEqualTo(1L);
        assertThat(captor.getValue().getOwnerUserName()).isEqualTo("user1");
        assertThat(captor.getValue().getOwnerNickName()).isEqualTo("用户1");
        assertThat(captor.getValue().getOwnerToken()).isEqualTo("token-1");
        assertThat(captor.getValue().getClientKey()).isEqualTo("client-1");
    }

    @Test
    void acquireReturnsCurrentOwnerWhenConcurrentInsertHitsUniqueKey() {
        SysFormLock otherLock = activeLock(2L, "other-token", LocalDateTime.now().plusMinutes(1));
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(null).thenReturn(otherLock);
        when(mapper.insert(org.mockito.ArgumentMatchers.<SysFormLock>any()))
            .thenThrow(new DuplicateKeyException("Duplicate entry"));

        SysFormLockAcquireVo result;
        try (var loginHelper = mockStatic(LoginHelper.class);
             var stpUtil = mockStatic(StpUtil.class)) {
            mockCurrentLogin(loginHelper, stpUtil, 1L, "token-1");

            result = service.acquire(acquireBo("gis:enterprise", "1001", "测试企业"));
        }

        assertThat(result.getLocked()).isFalse();
        assertThat(result.getOwnerUserId()).isEqualTo(2L);
        assertThat(result.getOwnerNickName()).isEqualTo("用户2");
    }

    @Test
    void heartbeatRequiresActiveOwnedLock() {
        when(mapper.updateOwnedHeartbeat(eq("gis:enterprise:1001"), eq(1L), eq("token-1"), any(), any(), any())).thenReturn(0);

        try (var loginHelper = mockStatic(LoginHelper.class);
             var stpUtil = mockStatic(StpUtil.class)) {
            mockCurrentLogin(loginHelper, stpUtil, 1L, "token-1");

            assertThatThrownBy(() -> service.heartbeat(heartbeatBo()))
                .isInstanceOf(ServiceException.class)
                .hasMessageContaining("编辑锁已失效");
        }
    }

    @Test
    void releaseDeletesOnlyOwnedLock() {
        when(mapper.deleteOwned(eq("gis:enterprise:1001"), eq(1L), eq("token-1"))).thenReturn(1);

        try (var loginHelper = mockStatic(LoginHelper.class);
             var stpUtil = mockStatic(StpUtil.class)) {
            mockCurrentLogin(loginHelper, stpUtil, 1L, "token-1");

            service.release(releaseBo());
        }

        verify(mapper).deleteOwned("gis:enterprise:1001", 1L, "token-1");
    }

    @Test
    void checkOwnedByBizTypeAndBizIdUsesCurrentLoginContext() {
        SysFormLock lock = activeLock(1L, "token-1", LocalDateTime.now().plusMinutes(1));
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(lock);

        try (var loginHelper = mockStatic(LoginHelper.class);
             var stpUtil = mockStatic(StpUtil.class)) {
            loginHelper.when(LoginHelper::getUserId).thenReturn(1L);
            stpUtil.when(StpUtil::getTokenValue).thenReturn("token-1");

            service.checkOwned("gis:enterprise", "1001");
        }
    }

    @Test
    void checkOwnedByBizTypeAndBizIdRejectsMissingOwnership() {
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(null);

        try (var loginHelper = mockStatic(LoginHelper.class);
             var stpUtil = mockStatic(StpUtil.class)) {
            loginHelper.when(LoginHelper::getUserId).thenReturn(1L);
            stpUtil.when(StpUtil::getTokenValue).thenReturn("token-1");

            assertThatThrownBy(() -> service.checkOwned("gis:enterprise", "1001"))
                .isInstanceOf(ServiceException.class)
                .hasMessageContaining("编辑锁已失效");
        }
    }

    @Test
    void kickDeletesLockAndPublishesKickedPayload() {
        SysFormLock lock = activeLock(2L, "token-2", LocalDateTime.now().plusMinutes(1));
        when(mapper.selectById(10L)).thenReturn(lock);
        when(mapper.deleteById(10L)).thenReturn(1);

        service.kick(10L, new SysFormLockKickBo());

        ArgumentCaptor<PushPayloadDTO> captor = ArgumentCaptor.forClass(PushPayloadDTO.class);
        verify(messageService).publishMessage(eq(java.util.List.of(2L)), captor.capture());
        PushPayloadDTO payload = captor.getValue();
        assertThat(payload.getType()).isEqualTo(PushTypeEnum.MESSAGE.getType());
        assertThat(payload.getSource()).isEqualTo(PushSourceEnum.BACKEND.getSource());
        assertThat(payload.getMessage()).isEqualTo("管理员已结束你对该数据的编辑");
        assertThat(payload.getData()).isInstanceOfSatisfying(java.util.Map.class, data -> assertThat(data)
            .containsEntry("action", "FORM_LOCK_KICKED")
            .containsEntry("lockKey", "gis:enterprise:1001")
            .containsEntry("bizType", "gis:enterprise")
            .containsEntry("bizId", "1001")
            .containsEntry("reason", "管理员强制释放编辑锁"));
    }

    @Test
    void cleanExpiredLocksDeletesExpiredOnly() {
        when(mapper.deleteExpired(any())).thenReturn(3);

        assertThat(service.cleanExpiredLocks()).isEqualTo(3);
    }

    private SysFormLockAcquireBo acquireBo(String bizType, String bizId, String bizName) {
        SysFormLockAcquireBo bo = new SysFormLockAcquireBo();
        bo.setBizType(bizType);
        bo.setBizId(bizId);
        bo.setBizName(bizName);
        bo.setIpaddr("127.0.0.1");
        bo.setBrowser("Chrome");
        bo.setOs("macOS");
        return bo;
    }

    private SysFormLockHeartbeatBo heartbeatBo() {
        SysFormLockHeartbeatBo bo = new SysFormLockHeartbeatBo();
        bo.setBizType("gis:enterprise");
        bo.setBizId("1001");
        return bo;
    }

    private void mockCurrentLogin(org.mockito.MockedStatic<LoginHelper> loginHelper,
                                  org.mockito.MockedStatic<StpUtil> stpUtil,
                                  Long userId,
                                  String token) {
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(userId);
        loginUser.setUsername("user" + userId);
        loginUser.setNickname("用户" + userId);
        loginUser.setDeptId(100L);
        loginUser.setDeptName("研发一部");
        loginUser.setClientKey("client-1");
        loginHelper.when(LoginHelper::getLoginUser).thenReturn(loginUser);
        loginHelper.when(LoginHelper::getUserId).thenReturn(userId);
        loginHelper.when(LoginHelper::getUsername).thenReturn("user" + userId);
        loginHelper.when(LoginHelper::getDeptId).thenReturn(100L);
        loginHelper.when(LoginHelper::getDeptName).thenReturn("研发一部");
        stpUtil.when(StpUtil::getTokenValue).thenReturn(token);
    }

    private SysFormLockReleaseBo releaseBo() {
        SysFormLockReleaseBo bo = new SysFormLockReleaseBo();
        bo.setBizType("gis:enterprise");
        bo.setBizId("1001");
        return bo;
    }

    private SysFormLock activeLock(Long userId, String token, LocalDateTime expireTime) {
        SysFormLock lock = new SysFormLock();
        lock.setLockId(10L);
        lock.setLockKey("gis:enterprise:1001");
        lock.setBizType("gis:enterprise");
        lock.setBizId("1001");
        lock.setOwnerUserId(userId);
        lock.setOwnerUserName("user" + userId);
        lock.setOwnerNickName("用户" + userId);
        lock.setOwnerToken(token);
        lock.setLockedTime(LocalDateTime.now().minusMinutes(1));
        lock.setLastHeartbeatTime(LocalDateTime.now().minusSeconds(30));
        lock.setExpireTime(expireTime);
        lock.setStatus("ACTIVE");
        return lock;
    }
}
