# Map Popup Detail Card Theme Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将地图弹窗详情卡片的亮色背景调整为 `#F1F7FE`，并在暗色主题下使用 antdv-next 的主题背景色。

**Architecture:** 只修改 `map-popup-detail-drawer.vue` 的局部 scoped 样式，通过默认规则提供亮色背景，并使用 `:global(html.dark)` 命中应用现有暗色主题根类。现有边框、文字、圆角和间距保持不变。

**Tech Stack:** Vue 3 SFC、scoped CSS、antdv-next CSS Token、Vitest

## Global Constraints

- 亮色背景必须精确使用 `#F1F7FE`。
- 暗色背景必须使用 `var(--ant-color-primary-bg)`，不得硬编码暗色值。
- 改动仅限地图弹窗详情卡片及其聚焦测试，不改变其他卡片或抽屉区域。
- 使用项目固定的 pnpm 11 命令执行验证。

---

### Task 1: 调整详情卡片主题背景

**Files:**

- Modify: `src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`
- Modify: `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue:638`

**Interfaces:**

- Consumes: 应用根节点的 `html.dark` 主题类和 antdv-next 提供的 `--ant-color-primary-bg` CSS Token。
- Produces: `.map-popup-detail-card` 的亮色背景以及暗色主题覆盖规则。

- [ ] **Step 1: 添加主题样式源码测试**

在 `map-popup-base-drawer.test.ts` 的 `describe` 中加入：

```ts
it('uses a light blue card background with a dark theme token override', () => {
  expect(source.toLowerCase()).toContain('background: #f1f7fe;');
  expect(source).toContain(':global(html.dark) .map-popup-detail-card');
  expect(source).toContain('background: var(--ant-color-primary-bg);');
});
```

- [ ] **Step 2: 运行测试并确认先失败**

Run: `pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`

Expected: 新增用例失败，提示源码中不存在 `background: #f1f7fe;`。

- [ ] **Step 3: 实现亮色背景与暗色覆盖**

将组件样式更新为：

```css
.map-popup-detail-card {
  padding: 12px;
  background: #f1f7fe;
  border: 1px solid var(--ant-color-border);
  border-radius: 6px;
}

:global(html.dark) .map-popup-detail-card {
  background: var(--ant-color-primary-bg);
}
```

- [ ] **Step 4: 运行聚焦测试并确认通过**

Run: `pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`

Expected: 该测试文件全部通过。

- [ ] **Step 5: 运行样式相关验证并刷新 codemap**

Run: `pnpm exec prettier src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts --check`

Run: `pnpm exec eslint src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`

Run: `pnpm exec stylelint src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`

Expected: 三个命令退出码均为 0。

Run: `node ~/.config/opencode/skills/codemap/scripts/codemap.mjs changes --root ./`

Expected: 命令成功输出本次变更分析。

Run: `node ~/.config/opencode/skills/codemap/scripts/codemap.mjs update --root ./`

Expected: codemap 状态刷新完成；若生成无关深层 codemap 文件，不纳入提交。

- [ ] **Step 6: 复核并提交实现**

Run: `git diff --check && git diff -- src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`

Expected: 无空白错误，diff 仅包含测试断言和两条背景规则。

```bash
git add src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts \
  docs/superpowers/plans/2026-07-13-map-popup-detail-card-theme.md
git commit -m "style(gis): 适配地图详情卡片明暗主题背景"
```
