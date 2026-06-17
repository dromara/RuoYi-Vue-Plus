# GIS Phase 1 Frontend Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `nanda-gis-web` 中一次补齐 GIS 一期后台数据管理前端界面。

**Architecture:** 按显式页面方案实现，每个 GIS 业务对象拥有独立 API、类型、Vben VxeGrid 列表页和 Modal 表单；跨页面只抽取枚举选项、状态渲染、导入上传、模板下载、关联查看等轻量共享能力。页面不新增旧版 RuoYi Element 写法，不修改公共请求封装和 Vben 适配层。

**Tech Stack:** Vue 3、TypeScript、Vben Admin V5、antdv-next、VxeGrid、alova、pnpm workspace。

## Global Constraints

- 默认使用中文页面文案。
- 前端仓库路径固定为 `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`。
- 主应用路径固定为 `apps/web-antd`。
- API 文件放在 `apps/web-antd/src/api/gis/<business>/index.ts`。
- 类型文件放在 `apps/web-antd/src/api/gis/<business>/model.d.ts`。
- 页面文件放在 `apps/web-antd/src/views/gisControl/<business>/index.vue`。
- 页面配置放在 `apps/web-antd/src/views/gisControl/<business>/data.tsx`。
- 新增 CRUD 页面使用 `Page`、`useVbenVxeGrid`、`useVbenModal`、`Popconfirm`、`useBlobExport`。
- API 从 `#/utils/http` 引入 `alovaInstance`，从 `#/api/common` 引入 `ID`、`IDS`、`PageQuery`、`PageResult`。
- 导出使用 `commonExport`，页面侧配合 `useBlobExport`。
- 按钮权限使用 `v-access:code="['gis:<business>:<action>']"`，权限标识必须和后端 Controller 一致。
- 业务菜单来自后端动态菜单，本计划不新增静态路由。
- 不修改 `packages/*`、`apps/web-antd/src/adapter`、`apps/web-antd/src/utils/http`。
- 不手动编辑 `node_modules`，不无故修改 `pnpm-lock.yaml`。
- 实现完成后至少运行 `pnpm -F @vben/web-antd run typecheck`。

---

## File Structure

### 共享 GIS 前端能力

- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/common.ts`
  - 提供 GIS 通用类型、模板下载、导入上传封装。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/options.ts`
  - 定义 GIS 本地枚举选项和 value-to-label 工具。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/render.tsx`
  - 提供状态、枚举、经纬度、JSON 摘要等列渲染函数。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/import-modal.vue`
  - 通用 Excel 导入 Modal。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/log-detail-modal.vue`
  - 日志详情只读 Modal。

### 9 类核心要素 API 和页面

每类业务创建 5 个文件：

- `apps/web-antd/src/api/gis/<business>/index.ts`
- `apps/web-antd/src/api/gis/<business>/model.d.ts`
- `apps/web-antd/src/views/gisControl/<business>/index.vue`
- `apps/web-antd/src/views/gisControl/<business>/data.tsx`
- `apps/web-antd/src/views/gisControl/<business>/<business>-modal.vue`

业务映射：

| business | 后端路由 | 主键 | 页面中文名 |
| --- | --- | --- | --- |
| `enterprise` | `/gis/enterprise` | `enterpriseId` | 企业 |
| `outfall` | `/gis/outfall` | `outfallId` | 排口 |
| `emergency-pool` | `/gis/emergencyPool` | `poolId` | 应急池 |
| `river` | `/gis/river` | `riverId` | 河道 |
| `hydraulic-facility` | `/gis/hydraulicFacility` | `facilityId` | 水利设施 |
| `pipeline` | `/gis/pipeline` | `pipelineId` | 管网 |
| `pipeline-node` | `/gis/pipelineNode` | `nodeId` | 排水节点 |
| `monitor-device` | `/gis/monitor-device` | `deviceId` | 监测设备 |
| `device-bind` | `/gis/device-bind` | `bindId` | 设备绑定 |

### 3 类日志 API 和页面

每类日志创建 3 个文件：

- `apps/web-antd/src/api/gis/<business>/index.ts`
- `apps/web-antd/src/api/gis/<business>/model.d.ts`
- `apps/web-antd/src/views/gisControl/<business>/index.vue`
- `apps/web-antd/src/views/gisControl/<business>/data.tsx`

日志映射：

| business | 后端路由 | 主键 | 页面中文名 |
| --- | --- | --- | --- |
| `import-log` | `/gis/import-log` | `importLogId` | 导入日志 |
| `export-log` | `/gis/export-log` | `exportLogId` | 导出日志 |
| `change-log` | `/gis/change-log` | `changeLogId` | 变更日志 |

---

### Task 1: 前端写入权限和现有模式核对

**Files:**
- Read: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/AGENTS.md`
- Read: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/system/config/index.vue`
- Read: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/system/config/index.ts`
- Read: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/system/user/data.tsx`

**Interfaces:**
- Consumes: 已确认的设计文档 `docs/superpowers/specs/2026-06-17-gis-phase1-frontend-design.md`。
- Produces: 可写前端仓库、确认后的页面/API 模式、当前 git 基线。

- [ ] **Step 1: 核对前端仓库状态**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web status --short
```

Expected: 输出为空，或只有与本任务无关的用户改动。若存在相关 GIS 文件改动，先阅读并保留用户改动。

- [ ] **Step 2: 确认写权限**

Run:

```bash
mkdir -p /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis
mkdir -p /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared
```

Expected: exit 0。若因沙箱写权限失败，使用 `sandbox_permissions: "require_escalated"` 重新请求用户授权。

- [ ] **Step 3: 核对下载工具**

Run:

```bash
sed -n '1,220p' /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/helper.ts
sed -n '1,220p' /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/utils/file/export.ts
```

Expected: 明确 `commonExport` 和 `useBlobExport` 的参数结构。若模板下载 GET 不适配 `commonExport`，Task 2 的 `downloadGisTemplate` 需要直接使用 `alovaInstance.Get` 或项目已有 Blob 方法。

- [ ] **Step 4: 核对 Vben Modal 表单模式**

Run:

```bash
find /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/system -maxdepth 3 -type f -name '*modal.vue' -o -name '*drawer.vue'
```

Expected: 找到可参考的 Modal/Drawer 表单文件。后续 Modal 结构以最近似文件为准。

- [ ] **Step 5: 不提交本任务**

本任务只做目录创建和模式确认，不提交代码。

---

### Task 2: GIS 共享前端能力

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/common.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/options.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/render.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/import-modal.vue`

**Interfaces:**
- Consumes: Task 1 确认的 `commonExport`、`useBlobExport`、Modal 表单模式。
- Produces:
  - `downloadGisTemplate(url: string, fileName: string): Promise<void>`。
  - `uploadGisImport(url: string, file: File): Promise<unknown>`。
  - GIS 枚举选项常量和 `getGisOptionLabel(options, value)`。
  - `renderGisOption(options, value)`、`renderGisStatus(value)` 等列渲染工具。

- [ ] **Step 1: 编写共享工具测试**

Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts`

测试 `getGisOptionLabel` 已知值和未知值回退：

```ts
import { describe, expect, it } from 'vitest';

import { getGisOptionLabel, gisCommonStatusOptions } from '../options';

describe('GIS options', () => {
  it('returns label for known option value', () => {
    expect(getGisOptionLabel(gisCommonStatusOptions, '0')).toBe('启用');
  });

  it('falls back to raw value for unknown option value', () => {
    expect(getGisOptionLabel(gisCommonStatusOptions, 'UNKNOWN')).toBe(
      'UNKNOWN',
    );
  });
});
```

- [ ] **Step 2: 运行测试确认失败**

Run:

```bash
pnpm -F @vben/web-antd vitest run apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts
```

Expected: 测试失败，失败原因是 `../options` 不存在或 `getGisOptionLabel` 未导出。

- [ ] **Step 3: 实现 `options.ts`**

实现本地选项，选项值必须和后端枚举 `code` 一致。至少包含：

- `gisCommonStatusOptions`
- `gisRiverLevelOptions`
- `gisPipelineTypeOptions`
- `gisOutfallTypeOptions`
- `gisOutfallDischargeTypeOptions`
- `gisEmergencyPoolOwnerTypeOptions`
- `gisEmergencyPoolAvailableStatusOptions`
- `gisHydraulicFacilityTypeOptions`
- `gisPipelineNodeTypeOptions`
- `gisDeviceTypeOptions`
- `gisDeviceProtocolTypeOptions`
- `gisDeviceHealthStatusOptions`
- `gisDeviceBindTargetTypeOptions`
- `gisDeviceBindStatusOptions`
- `gisImportResultStatusOptions`
- `gisExportResultStatusOptions`
- `gisChangeOperationTypeOptions`
- `getGisOptionLabel`

- [ ] **Step 4: 实现 `render.tsx`**

提供 VxeGrid 可用的轻量渲染函数，避免每个页面重复写枚举展示。

- [ ] **Step 5: 实现 `common.ts`**

封装模板下载和导入上传，不绕过 `alovaInstance` 的 token、ClientID 和响应处理。

- [ ] **Step 6: 实现 `import-modal.vue`**

通用导入弹窗接收：

```ts
type ImportModalData = {
  importUrl: string;
  templateUrl: string;
  title: string;
  templateFileName: string;
};
```

导入成功后 emit `reload`。

- [ ] **Step 7: 运行验证**

Run:

```bash
pnpm -F @vben/web-antd run typecheck
```

Expected: exit 0，或失败只指向本任务新文件并修复到通过。

- [ ] **Step 8: 提交**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/api/gis/common.ts apps/web-antd/src/views/gisControl/_shared
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "feat: 增加GIS前端共享能力"
```

---

### Task 3: 9 类核心要素 API 和类型

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/enterprise/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/enterprise/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/outfall/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/outfall/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/emergency-pool/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/emergency-pool/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/river/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/river/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/hydraulic-facility/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/hydraulic-facility/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/pipeline/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/pipeline/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/pipeline-node/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/pipeline-node/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/monitor-device/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/monitor-device/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/device-bind/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/device-bind/model.d.ts`

**Interfaces:**
- Consumes: Task 2 `downloadGisTemplate`、`uploadGisImport`。
- Produces: 每个核心业务导出 `list`、`info`、`add`、`update`、`changeStatus`、`remove`、`export`、`template`、`import` API 函数和 VO/Form/Query 类型。

- [ ] **Step 1: 写 API 静态契约测试或类型契约文件**

优先使用 TypeScript 类型检查和 `rg` 静态核对。确保每个 API 文件包含：

```ts
List
Info
Add
Update
ChangeStatus
Remove
Export
Template
Import
```

- [ ] **Step 2: 创建 9 类 `model.d.ts`**

字段来自后端 BO/VO，主键和 ID 字段使用 `ID` 或 `ID | undefined`，日期字段使用 `string`，数值字段使用 `number`。

- [ ] **Step 3: 创建 9 类 `index.ts`**

函数命名使用业务名前缀，例如：

```ts
enterpriseList
enterpriseInfo
enterpriseAdd
enterpriseUpdate
enterpriseChangeStatus
enterpriseRemove
enterpriseExport
enterpriseTemplate
enterpriseImport
```

状态接口统一调用后端 `/status`，请求体包含主键和 `status`。

- [ ] **Step 4: 补齐设备绑定额外 API**

在 `device-bind/index.ts` 中额外导出：

```ts
deviceBindListByDevice(deviceId: ID)
deviceBindListByTarget(params: Pick<GisDeviceBindQuery, 'targetId' | 'targetType'>)
```

在 `monitor-device/index.ts` 中额外导出：

```ts
monitorDeviceBinds(deviceId: ID)
```

- [ ] **Step 5: 运行静态核对**

Run:

```bash
rg -n "ChangeStatus|Template|Import|Export" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis
rg -n "/gis/(enterprise|outfall|emergencyPool|river|hydraulicFacility|pipeline|pipelineNode|monitor-device|device-bind)" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis
```

Expected: 9 类核心要素均有完整函数和正确路由。

- [ ] **Step 6: 运行类型检查**

Run:

```bash
pnpm -F @vben/web-antd run typecheck
```

Expected: exit 0。

- [ ] **Step 7: 提交**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/api/gis
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "feat: 增加GIS一期核心要素接口"
```

---

### Task 4: 基础主数据页面

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/enterprise-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/river/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/river/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/river/river-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/pipeline-modal.vue`

**Interfaces:**
- Consumes: Task 2 shared helpers; Task 3 API/type modules.
- Produces: 企业、河道、管网三类页面，动态菜单组件路径可指向这些页面。

- [ ] **Step 1: 写页面类型契约**

确保 `data.tsx` 对应 `querySchema`、`columns`、`modalSchema` 都能被 TypeScript 引用。若已有页面无测试，使用 typecheck 作为红绿验证。

- [ ] **Step 2: 实现企业页面**

企业列表包含企业编号、企业名称、统一社会信用代码、行业、区域、联系人、状态、更新时间和操作。表单覆盖后端企业 BO 字段。

- [ ] **Step 3: 实现河道页面**

河道列表包含河道编号、河道名称、区域、河道等级、长度、管理单位、状态、更新时间和操作。表单覆盖后端河道 BO 字段。

- [ ] **Step 4: 实现管网页面**

管网列表包含管网编号、管网名称、管网类型、区域、总长度、管径、管材、状态、更新时间和操作。表单覆盖后端管网 BO 字段。

- [ ] **Step 5: 三类页面均实现工具栏**

每页包含新增、模板下载、导入、导出、批量删除按钮，并绑定后端权限。

- [ ] **Step 6: 三类页面均实现操作列**

每页包含详情、编辑、启用/禁用、删除、关联查看入口。

- [ ] **Step 7: 运行验证**

Run:

```bash
pnpm -F @vben/web-antd run typecheck
rg -n "gis:(enterprise|river|pipeline):(add|edit|remove|export|import|status)" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl
```

Expected: typecheck exit 0；权限核对返回三类页面对应按钮。

- [ ] **Step 8: 提交**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/enterprise apps/web-antd/src/views/gisControl/river apps/web-antd/src/views/gisControl/pipeline
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "feat: 增加GIS基础主数据页面"
```

---

### Task 5: 关联数据页面

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/outfall-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/emergency-pool-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/hydraulic-facility-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-modal.vue`

**Interfaces:**
- Consumes: Task 2 shared helpers; Task 3 API/type modules; Task 4 基础主数据页面模式。
- Produces: 排口、应急池、水利设施、排水节点四类关联数据页面。

- [ ] **Step 1: 实现排口页面**

查询字段包含排口编号、排口名称、企业 ID、河道 ID、区域、排口类型、排放类型、状态。表单覆盖后端排口 BO 字段。

- [ ] **Step 2: 实现应急池页面**

查询字段包含应急池编号、应急池名称、归属类型、企业 ID、区域、可用状态、状态。表单覆盖后端应急池 BO 字段。

- [ ] **Step 3: 实现水利设施页面**

查询字段包含设施编号、设施名称、设施类型、河道 ID、区域、远程控制支持、状态。表单覆盖后端水利设施 BO 字段。

- [ ] **Step 4: 实现排水节点页面**

查询字段包含节点编号、节点名称、节点类型、管网 ID、区域、状态。表单覆盖后端排水节点 BO 字段。

- [ ] **Step 5: 四类页面均实现工具栏和操作列**

工具栏包含新增、模板、导入、导出、批量删除。操作列包含详情、编辑、启用/禁用、删除、绑定设备、变更日志。

- [ ] **Step 6: 运行验证**

Run:

```bash
pnpm -F @vben/web-antd run typecheck
rg -n "gis:(outfall|emergencyPool|hydraulicFacility|pipelineNode):(add|edit|remove|export|import|status)" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl
```

Expected: typecheck exit 0；权限核对返回四类页面对应按钮。

- [ ] **Step 7: 提交**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/outfall apps/web-antd/src/views/gisControl/emergency-pool apps/web-antd/src/views/gisControl/hydraulic-facility apps/web-antd/src/views/gisControl/pipeline-node
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "feat: 增加GIS关联数据页面"
```

---

### Task 6: 监测设备和设备绑定页面

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/monitor-device-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/device-bind-modal.vue`

**Interfaces:**
- Consumes: Task 2 shared helpers; Task 3 API/type modules。
- Produces: 监测设备页面、设备绑定页面、解除绑定操作、按设备和按业务点位查看绑定入口。

- [ ] **Step 1: 实现监测设备页面**

查询字段包含设备编号、设备名称、设备类型、协议类型、健康状态、区域、状态。表格展示设备编号、名称、类型、协议、健康状态、最新采集时间、状态。

- [ ] **Step 2: 实现监测设备 Modal**

表单覆盖后端监测设备 BO 字段，包含安装日期和最新采集时间。

- [ ] **Step 3: 实现设备绑定页面**

查询字段包含设备 ID、目标类型、目标 ID、绑定状态。表格展示设备 ID、目标类型、目标 ID、绑定状态、绑定时间、解绑时间。

- [ ] **Step 4: 实现新增绑定 Modal**

表单覆盖后端设备绑定 BO 字段。编辑不作为主流程，绑定解除通过删除接口或解除接口语义处理；若后端只有 `DELETE /{bindIds}`，前端“解除绑定”调用 remove 并使用“解除绑定”文案。

- [ ] **Step 5: 实现绑定查看入口**

监测设备操作列提供“查看绑定”。核心业务点位页面的“绑定设备”入口可跳转到设备绑定页面并带目标类型、目标 ID 查询参数；若动态路由无法带参，则打开设备绑定筛选弹窗。

- [ ] **Step 6: 运行验证**

Run:

```bash
pnpm -F @vben/web-antd run typecheck
rg -n "gis:(monitor-device|device-bind):(add|edit|remove|export|import|status|list)" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl
```

Expected: typecheck exit 0；权限核对返回设备页面对应按钮。

- [ ] **Step 7: 提交**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/monitor-device apps/web-antd/src/views/gisControl/device-bind
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "feat: 增加GIS监测设备和绑定页面"
```

---

### Task 7: 日志 API 和页面

**Files:**
- Create: `apps/web-antd/src/api/gis/import-log/index.ts`
- Create: `apps/web-antd/src/api/gis/import-log/model.d.ts`
- Create: `apps/web-antd/src/views/gisControl/import-log/index.vue`
- Create: `apps/web-antd/src/views/gisControl/import-log/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/export-log/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/export-log/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/export-log/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/export-log/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/change-log/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/change-log/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/change-log/index.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/change-log/data.tsx`

**Interfaces:**
- Consumes: Task 2 `log-detail-modal.vue`。
- Produces: 三类只读日志页面，支持列表、详情、时间范围筛选。

- [ ] **Step 1: 创建 3 类日志 API 和类型**

每类日志只封装 `list` 和 `info`。不要新增后端不存在的新增、编辑、删除、导出接口。

- [ ] **Step 2: 实现导入日志页面**

查询字段包含导入类型、文件名、导入用户 ID、结果状态、导入时间范围。详情展示总数、成功数、失败数、错误文件地址和备注。

- [ ] **Step 3: 实现导出日志页面**

查询字段包含导出类型、导出用户 ID、结果状态、导出时间范围。详情展示导出条件、导出数量、文件地址和备注。

- [ ] **Step 4: 实现变更日志页面**

查询字段包含业务类型、业务 ID、操作类型、操作用户 ID、操作时间范围。详情展示变更前内容、变更后内容、操作 IP 和备注。

- [ ] **Step 5: 运行验证**

Run:

```bash
pnpm -F @vben/web-antd run typecheck
rg -n "/gis/(import-log|export-log|change-log)" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis
rg -n "gis:(import-log|export-log|change-log):(list|query)" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl
```

Expected: typecheck exit 0；日志 API 和权限均存在。

- [ ] **Step 6: 提交**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/api/gis/import-log apps/web-antd/src/api/gis/export-log apps/web-antd/src/api/gis/change-log apps/web-antd/src/views/gisControl/import-log apps/web-antd/src/views/gisControl/export-log apps/web-antd/src/views/gisControl/change-log apps/web-antd/src/views/gisControl/_shared/log-detail-modal.vue
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "feat: 增加GIS日志页面"
```

---

### Task 8: 关联入口收口和动态路由路径核对

**Files:**
- Modify: core pages from Tasks 4-6 as needed.
- Read: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/router`

**Interfaces:**
- Consumes: Tasks 4-7 页面和 API。
- Produces: 关联查看入口可用、动态路由组件路径文档化。

- [ ] **Step 1: 核对动态路由组件加载规则**

Run:

```bash
rg -n "views/|import.meta.glob|modules" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/router /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src -g '*.ts'
```

Expected: 找到动态路由组件路径解析规则，记录 GIS 页面应配置的组件路径。

- [ ] **Step 2: 补齐关联查看入口**

确保以下入口存在：

- 企业：排口、应急池、变更日志。
- 河道：排口、水利设施、变更日志。
- 管网：排水节点、变更日志。
- 监测设备：设备绑定。
- 排口、应急池、水利设施、管网、排水节点：绑定设备、变更日志。

- [ ] **Step 3: 增加组件路径说明文档**

Create or Modify:

`/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/README.md`

内容列出后端菜单可配置的组件路径，例如：

```md
enterprise/index
outfall/index
emergency-pool/index
river/index
hydraulic-facility/index
pipeline/index
pipeline-node/index
monitor-device/index
device-bind/index
import-log/index
export-log/index
change-log/index
```

实际路径格式以 Step 1 动态路由解析结果为准。

- [ ] **Step 4: 运行验证**

Run:

```bash
pnpm -F @vben/web-antd run typecheck
rg -n "查看排口|查看应急池|查看水利设施|查看排水节点|绑定设备|变更日志|查看绑定" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl
```

Expected: typecheck exit 0；关联入口文案均能搜到。

- [ ] **Step 5: 提交**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "feat: 完善GIS一期关联查看入口"
```

---

### Task 9: 端到端静态验收和 GIS 复盘

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: Tasks 2-8 完整前端改动。
- Produces: 验收结果、复盘记录、最终状态。

- [ ] **Step 1: 运行类型检查**

Run:

```bash
pnpm -F @vben/web-antd run typecheck
```

Expected: exit 0。

- [ ] **Step 2: 运行完整静态核对**

Run:

```bash
rg -n "/gis/" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis
rg -n "v-access:code=\\['gis:" /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl
find /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl -maxdepth 2 -name index.vue | sort
```

Expected: 12 类业务 API 路由存在；权限按钮覆盖核心操作；12 个后台管理页面存在。

- [ ] **Step 3: 运行构建**

```bash
pnpm build:antd
```

Expected: exit 0。

- [ ] **Step 4: 核对 git diff**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --stat HEAD~8..HEAD
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web status --short
```

Expected: diff 只包含 GIS 前端 API、页面和 README；工作区无未提交的本任务改动。

- [ ] **Step 5: 更新 GIS 复盘文档**

在后端仓库 `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md` 追加一条四段式记录：

- 现象：GIS 一期后端完成后，前端缺少后台管理页面和 API 模块。
- 根因：前后端仓库分离，一期后端计划未自动生成 Vben V5 前端代码。
- 解决方案：在 `nanda-gis-web` 按 Vben V5 模式补齐 12 类页面、API、导入导出和关联入口。
- 相关文件：列出 `apps/web-antd/src/api/gis`、`apps/web-antd/src/views/gisControl`。

- [ ] **Step 6: 更新 GIS 技能进度**

在后端仓库 `.codex/skills/gis/SKILL.md` 的“当前进度”追加 2026-06-17 前端一期完成记录；如有验证限制，追加到“已知问题”。

- [ ] **Step 7: 提交复盘文档**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis add .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md docs/superpowers/plans/2026-06-17-gis-phase1-frontend.md
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis commit -m "docs: 更新GIS一期前端计划和复盘"
```

---

## Self-Review

- Spec coverage: 本计划覆盖 9 类核心要素、3 类日志、导入导出、模板下载、状态切换、删除、设备绑定、关联查看、动态菜单路径说明和复盘要求。
- Placeholder scan: 本计划不包含 TBD、TODO、待定或未指定文件路径的实现步骤。
- Type consistency: 业务路径、主键和权限标识与后端 Controller 扫描结果保持一致；状态接口统一使用后端 `/status`，未采用生成模板中的 `/changeStatus`。
- Known risk: 前端仓库在当前沙箱 writable roots 之外，Task 1 明确要求写入失败时请求用户授权；模板下载 GET Blob 的具体封装需以 Task 1 读取的前端工具为准。
