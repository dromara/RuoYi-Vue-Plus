# GIS 前端移除三期共享 CRUD 与共享搜索表单实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 GIS 前端所有 `Phase3CrudPage` 和 `GisNativeSearchForm` 使用迁移为页面/模块独立的原生 Antdv/VXE 实现，并删除两个共享组件。

**Architecture:** 10 个三期 CRUD 页面各自内联分页查询、选择、增删改、详情、状态、轮询和特殊操作；所有 GIS 搜索模块各自维护 `*-search.vue`，直接使用原生 `Form`、输入控件和 `SearchButtonGroup`。保留 `GisNativeForm` 作为编辑/写入表单能力，不新增替代共享 CRUD/搜索组件。

**Tech Stack:** Vue 3、TypeScript、Vite、antdv-next、VXE Table、Vitest、ESLint、pnpm。

## Global Constraints

- 前端仓库为 `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`，后端文档仓库为 `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`。
- 遵循 `nanda-gis-web-ai-coding`：页面使用原生 `VxeGrid`、Antdv 表单和 GIS 本地选择器，不回退到 `@/adapter/form`、`@/adapter/vxe-table`、`useVbenForm` 或 `useVbenVxeGrid`。
- 保留 `GisNativeForm`、关系选择器、`SearchButtonGroup`、`tableSeachClass` 和既有 API/权限/字典契约。
- 所有测试先写失败测试并确认失败，再写实现；每个任务完成后运行最小有效验证。
- 不修改后端 API、数据库、菜单、权限码和业务字段。
- GIS 设计变更追加到 `docs/superpowers/GIS-DESIGN-CHANGES.md`，三期台账更新 `docs/superpowers/gis-phase3/README.md`，开发复盘追加到 `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`，并在 `.codex/skills/gis/SKILL.md` 更新当前进度/已知问题。

---

### Task 1: 建立迁移契约测试

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/_shared/__tests__/native-search-migration.test.ts`

**Interfaces:**
- Consumes: 现有 GIS 页面路径、三期 10 个 CRUD 模块和 15 个现有搜索模块。
- Produces: 能在共享文件仍存在时失败的残留扫描与本地搜索组件结构约束。

- [ ] **Step 1: 写迁移失败测试**

在契约测试中读取 `src/views/gisControl` 源文件，断言：

```ts
expect(allSource).not.toContain('Phase3CrudPage');
expect(allSource).not.toContain('GisNativeSearchForm');
expect(allSource).not.toContain('phase3-crud-page.vue');
expect(allSource).not.toContain('_shared/native-search-form.vue');
```

同时为 10 个三期页面断言存在本地搜索组件引用，为每个新增搜索文件断言包含 `SearchButtonGroup`、`Form` 和 `emit('submit'`。

- [ ] **Step 2: 运行测试确认失败**

运行：

```bash
pnpm exec vitest run --dom src/views/gisControl/phase3/__tests__/phase3-contract.test.ts src/views/gisControl/_shared/__tests__/native-search-migration.test.ts
```

预期：FAIL，原因是现有页面仍引用共享 CRUD/搜索组件。

- [ ] **Step 3: 提交测试基线**

```bash
git add src/views/gisControl/phase3/__tests__/phase3-contract.test.ts src/views/gisControl/_shared/__tests__/native-search-migration.test.ts
git commit -m "test(gis): 增加前端共享组件移除契约"
```

### Task 2: 提取独立搜索表单实现

**Files:**
- Modify: `nanda-gis-web/src/views/gisControl/change-log/change-log-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/device-bind/device-bind-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/emergency-pool/emergency-pool-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/enterprise/enterprise-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/export-log/export-log-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/hydraulic-facility/hydraulic-facility-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/import-log/import-log-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/marker/marker-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/monitor-device/monitor-device-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/outfall/outfall-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/pipeline-node/pipeline-node-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/pipeline/pipeline-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/river/river-search.vue`
- Modify: `nanda-gis-web/src/views/gisControl/topology-edge/topology-edge-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/device-raw-data/device-raw-data-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/device-collect-task/device-collect-task-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/warning-record/warning-record-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/device-control-action/device-control-action-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/device-access-config/device-access-config-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/warning-rule/warning-rule-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/device-metric-config/device-metric-config-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/mqtt-topic-rule/mqtt-topic-rule-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/control-command/control-command-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/video-channel/video-channel-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/dashboard/dashboard-search.vue`
- Create: `nanda-gis-web/src/views/gisControl/monitor-data/monitor-data-search.vue`
- Test: 对应模块已有 schema 测试及 `native-search-migration.test.ts`

**Interfaces:**
- Consumes: 各模块已有 `querySchema`/`data.tsx`、`GisRelationSelector`、字典 options 和 `formatDateTime`。
- Produces: 每个搜索组件暴露 `getValues(): Promise<Record<string, any>>`、`resetFields()`，发出 `submit`/`reset` 事件。

- [ ] **Step 1: 写时间映射和组件契约失败测试**

为 `device-raw-data`（`receiveTimeRange -> params.beginTime/params.endTime`）和 `dashboard`（`timeRange -> beginTime/endTime`）增加源码/行为断言：有效范围生成格式化开始结束字段，空范围删除范围字段。

- [ ] **Step 2: 运行搜索测试确认失败**

```bash
pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/native-search-migration.test.ts src/views/gisControl/device-raw-data/__tests__ src/views/gisControl/dashboard/__tests__
```

预期：FAIL，因为新增本地搜索组件尚不存在，已有组件仍仅包装共享搜索表单。

- [ ] **Step 3: 实现本地搜索组件**

每个组件采用以下结构，按本模块 schema 替换 `schema` 数组：

```vue
<script setup lang="ts">
import { computed, ref } from 'vue';
import { SearchButtonGroup } from '@/components/table';
import { tableSeachClass } from '@/components/vxe-table';
import { formatDateTime } from '@/utils';
import { Card, Form } from 'antdv-next';
import { DatePicker, Input, Select } from 'antdv-next';

const model = ref<Record<string, any>>({});
const collapsed = ref(false);
const emit = defineEmits<{ reset: []; submit: [Record<string, any>]; }>();

function getValues() {
  const values = { ...model.value };
  const range = values.timeRange;
  if (Array.isArray(range) && range.length >= 2) {
    values.beginTime = formatDateTime(range[0]);
    values.endTime = formatDateTime(range[1]);
  }
  delete values.timeRange;
  return values;
}

function handleSubmit() { emit('submit', getValues()); }
function handleReset() { model.value = {}; emit('reset'); }
defineExpose({ getValues, resetFields: handleReset });
</script>

<template>
  <Card size="small">
    <Form @keydown.enter.prevent="handleSubmit">
      <div :class="tableSeachClass">
        <!-- 本模块原生 Form.Item 和控件 -->
        <SearchButtonGroup v-model:collapsed="collapsed" @reset="handleReset" @submit="handleSubmit" />
      </div>
    </Form>
  </Card>
</template>
```

实际实现必须按 antdv-next 的 `Form.Item`、`Select`、`DatePicker.RangePicker` 和关系选择器写法完成，不得保留 `GisNativeSearchForm` 或重新引入 `GisNativeForm` 作为搜索容器。

- [ ] **Step 4: 运行搜索组件测试确认通过**

```bash
pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/native-search-migration.test.ts
pnpm exec eslint src/views/gisControl --ext .vue,.ts,.tsx
```

- [ ] **Step 5: 提交搜索迁移**

```bash
git add src/views/gisControl
git commit -m "refactor(gis): 页面独立使用原生搜索表单"
```

### Task 3: 迁移三期只读与基础 CRUD 页面

**Files:**
- Modify: `nanda-gis-web/src/views/gisControl/device-raw-data/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/device-collect-task/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/warning-record/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/video-channel/index.vue`
- Modify: 对应本地 `*-search.vue`

**Interfaces:**
- Consumes: Task 2 搜索组件、各模块现有 API、schema、columns 和业务弹窗。
- Produces: 页面本地 `gridOptions`、`tableRef`、`checkedRows`、详情/编辑 modal、行操作和 `query/reload`。

- [ ] **Step 1: 为页面原生结构增加失败断言**

断言每个页面包含 `Page`、`VxeGrid`、`useTableQuery`、对应本地 `<ModuleName>SearchForm` 组件名和 `GisNativeForm`（仅有编辑表单的页面），且不包含 `Phase3CrudPage`。

- [ ] **Step 2: 逐页内联 CRUD 生命周期**

从 `phase3-crud-page.vue` 迁移以下逻辑到页面：

```ts
const tableRef = useTemplateRef(...);
const searchFormRef = ref<InstanceType<typeof LocalSearchForm>>();
const { query, reload } = useTableQuery(searchFormRef, tableRef, syncCheckedRows);
const gridOptions = withDefaultVxeGridOptions({ proxyConfig: { ajax: { query } }, ... });
```

只读页面保留详情 modal；有 `formSchema` 的页面保留新增/编辑 modal；所有页面直接在模板中渲染本地搜索组件和 `VxeGrid`。

- [ ] **Step 3: 逐页运行聚焦测试**

```bash
pnpm exec vitest run --dom src/views/gisControl/device-raw-data src/views/gisControl/device-collect-task src/views/gisControl/warning-record src/views/gisControl/video-channel
```

- [ ] **Step 4: 提交第一组页面**

```bash
git add src/views/gisControl/device-raw-data src/views/gisControl/device-collect-task src/views/gisControl/warning-record src/views/gisControl/video-channel
git commit -m "refactor(gis): 三期基础页面移除共享CRUD"
```

### Task 4: 迁移三期配置与控制页面

**Files:**
- Modify: `nanda-gis-web/src/views/gisControl/device-control-action/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/device-access-config/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/warning-rule/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/device-metric-config/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/mqtt-topic-rule/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/control-command/index.vue`
- Modify: 对应本地 `*-search.vue`

**Interfaces:**
- Consumes: Task 2 搜索组件、各模块 `formSchema` 和业务特殊 action。
- Produces: 保持配置 CRUD、状态切换、测试连接、上报记录清理、批量/更多操作和执行日志抽屉的页面独立实现。

- [ ] **Step 1: 为特殊交互增加失败断言**

保留并断言以下源码契约：

```ts
expect(accessPage).toContain('deviceRawDataRemoveByAccessConfig');
expect(warningPage).toContain('batch-process');
expect(controlPage).toContain('ControlCommandExecuteLogsDrawerComponent');
expect(controlPage).toContain("key: 'executeLogs'");
```

- [ ] **Step 2: 内联表格、弹窗和操作逻辑**

每页复制共享组件中与自身 config 对应的逻辑，并将 `config.*` 改为本地常量/函数；保留 `GisNativeForm` 作为编辑表单，保留 `Descriptions` 详情和 `ApiSwitch` 状态列。

- [ ] **Step 3: 运行特殊页面聚焦测试和 ESLint**

```bash
pnpm exec vitest run --dom src/views/gisControl/device-control-action src/views/gisControl/device-access-config src/views/gisControl/warning-rule src/views/gisControl/device-metric-config src/views/gisControl/mqtt-topic-rule src/views/gisControl/control-command
pnpm exec eslint src/views/gisControl/device-control-action src/views/gisControl/device-access-config src/views/gisControl/warning-rule src/views/gisControl/device-metric-config src/views/gisControl/mqtt-topic-rule src/views/gisControl/control-command --ext .vue,.ts,.tsx
```

- [ ] **Step 4: 提交配置和控制页面**

```bash
git add src/views/gisControl/device-control-action src/views/gisControl/device-access-config src/views/gisControl/warning-rule src/views/gisControl/device-metric-config src/views/gisControl/mqtt-topic-rule src/views/gisControl/control-command
git commit -m "refactor(gis): 三期配置与控制页面独立化"
```

### Task 5: 迁移监测数据与看板并删除共享文件

**Files:**
- Modify: `nanda-gis-web/src/views/gisControl/monitor-data/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/dashboard/index.vue`
- Delete: `nanda-gis-web/src/views/gisControl/phase3/shared/phase3-crud-page.vue`
- Delete: `nanda-gis-web/src/views/gisControl/phase3/shared/types.ts`
- Delete: `nanda-gis-web/src/views/gisControl/_shared/native-search-form.vue`

**Interfaces:**
- Consumes: Task 2 本地搜索组件；监测数据已有原生表格、写入表单和 raw detail 逻辑；看板已有查询 schema 和统计加载逻辑。
- Produces: `monitor-data-search.vue` 与 `dashboard-search.vue` 独立工作，所有共享文件无生产/测试引用。

- [ ] **Step 1: 清理监测数据和看板共享搜索引用**

把 `searchFormRef` 类型改为本地搜索组件实例，保留 `resolveQueryFormValues` 的兼容行为或改为本地 `getValues()` 直接提交；确保 `monitor-data` 的分页、tab、手工写入/模拟写入、详情弹窗不受影响。

- [ ] **Step 2: 删除共享实现前执行残留扫描**

```bash
rg -n --hidden --glob '!node_modules' --glob '!dist' "Phase3CrudPage|phase3-crud-page\.vue|GisNativeSearchForm|_shared/native-search-form\.vue|phase3/shared/types" src
```

预期只剩测试中待删除的旧断言；先全部更新测试，再执行删除。

- [ ] **Step 3: 删除共享文件并确认无引用**

使用 `apply_patch` 删除三个共享文件；随后执行相同 `rg`，预期无输出。若 `types.ts` 仍有非测试引用，先将其类型拆到对应页面或本地类型声明后再删除。

- [ ] **Step 4: 运行三期契约和全部搜索测试**

```bash
pnpm exec vitest run --dom src/views/gisControl/phase3 src/views/gisControl/_shared src/views/gisControl/dashboard src/views/gisControl/monitor-data
```

- [ ] **Step 5: 提交并删除共享实现**

```bash
git add src/views/gisControl
git commit -m "refactor(gis): 删除三期CRUD和共享搜索组件"
```

### Task 6: 清理旧结构测试并完成全量验证

**Files:**
- Modify: `nanda-gis-web/src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts`
- Modify: `nanda-gis-web/src/views/gisControl/mqtt-topic-rule/__tests__/mqtt-topic-rule-schema.test.ts`
- Modify: `nanda-gis-web/src/views/gisControl/control-command/__tests__/control-command-progress.test.ts`
- Modify: `nanda-gis-web/src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`
- Modify: 受迁移影响的各模块 schema 测试

- [ ] **Step 1: 替换旧共享组件断言**

将 warning/control 测试中读取共享 CRUD 源码的断言改为读取目标页面，验证行操作确认、批量选择、特殊操作和权限仍在页面内；mqtt 测试改为验证本地搜索组件和页面状态列。

- [ ] **Step 2: 运行聚焦 Vitest、ESLint 与类型检查**

```bash
pnpm test:unit -- src/views/gisControl
pnpm exec eslint src/views/gisControl --ext .vue,.ts,.tsx
pnpm typecheck
git diff --check
```

记录全量 typecheck 中已有的地图/大屏/workflow 基线错误，不把与本次改动无关的错误误报为迁移失败。

- [ ] **Step 3: 最终残留和边界扫描**

```bash
rg -n --hidden --glob '!node_modules' --glob '!dist' "Phase3CrudPage|phase3-crud-page\.vue|GisNativeSearchForm|_shared/native-search-form\.vue|@/adapter/form|@/adapter/vxe-table|useVbenForm|useVbenVxeGrid" src/views/gisControl
```

预期无输出。

- [ ] **Step 4: 更新文档和台账**

追加全局设计变更、三期任务台账、`GIS-INTEGRATION-PITFALLS.md` 四段式复盘和 `.codex/skills/gis/SKILL.md` 当前进度，记录迁移范围、重复代码成本、搜索时间映射陷阱和验证结果。

- [ ] **Step 5: 提交文档与验收结果**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md docs/superpowers/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
git commit -m "docs(gis): 记录前端原生页面迁移验收"
```
