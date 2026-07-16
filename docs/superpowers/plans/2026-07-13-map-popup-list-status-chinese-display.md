# 模拟弹窗列表状态中文展示 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让模拟弹窗详情中的通用关系列表、管网节点列表和附近设施列表统一显示 GIS 状态中文标签。

**Architecture:** 保留现有三组 antdv-next Table 列结构，直接将每个状态列的 `render` 指向共享 `renderGisStatus`。接口数据保持原样，由既有 `gis_common_status` 字典把 `0/1` 渲染为“启用/禁用”。

**Tech Stack:** Vue 3.5.39、TypeScript 6、antdv-next 1.4.1、Vitest 4、pnpm 11.2.2

## Global Constraints

- 不修改后端接口或状态字段。
- 不处理当前无数据的实时监测占位表。
- 不处理设备清单的在线或健康状态，该字段使用不同字典语义。
- 不修改模拟弹窗之外的业务页面。

---

### Task 1: 统一三类列表状态渲染

**Files:**
- Modify: `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue:117-152`
- Test: `src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts:43-51`

**Interfaces:**
- Consumes: `renderGisStatus(value?: null | number | string)`
- Produces: `relationsColumns`、`pipelineNodeColumns`、`nearbyColumns` 中统一的 `render: renderGisStatus`

- [x] **Step 1: 编写覆盖三类列表的失败测试**

将现有管网节点状态测试替换为：

```ts
it('renders all populated relation status columns with the GIS common status dictionary', () => {
  const statusColumnSources = [
    source.slice(
      source.indexOf('const relationsColumns'),
      source.indexOf('const pipelineNodeColumns'),
    ),
    source.slice(
      source.indexOf('const pipelineNodeColumns'),
      source.indexOf('const nearbyColumns'),
    ),
    source.slice(
      source.indexOf('const nearbyColumns'),
      source.indexOf('const drawerTabLabels'),
    ),
  ];

  expect(source).toContain("from '../_shared/render'");
  statusColumnSources.forEach((columnSource) => {
    expect(columnSource).toContain('render: renderGisStatus');
  });
});
```

- [x] **Step 2: 运行测试并确认先失败**

Run:

```bash
pnpm test:unit src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
```

Expected: FAIL；通用关系列表和附近设施列表没有 `render: renderGisStatus`，管网节点列表仍使用包装函数。

- [x] **Step 3: 将三个状态列统一为共享渲染器**

在 `relationsColumns`、`pipelineNodeColumns` 和 `nearbyColumns` 中分别使用以下状态列：

```ts
{
  dataIndex: 'status',
  render: renderGisStatus,
  title: '状态',
  width: 100,
}
```

保留现有导入：

```ts
import { renderGisStatus } from '../_shared/render';
```

- [x] **Step 4: 运行聚焦测试**

Run:

```bash
pnpm test:unit src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts
```

Expected: 两个测试文件全部 PASS。

- [x] **Step 5: 运行目标文件 ESLint 和差异检查**

Run:

```bash
pnpm exec eslint src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
git diff --check
```

Expected: 两条命令退出码均为 0。

- [ ] **Step 6: 尝试刷新 codemap**

执行记录：当前环境缺少
`~/.config/opencode/skills/codemap/scripts/codemap.mjs`，两条命令均返回
`MODULE_NOT_FOUND`，未产生 codemap 修改。

Run:

```bash
node ~/.config/opencode/skills/codemap/scripts/codemap.mjs changes --root ./
node ~/.config/opencode/skills/codemap/scripts/codemap.mjs update --root ./
```

Expected in the current environment: 两条命令因脚本不存在返回 `MODULE_NOT_FOUND`，且不产生 codemap 修改；在脚本恢复后应重新运行并要求退出码为 0。

- [x] **Step 7: 提交实现**

```bash
git add src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts \
  docs/superpowers/plans/2026-07-13-map-popup-list-status-chinese-display.md
git commit -m "fix(gis): 统一模拟弹窗列表中文状态"
```

提交前运行 `git diff --cached --name-only`，确认只包含上述三个文件。
