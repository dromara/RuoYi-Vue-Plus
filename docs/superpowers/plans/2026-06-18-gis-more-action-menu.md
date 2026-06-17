# GIS More Action Menu Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 GIS 业务列表中除详情、编辑、删除外的操作统一收敛到“更多”下拉菜单。

**Architecture:** 复用企业管理的 `Dropdown` + `moreMenuItems` + `handleMoreMenuClick` 模式。页面原有动作函数保留，只改变入口位置；设备绑定的解除绑定改为更多菜单项并使用 `window.modal.confirm` 保留确认。

**Tech Stack:** Vue 3、TypeScript、Vben Admin V5、Ant Design Vue、Vxe Grid、Vitest。

## Global Constraints

- 默认使用中文维护 GIS 文档和验收记录。
- GIS 设计变更同步记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md`。
- GIS 一期阶段台账同步记录到 `docs/superpowers/gis-phase1/README.md`。
- 前端实现遵循 `nanda-gis-web/apps/web-antd/src/views/gisControl` 既有模式。
- 操作列只保留 `详情`、`编辑`、`删除` 三类基础按钮。

---

### Task 1: 回归测试约束更多菜单

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`

**Interfaces:**
- Consumes: GIS 页面 `index.vue`
- Produces: 非基础动作必须进入 `Dropdown` 的静态断言

- [x] **Step 1: Write failing test**

读取各业务 `index.vue`，提取 `action-button` 块，断言非基础动作文案不在直接按钮中，并断言页面包含 `Dropdown` 与 `moreMenuItems`。

- [x] **Step 2: Run red test**

Run: `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`

Expected: FAIL，当前河道、管网、排口、应急池、水利设施、排水节点、监测设备、设备绑定仍有非基础动作平铺。

Actual: FAIL，8 个页面失败，原因均为缺少 `moreMenuItems` / `Dropdown` 或非基础动作仍在直接 `action-button` 中。

### Task 2: 页面改造

**Files:**
- Modify: `river/index.vue`
- Modify: `pipeline/index.vue`
- Modify: `outfall/index.vue`
- Modify: `emergency-pool/index.vue`
- Modify: `hydraulic-facility/index.vue`
- Modify: `pipeline-node/index.vue`
- Modify: `monitor-device/index.vue`
- Modify: `device-bind/index.vue`
- Modify: corresponding `data.tsx`

**Interfaces:**
- Consumes: 原有 `handleRelated`、`handleBind`、`handleChangeLog`、`handleBinds`、`handleDelete`
- Produces: `moreMenuItems` 和 `handleMoreMenuClick`

- [x] **Step 1: Implement menus**

为每个页面引入 `MenuProps` 和 `Dropdown`，定义 `moreMenuItems`，将非基础 `action-button` 改为“更多”菜单项。设备绑定菜单项点击后使用确认弹窗调用 `handleDelete(row)`。

- [x] **Step 2: Reduce action width**

页面操作列宽度按企业管理收敛，保留基础按钮加“更多”所需宽度。

- [x] **Step 3: Run green test**

Run: `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`

Expected: PASS.

Actual: PASS，1 个测试文件、38 个测试通过。

### Task 3: 文档与验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase1/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: 实现和验证结果
- Produces: GIS 设计变更、阶段台账和复盘记录

- [x] **Step 1: Update records**

追加 GIS 更多菜单收敛记录，并写入当前进度和复盘。

- [x] **Step 2: Verify**

Run: `git diff --check`

Run: `git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check`

Run: `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`

Run: `pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/gisControl|src/api/gis|src/adapter/component"`

Actual: `git diff --check` 在 `nanda-gis` 和 `nanda-gis-web` 均无输出；GIS 操作列单测 38 个通过；GIS 路径类型检查过滤无输出。
