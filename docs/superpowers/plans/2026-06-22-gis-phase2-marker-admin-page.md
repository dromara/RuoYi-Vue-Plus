# GIS 二期第 12 步标注点后台 CRUD Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `nanda-gis-web` 新增标注点后台管理页面，用表格、查询表单、新增/编辑表单、详情弹窗和处理状态操作接入已完成的 `/gis/marker` 后端接口。

**Architecture:** 前端复用一期 GIS 后台页面模式：`api/gis/marker` 负责接口封装，`views/gisControl/marker/data.tsx` 负责查询表单、列表列和表单 schema，`marker-modal.vue` 负责新增/编辑，`marker-detail-modal.vue` 负责只读详情，`index.vue` 负责编排表格、操作按钮和状态修改。后端接口、菜单 SQL 和权限码优先复用已有实现，不改 GIS 地图页和地图 API 前端目录。

**Tech Stack:** Vue 3、TypeScript、Vben Admin 5、Vxe Table、antdv-next、Vitest、RuoYi-Plus GIS 后端、Java 25。

## Global Constraints

- 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home`。
- 不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`。
- 不实现地图点选、地图绘制、地图弹窗、地图定位、高亮、图层联动或测量工具。
- 所属企业选择复用 `GisRelationSelector`，不直接使用 `InputNumber` 手输企业 ID。
- 标注类型、处理状态、可见范围和通用状态均使用后端字典展示。
- GIS 相关后端验证使用 JDK25。
- Git 提交信息使用中文。

---

## File Structure

- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/packages/constants/src/dict-enum.ts`
  增加 `GIS_MARKER_TYPE`、`GIS_MARKER_PROCESS_STATUS`、`GIS_MARKER_VISIBILITY_SCOPE`。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/options.ts`
  将标注字典加入 `gisDictTypes`，导出标注字典 options。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts`
  约束标注字典被纳入 GIS 字典集合。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/model.d.ts`
  定义 `GisMarkerVO`、`GisMarkerForm`、`GisMarkerQuery`。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/index.ts`
  封装列表、详情、新增、编辑、处理状态修改、删除接口。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/data.tsx`
  定义标注点查询表单、列表列、弹窗表单 schema 和详情字段。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-modal.vue`
  新增/编辑标注点弹窗。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`
  标注点只读详情弹窗。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/index.vue`
  标注点后台列表页。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts`
  源码级测试接口封装路径和方法。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`
  源码级测试 schema、字段、权限码和不触碰地图目录。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
  第 12 步实现完成后回填提交和验证。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
  第 12 步实现完成后回填提交和验收记录。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
  追加当前进度。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
  追加四段式复盘。

---

### Task 1: 标注字典和 API 契约

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/packages/constants/src/dict-enum.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/options.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts`

**Interfaces:**
- Consumes: Existing backend routes `GET /gis/marker/list`、`GET /gis/marker/{markerId}`、`POST /gis/marker`、`PUT /gis/marker`、`PUT /gis/marker/status`、`DELETE /gis/marker/{markerIds}`.
- Produces:
  - `markerList(params?: GisMarkerQuery): Promise<PageResult<GisMarkerVO>>`
  - `markerInfo(markerId: ID): Promise<GisMarkerVO>`
  - `markerAdd(data: GisMarkerForm): Promise<void>`
  - `markerUpdate(data: GisMarkerForm): Promise<void>`
  - `markerChangeProcessStatus(data: Pick<GisMarkerForm, 'markerId' | 'processStatus'>): Promise<void>`
  - `markerRemove(markerIds: IDS): Promise<void>`
  - `gisMarkerTypeOptions`、`gisMarkerProcessStatusOptions`、`gisMarkerVisibilityScopeOptions`

- [ ] **Step 1: Write failing dictionary test**

Update `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts` imports:

```ts
import {
  getGisOptionLabel,
  gisCommonStatusOptions,
  gisDictTypes,
  gisMarkerProcessStatusOptions,
  gisMarkerTypeOptions,
  gisMarkerVisibilityScopeOptions,
  gisRiverLevelOptions,
} from '../options';
```

Update the first test body:

```ts
it('uses backend dictionary data for GIS options', () => {
  expect(gisCommonStatusOptions[0]?.value).toBe('gis_common_status-value');
  expect(gisRiverLevelOptions[0]?.value).toBe('gis_river_level-value');
  expect(gisMarkerTypeOptions[0]?.value).toBe('gis_marker_type-value');
  expect(gisMarkerProcessStatusOptions[0]?.value).toBe(
    'gis_marker_process_status-value',
  );
  expect(gisMarkerVisibilityScopeOptions[0]?.value).toBe(
    'gis_marker_visibility_scope-value',
  );
  expect(gisDictTypes).toContain('gis_change_operation_type');
  expect(gisDictTypes).toContain('gis_marker_type');
  expect(gisDictTypes).toContain('gis_marker_process_status');
  expect(gisDictTypes).toContain('gis_marker_visibility_scope');
});
```

- [ ] **Step 2: Write failing marker API source test**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { dirname, resolve } from 'node:path';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const webAntdSrc = resolve(testDir, '..', '..', '..', '..');
const markerApi = readFileSync(
  resolve(webAntdSrc, 'api/gis/marker/index.ts'),
  'utf8',
);
const markerModel = readFileSync(
  resolve(webAntdSrc, 'api/gis/marker/model.d.ts'),
  'utf8',
);

describe('GIS marker api contract', () => {
  it('wraps marker backend endpoints', () => {
    expect(markerApi).toContain("list = '/gis/marker/list'");
    expect(markerApi).toContain("root = '/gis/marker'");
    expect(markerApi).toContain("status = '/gis/marker/status'");
    expect(markerApi).toContain('export function markerList');
    expect(markerApi).toContain('export function markerInfo');
    expect(markerApi).toContain('export function markerAdd');
    expect(markerApi).toContain('export function markerUpdate');
    expect(markerApi).toContain('export function markerChangeProcessStatus');
    expect(markerApi).toContain('export function markerRemove');
  });

  it('exposes marker model fields used by the admin page', () => {
    expect(markerModel).toContain('export interface GisMarkerVO');
    expect(markerModel).toContain('markerId: number | string');
    expect(markerModel).toContain('markerCode?: string');
    expect(markerModel).toContain('markerName: string');
    expect(markerModel).toContain('markerType?: string');
    expect(markerModel).toContain('processStatus?: string');
    expect(markerModel).toContain('visibilityScope?: string');
    expect(markerModel).toContain('enterpriseId?: number | string');
    expect(markerModel).toContain('longitude?: number');
    expect(markerModel).toContain('latitude?: number');
    expect(markerModel).toContain('export interface GisMarkerForm');
    expect(markerModel).toContain('export interface GisMarkerQuery');
  });
});
```

- [ ] **Step 3: Run tests to verify RED**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=../../node_modules ../../node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts
```

Expected: FAIL because marker dictionary exports and marker API files do not exist.

- [ ] **Step 4: Add marker dictionary constants**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/packages/constants/src/dict-enum.ts` and insert after `GIS_IMPORT_RESULT_STATUS`:

```ts
  GIS_MARKER_PROCESS_STATUS: 'gis_marker_process_status',
  GIS_MARKER_TYPE: 'gis_marker_type',
  GIS_MARKER_VISIBILITY_SCOPE: 'gis_marker_visibility_scope',
```

- [ ] **Step 5: Add marker dictionary options**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/options.ts`.

Add to `gisDictTypes` after `DictEnum.GIS_CHANGE_OPERATION_TYPE`:

```ts
  DictEnum.GIS_MARKER_TYPE,
  DictEnum.GIS_MARKER_PROCESS_STATUS,
  DictEnum.GIS_MARKER_VISIBILITY_SCOPE,
```

Add exports after `gisChangeOperationTypeOptions`:

```ts
export const gisMarkerTypeOptions = getDictOptions(
  DictEnum.GIS_MARKER_TYPE,
);
export const gisMarkerProcessStatusOptions = getDictOptions(
  DictEnum.GIS_MARKER_PROCESS_STATUS,
);
export const gisMarkerVisibilityScopeOptions = getDictOptions(
  DictEnum.GIS_MARKER_VISIBILITY_SCOPE,
);
```

- [ ] **Step 6: Add marker model types**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/model.d.ts`:

```ts
import type { BaseEntity, PageQuery } from '#/api/common';

export interface GisMarkerVO extends BaseEntity {
  markerId: number | string;
  deptId?: number | string;
  markerCode?: string;
  markerName: string;
  markerType?: string;
  description?: string;
  regionName?: string;
  enterpriseId?: number | string;
  longitude?: number;
  latitude?: number;
  coordinateSystem?: string;
  visibilityScope?: string;
  processStatus?: string;
  createUserId?: number | string;
  markerTime?: string;
  status?: string;
  remark?: string;
}

export interface GisMarkerForm extends Partial<GisMarkerVO> {}

export interface GisMarkerQuery extends PageQuery, Partial<GisMarkerVO> {}
```

- [ ] **Step 7: Add marker API wrapper**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/index.ts`:

```ts
import type { GisMarkerForm, GisMarkerQuery, GisMarkerVO } from './model';

import type { ID, IDS, PageResult } from '#/api/common';

import { alovaInstance } from '#/utils/http';

enum Api {
  list = '/gis/marker/list',
  root = '/gis/marker',
  status = '/gis/marker/status',
}

export function markerList(params?: GisMarkerQuery) {
  return alovaInstance.get<PageResult<GisMarkerVO>>(Api.list, { params });
}

export function markerInfo(markerId: ID) {
  return alovaInstance.get<GisMarkerVO>(`${Api.root}/${markerId}`);
}

export function markerAdd(data: GisMarkerForm) {
  return alovaInstance.postWithMsg<void>(Api.root, data);
}

export function markerUpdate(data: GisMarkerForm) {
  return alovaInstance.putWithMsg<void>(Api.root, data);
}

export function markerChangeProcessStatus(
  data: Pick<GisMarkerForm, 'markerId' | 'processStatus'>,
) {
  return alovaInstance.putWithMsg<void>(Api.status, {
    markerId: data.markerId,
    processStatus: data.processStatus,
  });
}

export function markerRemove(markerIds: IDS) {
  return alovaInstance.deleteWithMsg<void>(`${Api.root}/${markerIds}`);
}
```

- [ ] **Step 8: Run tests to verify GREEN**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=../../node_modules ../../node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts
```

Expected: PASS, marker dictionary and API tests pass.

- [ ] **Step 9: Commit Task 1**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add packages/constants/src/dict-enum.ts apps/web-antd/src/views/gisControl/_shared/options.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/api/gis/marker apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "接入GIS标注点字典和API"
```

---

### Task 2: 标注点页面 Schema

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/data.tsx`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`

**Interfaces:**
- Consumes: `GisMarkerVO` from `#/api/gis/marker/model`; marker dictionary exports from `../_shared/options`.
- Produces:
  - `querySchema: FormSchemaGetter`
  - `columns: VxeGridProps['columns']`
  - `modalSchema: FormSchemaGetter`
  - `markerDetailFields: GisDetailField<GisMarkerVO>[]`

- [ ] **Step 1: Write failing schema test**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`:

```ts
import { describe, expect, it } from 'vitest';

import {
  columns,
  markerDetailFields,
  modalSchema,
  querySchema,
} from '../data';

function schemaFields(schema: ReturnType<typeof querySchema>) {
  return schema.map((item) => item.fieldName);
}

describe('GIS marker admin page schema', () => {
  it('exposes marker query fields', () => {
    expect(schemaFields(querySchema())).toEqual(
      expect.arrayContaining([
        'markerCode',
        'markerName',
        'markerType',
        'processStatus',
        'visibilityScope',
        'regionName',
        'enterpriseId',
        'status',
      ]),
    );
  });

  it('uses relation selector for enterprise fields', () => {
    const queryEnterprise = querySchema().find(
      (item) => item.fieldName === 'enterpriseId',
    );
    const modalEnterprise = modalSchema().find(
      (item) => item.fieldName === 'enterpriseId',
    );

    expect(queryEnterprise?.component).toBe('GisRelationSelector');
    expect(queryEnterprise?.componentProps).toMatchObject({
      target: 'enterprise',
    });
    expect(modalEnterprise?.component).toBe('GisRelationSelector');
    expect(modalEnterprise?.componentProps).toMatchObject({
      target: 'enterprise',
    });
  });

  it('exposes marker list columns and action slot', () => {
    const fields = columns.map((item) => item.field);

    expect(fields).toEqual(
      expect.arrayContaining([
        'markerCode',
        'markerName',
        'markerType',
        'processStatus',
        'visibilityScope',
        'enterpriseId',
        'regionName',
        'longitude',
        'latitude',
        'status',
        'updateTime',
        'action',
      ]),
    );
    expect(columns.find((item) => item.field === 'action')).toMatchObject({
      slots: { default: 'action' },
      showOverflow: false,
    });
  });

  it('exposes marker modal and detail fields', () => {
    expect(schemaFields(modalSchema())).toEqual(
      expect.arrayContaining([
        'markerId',
        'markerName',
        'markerType',
        'description',
        'regionName',
        'enterpriseId',
        'longitude',
        'latitude',
        'coordinateSystem',
        'visibilityScope',
        'status',
        'remark',
      ]),
    );
    expect(modalSchema().find((item) => item.fieldName === 'processStatus')).toBeUndefined();
    expect(markerDetailFields.map((item) => item.field)).toEqual(
      expect.arrayContaining([
        'markerCode',
        'markerName',
        'markerType',
        'processStatus',
        'visibilityScope',
        'longitude',
        'latitude',
        'remark',
      ]),
    );
  });
});
```

- [ ] **Step 2: Run schema test to verify RED**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=../../node_modules ../../node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
```

Expected: FAIL because `marker/data.tsx` does not exist.

- [ ] **Step 3: Add marker data schema**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/data.tsx`:

```tsx
import type { FormSchemaGetter } from '#/adapter/form';
import type { VxeGridProps } from '#/adapter/vxe-table';
import type { GisDetailField } from '../_shared/detail';
import type { GisMarkerVO } from '#/api/gis/marker/model';

import { getPopupContainer } from '@vben/utils';

import {
  gisCommonStatusOptions,
  gisMarkerProcessStatusOptions,
  gisMarkerTypeOptions,
  gisMarkerVisibilityScopeOptions,
} from '../_shared/options';
import {
  formatGisOption,
  formatGisRelationName,
  renderGisOption,
  renderGisStatus,
} from '../_shared/render';

export const querySchema: FormSchemaGetter = () => [
  { component: 'Input', fieldName: 'markerCode', label: '标注编号' },
  { component: 'Input', fieldName: 'markerName', label: '标注名称' },
  {
    component: 'Select',
    componentProps: { getPopupContainer, options: gisMarkerTypeOptions },
    fieldName: 'markerType',
    label: '标注类型',
  },
  {
    component: 'Select',
    componentProps: {
      getPopupContainer,
      options: gisMarkerProcessStatusOptions,
    },
    fieldName: 'processStatus',
    label: '处理状态',
  },
  {
    component: 'Select',
    componentProps: {
      getPopupContainer,
      options: gisMarkerVisibilityScopeOptions,
    },
    fieldName: 'visibilityScope',
    label: '可见范围',
  },
  { component: 'Input', fieldName: 'regionName', label: '所属区域' },
  {
    component: 'GisRelationSelector',
    componentProps: { target: 'enterprise' },
    fieldName: 'enterpriseId',
    label: '所属企业',
  },
  {
    component: 'Select',
    componentProps: { getPopupContainer, options: gisCommonStatusOptions },
    fieldName: 'status',
    label: '状态',
  },
];

export const columns: VxeGridProps['columns'] = [
  { type: 'checkbox', width: 60 },
  { field: 'markerCode', minWidth: 130, title: '标注编号' },
  { field: 'markerName', minWidth: 160, title: '标注名称' },
  {
    field: 'markerType',
    formatter: formatGisOption(gisMarkerTypeOptions),
    minWidth: 110,
    title: '标注类型',
  },
  {
    field: 'processStatus',
    formatter: formatGisOption(gisMarkerProcessStatusOptions),
    minWidth: 110,
    title: '处理状态',
  },
  {
    field: 'visibilityScope',
    formatter: formatGisOption(gisMarkerVisibilityScopeOptions),
    minWidth: 130,
    title: '可见范围',
  },
  {
    field: 'enterpriseId',
    formatter: ({ row }) =>
      formatGisRelationName(row.enterprise, row.enterpriseId, 'enterpriseName'),
    minWidth: 140,
    title: '所属企业',
  },
  { field: 'regionName', minWidth: 120, title: '所属区域' },
  { field: 'longitude', minWidth: 110, title: '经度' },
  { field: 'latitude', minWidth: 110, title: '纬度' },
  {
    field: 'status',
    formatter: formatGisOption(gisCommonStatusOptions),
    minWidth: 90,
    title: '状态',
  },
  { field: 'updateTime', minWidth: 160, title: '更新时间' },
  {
    field: 'action',
    fixed: 'right',
    resizable: false,
    showOverflow: false,
    slots: { default: 'action' },
    title: '操作',
    width: 260,
  },
];

export const modalSchema: FormSchemaGetter = () => [
  {
    component: 'Input',
    dependencies: { show: () => false, triggerFields: [''] },
    fieldName: 'markerId',
  },
  { component: 'Input', fieldName: 'markerName', label: '标注名称', rules: 'required' },
  {
    component: 'Select',
    componentProps: { getPopupContainer, options: gisMarkerTypeOptions },
    fieldName: 'markerType',
    label: '标注类型',
    rules: 'selectRequired',
  },
  { component: 'Input', fieldName: 'regionName', label: '所属区域' },
  {
    component: 'GisRelationSelector',
    componentProps: { target: 'enterprise' },
    fieldName: 'enterpriseId',
    label: '所属企业',
  },
  { component: 'InputNumber', fieldName: 'longitude', label: '经度', rules: 'required' },
  { component: 'InputNumber', fieldName: 'latitude', label: '纬度', rules: 'required' },
  { component: 'Input', defaultValue: 'WGS84', fieldName: 'coordinateSystem', label: '坐标系' },
  {
    component: 'RadioGroup',
    componentProps: {
      buttonStyle: 'solid',
      options: gisMarkerVisibilityScopeOptions,
      optionType: 'button',
    },
    defaultValue: 'PRIVATE',
    fieldName: 'visibilityScope',
    label: '可见范围',
    rules: 'required',
  },
  {
    component: 'RadioGroup',
    componentProps: {
      buttonStyle: 'solid',
      options: gisCommonStatusOptions,
      optionType: 'button',
    },
    defaultValue: '0',
    fieldName: 'status',
    label: '状态',
    rules: 'required',
  },
  { component: 'Textarea', componentProps: { autoSize: true }, fieldName: 'description', formItemClass: 'col-span-2 items-start', label: '详细描述' },
  { component: 'Textarea', fieldName: 'remark', formItemClass: 'col-span-2 items-start', label: '备注' },
];

export const markerDetailFields: GisDetailField<GisMarkerVO>[] = [
  { field: 'markerCode', label: '标注编号' },
  { field: 'markerName', label: '标注名称' },
  {
    field: 'markerType',
    formatter: (value) => renderGisOption(gisMarkerTypeOptions, value),
    label: '标注类型',
  },
  {
    field: 'processStatus',
    formatter: (value) => renderGisOption(gisMarkerProcessStatusOptions, value),
    label: '处理状态',
  },
  {
    field: 'visibilityScope',
    formatter: (value) => renderGisOption(gisMarkerVisibilityScopeOptions, value),
    label: '可见范围',
  },
  { field: 'enterpriseId', label: '所属企业ID' },
  { field: 'regionName', label: '所属区域' },
  { field: 'longitude', label: '经度' },
  { field: 'latitude', label: '纬度' },
  { field: 'coordinateSystem', label: '坐标系' },
  { field: 'status', formatter: (value) => renderGisStatus(value), label: '状态' },
  { field: 'createUserId', label: '创建人ID' },
  { field: 'markerTime', label: '标注时间' },
  { field: 'description', label: '详细描述' },
  { field: 'remark', label: '备注' },
];
```

- [ ] **Step 4: Run schema test to verify GREEN**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=../../node_modules ../../node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
```

Expected: PASS.

- [ ] **Step 5: Commit Task 2**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/marker/data.tsx apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "新增GIS标注点页面配置"
```

---

### Task 3: 标注点表单和详情弹窗

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts`

**Interfaces:**
- Consumes: `modalSchema` and `markerDetailFields` from `./data`; `markerAdd`、`markerInfo`、`markerUpdate` from `#/api/gis/marker`.
- Produces: two Vben modal components using `id?: number | string` and `mode?: 'add' | 'edit'` modal data.

- [ ] **Step 1: Extend modal lifecycle test**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts` and add marker modal to `formModalFiles`:

```ts
  'marker/marker-modal.vue',
```

- [ ] **Step 2: Run modal lifecycle test to verify RED**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=../../node_modules ../../node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts
```

Expected: FAIL because `marker/marker-modal.vue` does not exist.

- [ ] **Step 3: Add marker form modal**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-modal.vue`:

```vue
<script setup lang="ts">
import { computed, ref } from 'vue';

import { useVbenModal } from '@vben/common-ui';
import { cloneDeep } from '@vben/utils';

import { useVbenForm } from '#/adapter/form';
import { markerAdd, markerInfo, markerUpdate } from '#/api/gis/marker';
import { defaultFormValueGetter, useBeforeCloseDiff } from '#/utils/popup';

import { modalSchema } from './data';

const emit = defineEmits<{ reload: [] }>();

const mode = ref<'add' | 'edit'>('add');
const title = computed(() => (mode.value === 'edit' ? '编辑标注点' : '新增标注点'));

const [BasicForm, formApi] = useVbenForm({
  commonConfig: {
    componentProps: { class: 'w-full' },
    formItemClass: 'col-span-2 lg:col-span-1',
    labelWidth: 110,
  },
  schema: modalSchema(),
  showDefaultActions: false,
  wrapperClass: 'grid-cols-2',
});

const { onBeforeClose, markInitialized, resetInitialized } = useBeforeCloseDiff(
  {
    currentGetter: defaultFormValueGetter(formApi),
    initializedGetter: defaultFormValueGetter(formApi),
  },
);

const [BasicModal, modalApi] = useVbenModal({
  destroyOnClose: false,
  fullscreenButton: false,
  onBeforeClose,
  onClosed: handleClosed,
  onConfirm: handleConfirm,
  async onOpenChange(isOpen) {
    if (!isOpen) return;
    modalApi.modalLoading(true);
    const data = modalApi.getData() as { id?: number | string; mode?: 'add' | 'edit' };
    mode.value = data.mode ?? (data.id ? 'edit' : 'add');
    if (data.id) {
      await formApi.setValues(await markerInfo(data.id));
    }
    await markInitialized();
    modalApi.modalLoading(false);
  },
});

async function handleConfirm() {
  try {
    modalApi.lock(true);
    const { valid } = await formApi.validate();
    if (!valid) return;
    const data = cloneDeep(await formApi.getValues());
    await (mode.value === 'edit' ? markerUpdate(data) : markerAdd(data));
    resetInitialized();
    emit('reload');
    modalApi.close();
  } finally {
    modalApi.lock(false);
  }
}

async function handleClosed() {
  await formApi.resetForm();
  resetInitialized();
}
</script>

<template>
  <BasicModal :title="title" class="w-[860px]">
    <BasicForm />
  </BasicModal>
</template>
```

- [ ] **Step 4: Add marker detail modal**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`:

```vue
<script setup lang="tsx">
import type { GisMarkerVO } from '#/api/gis/marker/model';

import { computed, ref } from 'vue';

import { useVbenModal } from '@vben/common-ui';

import { Descriptions } from 'antdv-next';

import { markerInfo } from '#/api/gis/marker';

import { buildGisDetailItems } from '../_shared/detail';
import { markerDetailFields } from './data';

const detail = ref<GisMarkerVO>();

const items = computed(() =>
  detail.value ? buildGisDetailItems(markerDetailFields, detail.value) : [],
);

const [BasicModal, modalApi] = useVbenModal({
  footer: false,
  fullscreenButton: false,
  onClosed() {
    detail.value = undefined;
  },
  async onOpenChange(isOpen) {
    if (!isOpen) return;
    const data = modalApi.getData() as { id?: number | string };
    if (!data.id) return;
    try {
      modalApi.modalLoading(true);
      detail.value = await markerInfo(data.id);
    } finally {
      modalApi.modalLoading(false);
    }
  },
});
</script>

<template>
  <BasicModal class="w-[760px]" title="标注点详情">
    <Descriptions v-if="detail" :column="2" :items="items" bordered size="small" />
  </BasicModal>
</template>
```

- [ ] **Step 5: Run modal and schema tests to verify GREEN**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=../../node_modules ../../node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit Task 3**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/marker/marker-modal.vue apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "新增GIS标注点表单详情弹窗"
```

---

### Task 4: 标注点后台列表页

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/index.vue`
- Extend: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`

**Interfaces:**
- Consumes: `markerList`、`markerRemove`、`markerChangeProcessStatus`; `columns`、`querySchema`; `MarkerModal` and `MarkerDetailModal`.
- Produces: `gisControl/marker/index` component used by existing SQL menu path.

- [ ] **Step 1: Add failing source assertions for marker page**

Append to `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`:

```ts
import { dirname, resolve } from 'node:path';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const markerDir = resolve(testDir, '..');

describe('GIS marker admin page source', () => {
  it('uses marker backend api and configured permissions without map imports', () => {
    const source = readFileSync(resolve(markerDir, 'index.vue'), 'utf8');

    expect(source).toContain('markerList');
    expect(source).toContain('markerRemove');
    expect(source).toContain('markerChangeProcessStatus');
    expect(source).toContain("v-access:code=\"['gis:marker:add']\"");
    expect(source).toContain("v-access:code=\"['gis:marker:remove']\"");
    expect(source).toContain("v-access:code=\"['gis:marker:query']\"");
    expect(source).toContain("v-access:code=\"['gis:marker:edit']\"");
    expect(source).toContain("hasAccessByCodes(['gis:marker:status'])");
    expect(source).not.toContain("src/api/gis/map");
    expect(source).not.toContain("gisControl/home");
  });
});
```

- [ ] **Step 2: Run page source test to verify RED**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=../../node_modules ../../node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
```

Expected: FAIL because `marker/index.vue` does not exist.

- [ ] **Step 3: Add marker list page**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/index.vue`:

```vue
<script setup lang="ts">
import type { MenuProps } from 'antdv-next';
import type { VbenFormProps } from '@vben/common-ui';
import type { VxeGridProps } from '#/adapter/vxe-table';
import type { GisMarkerVO } from '#/api/gis/marker/model';

import { useAccess } from '@vben/access';
import { Page, useVbenModal } from '@vben/common-ui';

import { Dropdown, Popconfirm, Space } from 'antdv-next';

import { useVbenVxeGrid, vxeCheckboxChecked } from '#/adapter/vxe-table';
import {
  markerChangeProcessStatus,
  markerList,
  markerRemove,
} from '#/api/gis/marker';

import {
  gisMarkerProcessStatusOptions,
  getGisOptionLabel,
} from '../_shared/options';
import { columns, querySchema } from './data';
import MarkerDetailModalComponent from './marker-detail-modal.vue';
import MarkerModalComponent from './marker-modal.vue';

const formOptions: VbenFormProps = {
  commonConfig: { componentProps: { allowClear: true }, labelWidth: 90 },
  schema: querySchema(),
  wrapperClass: 'grid-cols-1 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4',
};

const gridOptions: VxeGridProps = {
  checkboxConfig: { highlight: true, reserve: true },
  columns,
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues = {}) => {
        return markerList({
          pageNum: page.currentPage,
          pageSize: page.pageSize,
          ...formValues,
        });
      },
    },
  },
  rowConfig: { keyField: 'markerId' },
  id: 'gis-marker-index',
};

const [BasicTable, tableApi] = useVbenVxeGrid({ formOptions, gridOptions });
const [MarkerModal, modalApi] = useVbenModal({
  connectedComponent: MarkerModalComponent,
});
const [MarkerDetailModal, detailModalApi] = useVbenModal({
  connectedComponent: MarkerDetailModalComponent,
});
const { hasAccessByCodes } = useAccess();

const processStatusItems: MenuProps['items'] = gisMarkerProcessStatusOptions.map(
  (item) => ({
    key: String(item.value),
    label: item.label,
  }),
);

function handleAdd() {
  modalApi.setData({ mode: 'add' });
  modalApi.open();
}

function handleView(row: GisMarkerVO) {
  detailModalApi.setData({ id: row.markerId });
  detailModalApi.open();
}

function handleEdit(row: GisMarkerVO) {
  modalApi.setData({ id: row.markerId, mode: 'edit' });
  modalApi.open();
}

async function handleChangeProcessStatus(row: GisMarkerVO, processStatus: string) {
  await markerChangeProcessStatus({
    markerId: row.markerId,
    processStatus,
  });
  await tableApi.query();
}

async function handleDelete(row: GisMarkerVO) {
  await markerRemove([row.markerId]);
  await tableApi.query();
}

function handleMultiDelete() {
  const rows = tableApi.grid.getCheckboxRecords() as GisMarkerVO[];
  const ids = rows.map((row) => row.markerId);
  window.modal.confirm({
    content: `确认删除选中的${ids.length}条标注点记录吗？`,
    okType: 'danger',
    onOk: async () => {
      await markerRemove(ids);
      await tableApi.query();
    },
    title: '提示',
  });
}
</script>

<template>
  <Page :auto-content-height="true">
    <BasicTable table-title="标注点列表">
      <template #toolbar-tools>
        <Space>
          <a-button
            v-access:code="['gis:marker:remove']"
            :disabled="!vxeCheckboxChecked(tableApi)"
            danger
            type="primary"
            @click="handleMultiDelete"
          >
            删除
          </a-button>
          <a-button
            v-access:code="['gis:marker:add']"
            type="primary"
            @click="handleAdd"
          >
            新增
          </a-button>
        </Space>
      </template>
      <template #action="{ row }">
        <Space>
          <action-button
            v-access:code="['gis:marker:query']"
            @click.stop="handleView(row)"
          >
            详情
          </action-button>
          <action-button
            v-access:code="['gis:marker:edit']"
            @click.stop="handleEdit(row)"
          >
            编辑
          </action-button>
          <Dropdown
            v-if="hasAccessByCodes(['gis:marker:status'])"
            :menu="{
              items: processStatusItems,
              onClick: ({ key }) => handleChangeProcessStatus(row, String(key)),
            }"
          >
            <action-button @click.stop>
              {{ getGisOptionLabel(gisMarkerProcessStatusOptions, row.processStatus) }}
            </action-button>
          </Dropdown>
          <Popconfirm
            title="确认删除该标注点吗？"
            @confirm="handleDelete(row)"
          >
            <action-button
              v-access:code="['gis:marker:remove']"
              danger
              @click.stop
            >
              删除
            </action-button>
          </Popconfirm>
        </Space>
      </template>
    </BasicTable>
    <MarkerModal @reload="tableApi.query()" />
    <MarkerDetailModal />
  </Page>
</template>
```

- [ ] **Step 4: Run marker tests to verify GREEN**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=../../node_modules ../../node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts
```

Expected: PASS.

- [ ] **Step 5: Commit Task 4**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/marker/index.vue apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "新增GIS标注点后台页面"
```

---

### Task 5: 验证、文档复盘和收口

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: frontend commits from Task 1-4 and verification output.
- Produces: completed 第 12 步台账、全局变更、skill 进度和复盘。

- [ ] **Step 1: Run frontend marker regression**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=../../node_modules ../../node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

Expected: PASS.

- [ ] **Step 2: Run backend marker regression**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMarkerProcessRecordPolicyTest,GisMarkerAttachmentPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [ ] **Step 3: Run diff checks**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check
```

Expected: both commands have no output.

- [ ] **Step 4: Update global design change**

In `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`, update `GIS-CHANGE-0034` result and status:

```md
已完成 GIS 标注点后台 CRUD 页面接入；前端新增标注点 API、字典、列表、查询表单、新增/编辑表单、详情弹窗和处理状态操作，复用已有 `/gis/marker` 后端接口、`gis:marker:*` 权限码和 `gisControl/marker/index` 菜单路径；不修改 GIS 地图页或地图 API 前端目录；前端标注点相关 Vitest 与后端标注目标测试通过
```

Set status to `✅ 已处理`.

- [ ] **Step 5: Update phase2 ledger**

In `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`:

- Add plan index row:

```md
| 计划 | [标注点后台 CRUD 实施计划](../plans/2026-06-22-gis-phase2-marker-admin-page.md) | 二期第 12 步实施拆解：标注点字典/API、页面 schema、表单详情弹窗、后台列表页、验证复盘 |
```

- Update 第 12 步 row:
  - design/plan includes both design and this plan.
  - implementation commits list Task 1-4 frontend commit hashes.
  - verification record lists frontend marker Vitest and backend marker regression output.
  - status is `✅ 已完成`.

- Add acceptance record row for 第 12 步 with exact commands and pass summaries.

- [ ] **Step 6: Update GIS skill progress**

Append to `.codex/skills/gis/SKILL.md` current progress:

```md
- 2026-06-22：GIS 二期第 12 步标注点后台 CRUD 页面完成；`nanda-gis-web` 新增标注点 API、后台列表、查询表单、新增/编辑表单、详情弹窗和处理状态操作，复用已有 `/gis/marker` 后端接口和菜单权限；本步不修改 GIS 地图页或地图 API 前端目录。
```

- [ ] **Step 7: Append pitfalls retrospective**

Append to `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`:

```md
## 2026-06-22 标注点后台 CRUD 不等同于地图接入

**现象**：二期标注点后端接口已经完成，菜单 SQL 也预置了 `gisControl/marker/index`，但前端只有地图相关能力被回退，后台菜单路径没有对应页面，导致用户无法通过非地图方式维护标注点。

**根因**：此前二期前端地图代码被明确转人工处理，AI 后续避免修改地图页；但标注点本身既是地图对象，也是后台可维护业务对象，后台 CRUD 页面和地图展示页属于两个不同接入面。

**解决方案**：将标注点后台 CRUD 作为独立小步接入，只新增 `api/gis/marker` 和 `views/gisControl/marker`，复用已有后端 `/gis/marker`、字典和权限码；继续禁止修改 `gisControl/home` 和 `api/gis/map`。

**相关文件**：`apps/web-antd/src/api/gis/marker/index.ts`、`apps/web-antd/src/api/gis/marker/model.d.ts`、`apps/web-antd/src/views/gisControl/marker/index.vue`、`apps/web-antd/src/views/gisControl/marker/data.tsx`、`script/sql/gis.sql`
```

- [ ] **Step 8: Run documentation checks**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
pattern='TB''D|TO''DO|待''定|implement'' later|本次''提交|待''提交|待''实施'
rg -n "$pattern" docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/specs/2026-06-22-gis-phase2-admin-pages-design.md docs/superpowers/plans/2026-06-22-gis-phase2-marker-admin-page.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git diff --check
```

Expected: `rg` has no matches for the active 第 12 步 documents; `git diff --check` has no output.

- [ ] **Step 9: Commit Task 5**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis commit -m "收口GIS标注点后台页面文档"
```
