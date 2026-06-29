# Device Bind Remove Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为设备绑定管理新增删除绑定记录能力，并保持现有启用/解除状态开关不变。

**Architecture:** 后端在 `ruoyi-gis` 的设备绑定 Controller/Service 中补标准批量删除接口，SQL 菜单补 `remove` 权限。前端在 `nanda-gis-web` 的设备绑定 API 和列表页补删除封装、批量删除和行内删除入口，并更新现有结构测试。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、Vue 3、TypeScript、Vite、antdv-next、VXE Table、Vitest。

## Global Constraints

- 删除绑定是删除记录，不是把 `bind_status` 改为解除。
- 保留现有 `PUT /gis/device-bind/status` 和前端 `ApiSwitch`。
- 删除权限标识固定为 `gis:device-bind:remove`。
- 后端删除接口固定为 `DELETE /gis/device-bind/{bindIds}`。
- 前端 API 路径必须与后端路由一致。

---

## File Structure

- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceBindServiceImplTest.java`，新增删除成功和空 ID 失败测试。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDeviceBindService.java`，声明批量删除方法。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceBindServiceImpl.java`，实现批量删除。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceBindController.java`，新增删除接口和逐条审计。
- Modify: `script/sql/gis.sql`，新增设备绑定删除菜单权限并顺延排序。
- Modify: `../nanda-gis-web/src/api/gis/device-bind/index.ts`，新增 `deviceBindRemove`。
- Modify: `../nanda-gis-web/src/views/gisControl/device-bind/index.vue`，新增批量删除、行内删除和刷新/清理选中逻辑。
- Modify: `../nanda-gis-web/src/views/gisControl/device-bind/data.tsx`，调整操作列宽度。
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/__tests__/action-column.test.ts`，更新设备绑定删除断言。

## Task 1: 后端服务删除能力

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceBindServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDeviceBindService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceBindServiceImpl.java`

**Interfaces:**
- Produces: `Boolean deleteWithValidByIds(Collection<Long> ids)`
- Consumes: `GisDeviceBindMapper.deleteBatchIds(Collection<Long> ids)`

- [ ] **Step 1: Write failing service tests**

Add tests to `GisDeviceBindServiceImplTest`:

```java
@Test
void deleteWithValidByIdsRejectsEmptyIds() {
    assertThatThrownBy(() -> service.deleteWithValidByIds(List.of()))
        .isInstanceOf(ServiceException.class)
        .hasMessage("绑定ID不能为空");

    verify(deviceBindMapper, never()).deleteBatchIds(any());
}

@Test
void deleteWithValidByIdsDeletesRecords() {
    when(deviceBindMapper.deleteBatchIds(List.of(31L, 32L))).thenReturn(2);

    Boolean result = service.deleteWithValidByIds(List.of(31L, 32L));

    assertThat(result).isTrue();
    verify(deviceBindMapper).deleteBatchIds(List.of(31L, 32L));
}
```

- [ ] **Step 2: Verify red**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: compilation fails because `deleteWithValidByIds` is not defined.

- [ ] **Step 3: Implement service interface and method**

Add to `IGisDeviceBindService`:

```java
Boolean deleteWithValidByIds(Collection<Long> ids);
```

Add imports and implementation in `GisDeviceBindServiceImpl`:

```java
import java.util.Collection;
import org.dromara.common.core.utils.CollUtil;

@Override
public Boolean deleteWithValidByIds(Collection<Long> ids) {
    if (CollUtil.isEmpty(ids)) {
        throw new ServiceException("绑定ID不能为空");
    }
    return deviceBindMapper.deleteBatchIds(ids) > 0;
}
```

- [ ] **Step 4: Verify green**

Run the same Maven command. Expected: `GisDeviceBindServiceImplTest` passes.

## Task 2: 后端接口、审计和权限 SQL

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceBindController.java`
- Modify: `script/sql/gis.sql`

**Interfaces:**
- Consumes: `IGisDeviceBindService.deleteWithValidByIds(Collection<Long> ids)`
- Produces: `DELETE /gis/device-bind/{bindIds}`

- [ ] **Step 1: Add delete controller route**

Add import if needed:

```java
import jakarta.validation.constraints.NotEmpty;
```

Add method after `add(...)` or before `status(...)`:

```java
@SaCheckPermission("gis:device-bind:remove")
@Log(title = "设备点位绑定关系", businessType = BusinessType.DELETE)
@DeleteMapping("/{bindIds}")
public R<Void> remove(@NotEmpty(message = "主键不能为空") @PathVariable Long[] bindIds) {
    List<GisDeviceBindVo> beforeList = List.of(bindIds).stream().map(deviceBindService::queryById).toList();
    Boolean result = deviceBindService.deleteWithValidByIds(List.of(bindIds));
    if (Boolean.TRUE.equals(result)) {
        for (GisDeviceBindVo before : beforeList) {
            if (before != null) {
                auditLogService.recordChange("device-bind", before.getBindId(), GisChangeOperationTypeEnum.DELETE,
                    before, null, "删除设备点位绑定关系");
            }
        }
    }
    return toAjax(result);
}
```

- [ ] **Step 2: Add SQL permission**

Change device-bind menu rows in `script/sql/gis.sql` to include:

```sql
insert into sys_menu values(1762500000000000324, '设备绑定删除', 1762500000000000320, 4, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:device-bind:remove', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000325, '设备绑定导入', 1762500000000000320, 5, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:device-bind:import', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
insert into sys_menu values(1762500000000000326, '设备绑定导出', 1762500000000000320, 6, '', '', '', 'N', 'Y', 'F', '0', '0', 'gis:device-bind:export', '#', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '');
```

- [ ] **Step 3: Verify backend compile and target tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dtest=GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: service tests pass and controller compiles.

## Task 3: 前端 API 和页面删除入口

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/device-bind/index.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/device-bind/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/device-bind/data.tsx`

**Interfaces:**
- Consumes: `DELETE /gis/device-bind/{bindIds}`
- Produces: `deviceBindRemove(bindIds: ID | ID[])`

- [ ] **Step 1: Update tests first**

In `../nanda-gis-web/src/views/gisControl/_shared/__tests__/action-column.test.ts`, replace the device-bind negative remove assertions with positive assertions:

```ts
expect(content).toContain('<ApiSwitch');
expect(content).toContain('deviceBindChangeStatus');
expect(content).toContain('deviceBindRemove');
expect(content).toContain('gis:device-bind:remove');
expect(content).toContain('确认删除');
expect(content).not.toContain('解除绑定');
expect(content).not.toContain('解绑');
```

- [ ] **Step 2: Verify red**

Run:

```bash
cd ../nanda-gis-web && pnpm test:unit -- src/views/gisControl/_shared/__tests__/action-column.test.ts
```

Expected: fails because `deviceBindRemove` and `gis:device-bind:remove` are missing.

- [ ] **Step 3: Add API wrapper**

Add to `src/api/gis/device-bind/index.ts`:

```ts
export function deviceBindRemove(bindIds: ID | ID[]) {
  return alovaInstance.deleteWithMsg<void>(`${Api.root}/${bindIds}`);
}
```

- [ ] **Step 4: Add page handlers and buttons**

Update `src/views/gisControl/device-bind/index.vue`:

```ts
import { Modal, Popconfirm, Space, Spin } from 'antdv-next';
import {
  deviceBindChangeStatus,
  deviceBindExport,
  deviceBindList,
  deviceBindRemove,
} from '@/api/gis/device-bind';

async function handleMultiDelete() {
  const records = [
    ...(tableRef.value?.getCheckboxRecords() ?? []),
    ...(tableRef.value?.getCheckboxReserveRecords() ?? []),
  ];
  const ids = [...new Set(records.map((item) => item.bindId).filter(Boolean))];
  if (ids.length === 0) {
    return;
  }
  Modal.confirm({
    content: `确认删除选中的${ids.length}条设备绑定记录吗？`,
    onOk: async () => {
      await deviceBindRemove(ids);
      tableRef.value?.clearCheckboxRow();
      tableRef.value?.clearCheckboxReserve();
      query();
    },
    title: '删除确认',
  });
}

async function handleSingleDelete(row: GisDeviceBindVO) {
  await deviceBindRemove(row.bindId);
  query();
}
```

Add toolbar button:

```vue
<a-button
  v-access:code="['gis:device-bind:remove']"
  danger
  @click="handleMultiDelete"
  >删除</a-button
>
```

Add row button:

```vue
<Popconfirm title="确认删除？" @confirm="handleSingleDelete(row)">
  <action-button v-access:code="['gis:device-bind:remove']" danger>
    删除
  </action-button>
</Popconfirm>
```

- [ ] **Step 5: Adjust action column width**

Change `data.tsx` action width:

```ts
width: 200,
```

- [ ] **Step 6: Verify frontend tests**

Run:

```bash
cd ../nanda-gis-web && pnpm test:unit -- src/views/gisControl/_shared/__tests__/action-column.test.ts
```

Expected: action-column tests pass.

## Task 4: Final verification

**Files:**
- No new source files.

**Interfaces:**
- Consumes all previous tasks.
- Produces verified implementation.

- [ ] **Step 1: Backend focused verification**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dtest=GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: build success.

- [ ] **Step 2: Frontend focused verification**

Run:

```bash
cd ../nanda-gis-web && pnpm test:unit -- src/views/gisControl/_shared/__tests__/action-column.test.ts
```

Expected: test file passes.

- [ ] **Step 3: Typecheck frontend API/page changes**

Run:

```bash
cd ../nanda-gis-web && pnpm typecheck
```

Expected: typecheck passes.

- [ ] **Step 4: Diff review**

Run:

```bash
git diff --check
git status --short
cd ../nanda-gis-web && git diff --check && git status --short
```

Expected: no whitespace errors, only intended files modified.
