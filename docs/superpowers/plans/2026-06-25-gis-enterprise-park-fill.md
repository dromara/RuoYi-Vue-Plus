# GIS Enterprise Park Fill Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** GIS 前端选择所属企业后，自动把企业 `deptId` 写入所属园区字段。

**Architecture:** 复用现有 `GisRelationSelector` 的完整行对象回调，在共享 helper 中处理企业行到 `deptId` 的表单写入。业务页面只在 schema 层接入动态 `componentProps`，不修改选择器通用交互。

**Tech Stack:** Vue 3、Vben Admin 5、TypeScript、Vitest、`antdv-next`。

## Global Constraints

- 不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`、`nanda-gis-web/apps/web-antd/src/views/gisControl/home` 或地图展示相关前端文件。
- 所属园区字段继续使用 `deptId`，展示名称继续使用 `deptName`。
- 多选查询字段 `enterpriseIds` 不推导单个园区。
- 前端测试使用 `NODE_PATH=node_modules node_modules/.bin/vitest run --dom ...`。

---

### Task 1: 共享企业带出园区 helper

**Files:**
- Create: `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/enterprise-park-fill.ts`
- Test: `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/enterprise-park-fill.test.ts`

**Interfaces:**
- Consumes: `GisRelationChangePayload` from `_shared/relation-selector`
- Produces: `fillParkDeptFromEnterprise(formApi, selectedEnterprise)` and `enterpriseParkFillComponentProps(formApi)`

- [x] **Step 1: Write the failing test**

```ts
await fillParkDeptFromEnterprise(formApi, { enterpriseId: 1001, deptId: 1761000000000000101 });
expect(formApi.setValues).toHaveBeenCalledWith({ deptId: 1761000000000000101 });
```

- [x] **Step 2: Run test to verify it fails**

Run: `NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/enterprise-park-fill.test.ts`
Expected: FAIL because `../enterprise-park-fill` cannot be resolved.

- [x] **Step 3: Write minimal implementation**

```ts
export async function fillParkDeptFromEnterprise(formApi, selectedEnterprise) {
  if (!Array.isArray(selectedEnterprise) && selectedEnterprise?.deptId) {
    await formApi.setValues({ deptId: selectedEnterprise.deptId });
  }
}
```

- [x] **Step 4: Run test to verify it passes**

Run: `NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/enterprise-park-fill.test.ts`
Expected: PASS.

### Task 2: 接入有单选所属企业的表单

**Files:**
- Modify: `nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/data.tsx`
- Modify: `nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/data.tsx`
- Modify: `nanda-gis-web/apps/web-antd/src/views/gisControl/marker/data.tsx`
- Test: `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts`
- Test: `nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`

**Interfaces:**
- Consumes: `enterpriseParkFillComponentProps(formApi)`
- Produces: enterprise selector `componentProps` with `{ target: 'enterprise', onChange }`

- [x] **Step 1: Write schema assertions**

```ts
expect(resolveComponentProps(getRelationField(outfallModalSchema, 'enterpriseId'), formApi)).toMatchObject({
  formApi,
  target: 'enterprise',
});
```

- [x] **Step 2: Implement schema hookup**

```ts
componentProps: (_formModel, formApi) =>
  enterpriseParkFillComponentProps(formApi),
```

- [x] **Step 3: Run target tests**

Run:
`NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`

Expected: PASS.
