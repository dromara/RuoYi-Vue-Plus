# GIS Relation Selector Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 GIS 企业/河道 ID 输入改为可复用的弹窗选择器，并支持检索、单选/多选、完整行返回和回显。

**Architecture:** 在 `gisControl/_shared` 下新增资源配置与回显纯逻辑，再新增 Vue 选择器组件。通过 Vben 表单组件适配器注册 `GisRelationSelector`，业务页面只在 schema 中声明目标资源和是否多选。

**Tech Stack:** Vue 3、TypeScript、Ant Design Vue、Vben Form、Vitest、现有 GIS 企业/河道 API。

## Global Constraints

- 默认使用中文文档和中文用户可见文案。
- 前端不新增后端接口，复用 `/gis/enterprise` 与 `/gis/river` 现有列表和详情接口。
- 选择器提交值保持既有 `enterpriseId` / `riverId` 字段，不改变后端协议。
- 企业/河道检索能力必须与后端现有查询条件一致。
- `nanda-gis-web` 现有全量 typecheck 有既有基线问题，验收以 GIS 目标单测、diff 检查和 GIS 路径类型错误核对为准。

---

### Task 1: 共享资源配置和单元测试

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

**Interfaces:**
- Produces: `GisRelationTarget`, `GisRelationRow`, `getGisRelationResource(target)`, `formatGisRelationLabel(target, rowOrId)`, `normalizeGisRelationRows(value)`.

- [ ] **Step 1: Write failing tests**

```ts
import { describe, expect, it } from 'vitest';

import {
  formatGisRelationLabel,
  getGisRelationResource,
  normalizeGisRelationRows,
} from '../relation-selector';

describe('GIS relation selector helpers', () => {
  it('formats enterprise and river rows for display', () => {
    expect(formatGisRelationLabel('enterprise', { enterpriseCode: 'QY001', enterpriseName: '南京企业' })).toBe('南京企业 / QY001');
    expect(formatGisRelationLabel('river', { riverCode: 'HD001', riverName: '秦淮河' })).toBe('秦淮河 / HD001');
  });

  it('falls back to id text when row data is not available', () => {
    expect(formatGisRelationLabel('enterprise', 1001)).toBe('1001');
    expect(formatGisRelationLabel('river', '2002')).toBe('2002');
  });

  it('normalizes single and multiple selected rows', () => {
    expect(normalizeGisRelationRows(undefined)).toEqual([]);
    expect(normalizeGisRelationRows({ enterpriseId: 1 })).toEqual([{ enterpriseId: 1 }]);
    expect(normalizeGisRelationRows([{ riverId: 1 }, { riverId: 2 }])).toEqual([{ riverId: 1 }, { riverId: 2 }]);
  });

  it('exposes target-specific resource fields and search labels', () => {
    expect(getGisRelationResource('enterprise')).toMatchObject({
      codeField: 'enterpriseCode',
      idField: 'enterpriseId',
      nameField: 'enterpriseName',
      title: '选择企业',
    });
    expect(getGisRelationResource('river')).toMatchObject({
      codeField: 'riverCode',
      idField: 'riverId',
      nameField: 'riverName',
      title: '选择河道',
    });
  });
});
```

- [ ] **Step 2: Run test to verify it fails**

Run: `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

Expected: FAIL because `../relation-selector` does not exist.

- [ ] **Step 3: Implement helper module**

Implement the exports listed in the interface, mapping enterprise and river to their existing API functions and display fields.

- [ ] **Step 4: Run test to verify it passes**

Run: `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

Expected: PASS for 4 tests.

### Task 2: 选择器 Vue 组件和表单适配注册

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/adapter/component/index.ts`

**Interfaces:**
- Consumes: `getGisRelationResource`, `formatGisRelationLabel`, `normalizeGisRelationRows`.
- Produces: Vben form component `GisRelationSelector`.

- [ ] **Step 1: Implement component props and events**

Use props `target`, `multiple`, `value`, `selectedRows`, `placeholder`, `disabled`; emit `update:value`, `update:selectedRows`, and `change`.

- [ ] **Step 2: Implement modal table selection**

Use Ant Design Vue `Input`, `Select`, `Table`, `Modal`, `Button`, `Space`, `Tag` to render selected labels, search form, pagination and single/multiple selection.

- [ ] **Step 3: Register component**

Add `GisRelationSelector` to the app component adapter type map and component map so `component: 'GisRelationSelector'` can be used in Vben schemas.

- [ ] **Step 4: Run helper tests**

Run: `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

Expected: PASS.

### Task 3: 页面 schema 接入

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/data.tsx`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/data.tsx`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/data.tsx`

**Interfaces:**
- Consumes: Vben form component `GisRelationSelector`.
- Produces: 搜索区和新增/编辑弹窗不再直接输入企业/河道 ID。

- [ ] **Step 1: Replace outfall fields**

Replace query and modal schema `enterpriseId` and `riverId` `InputNumber` fields with `GisRelationSelector`, using labels `所属企业` and `接入河道`.

- [ ] **Step 2: Replace emergency pool fields**

Replace query and modal schema `enterpriseId` `InputNumber` fields with `GisRelationSelector`, using label `所属企业`.

- [ ] **Step 3: Replace hydraulic facility fields**

Replace query and modal schema `riverId` `InputNumber` fields with `GisRelationSelector`, using label `所属河道`.

- [ ] **Step 4: Verify target tests**

Run: `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`

Expected: PASS.

### Task 4: 文档、台账和最终验证

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase1/README.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: implementation and verification output.
- Produces: GIS 设计变更、一期台账和复盘记录。

- [ ] **Step 1: Update design change log**

Add a `GIS-CHANGE-0010` row describing the shared enterprise/river selector requirement and implementation.

- [ ] **Step 2: Update phase 1 ledger**

Add a frontend shared capability row for GIS relation selector and a verification record with the exact commands run.

- [ ] **Step 3: Run final checks**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts
pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0
```

Expected: diff check passes; Vitest target tests pass; typecheck may still report existing non-GIS baseline errors, but `src/views/gisControl` and `src/api/gis` must have no new errors.
