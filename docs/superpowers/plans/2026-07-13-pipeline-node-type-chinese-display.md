# 管网节点类型中文展示 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让管网模拟弹窗详情的“管网节点”列表在“节点类型”列直接展示 `summary.pipelineNodeName` 中文内容。

**Architecture:** 保留现有表格列与 `formatPipelineNodeType(record)` 接口，仅替换格式化函数读取的摘要字段。通过聚焦单元测试锁定 `pipelineNodeName` 为唯一数据源，并维持空值展示 `-` 的行为。

**Tech Stack:** Vue 3.5.39、TypeScript 6、Vitest 4、pnpm 11.2.2

## Global Constraints

- 不修改后端接口或摘要字段契约。
- 不修改其他模拟弹窗、管网节点详情页或管网节点管理页。
- 不调整表格列顺序、标题、宽度和样式。
- 保留用户现有的 `vite.config.ts` 修改，不暂存、不覆盖。

---

### Task 1: 改用中文节点名称展示节点类型

**Files:**
- Modify: `src/views/gisControl/map-popup-simulator/popup-formatters.ts:52-56`
- Test: `src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts:123-135`

**Interfaces:**
- Consumes: `GisMapPopupSummary.summary?: Record<string, unknown>`
- Produces: `formatPipelineNodeType(record: GisMapPopupSummary): string`

- [x] **Step 1: 将测试改为期望读取 `summary.pipelineNodeName`**

```ts
it('formats pipeline node type from the pipeline node name summary', () => {
  expect(
    formatPipelineNodeType({
      summary: { pipelineNodeName: '检查井' },
    }),
  ).toBe('检查井');
  expect(
    formatPipelineNodeType({
      summary: { nodeType: 'gis_pipeline_node_type-value' },
    }),
  ).toBe('-');
  expect(formatPipelineNodeType({ summary: {} })).toBe('-');
});
```

- [x] **Step 2: 运行聚焦测试并确认先失败**

Run:

```bash
pnpm test:unit src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts
```

Expected: FAIL，`formatPipelineNodeType` 对 `pipelineNodeName: '检查井'` 返回 `-`。

- [x] **Step 3: 实现最小字段切换**

```ts
export function formatPipelineNodeType(record: GisMapPopupSummary) {
  const value = record.summary?.pipelineNodeName;
  return isEmpty(value) ? '-' : String(value);
}
```

- [x] **Step 4: 运行格式化与抽屉聚焦测试**

Run:

```bash
pnpm test:unit src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
```

Expected: 两个测试文件全部 PASS。

- [ ] **Step 5: 运行类型检查**

执行记录：`pnpm typecheck` 被 TypeScript 6 的 `baseUrl` 弃用错误拦截；
临时传入 `--ignoreDeprecations 6.0` 后仍存在多个与本任务无关的仓库既有
类型错误，目标文件未出现在错误列表中。

Run:

```bash
pnpm typecheck
```

Expected: 命令退出码为 0，无 TypeScript 错误。

- [ ] **Step 6: 刷新并核对 codemap**

执行记录：`~/.config/opencode/skills/codemap/scripts/codemap.mjs` 在当前
环境不存在，无法刷新；命令未产生文件修改。

Run:

```bash
node ~/.config/opencode/skills/codemap/scripts/codemap.mjs changes --root ./
node ~/.config/opencode/skills/codemap/scripts/codemap.mjs update --root ./
git status --short
```

Expected: codemap 命令成功；状态中仅包含本任务文件、计划文档以及用户原有的 `vite.config.ts` 修改。

- [x] **Step 7: 提交实现**

```bash
git add src/views/gisControl/map-popup-simulator/popup-formatters.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts \
  docs/superpowers/plans/2026-07-13-pipeline-node-type-chinese-display.md
git commit -m "fix(gis): 展示管网节点中文类型"
```

提交前必须用 `git diff --cached --name-only` 确认不包含 `vite.config.ts`。
