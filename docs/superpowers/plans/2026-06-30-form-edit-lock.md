# Form Edit Lock Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a database-backed global edit-lock system with monitoring, expired-lock cleanup, admin kick-out, SSE notification, and initial GIS form integration.

**Architecture:** Add `sys_form_lock` as the single source of truth for active edit locks in `ruoyi-system`. Backend exposes lock lifecycle and admin APIs; frontend uses one shared `useFormEditLock` composable and reuses existing SSE notification flow to close kicked edit forms. GIS edit modals are the first consumers.

**Tech Stack:** Java 25, Spring Boot, MyBatis-Plus, Sa-Token, Lock4j, SnailJob, existing `MessageService` SSE push, Vue 3, TypeScript, Pinia, VXE Grid, antdv-next, Vitest.

## Global Constraints

- Use a database lock table, not Redis, as requested.
- Prevent deadlocks with lazy cleanup on acquire, periodic SnailJob cleanup, and manual admin cleanup.
- Admin can monitor current locks, view details, force-kick a lock owner, and kicked users must be notified and their edit form closed.
- Reuse existing `ruoyi-common-push`, `MessageService`, and frontend SSE listener; do not add a new realtime dependency.
- First frontend business integration is GIS edit modals only; do not retrofit every system form in this change.
- Preserve unrelated staged files under `.codex/skills/mars3d`; do not include them in commits for this feature.
- Follow backend module conventions from `ruoyi-modules/ruoyi-system` and frontend conventions from `../nanda-gis-web`.

---

## File Structure

Backend files to create:

- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysFormLock.java`：编辑锁实体。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockBo.java`：查询和管理请求 BO。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockAcquireBo.java`：获取锁请求。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockHeartbeatBo.java`：心跳请求。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockReleaseBo.java`：释放请求。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockKickBo.java`：管理员踢出请求。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/vo/SysFormLockVo.java`：管理列表和详情 VO。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/vo/SysFormLockAcquireVo.java`：获取锁结果 VO。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/mapper/SysFormLockMapper.java`：Mapper。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysFormLockService.java`：Service 接口。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysFormLockServiceImpl.java`：锁生命周期实现。
- `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/controller/system/SysFormLockController.java`：普通锁和管理接口。
- `ruoyi-modules/ruoyi-job/src/main/java/org/dromara/job/snailjob/FormLockCleanJob.java`：SnailJob 清理执行器。
- `ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysFormLockServiceImplTest.java`：后端核心单元测试。
- `ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/SysFormLockPolicyTest.java`：Controller 注解和权限策略测试。

Backend files to modify:

- `script/sql/ry_vue.sql`：新增 `sys_form_lock` 表和菜单权限 SQL。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/*.java`：首批 GIS 编辑接口保存前校验锁归属。

Frontend files to create:

- `../nanda-gis-web/src/api/system/form-lock/index.ts`：锁 API。
- `../nanda-gis-web/src/api/system/form-lock/model.d.ts`：锁类型。
- `../nanda-gis-web/src/utils/mitt/form-lock.ts`：SSE 指令事件总线。
- `../nanda-gis-web/src/views/gisControl/_shared/form-edit-lock.ts`：GIS 表单锁 composable。
- `../nanda-gis-web/src/views/monitor/form-lock/index.vue`：管理列表。
- `../nanda-gis-web/src/views/monitor/form-lock/form-lock-search.vue`：查询表单。
- `../nanda-gis-web/src/views/monitor/form-lock/form-lock-detail-drawer.vue`：详情抽屉。
- `../nanda-gis-web/src/views/monitor/form-lock/data.tsx`：表格列。
- `../nanda-gis-web/src/views/monitor/form-lock/__tests__/form-lock-page.test.ts`：管理页策略测试。
- `../nanda-gis-web/src/views/gisControl/_shared/__tests__/form-edit-lock.test.ts`：composable 测试。

Frontend files to modify:

- `../nanda-gis-web/src/stores/notify.ts`：分发原始 SSE payload。
- `../nanda-gis-web/src/api/common.d.ts`：扩展 SSE message type data。
- `../nanda-gis-web/src/views/gisControl/*/*-modal.vue`：首批 GIS 编辑弹窗接入锁。

## Shared Interfaces

Backend service signatures:

```java
PageResult<SysFormLockVo> queryPageList(SysFormLockBo bo, PageQuery pageQuery);
SysFormLockVo queryById(Long lockId);
SysFormLockAcquireVo acquire(SysFormLockAcquireBo bo);
void heartbeat(SysFormLockHeartbeatBo bo);
void release(SysFormLockReleaseBo bo);
void checkOwned(String bizType, String bizId);
void kick(Long lockId, SysFormLockKickBo bo);
int cleanExpiredLocks();
```

Frontend composable signature:

```ts
export interface UseFormEditLockOptions {
  bizType: string;
  getBizId: () => number | string | undefined;
  getBizName?: () => string | undefined | Promise<string | undefined>;
  onKicked?: (message: string) => void;
  onInvalid?: (message: string) => void;
}

export function useFormEditLock(options: UseFormEditLockOptions): {
  acquire: () => Promise<boolean>;
  release: () => Promise<void>;
  stopHeartbeat: () => void;
  isLocked: Ref<boolean>;
};
```

### Task 1: Backend Lock Domain And Core Service

**Files:**
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysFormLock.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockBo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockAcquireBo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockHeartbeatBo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockReleaseBo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/vo/SysFormLockVo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/vo/SysFormLockAcquireVo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/mapper/SysFormLockMapper.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysFormLockService.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysFormLockServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysFormLockServiceImplTest.java`

**Interfaces:**
- Produces: `ISysFormLockService.acquire`, `heartbeat`, `release`, `checkOwned`, `cleanExpiredLocks` for later controller, GIS, and job tasks.

- [ ] **Step 1: Write failing unit tests for acquire, conflict, reentrant acquire, heartbeat, release, and cleanup**

Create `ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysFormLockServiceImplTest.java`:

```java
package org.dromara.system.service;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.system.domain.SysFormLock;
import org.dromara.system.domain.bo.SysFormLockAcquireBo;
import org.dromara.system.domain.bo.SysFormLockHeartbeatBo;
import org.dromara.system.domain.bo.SysFormLockReleaseBo;
import org.dromara.system.domain.vo.SysFormLockAcquireVo;
import org.dromara.system.mapper.SysFormLockMapper;
import org.dromara.system.service.impl.SysFormLockServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class SysFormLockServiceImplTest {

    private SysFormLockMapper mapper;
    private SysFormLockServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(SysFormLockMapper.class, RETURNS_DEEP_STUBS);
        service = new SysFormLockServiceImpl(mapper);
    }

    @Test
    void acquireCreatesLockWhenFree() {
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(null);
        when(mapper.insert(any(SysFormLock.class))).thenReturn(1);

        SysFormLockAcquireVo result = service.acquire(acquireBo("gis:enterprise", "1001", "测试企业"));

        assertThat(result.getLocked()).isTrue();
        assertThat(result.getLockKey()).isEqualTo("gis:enterprise:1001");
        ArgumentCaptor<SysFormLock> captor = ArgumentCaptor.forClass(SysFormLock.class);
        verify(mapper).insert(captor.capture());
        assertThat(captor.getValue().getExpireTime()).isAfter(captor.getValue().getLockedTime());
    }

    @Test
    void acquireRejectsOtherOwnerWhenNotExpired() {
        SysFormLock lock = activeLock(2L, "other-token", LocalDateTime.now().plusMinutes(1));
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(lock);

        SysFormLockAcquireVo result = service.acquire(acquireBo("gis:enterprise", "1001", "测试企业"));

        assertThat(result.getLocked()).isFalse();
        assertThat(result.getOwnerNickName()).isEqualTo("用户2");
        verify(mapper, never()).insert(any());
    }

    @Test
    void acquireRefreshesSameUserSameToken() {
        SysFormLock lock = activeLock(1L, "token-1", LocalDateTime.now().plusMinutes(1));
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(lock);
        when(mapper.updateOwnedHeartbeat(eq("gis:enterprise:1001"), eq(1L), eq("token-1"), any(), any())).thenReturn(1);

        SysFormLockAcquireVo result = service.acquire(acquireBo("gis:enterprise", "1001", "测试企业"));

        assertThat(result.getLocked()).isTrue();
        verify(mapper).updateOwnedHeartbeat(eq("gis:enterprise:1001"), eq(1L), eq("token-1"), any(), any());
    }

    @Test
    void acquireDeletesExpiredLockAndRetriesInsert() {
        SysFormLock expired = activeLock(2L, "other-token", LocalDateTime.now().minusSeconds(1));
        when(mapper.selectByLockKey("gis:enterprise:1001")).thenReturn(expired, null);
        when(mapper.deleteExpiredByLockKey(eq("gis:enterprise:1001"), any())).thenReturn(1);
        when(mapper.insert(any(SysFormLock.class))).thenReturn(1);

        SysFormLockAcquireVo result = service.acquire(acquireBo("gis:enterprise", "1001", "测试企业"));

        assertThat(result.getLocked()).isTrue();
        verify(mapper).deleteExpiredByLockKey(eq("gis:enterprise:1001"), any());
    }

    @Test
    void heartbeatRequiresOwner() {
        when(mapper.updateOwnedHeartbeat(eq("gis:enterprise:1001"), eq(1L), eq("token-1"), any(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.heartbeat(heartbeatBo()))
            .isInstanceOf(ServiceException.class)
            .hasMessageContaining("编辑锁已失效");
    }

    @Test
    void releaseDeletesOnlyOwnedLock() {
        when(mapper.deleteOwned(eq("gis:enterprise:1001"), eq(1L), eq("token-1"))).thenReturn(1);

        service.release(releaseBo());

        verify(mapper).deleteOwned("gis:enterprise:1001", 1L, "token-1");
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
        bo.setOwnerUserId(1L);
        bo.setOwnerUserName("admin");
        bo.setOwnerNickName("管理员");
        bo.setOwnerToken("token-1");
        return bo;
    }

    private SysFormLockHeartbeatBo heartbeatBo() {
        SysFormLockHeartbeatBo bo = new SysFormLockHeartbeatBo();
        bo.setBizType("gis:enterprise");
        bo.setBizId("1001");
        bo.setOwnerUserId(1L);
        bo.setOwnerToken("token-1");
        return bo;
    }

    private SysFormLockReleaseBo releaseBo() {
        SysFormLockReleaseBo bo = new SysFormLockReleaseBo();
        bo.setBizType("gis:enterprise");
        bo.setBizId("1001");
        bo.setOwnerUserId(1L);
        bo.setOwnerToken("token-1");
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
```

- [ ] **Step 2: Run tests to verify they fail**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysFormLockServiceImplTest test
```

Expected: FAIL with missing `SysFormLock*` classes and mapper methods.

- [ ] **Step 3: Create domain, BO, VO, mapper, and service implementation**

Create the backend classes. Critical mapper custom methods must be declared exactly:

```java
public interface SysFormLockMapper extends BaseMapperPlus<SysFormLock, SysFormLockVo> {
    default SysFormLock selectByLockKey(String lockKey) {
        return selectOne(Wrappers.lambdaQuery(SysFormLock.class).eq(SysFormLock::getLockKey, lockKey));
    }

    default int updateOwnedHeartbeat(String lockKey, Long ownerUserId, String ownerToken,
                                     LocalDateTime heartbeatTime, LocalDateTime expireTime) {
        return update(null, Wrappers.lambdaUpdate(SysFormLock.class)
            .eq(SysFormLock::getLockKey, lockKey)
            .eq(SysFormLock::getOwnerUserId, ownerUserId)
            .eq(SysFormLock::getOwnerToken, ownerToken)
            .set(SysFormLock::getLastHeartbeatTime, heartbeatTime)
            .set(SysFormLock::getExpireTime, expireTime));
    }

    default int deleteOwned(String lockKey, Long ownerUserId, String ownerToken) {
        return delete(Wrappers.lambdaQuery(SysFormLock.class)
            .eq(SysFormLock::getLockKey, lockKey)
            .eq(SysFormLock::getOwnerUserId, ownerUserId)
            .eq(SysFormLock::getOwnerToken, ownerToken));
    }

    default int deleteExpiredByLockKey(String lockKey, LocalDateTime now) {
        return delete(Wrappers.lambdaQuery(SysFormLock.class)
            .eq(SysFormLock::getLockKey, lockKey)
            .lt(SysFormLock::getExpireTime, now));
    }

    default int deleteExpired(LocalDateTime now) {
        return delete(Wrappers.lambdaQuery(SysFormLock.class).lt(SysFormLock::getExpireTime, now));
    }
}
```

Implement `SysFormLockServiceImpl` with constants:

```java
private static final String STATUS_ACTIVE = "ACTIVE";
private static final long LOCK_TTL_SECONDS = 120L;
```

The service must build lock keys as:

```java
private String buildLockKey(String bizType, String bizId) {
    if (StringUtils.isBlank(bizType) || StringUtils.isBlank(bizId)) {
        throw new ServiceException("业务类型和业务ID不能为空");
    }
    return bizType + ":" + bizId;
}
```

- [ ] **Step 4: Run backend unit tests**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysFormLockServiceImplTest test
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/SysFormLock.java \
  ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLock*.java \
  ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/vo/SysFormLock*.java \
  ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/mapper/SysFormLockMapper.java \
  ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/ISysFormLockService.java \
  ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysFormLockServiceImpl.java \
  ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysFormLockServiceImplTest.java
git commit -m "feat: add form edit lock service"
```

### Task 2: Backend Controller, SQL, Permissions, And Policy Tests

**Files:**
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockKickBo.java`
- Create: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/controller/system/SysFormLockController.java`
- Create: `ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/SysFormLockPolicyTest.java`
- Modify: `script/sql/ry_vue.sql`

**Interfaces:**
- Consumes: `ISysFormLockService` from Task 1.
- Produces: `/system/form-lock/*` APIs and menu permissions for frontend tasks.

- [ ] **Step 1: Write failing policy test**

Create `SysFormLockPolicyTest.java`:

```java
package org.dromara.system;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.system.controller.system.SysFormLockController;
import org.dromara.system.domain.bo.SysFormLockAcquireBo;
import org.dromara.system.domain.bo.SysFormLockHeartbeatBo;
import org.dromara.system.domain.bo.SysFormLockKickBo;
import org.dromara.system.domain.bo.SysFormLockReleaseBo;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.*;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class SysFormLockPolicyTest {

    @Test
    void controllerUsesExpectedRouteAndPermissions() throws Exception {
        RequestMapping root = SysFormLockController.class.getAnnotation(RequestMapping.class);
        assertThat(root.value()).containsExactly("/system/form-lock");

        Method list = SysFormLockController.class.getDeclaredMethod("list", org.dromara.system.domain.bo.SysFormLockBo.class, org.dromara.common.mybatis.core.page.PageQuery.class);
        assertThat(list.getAnnotation(GetMapping.class).value()).containsExactly("/list");
        assertThat(list.getAnnotation(SaCheckPermission.class).value()).containsExactly("system:form-lock:list");

        Method acquire = SysFormLockController.class.getDeclaredMethod("acquire", SysFormLockAcquireBo.class);
        assertThat(acquire.getAnnotation(PostMapping.class).value()).containsExactly("/acquire");

        Method heartbeat = SysFormLockController.class.getDeclaredMethod("heartbeat", SysFormLockHeartbeatBo.class);
        assertThat(heartbeat.getAnnotation(PostMapping.class).value()).containsExactly("/heartbeat");

        Method release = SysFormLockController.class.getDeclaredMethod("release", SysFormLockReleaseBo.class);
        assertThat(release.getAnnotation(PostMapping.class).value()).containsExactly("/release");

        Method kick = SysFormLockController.class.getDeclaredMethod("kick", Long.class, SysFormLockKickBo.class);
        assertThat(kick.getAnnotation(DeleteMapping.class).value()).containsExactly("/{lockId}/kick");
        assertThat(kick.getAnnotation(SaCheckPermission.class).value()).containsExactly("system:form-lock:kick");

        Method clean = SysFormLockController.class.getDeclaredMethod("cleanExpired");
        assertThat(clean.getAnnotation(DeleteMapping.class).value()).containsExactly("/expired");
        assertThat(clean.getAnnotation(SaCheckPermission.class).value()).containsExactly("system:form-lock:clean");
    }
}
```

- [ ] **Step 2: Run policy test to verify it fails**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysFormLockPolicyTest test
```

Expected: FAIL with missing controller.

- [ ] **Step 3: Implement controller and kick BO**

Create `SysFormLockController` with these method signatures:

```java
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/system/form-lock")
public class SysFormLockController extends BaseController {
    private final ISysFormLockService formLockService;

    @SaCheckPermission("system:form-lock:list")
    @GetMapping("/list")
    public R<PageResult<SysFormLockVo>> list(SysFormLockBo bo, PageQuery pageQuery) {
        return R.ok(formLockService.queryPageList(bo, pageQuery));
    }

    @SaCheckPermission("system:form-lock:query")
    @GetMapping("/{lockId}")
    public R<SysFormLockVo> getInfo(@NotNull(message = "主键不能为空") @PathVariable Long lockId) {
        return R.ok(formLockService.queryById(lockId));
    }

    @PostMapping("/acquire")
    public R<SysFormLockAcquireVo> acquire(@Validated @RequestBody SysFormLockAcquireBo bo) {
        return R.ok(formLockService.acquire(bo));
    }

    @PostMapping("/heartbeat")
    public R<Void> heartbeat(@Validated @RequestBody SysFormLockHeartbeatBo bo) {
        formLockService.heartbeat(bo);
        return R.ok();
    }

    @PostMapping("/release")
    public R<Void> release(@Validated @RequestBody SysFormLockReleaseBo bo) {
        formLockService.release(bo);
        return R.ok();
    }

    @SaCheckPermission("system:form-lock:kick")
    @Log(title = "表单编辑锁", businessType = BusinessType.DELETE)
    @DeleteMapping("/{lockId}/kick")
    public R<Void> kick(@PathVariable Long lockId, @RequestBody(required = false) SysFormLockKickBo bo) {
        formLockService.kick(lockId, bo == null ? new SysFormLockKickBo() : bo);
        return R.ok();
    }

    @SaCheckPermission("system:form-lock:clean")
    @Lock4j
    @Log(title = "表单编辑锁", businessType = BusinessType.CLEAN)
    @DeleteMapping("/expired")
    public R<Integer> cleanExpired() {
        return R.ok(formLockService.cleanExpiredLocks());
    }
}
```

- [ ] **Step 4: Add MySQL SQL table and menu permissions**

Append to `script/sql/ry_vue.sql` after system monitor/menu sections:

```sql
create table sys_form_lock (
    lock_id              bigint          not null                   comment '编辑锁ID',
    lock_key             varchar(200)    not null                   comment '编辑锁唯一键',
    biz_type             varchar(100)    not null                   comment '业务类型',
    biz_id               varchar(100)    not null                   comment '业务ID',
    biz_name             varchar(200)    default ''                 comment '业务名称',
    owner_user_id        bigint          not null                   comment '持锁用户ID',
    owner_user_name      varchar(50)     default ''                 comment '持锁用户账号',
    owner_nick_name      varchar(50)     default ''                 comment '持锁用户昵称',
    owner_dept_id        bigint          null                       comment '持锁部门ID',
    owner_dept_name      varchar(100)    default ''                 comment '持锁部门名称',
    owner_token          varchar(200)    not null                   comment '持锁会话Token',
    client_key           varchar(32)     default ''                 comment '客户端标识',
    ipaddr               varchar(128)    default ''                 comment 'IP地址',
    browser              varchar(50)     default ''                 comment '浏览器',
    os                   varchar(50)     default ''                 comment '操作系统',
    status               varchar(20)     default 'ACTIVE'           comment '状态',
    locked_time          datetime        not null                   comment '加锁时间',
    last_heartbeat_time  datetime        not null                   comment '最近心跳时间',
    expire_time          datetime        not null                   comment '过期时间',
    create_dept          bigint          null                       comment '创建部门',
    create_by            bigint          null                       comment '创建者',
    create_time          datetime        null                       comment '创建时间',
    update_by            bigint          null                       comment '更新者',
    update_time          datetime        null                       comment '更新时间',
    remark               varchar(500)    default null               comment '备注',
    primary key (lock_id),
    unique key uk_sys_form_lock_key (lock_key),
    key idx_sys_form_lock_owner (owner_user_id),
    key idx_sys_form_lock_expire (expire_time),
    key idx_sys_form_lock_biz (biz_type, biz_id)
) engine=innodb comment = '表单编辑锁表';

insert into sys_menu values(1761400000000002200, '表单编辑锁', 1761400000000000500, 8, 'form-lock', 'monitor/form-lock/index', '', 'N', 'Y', 'C', '0', '0', 'system:form-lock:list', 'lock-keyhole', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '表单编辑锁菜单');
insert into sys_menu values(1761400000000002201, '表单编辑锁查询', 1761400000000002200, 1, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:form-lock:query', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000002202, '表单编辑锁踢出', 1761400000000002200, 2, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:form-lock:kick', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1761400000000002203, '表单编辑锁清理', 1761400000000002200, 3, '#', '', '', 'N', 'Y', 'F', '0', '0', 'system:form-lock:clean', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
```

- [ ] **Step 5: Run policy test**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysFormLockPolicyTest test
```

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/domain/bo/SysFormLockKickBo.java \
  ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/controller/system/SysFormLockController.java \
  ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/SysFormLockPolicyTest.java \
  script/sql/ry_vue.sql
git commit -m "feat: expose form edit lock APIs"
```

### Task 3: Kick Push And Expired Cleanup Job

**Files:**
- Modify: `ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysFormLockServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysFormLockServiceImplTest.java`
- Create: `ruoyi-modules/ruoyi-job/src/main/java/org/dromara/job/snailjob/FormLockCleanJob.java`

**Interfaces:**
- Consumes: `MessageService.publishMessage(List<Long>, PushPayloadDTO)`.
- Produces: `formLockCleanJobExecutor` for SnailJob.

- [ ] **Step 1: Add failing tests for kick payload and cleanup job behavior**

Extend service test setup to inject `MessageService`:

```java
private org.dromara.system.api.MessageService messageService;

@BeforeEach
void setUp() {
    mapper = mock(SysFormLockMapper.class, RETURNS_DEEP_STUBS);
    messageService = mock(org.dromara.system.api.MessageService.class);
    service = new SysFormLockServiceImpl(mapper, messageService);
}

@Test
void kickDeletesLockAndPublishesKickedPayload() {
    SysFormLock lock = activeLock(2L, "token-2", LocalDateTime.now().plusMinutes(1));
    when(mapper.selectById(10L)).thenReturn(lock);
    when(mapper.deleteById(10L)).thenReturn(1);

    service.kick(10L, new org.dromara.system.domain.bo.SysFormLockKickBo());

    ArgumentCaptor<org.dromara.system.api.domain.PushPayloadDTO> captor =
        ArgumentCaptor.forClass(org.dromara.system.api.domain.PushPayloadDTO.class);
    verify(messageService).publishMessage(eq(List.of(2L)), captor.capture());
    assertThat(captor.getValue().getData().toString()).contains("FORM_LOCK_KICKED");
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysFormLockServiceImplTest test
```

Expected: FAIL because constructor and `kick` implementation are incomplete.

- [ ] **Step 3: Implement kick publishing and job**

Change `SysFormLockServiceImpl` constructor to include `MessageService`. Build payload data:

```java
Map<String, Object> data = Map.of(
    "action", "FORM_LOCK_KICKED",
    "lockKey", lock.getLockKey(),
    "bizType", lock.getBizType(),
    "bizId", lock.getBizId(),
    "reason", StringUtils.defaultIfBlank(bo.getReason(), "管理员强制释放编辑锁")
);
PushPayloadDTO payload = PushPayloadDTO.of(PushTypeEnum.MESSAGE, PushSourceEnum.BACKEND,
    "管理员已结束你对该数据的编辑", data);
messageService.publishMessage(List.of(lock.getOwnerUserId()), payload);
```

Create job:

```java
@Component
@JobExecutor(name = "formLockCleanJobExecutor")
@RequiredArgsConstructor
public class FormLockCleanJob {
    private final ISysFormLockService formLockService;

    public ExecuteResult jobExecute(JobArgs jobArgs) {
        int count = formLockService.cleanExpiredLocks();
        SnailJobLog.LOCAL.info("清理过期表单编辑锁 {} 条", count);
        SnailJobLog.REMOTE.info("清理过期表单编辑锁 {} 条", count);
        return ExecuteResult.success("清理过期表单编辑锁 " + count + " 条");
    }
}
```

- [ ] **Step 4: Run tests**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysFormLockServiceImplTest test
mvn -pl ruoyi-modules/ruoyi-job -DskipTests compile
```

Expected: tests PASS and job module compiles.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-system/src/main/java/org/dromara/system/service/impl/SysFormLockServiceImpl.java \
  ruoyi-modules/ruoyi-system/src/test/java/org/dromara/system/service/SysFormLockServiceImplTest.java \
  ruoyi-modules/ruoyi-job/src/main/java/org/dromara/job/snailjob/FormLockCleanJob.java
git commit -m "feat: support form lock kick and cleanup job"
```

### Task 4: GIS Save-Time Lock Validation

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisEnterpriseController.java`
- Modify: `GisRiverController`, `GisPipelineController`, `GisPipelineNodeController`, `GisOutfallController`, `GisEmergencyPoolController`, `GisHydraulicFacilityController`, `GisMonitorDeviceController`, `GisDeviceBindController`, `GisMarkerController`
- Create/Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisFormLockPolicyTest.java`

**Interfaces:**
- Consumes: `ISysFormLockService.checkOwned(String bizType, String bizId)`.
- Produces: server-side protection for direct PUT calls.

- [ ] **Step 1: Write failing policy test**

Create `GisFormLockPolicyTest.java`:

```java
package org.dromara.gis;

import org.dromara.gis.controller.GisEnterpriseController;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.assertj.core.api.Assertions.assertThat;

class GisFormLockPolicyTest {
    @Test
    void enterpriseControllerInjectsFormLockService() throws Exception {
        Field field = GisEnterpriseController.class.getDeclaredField("formLockService");
        assertThat(field.getType().getName()).isEqualTo("org.dromara.system.service.ISysFormLockService");
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisFormLockPolicyTest test
```

Expected: FAIL because controllers do not inject `formLockService`.

- [ ] **Step 3: Inject service and call checkOwned in each normal edit method**

Pattern for `GisEnterpriseController`:

```java
private final ISysFormLockService formLockService;

@PutMapping()
public R<Void> edit(@Validated(EditGroup.class) @RequestBody GisEnterpriseBo bo) {
    formLockService.checkOwned("gis:enterprise", String.valueOf(bo.getEnterpriseId()));
    GisEnterpriseVo before = enterpriseService.queryById(bo.getEnterpriseId());
    Boolean result = enterpriseService.updateByBo(bo);
    if (Boolean.TRUE.equals(result)) {
        auditLogService.recordChange("enterprise", bo.getEnterpriseId(), GisChangeOperationTypeEnum.UPDATE,
            before, enterpriseService.queryById(bo.getEnterpriseId()), "修改企业基础信息");
    }
    return toAjax(result);
}
```

Use these mappings:

```text
GisRiverController -> gis:river -> bo.getRiverId()
GisPipelineController -> gis:pipeline -> bo.getPipelineId()
GisPipelineNodeController -> gis:pipeline-node -> bo.getNodeId()
GisOutfallController -> gis:outfall -> bo.getOutfallId()
GisEmergencyPoolController -> gis:emergency-pool -> bo.getPoolId()
GisHydraulicFacilityController -> gis:hydraulic-facility -> bo.getFacilityId()
GisMonitorDeviceController -> gis:monitor-device -> bo.getDeviceId()
GisDeviceBindController -> gis:device-bind -> bo.getBindId()
GisMarkerController -> gis:marker -> bo.getMarkerId()
```

- [ ] **Step 4: Run GIS policy test and compile**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisFormLockPolicyTest test
mvn -pl ruoyi-modules/ruoyi-gis -DskipTests compile
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisFormLockPolicyTest.java
git commit -m "feat: validate GIS edit locks on save"
```

### Task 5: Frontend Lock API, SSE Dispatch, And Composable

**Files:**
- Create: `../nanda-gis-web/src/api/system/form-lock/index.ts`
- Create: `../nanda-gis-web/src/api/system/form-lock/model.d.ts`
- Create: `../nanda-gis-web/src/utils/mitt/form-lock.ts`
- Create: `../nanda-gis-web/src/views/gisControl/_shared/form-edit-lock.ts`
- Create: `../nanda-gis-web/src/views/gisControl/_shared/__tests__/form-edit-lock.test.ts`
- Modify: `../nanda-gis-web/src/stores/notify.ts`
- Modify: `../nanda-gis-web/src/api/common.d.ts`

**Interfaces:**
- Consumes: `/system/form-lock/*` APIs from Task 2.
- Produces: `useFormEditLock` for GIS modals and global `formLockMitt`.

- [ ] **Step 1: Write failing composable test**

Create `form-edit-lock.test.ts`:

```ts
import { describe, expect, it, vi } from 'vitest';

import { formLockMitt } from '@/utils/mitt/form-lock';
import { useFormEditLock } from '../form-edit-lock';

vi.mock('@/api/system/form-lock', () => ({
  formLockAcquire: vi.fn(() => Promise.resolve({ locked: true, lockKey: 'gis:enterprise:1001' })),
  formLockHeartbeat: vi.fn(() => Promise.resolve()),
  formLockRelease: vi.fn(() => Promise.resolve()),
}));

describe('useFormEditLock', () => {
  it('closes current form when matching kick message arrives', async () => {
    const onKicked = vi.fn();
    const lock = useFormEditLock({
      bizType: 'gis:enterprise',
      getBizId: () => 1001,
      onKicked,
    });

    expect(await lock.acquire()).toBe(true);
    formLockMitt.emit('message', {
      action: 'FORM_LOCK_KICKED',
      lockKey: 'gis:enterprise:1001',
      message: '管理员已结束你对该数据的编辑',
    });

    expect(onKicked).toHaveBeenCalledWith('管理员已结束你对该数据的编辑');
  });
});
```

- [ ] **Step 2: Run test to verify it fails**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- src/views/gisControl/_shared/__tests__/form-edit-lock.test.ts
```

Expected: FAIL with missing files.

- [ ] **Step 3: Implement API and mitt**

Create API:

```ts
import type {
  FormLockAcquireRequest,
  FormLockAcquireResult,
  FormLockHeartbeatRequest,
  FormLockKickRequest,
  FormLockQuery,
  FormLockReleaseRequest,
  FormLockVO,
} from './model';
import type { ID, PageResult } from '@/api/common';
import { alovaInstance } from '@/utils/http';

enum Api {
  list = '/system/form-lock/list',
  root = '/system/form-lock',
  acquire = '/system/form-lock/acquire',
  heartbeat = '/system/form-lock/heartbeat',
  release = '/system/form-lock/release',
  expired = '/system/form-lock/expired',
}

export function formLockList(params?: FormLockQuery) {
  return alovaInstance.get<PageResult<FormLockVO>>(Api.list, { params });
}
export function formLockInfo(lockId: ID) {
  return alovaInstance.get<FormLockVO>(`${Api.root}/${lockId}`);
}
export function formLockAcquire(data: FormLockAcquireRequest) {
  return alovaInstance.post<FormLockAcquireResult>(Api.acquire, data);
}
export function formLockHeartbeat(data: FormLockHeartbeatRequest) {
  return alovaInstance.post<void>(Api.heartbeat, data);
}
export function formLockRelease(data: FormLockReleaseRequest) {
  return alovaInstance.post<void>(Api.release, data);
}
export function formLockKick(lockId: ID, data?: FormLockKickRequest) {
  return alovaInstance.deleteWithMsg<void>(`${Api.root}/${lockId}/kick`, { data });
}
export function formLockCleanExpired() {
  return alovaInstance.deleteWithMsg<number>(Api.expired);
}
```

Create mitt:

```ts
import { mitt } from '@/utils/helpers/mitt';

export interface FormLockMessage {
  action?: string;
  lockKey?: string;
  bizType?: string;
  bizId?: string | number;
  message?: string;
  reason?: string;
}

export const formLockMitt = mitt<{ message: FormLockMessage }>();
```

- [ ] **Step 4: Implement composable and notify dispatch**

In `notify.ts`, after JSON parse:

```ts
if (m.data && typeof m.data === 'object' && (m.data as any).action === 'FORM_LOCK_KICKED') {
  formLockMitt.emit('message', { ...(m.data as any), message: m.message });
}
```

Composable heartbeat interval:

```ts
const HEARTBEAT_INTERVAL_MS = 30_000;
```

On matching kick:

```ts
if (message.action === 'FORM_LOCK_KICKED' && message.lockKey === currentLockKey.value) {
  kicked.value = true;
  stopHeartbeat();
  isLocked.value = false;
  options.onKicked?.(message.message || message.reason || '编辑已被管理员结束');
}
```

- [ ] **Step 5: Run frontend test**

Run:

```bash
pnpm test:unit -- src/views/gisControl/_shared/__tests__/form-edit-lock.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git -C ../nanda-gis-web add src/api/system/form-lock src/utils/mitt/form-lock.ts \
  src/views/gisControl/_shared/form-edit-lock.ts \
  src/views/gisControl/_shared/__tests__/form-edit-lock.test.ts \
  src/stores/notify.ts src/api/common.d.ts
git -C ../nanda-gis-web commit -m "feat: add frontend form edit lock client"
```

### Task 6: GIS Modal Integration

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/enterprise/enterprise-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/river/river-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/pipeline/pipeline-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/pipeline-node/pipeline-node-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/outfall/outfall-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/emergency-pool/emergency-pool-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/hydraulic-facility/hydraulic-facility-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-device/monitor-device-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/device-bind/device-bind-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/marker/marker-modal.vue`
- Create/Modify: `../nanda-gis-web/src/views/gisControl/_shared/__tests__/modal-form-lock.test.ts`

**Interfaces:**
- Consumes: `useFormEditLock` from Task 5.
- Produces: first business integration of edit locks.

- [ ] **Step 1: Write failing source policy test**

Create `modal-form-lock.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const files = [
  'enterprise/enterprise-modal.vue',
  'river/river-modal.vue',
  'pipeline/pipeline-modal.vue',
  'pipeline-node/pipeline-node-modal.vue',
  'outfall/outfall-modal.vue',
  'emergency-pool/emergency-pool-modal.vue',
  'hydraulic-facility/hydraulic-facility-modal.vue',
  'monitor-device/monitor-device-modal.vue',
  'device-bind/device-bind-modal.vue',
  'marker/marker-modal.vue',
];

describe('GIS modal form lock integration', () => {
  it.each(files)('%s uses form edit lock', (file) => {
    const source = readFileSync(resolve(process.cwd(), 'src/views/gisControl', file), 'utf8');
    expect(source).toContain('useFormEditLock');
    expect(source).toContain('await formLock.acquire()');
    expect(source).toContain('await formLock.release()');
  });
});
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
pnpm test:unit -- src/views/gisControl/_shared/__tests__/modal-form-lock.test.ts
```

Expected: FAIL because modals do not import/use lock.

- [ ] **Step 3: Integrate each modal with its mapped bizType**

For `enterprise-modal.vue`:

```ts
import { useFormEditLock } from '../_shared/form-edit-lock';

const currentId = ref<number | string>();
const formLock = useFormEditLock({
  bizType: 'gis:enterprise',
  getBizId: () => currentId.value,
  getBizName: async () => String((await formApi.getValues()).enterpriseName ?? ''),
  onKicked: (message) => {
    window.modal.warning({ title: '编辑已结束', content: message });
    modalApi.close();
  },
  onInvalid: (message) => {
    window.message.warning(message);
    modalApi.close();
  },
});
```

In `onOpenChange` before `enterpriseInfo`:

```ts
currentId.value = data.id;
if (mode.value === 'edit') {
  const acquired = await formLock.acquire();
  if (!acquired) {
    modalApi.modalLoading(false);
    modalApi.close();
    return;
  }
}
```

In `handleConfirm`, after successful update/add:

```ts
await formLock.release();
```

In `handleClosed`:

```ts
await formLock.release();
currentId.value = undefined;
```

Use matching `bizType` values from Task 4 for each modal.

- [ ] **Step 4: Run modal integration tests**

Run:

```bash
pnpm test:unit -- src/views/gisControl/_shared/__tests__/modal-form-lock.test.ts
pnpm test:unit -- src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git -C ../nanda-gis-web add src/views/gisControl
git -C ../nanda-gis-web commit -m "feat: lock GIS edit modals"
```

### Task 7: Frontend Management Page

**Files:**
- Create: `../nanda-gis-web/src/views/monitor/form-lock/index.vue`
- Create: `../nanda-gis-web/src/views/monitor/form-lock/form-lock-search.vue`
- Create: `../nanda-gis-web/src/views/monitor/form-lock/form-lock-detail-drawer.vue`
- Create: `../nanda-gis-web/src/views/monitor/form-lock/data.tsx`
- Create: `../nanda-gis-web/src/views/monitor/form-lock/__tests__/form-lock-page.test.ts`

**Interfaces:**
- Consumes: frontend form lock API from Task 5.
- Produces: monitor page for list, detail, kick, and expired cleanup.

- [ ] **Step 1: Write failing page source test**

Create test:

```ts
import { describe, expect, it } from 'vitest';
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

describe('form lock management page', () => {
  it('exposes kick and clean actions with permissions', () => {
    const source = readFileSync(resolve(process.cwd(), 'src/views/monitor/form-lock/index.vue'), 'utf8');
    expect(source).toContain('formLockList');
    expect(source).toContain('formLockKick');
    expect(source).toContain('formLockCleanExpired');
    expect(source).toContain("system:form-lock:kick");
    expect(source).toContain("system:form-lock:clean");
  });
});
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
pnpm test:unit -- src/views/monitor/form-lock/__tests__/form-lock-page.test.ts
```

Expected: FAIL because page does not exist.

- [ ] **Step 3: Implement table columns**

Create `data.tsx`:

```tsx
import type { VxeGridProps } from 'vxe-table';
import type { FormLockVO } from '@/api/system/form-lock/model';
import { Tag } from 'antdv-next';

export const columns: VxeGridProps<FormLockVO>['columns'] = [
  { field: 'bizType', title: '业务类型', minWidth: 160 },
  { field: 'bizId', title: '业务ID', minWidth: 120 },
  { field: 'bizName', title: '业务名称', minWidth: 180 },
  { field: 'ownerNickName', title: '编辑人', minWidth: 120 },
  { field: 'ownerDeptName', title: '部门', minWidth: 140 },
  { field: 'ipaddr', title: 'IP地址', minWidth: 140 },
  { field: 'lockedTime', title: '加锁时间', minWidth: 170 },
  { field: 'lastHeartbeatTime', title: '最近心跳', minWidth: 170 },
  { field: 'expireTime', title: '过期时间', minWidth: 170 },
  {
    field: 'computedStatus',
    title: '状态',
    width: 110,
    slots: {
      default: ({ row }) => <Tag color={row.expired ? 'red' : 'green'}>{row.expired ? '已过期' : '编辑中'}</Tag>,
    },
  },
  { field: 'action', fixed: 'right', slots: { default: 'action' }, title: '操作', width: 180 },
];
```

- [ ] **Step 4: Implement index page actions**

Implement `index.vue` with the same VXE grid conventions used by `monitor/operlog/index.vue`. Required handlers:

```ts
function handlePreview(row: FormLockVO) {
  drawerApi.setData({ lockId: row.lockId });
  drawerApi.open();
}

function handleKick(row: FormLockVO) {
  window.modal.confirm({
    title: '强制踢出',
    okType: 'danger',
    content: `确认结束 ${row.ownerNickName || row.ownerUserName} 对 ${row.bizName || row.lockKey} 的编辑吗？`,
    onOk: async () => {
      await formLockKick(row.lockId, { reason: '管理员强制释放编辑锁' });
      await query();
    },
  });
}

function handleCleanExpired() {
  window.modal.confirm({
    title: '清理过期锁',
    content: '确认清理所有已过期的表单编辑锁吗？',
    onOk: async () => {
      await formLockCleanExpired();
      await query();
    },
  });
}
```

- [ ] **Step 5: Run frontend tests and typecheck**

Run:

```bash
pnpm test:unit -- src/views/monitor/form-lock/__tests__/form-lock-page.test.ts
pnpm typecheck
```

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git -C ../nanda-gis-web add src/views/monitor/form-lock
git -C ../nanda-gis-web commit -m "feat: add form lock monitor page"
```

### Task 8: Final Verification

**Files:**
- No new files.
- Verify all touched backend and frontend modules.

**Interfaces:**
- Consumes all previous tasks.
- Produces final confidence and integration readiness.

- [ ] **Step 1: Run backend focused tests**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-system -Dtest=SysFormLockServiceImplTest,SysFormLockPolicyTest test
mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisFormLockPolicyTest test
```

Expected: PASS.

- [ ] **Step 2: Run backend compile**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-system,ruoyi-modules/ruoyi-gis,ruoyi-modules/ruoyi-job -am -DskipTests compile
```

Expected: BUILD SUCCESS.

- [ ] **Step 3: Run frontend focused tests**

Run from `../nanda-gis-web`:

```bash
pnpm test:unit -- src/views/gisControl/_shared/__tests__/form-edit-lock.test.ts
pnpm test:unit -- src/views/gisControl/_shared/__tests__/modal-form-lock.test.ts
pnpm test:unit -- src/views/monitor/form-lock/__tests__/form-lock-page.test.ts
pnpm typecheck
```

Expected: PASS.

- [ ] **Step 4: Inspect diffs**

Run:

```bash
git diff --stat HEAD
git -C ../nanda-gis-web diff --stat HEAD
```

Expected: only form-lock backend and frontend files are changed; no unrelated `.codex/skills/mars3d` files in this feature diff.

- [ ] **Step 5: Commit final fixes if needed**

If verification required small fixes:

```bash
git add <fixed-backend-files>
git commit -m "fix: verify form edit lock integration"
git -C ../nanda-gis-web add <fixed-frontend-files>
git -C ../nanda-gis-web commit -m "fix: verify form edit lock frontend"
```

Skip this step if there are no fixes.

## Self-Review Notes

- Spec coverage: tasks cover database lock table, lifecycle APIs, save-time validation, cleanup job, admin list, force kick, SSE close flow, and first GIS integration.
- Placeholder scan: no placeholder tasks remain; every task names exact files and verification commands.
- Type consistency: backend signatures match the shared interface section; frontend API names match composable and management page usage.
