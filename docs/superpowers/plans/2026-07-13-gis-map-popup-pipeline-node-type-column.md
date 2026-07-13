# GIS Map Popup Pipeline Node Type Column Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show the actual translated node type in the pipeline popup's node list without changing other relation tables or backend APIs.

**Architecture:** Add a focused formatter that reads the existing relation summary and converts `nodeType` through the current GIS dictionary path. Add a dedicated `pipelineNodeColumns` definition in the drawer and select it only for the `pipelineNodes` tab.

**Tech Stack:** Vue 3, TypeScript, antdv-next Table, Vitest, pnpm 11.2.2.

## Global Constraints

- Modify only `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator`.
- Do not modify backend Java, SQL, API contracts, the real GIS map, or package dependencies.
- Preserve the user's current unstaged wording changes in `popup-config.ts` and `map-popup-detail-drawer.vue`.
- Preserve the user's current unstaged `vite.config.ts` change.
- Other relation tabs must continue using the generic `relationsColumns` definition.
- Empty node types display `-`; unknown dictionary values display the raw value.
- Use direct focused Vitest commands because `pnpm test:unit -- <file>` runs the repository-wide suite in this project.

---

## File Structure

- Modify `src/views/gisControl/map-popup-simulator/popup-formatters.ts`
  - Export node-type extraction and dictionary formatting for relation summary records.
- Modify `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
  - Add the dedicated node-list columns and select them only for `pipelineNodes`.
- Modify `src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts`
  - Verify Chinese summary key, compatibility key, dictionary label, and empty fallback.
- Modify `src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`
  - Protect the dedicated column definition and tab-specific column selection.

---

### Task 1: Display Actual Pipeline Node Type

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-formatters.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Test: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts`
- Test: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`

**Interfaces:**
- Consumes: `GisMapPopupSummary.summary`, `getMapPopupFieldValue`, and the current generic relation columns.
- Produces: `formatPipelineNodeType(record: GisMapPopupSummary): string` and `pipelineNodeColumns`.

- [ ] **Step 1: Write failing formatter tests**

Add `formatPipelineNodeType` to the imports in `map-popup-formatters.test.ts`, then add:

```ts
it('formats pipeline node type from relation summaries', () => {
  expect(
    formatPipelineNodeType({
      summary: { '节点类型': 'gis_pipeline_node_type-value' },
    }),
  ).toBe('gis_pipeline_node_type-label');
  expect(
    formatPipelineNodeType({
      summary: { nodeType: 'gis_pipeline_node_type-value' },
    }),
  ).toBe('gis_pipeline_node_type-label');
  expect(formatPipelineNodeType({ summary: {} })).toBe('-');
});
```

- [ ] **Step 2: Extend the failing drawer source test**

Add this test to `map-popup-base-drawer.test.ts`:

```ts
it('uses node type columns only for the pipeline node tab', () => {
  expect(source).toContain('const pipelineNodeColumns');
  expect(source).toContain("title: '节点类型'");
  expect(source).toContain('formatPipelineNodeType(record)');
  expect(source).toContain("tab.key === 'pipelineNodes'");
  expect(source).toContain('? pipelineNodeColumns');
  expect(source).toContain(': relationsColumns');
});
```

- [ ] **Step 3: Run tests and verify RED**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
```

Expected: FAIL because `formatPipelineNodeType` and `pipelineNodeColumns` do not exist.

- [ ] **Step 4: Implement node-type formatting**

Add `GisMapPopupSummary` to the type import in `popup-formatters.ts`:

```ts
import type {
  GisMapPopupFeatureDetail,
  GisMapPopupSummary,
} from '@/api/gis/map-popup-simulator/model';
```

Add this exported function after `formatDateRange`:

```ts
export function formatPipelineNodeType(record: GisMapPopupSummary) {
  const value = record.summary?.['节点类型'] ?? record.summary?.nodeType;
  return getMapPopupFieldValue(undefined, 'nodeType', value, {});
}
```

- [ ] **Step 5: Add dedicated node-list columns**

Add `GisMapPopupSummary` to the existing model type import in `map-popup-detail-drawer.vue`, import `formatPipelineNodeType` from `popup-formatters`, and add this definition after `relationsColumns`:

```ts
const pipelineNodeColumns = [
  { dataIndex: 'name', title: '名称', width: 240 },
  {
    key: 'nodeType',
    title: '节点类型',
    width: 120,
    customRender: ({ record }: { record: GisMapPopupSummary }) =>
      formatPipelineNodeType(record),
  },
  { dataIndex: 'code', title: '编号', width: 140 },
  { dataIndex: 'status', title: '状态', width: 100 },
  { dataIndex: 'longitude', title: '经度', width: 120 },
  { dataIndex: 'latitude', title: '纬度', width: 120 },
];
```

Replace the relation table column binding with:

```vue
:columns="
  tab.key === 'pipelineNodes' ? pipelineNodeColumns : relationsColumns
"
```

Do not alter the user's current tab-label wording changes located near `drawerTabLabels` and `MAP_POPUP_CONFIGS.PIPELINE.tabs`.

- [ ] **Step 6: Run focused tests and verify GREEN**

```bash
pnpm exec vitest run --dom \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
```

Expected: 2 test files pass with 11 tests.

- [ ] **Step 7: Run simulator and shared dictionary regression tests**

```bash
pnpm exec vitest run --dom \
  src/views/gisControl/map-popup-simulator/__tests__ \
  src/views/gisControl/_shared/__tests__/options.test.ts
```

Expected: all selected tests pass.

- [ ] **Step 8: Verify type and diff scope**

```bash
pnpm exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \
  | rg "map-popup-simulator" || true
git diff --check
git status --short
```

Expected: no `map-popup-simulator` type diagnostics; `git diff --check` has no output; the pre-existing unstaged files remain visible.

- [ ] **Step 9: Stage only this task's changes and commit**

Stage the clean formatter and test files directly:

```bash
git add \
  src/views/gisControl/map-popup-simulator/popup-formatters.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
```

Because `map-popup-detail-drawer.vue` already contains user changes, stage it interactively:

```bash
git add -p src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue
```

Select only the hunks that add `GisMapPopupSummary`, `formatPipelineNodeType`, `pipelineNodeColumns`, and the conditional `:columns` binding. Reject the pre-existing `drawerTabLabels` wording hunk. Then verify the staged diff:

```bash
git diff --cached --check
git diff --cached --name-only
git diff --cached -- src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue
```

The staged drawer diff must not contain changes from “实时监测数据” to “实时监测” or from “管网节点列表” to “管网节点”. Commit after confirming the boundary:

```bash
git commit -m "fix(gis): 展示管网节点类型"
```

- [ ] **Step 10: Verify user changes remain unstaged**

```bash
git status --short
git diff -- \
  src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
  src/views/gisControl/map-popup-simulator/popup-config.ts \
  vite.config.ts
```

Expected: the user's wording and Vite configuration changes remain in the worktree and were not included in the task commit.
