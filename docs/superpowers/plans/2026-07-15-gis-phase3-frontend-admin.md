# GIS 三期前端后台管理 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [x]`) syntax for tracking.

**Goal:** 在 `nanda-gis-web` 中实现 GIS 三期后台管理闭环，接入三期后端 API、字典、管理页面、操作流转和监测汇总后台页。

**Architecture:** 前端按现有 GIS 新前端模式实现：API 模块负责请求封装，三期配置类页面通过共享 `phase3-crud-page.vue` 承载 `Page + Spin + VxeGrid + GisNativeSearchForm + GisNativeForm + Descriptions`，各模块 `index.vue` 提供 schema、columns、detail fields 和动作配置。监测数据和看板只做后台管理与查询，不建设大屏，不修改真实一张图。

**Tech Stack:** Vue 3、TypeScript、Vite、Vitest、antdv-next、VXE Table、alova、GIS Native Form。

## Global Constraints

- 前端仓库路径为 `../nanda-gis-web`。
- 不修改 `src/views/gisControl/home`、Mars3D/Cesium、`src/components/map` 或真实 GIS 一张图。
- 不修改 `src/views/gisControl/largeScreen`，不建设大屏页面。
- 不使用 `src/adapter/form.ts`、`src/adapter/vxe-table.ts`、`useVbenForm` 或 `useVbenVxeGrid`。
- 查询栏必须使用 `_shared/native-search-form.vue`。
- 新增/编辑弹窗使用 `GisNativeForm`，传 `layout="horizontal"`、`:label-width="110"` 和 `wrapper-class="grid-cols-1 gap-x-4 lg:grid-cols-2"`。
- 详情页使用 `Descriptions`；配置类页面复用三期共享 CRUD 页内置详情弹窗。
- 状态列使用 `ApiSwitch`，不把启用/禁用按钮放回操作列。
- 关系对象选择使用 `_shared/relation-selector.vue`，不直接输入关联 ID。
- 测试命令优先使用 `pnpm exec vitest run --dom <test-file>`；当前 `pnpm test:unit -- <file>` 会触发既有全量测试基线失败。

---

## File Structure

### 后端文档仓库 `nanda-gis`

- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
  - 追加 GIS 三期前端后台管理设计变更。
- Modify: `docs/superpowers/gis-phase3/README.md`
  - 将前端状态从暂缓调整为后台管理页实施中/完成，并记录验证。
- Modify: `.codex/skills/gis/SKILL.md`
  - 完成后追加当前进度和已知问题。
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
  - 完成后记录前端聚焦测试命令和基线测试限制。

### 前端仓库 `nanda-gis-web`

- Modify: `src/constants/dict-enum.ts`
  - 新增 20 个三期字典常量。
- Modify: `src/views/gisControl/_shared/options.ts`
  - 新增三期 options 导出，并纳入 `gisDictTypes`。
- Create: `src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`
  - 约束字典、API、页面路径、权限码、旧 adapter 禁用和地图边界。

API modules:

- Create: `src/api/gis/device-access-config/index.ts`
- Create: `src/api/gis/device-access-config/model.d.ts`
- Create: `src/api/gis/device-metric-config/index.ts`
- Create: `src/api/gis/device-metric-config/model.d.ts`
- Create: `src/api/gis/device-collect-task/index.ts`
- Create: `src/api/gis/device-collect-task/model.d.ts`
- Create: `src/api/gis/monitor-data/index.ts`
- Create: `src/api/gis/monitor-data/model.d.ts`
- Create: `src/api/gis/device-status/index.ts`
- Create: `src/api/gis/device-status/model.d.ts`
- Create: `src/api/gis/warning-rule/index.ts`
- Create: `src/api/gis/warning-rule/model.d.ts`
- Create: `src/api/gis/warning-record/index.ts`
- Create: `src/api/gis/warning-record/model.d.ts`
- Create: `src/api/gis/video-channel/index.ts`
- Create: `src/api/gis/video-channel/model.d.ts`
- Create: `src/api/gis/control-command/index.ts`
- Create: `src/api/gis/control-command/model.d.ts`
- Create: `src/api/gis/dashboard/index.ts`
- Create: `src/api/gis/dashboard/model.d.ts`

Page modules:

- Create: `src/views/gisControl/device-access-config/*`
- Create: `src/views/gisControl/device-metric-config/*`
- Create: `src/views/gisControl/device-collect-task/*`
- Create: `src/views/gisControl/monitor-data/*`
- Create: `src/views/gisControl/warning-rule/*`
- Create: `src/views/gisControl/warning-record/*`
- Create: `src/views/gisControl/video-channel/*`
- Create: `src/views/gisControl/control-command/*`
- Create: `src/views/gisControl/phase3/shared/phase3-crud-page.vue`
- Create: `src/views/gisControl/phase3/shared/types.ts`
- Create: `src/views/gisControl/dashboard/index.vue`
- Create: `src/views/gisControl/dashboard/data.tsx`

## Tasks

### Task 1: 三期字典、API 和契约测试

**Files:**
- Test: `src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`
- Modify: `src/constants/dict-enum.ts`
- Modify: `src/views/gisControl/_shared/options.ts`
- Create: all API files listed above.

**Interfaces:**
- Consumes: 后端 Controller 路径和 SQL 中的字典类型、权限码。
- Produces: 三期页面使用的 typed API functions 和 options。

- [x] **Step 1: Write failing contract test**

Create `phase3-contract.test.ts` with assertions for:

```ts
expect(read('constants/dict-enum.ts')).toContain("GIS_DEVICE_ACCESS_MODE: 'gis_device_access_mode'");
expect(read('views/gisControl/_shared/options.ts')).toContain('gisDeviceAccessModeOptions');
expect(read('api/gis/device-access-config/index.ts')).toContain("root = '/gis/device-access-config'");
expect(read('api/gis/monitor-data/index.ts')).toContain("manual = '/gis/monitor-data/manual'");
expect(read('api/gis/dashboard/index.ts')).toContain("summary = '/gis/dashboard/summary'");
expect(read('views/gisControl/device-access-config/index.vue')).toContain("v-access:code=\"['gis:device-access-config:add']\"");
expect(read('views/gisControl/dashboard/index.vue')).not.toContain('largeScreen');
expect(read('views/gisControl/dashboard/index.vue')).not.toContain('components/map');
```

- [x] **Step 2: Run RED**

Run:

```bash
pnpm exec vitest run --dom src/views/gisControl/phase3/__tests__/phase3-contract.test.ts
```

Expected: fail because files and constants do not exist.

- [x] **Step 3: Implement dictionaries and API modules**

Add the 20 dict constants, options exports, `gisDictTypes` entries, and API modules with functions matching backend endpoints:

- `list/info/add/update/remove/changeStatus/test`
- `latest/history/manual/simulate`
- `statusLog/refresh/manual`
- `accept/process/close/falsePositive`
- `playUrl/recordUrl/ptz`
- `precheck/auth/send/cancel`
- `summary/warningLevel/warningTrend/deviceStatus/drainageRank/realtimeEvents/mapStatus`

- [x] **Step 4: Run GREEN**

Run the same Vitest command. Expected: pass.

### Task 2: 配置类后台页面

**Files:**
- Create page modules for `device-access-config`、`device-metric-config`、`device-collect-task`、`warning-rule`、`video-channel`、`control-command`.
- Create shared CRUD page `src/views/gisControl/phase3/shared/phase3-crud-page.vue` and `types.ts`.
- Test: extend `phase3-contract.test.ts`.

**Interfaces:**
- Consumes: Task 1 API functions and options.
- Produces: six CRUD management pages routed by backend dynamic menu component paths.

- [x] **Step 1: Extend failing test**

Assert the shared CRUD page has `VxeGrid`、`GisNativeSearchForm`、`GisNativeForm` and `Descriptions`; assert each module page has required permission codes and no old adapter imports.

- [x] **Step 2: Run RED**

Run phase3 contract test. Expected: fail on missing pages or permissions.

- [x] **Step 3: Implement pages**

Use existing GIS native pages as the main reference. Each configuration module uses a single `index.vue` that passes schema、columns、detail fields、permissions and custom actions into the shared `phase3-crud-page.vue`.

Actions:

- access config: status switch and `test` button.
- metric config: status switch.
- collect task: status switch and `run` button.
- warning rule: status switch.
- video channel: status switch, play/record URL buttons, PTZ command modal prompt.
- control command: precheck/auth/send/cancel actions.

- [x] **Step 4: Run GREEN**

Run phase3 contract test. Expected: pass.

### Task 3: 监测数据和预警记录页面

**Files:**
- Create: `src/views/gisControl/monitor-data/*`
- Create: `src/views/gisControl/warning-record/*`
- Test: extend `phase3-contract.test.ts`.

**Interfaces:**
- Consumes: `monitor-data`、`device-status`、`warning-record` APIs.
- Produces: monitor data tabs and warning processing workflow.

- [x] **Step 1: Extend failing test**

Assert monitor page has latest/history tabs, manual and simulate buttons, time mapping, and warning page has accept/process/close/false-positive actions.

- [x] **Step 2: Run RED**

Run phase3 contract test. Expected: fail.

- [x] **Step 3: Implement pages**

Monitor page:

- Latest tab calls `monitorDataLatestList`.
- History tab calls `monitorDataHistoryList`.
- Manual/simulate modal validates `deviceId`、`metricCode`、`metricValue`、`sourceType` and `collectTime`.

Warning record page:

- List and detail.
- Action buttons call `warningRecordAccept`、`warningRecordProcess`、`warningRecordClose`、`warningRecordFalsePositive`.
- Process/close/false-positive prompt for `processContent` and `remark`.

- [x] **Step 4: Run GREEN**

Run phase3 contract test. Expected: pass.

### Task 4: 监测看板后台页

**Files:**
- Create: `src/views/gisControl/dashboard/index.vue`
- Create: `src/views/gisControl/dashboard/data.tsx`
- Test: extend `phase3-contract.test.ts`.

**Interfaces:**
- Consumes: dashboard API functions.
- Produces: backend-style dashboard summary page without large-screen/map imports.

- [x] **Step 1: Extend failing test**

Assert dashboard imports only dashboard API, `GisNativeSearchForm`, antdv-next components and local data; assert it does not import `largeScreen`、`gisControl/home`、`components/map`、Mars3D or Cesium.

- [x] **Step 2: Run RED**

Run phase3 contract test. Expected: fail.

- [x] **Step 3: Implement page**

Render:

- summary metric cards from `/gis/dashboard/summary`
- compact tables/lists for warning level, warning trend, device status, drainage rank, realtime events and map status
- query reload via search form with `beginTime/endTime` mapping

- [x] **Step 4: Run GREEN**

Run phase3 contract test. Expected: pass.

### Task 5: 文档、静态检查和收口

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: implementation result and verification output.
- Produces: phase3 frontend ledger and next-session memory.

- [x] **Step 1: Run verification**

Run:

```bash
pnpm exec vitest run --dom src/views/gisControl/phase3/__tests__/phase3-contract.test.ts
git diff --check
rg -n "useVbenForm|useVbenVxeGrid|@/adapter/form|@/adapter/vxe-table|gisControl/home|components/map|mars3d|Cesium" src/views/gisControl/device-access-config src/views/gisControl/device-metric-config src/views/gisControl/device-collect-task src/views/gisControl/monitor-data src/views/gisControl/warning-rule src/views/gisControl/warning-record src/views/gisControl/video-channel src/views/gisControl/control-command src/views/gisControl/dashboard src/api/gis/device-access-config src/api/gis/device-metric-config src/api/gis/device-collect-task src/api/gis/monitor-data src/api/gis/device-status src/api/gis/warning-rule src/api/gis/warning-record src/api/gis/video-channel src/api/gis/control-command src/api/gis/dashboard
```

Expected: Vitest passes, `git diff --check` has no output, static scan has no output.

- [x] **Step 2: Update docs**

Record:

- 三期前端后台页面已完成。
- 不建设大屏、不修改一张图。
- `pnpm test:unit -- <file>` 当前会触发既有基线失败，三期验收使用 direct vitest command。

- [x] **Step 3: Final diff review**

Run `git status --short` and inspect changed files. Expected: only planned frontend files and planned GIS docs changed.

## Self-Review

- Spec coverage: all confirmed scheme A requirements map to Tasks 1-5.
- Placeholder scan: no `TBD` or deferred implementation markers are used.
- Type consistency: API names and route names match backend Controller paths and SQL component paths.
- Scope check: dashboard is deliberately backend-style and does not implement large-screen or real map behavior.
