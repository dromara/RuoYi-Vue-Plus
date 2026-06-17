# GIS Status Column Switch Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 GIS 通用业务列表的启用/禁用入口统一移动到状态列，参考企业管理的 `ApiSwitch` 交互。

**Architecture:** 只改前端列表页和列配置，不调整后端接口。各页面继续调用现有 `changeStatus` API，状态列插槽负责展示和触发切换，操作列只保留非状态业务操作。

**Tech Stack:** Vue 3、TypeScript、Vben Admin V5、Vxe Grid、Ant Design Vue、Vitest。

## Global Constraints

- 默认使用中文维护 GIS 文档和验收记录。
- GIS 设计变更同步记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md`。
- GIS 一期阶段台账同步记录到 `docs/superpowers/gis-phase1/README.md`。
- 前端实现遵循 `nanda-gis-web/apps/web-antd/src/views/gisControl` 既有模式。
- 设备绑定的“解除绑定”不属于通用启停状态，本次不改。

---

### Task 1: 回归测试约束状态列交互

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`

**Interfaces:**
- Consumes: 各 GIS 页面 `data.tsx` 导出的 `columns`
- Produces: 状态列插槽和操作列宽度的回归断言

- [x] **Step 1: Write the failing test**

将企业单页断言扩展为通用状态业务组：

```ts
const statusSwitchColumnGroups = [
  ['企业', enterpriseColumns],
  ['河道', riverColumns],
  ['管网', pipelineColumns],
  ['排口', outfallColumns],
  ['应急池', emergencyPoolColumns],
  ['水利设施', hydraulicFacilityColumns],
  ['排水节点', pipelineNodeColumns],
  ['监测设备', monitorDeviceColumns],
] as const;

it.each(statusSwitchColumnGroups)(
  '%s status uses a dedicated table slot and keeps action column compact',
  (_, columns) => {
    const statusColumn = columns?.find((column) => column.field === 'status');
    const actionColumn = columns?.find((column) => column.field === 'action');

    expect(statusColumn?.slots).toEqual({ default: 'status' });
    expect(actionColumn?.width).toBeLessThanOrEqual(320);
  },
);
```

- [x] **Step 2: Run test to verify it fails**

Run: `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`

Expected: FAIL，因为除企业外，其余状态列仍是行内 `renderGisStatus` 渲染。

Actual: FAIL，7 个页面失败：河道、管网、排口、应急池、水利设施、排水节点、监测设备。

### Task 2: 统一 7 个页面的状态列开关

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/river/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/index.vue`
- Modify: corresponding `data.tsx` files under the same directories

**Interfaces:**
- Consumes: existing `*ChangeStatus(data)` API functions and `row.status`
- Produces: `#status` table slot using `ApiSwitch`

- [x] **Step 1: Implement minimal code**

For each page:

```ts
import type { SwitchProps } from 'antdv-next';

import { useAccess } from '@vben/access';
import { EnableStatus } from '@vben/constants';
import { ApiSwitch } from '#/components/global';

const { hasAccessByCodes } = useAccess();

async function handleChangeStatus(
  checked: SwitchProps['checked'],
  row: RowVO,
) {
  await changeStatusApi({
    idField: row.idField,
    status: checked ? EnableStatus.Enable : EnableStatus.Disable,
  });
}
```

Add the table slot:

```vue
<template #status="{ row }">
  <ApiSwitch
    :value="row.status === EnableStatus.Enable"
    :api="(checked) => handleChangeStatus(checked, row)"
    :disabled="!hasAccessByCodes(['gis:business:status'])"
    @reload="tableApi.query()"
  />
</template>
```

Update the status column:

```ts
{
  field: 'status',
  minWidth: 90,
  slots: { default: 'status' },
  title: '状态',
}
```

Remove each operation-column status `Popconfirm` and status `action-button`.

- [x] **Step 2: Run test to verify it passes**

Run: `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`

Expected: PASS.

Actual: PASS，1 个测试文件、20 个测试通过。

### Task 3: 文档和验收记录

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase1/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: 本次实现结果和验证命令输出
- Produces: GIS 设计变更、阶段验收和复盘记录

- [x] **Step 1: Update records**

追加设计变更编号 `GIS-CHANGE-0014`，记录状态列交互统一；在一期台账追加交互优化和验收记录；在 GIS skill 中追加当前进度和已知问题/复盘。

- [x] **Step 2: Run verification**

Run: `git diff --check`

Run: `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`

Run: `pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/gisControl|src/api/gis|src/adapter/component"`

Expected: diff whitespace check passes; unit test passes; typecheck filtered output has no GIS path errors.

Actual: `git diff --check` 在 `nanda-gis` 和 `nanda-gis-web` 均无输出；GIS 状态列单测 20 个通过；GIS 路径类型检查过滤无输出。
