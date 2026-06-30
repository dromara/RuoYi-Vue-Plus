# GIS Phase2 Map Popup Simulator Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a backend GIS map popup simulator page that opens a complete right-side popup drawer for the six customer-defined core element types while the real map UI is not available.

**Architecture:** Add a standalone `gisControl/map-popup-simulator` frontend module that uses existing map search/detail/favorite/relation/nearby APIs and never imports the real map page or map component. Keep the simulator popup as a reusable drawer with six-type metadata, lazy tab loading, favorite state, simulated locate state, and existing business detail modal handoff. Backend changes are limited to GIS menu SQL.

**Tech Stack:** Vue 3, TypeScript, Vite, antdv-next, Vben Drawer/Modal, alova HTTP client, Vitest source-level tests, RuoYi `sys_menu` SQL.

## Global Constraints

- Default conversation and documentation language is Chinese.
- Node version must stay `^22.18.0 || ^24.0.0`; package manager stays `pnpm@11.2.2`.
- Do not add dependencies.
- Frontend must use `nanda-gis-web/src`, not old `apps/web-antd` paths.
- Do not import `src/views/gisControl/home`, `src/components/map`, or `src/api/gis/map`.
- Do not modify real GIS map display, layer rendering, map highlighting, map positioning, measurement, or basemap code.
- Do not add backend business endpoints.
- The simulator supports exactly six customer popup types: 实测点、排水节点、排水户、河道排口、管网、用户标注点.
- 实测点 is backed by existing `MONITOR_DEVICE` data and displayed with 实测点 copy.
- `EMERGENCY_POOL`, `RIVER`, and `HYDRAULIC_FACILITY` are not first-class simulator popup types in this plan; they may appear as relation or nearby items.
- Use existing permissions: `gis:map:query` for search/detail/list and `gis:map:favorite` for favorite add/remove.
- Keep existing CRUD detail modals unchanged except for importing and opening them from the simulator page.
- Keep comments sparse and useful.

---

## File Structure

- Create `nanda-gis-web/src/api/gis/map-popup-simulator/model.d.ts`
  - Page-specific TypeScript types for search, detail, favorites, relation/nearby groups, six-type popup config, and drawer context.
- Create `nanda-gis-web/src/api/gis/map-popup-simulator/index.ts`
  - Thin wrappers around existing `/gis/map/*` endpoints.
- Create `nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-config.ts`
  - Six-type metadata: labels, backend `bizType`, id fields, core fields, tab names, and business detail modal mapping.
- Create `nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
  - Complete right-side drawer: title, core cards, lazy tabs, favorite, simulated locate, business detail handoff.
- Create `nanda-gis-web/src/views/gisControl/map-popup-simulator/index.vue`
  - Simulator page: search panel, grouped results, favorite list, recent list, drawer and business detail modals.
- Create `nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-api.test.ts`
  - API path and boundary tests.
- Create `nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-config.test.ts`
  - Six-type config, labels, mapping, and field tests.
- Create `nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-source.test.ts`
  - Source-level page/drawer tests for required regions, tabs, operations, no-map imports, lazy loading markers.
- Modify `script/sql/gis.sql`
  - Add a menu row for `地图弹窗模拟` under the GIS map/home group.
- Modify `docs/superpowers/gis-phase2/README.md`
  - Add the implementation plan index and task row when complete.
- Modify `docs/superpowers/GIS-DESIGN-CHANGES.md`
  - Update `GIS-CHANGE-0055` with the plan commit and implementation status.

---

### Task 1: Simulator API Types And Endpoint Wrappers

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/map-popup-simulator/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/map-popup-simulator/index.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-api.test.ts`

**Interfaces:**
- Produces:
  - `GisMapPopupBizType`
  - `GisMapPopupSearchQuery`
  - `GisMapPopupSearchGroup`
  - `GisMapPopupSearchItem`
  - `GisMapPopupFeatureDetail`
  - `GisMapPopupFavorite`
  - `GisMapPopupDrawerContext`
  - `mapPopupSearch(params: GisMapPopupSearchQuery)`
  - `mapPopupFeatureDetail(bizType: GisMapPopupBizType, bizId: ID)`
  - `mapPopupFavoriteList()`
  - `mapPopupAddFavorite(data: GisMapPopupFavoriteForm)`
  - `mapPopupRemoveFavorites(favoriteIds: IDS)`
  - `mapPopupRelations(bizType: GisMapPopupBizType, bizId: ID)`
  - `mapPopupNearby(source: GisMapPopupNearbySource)`

- Consumes:
  - Existing `ID`, `IDS` from `@/api/common`
  - Existing `alovaInstance` from `@/utils/http`

- [ ] **Step 1: Create failing API source test**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-api.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { dirname, resolve } from 'node:path';
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const webSrcDir = resolve(testDir, '..', '..', '..', '..');
const apiDir = resolve(webSrcDir, 'api', 'gis', 'map-popup-simulator');

function readApiSource(fileName: string) {
  return readFileSync(resolve(apiDir, fileName), 'utf8');
}

describe('GIS map popup simulator api', () => {
  it('declares simulator types for six popup families', () => {
    const modelPath = resolve(apiDir, 'model.d.ts');
    expect(existsSync(modelPath)).toBe(true);

    const model = readApiSource('model.d.ts');

    expect(model).toContain("export type GisMapPopupBizType =");
    expect(model).toContain("'MONITOR_DEVICE'");
    expect(model).toContain("'PIPELINE_NODE'");
    expect(model).toContain("'ENTERPRISE'");
    expect(model).toContain("'OUTFALL'");
    expect(model).toContain("'PIPELINE'");
    expect(model).toContain("'MARKER'");
    expect(model).toContain('export interface GisMapPopupSearchQuery');
    expect(model).toContain('export interface GisMapPopupSearchItem');
    expect(model).toContain('export interface GisMapPopupSearchGroup');
    expect(model).toContain('export interface GisMapPopupFeatureDetail');
    expect(model).toContain('detail?: Record<string, any>');
    expect(model).toContain('export interface GisMapPopupFavorite');
    expect(model).toContain('favoriteId?: number | string');
    expect(model).toContain('export interface GisMapPopupDrawerContext');
    expect(model).toContain('openedFrom:');
  });

  it('wraps existing map endpoints and avoids real map imports', () => {
    const apiPath = resolve(apiDir, 'index.ts');
    expect(existsSync(apiPath)).toBe(true);

    const api = readApiSource('index.ts');

    expect(api).toContain("search = '/gis/map/search'");
    expect(api).toContain("featureDetail = '/gis/map/feature-detail'");
    expect(api).toContain("favoriteList = '/gis/map/favorite/list'");
    expect(api).toContain("favorite = '/gis/map/favorite'");
    expect(api).toContain("relations = '/gis/map/relations'");
    expect(api).toContain("nearby = '/gis/map/nearby'");
    expect(api).toContain('const MAP_POPUP_NEARBY_RADIUS_METERS = 500');
    expect(api).toContain('export function mapPopupSearch');
    expect(api).toContain('export function mapPopupFeatureDetail');
    expect(api).toContain('export function mapPopupFavoriteList');
    expect(api).toContain('export function mapPopupAddFavorite');
    expect(api).toContain('export function mapPopupRemoveFavorites');
    expect(api).toContain('export function mapPopupRelations');
    expect(api).toContain('export function mapPopupNearby');
    expect(api).toContain('radius: MAP_POPUP_NEARBY_RADIUS_METERS');
    expect(api).not.toContain("from '@/api/gis/map");
    expect(api).not.toContain('src/api/gis/map');
  });
});
```

- [ ] **Step 2: Run test and verify it fails**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-api.test.ts
```

Expected: FAIL because `src/api/gis/map-popup-simulator` files do not exist.

- [ ] **Step 3: Add simulator model types**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/map-popup-simulator/model.d.ts`:

```ts
import type { ID } from '@/api/common';

export type GisMapPopupBizType =
  | 'ENTERPRISE'
  | 'MARKER'
  | 'MONITOR_DEVICE'
  | 'OUTFALL'
  | 'PIPELINE'
  | 'PIPELINE_NODE';

export type GisMapPopupOpenSource = 'favorite' | 'recent' | 'search';

export interface GisMapPopupSearchQuery {
  bizTypes?: GisMapPopupBizType[];
  includeDisabled?: boolean;
  keyword?: string;
  pageNum?: number;
  pageSize?: number;
}

export interface GisMapPopupSummary {
  bizId?: number | string;
  bizType?: GisMapPopupBizType | string;
  bizTypeName?: string;
  code?: string;
  featureId?: string;
  geometry?: string;
  geometryType?: string;
  latitude?: number;
  layerCode?: string;
  located?: boolean;
  longitude?: number;
  name?: string;
  status?: string;
  summary?: Record<string, unknown>;
}

export interface GisMapPopupSearchItem extends GisMapPopupSummary {}

export interface GisMapPopupSearchGroup {
  bizType?: GisMapPopupBizType | string;
  bizTypeName?: string;
  items?: GisMapPopupSearchItem[];
  total?: number;
}

export interface GisMapPopupSearchResult {
  groups?: GisMapPopupSearchGroup[];
  items?: GisMapPopupSearchItem[];
  total?: number;
}

export interface GisMapPopupFeatureDetail extends GisMapPopupSummary {
  detail?: Record<string, any>;
}

export interface GisMapPopupFavorite extends GisMapPopupSummary {
  createTime?: string;
  favoriteId?: number | string;
  favoriteName?: string;
  remark?: string;
  updateTime?: string;
  userId?: number | string;
}

export interface GisMapPopupFavoriteForm {
  bizId?: ID;
  bizType?: GisMapPopupBizType;
  favoriteName?: string;
  remark?: string;
}

export interface GisMapPopupRelationGroup {
  items?: GisMapPopupSummary[];
  relationName?: string;
  relationType?: string;
  total?: number;
}

export interface GisMapPopupRelations {
  groups?: GisMapPopupRelationGroup[];
  source?: GisMapPopupSummary;
}

export interface GisMapPopupNearbyItem extends GisMapPopupSummary {
  distanceMeters?: number;
}

export interface GisMapPopupNearbyGroup {
  bizType?: string;
  bizTypeName?: string;
  count?: number;
  items?: GisMapPopupNearbyItem[];
}

export interface GisMapPopupNearby {
  centerLatitude?: number;
  centerLongitude?: number;
  groups?: GisMapPopupNearbyGroup[];
  radiusMeters?: number;
  source?: GisMapPopupSummary;
  total?: number;
}

export interface GisMapPopupNearbySource {
  bizId?: ID;
  bizType: GisMapPopupBizType;
  latitude?: number;
  longitude?: number;
}

export interface GisMapPopupDrawerContext {
  bizId: ID;
  bizType: GisMapPopupBizType;
  openedFrom: GisMapPopupOpenSource;
}
```

- [ ] **Step 4: Add simulator API wrappers**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/map-popup-simulator/index.ts`:

```ts
import type {
  GisMapPopupBizType,
  GisMapPopupFavorite,
  GisMapPopupFavoriteForm,
  GisMapPopupFeatureDetail,
  GisMapPopupNearby,
  GisMapPopupNearbySource,
  GisMapPopupRelations,
  GisMapPopupSearchQuery,
  GisMapPopupSearchResult,
} from './model';

import type { ID, IDS } from '@/api/common';

import { alovaInstance } from '@/utils/http';

const MAP_POPUP_NEARBY_RADIUS_METERS = 500;

enum Api {
  favorite = '/gis/map/favorite',
  favoriteList = '/gis/map/favorite/list',
  featureDetail = '/gis/map/feature-detail',
  nearby = '/gis/map/nearby',
  relations = '/gis/map/relations',
  search = '/gis/map/search',
}

export function mapPopupSearch(params: GisMapPopupSearchQuery) {
  return alovaInstance.get<GisMapPopupSearchResult>(Api.search, { params });
}

export function mapPopupFeatureDetail(bizType: GisMapPopupBizType, bizId: ID) {
  return alovaInstance.get<GisMapPopupFeatureDetail>(Api.featureDetail, {
    params: { bizId, bizType },
  });
}

export function mapPopupFavoriteList() {
  return alovaInstance.get<GisMapPopupFavorite[]>(Api.favoriteList);
}

export function mapPopupAddFavorite(data: GisMapPopupFavoriteForm) {
  return alovaInstance.postWithMsg<void>(Api.favorite, data);
}

export function mapPopupRemoveFavorites(favoriteIds: IDS) {
  return alovaInstance.deleteWithMsg<void>(`${Api.favorite}/${favoriteIds}`);
}

export function mapPopupRelations(bizType: GisMapPopupBizType, bizId: ID) {
  return alovaInstance.get<GisMapPopupRelations>(Api.relations, {
    params: { bizId, bizType },
  });
}

export function mapPopupNearby(source: GisMapPopupNearbySource) {
  const hasCoordinate =
    source.longitude !== undefined &&
    source.longitude !== null &&
    source.latitude !== undefined &&
    source.latitude !== null;

  return alovaInstance.get<GisMapPopupNearby>(Api.nearby, {
    params: hasCoordinate
      ? {
          latitude: source.latitude,
          longitude: source.longitude,
          radius: MAP_POPUP_NEARBY_RADIUS_METERS,
        }
      : {
          bizId: source.bizId,
          bizType: source.bizType,
          radius: MAP_POPUP_NEARBY_RADIUS_METERS,
        },
  });
}
```

- [ ] **Step 5: Run test and verify it passes**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-api.test.ts
```

Expected: PASS, 2 tests passed.

- [ ] **Step 6: Commit**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git add src/api/gis/map-popup-simulator src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-api.test.ts
git commit -m "新增GIS地图弹窗模拟API"
```

---

### Task 2: Six-Type Popup Configuration

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-config.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-config.test.ts`

**Interfaces:**
- Consumes:
  - `GisMapPopupBizType`, `GisMapPopupFeatureDetail`
- Produces:
  - `MAP_POPUP_SUPPORTED_BIZ_TYPES`
  - `MAP_POPUP_CONFIGS`
  - `getMapPopupConfig(bizType: string)`
  - `getMapPopupDetailRecord(detail?: GisMapPopupFeatureDetail)`
  - `getMapPopupFavoriteId(favorites, bizType, bizId)`
  - `isMapPopupSupportedBizType(bizType)`

- [ ] **Step 1: Create failing config source test**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-config.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { dirname, resolve } from 'node:path';
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const moduleDir = resolve(testDir, '..');

function readModuleSource(fileName: string) {
  return readFileSync(resolve(moduleDir, fileName), 'utf8');
}

describe('GIS map popup simulator config', () => {
  it('defines the six customer popup families', () => {
    const configPath = resolve(moduleDir, 'popup-config.ts');
    expect(existsSync(configPath)).toBe(true);

    const source = readModuleSource('popup-config.ts');

    expect(source).toContain('MAP_POPUP_SUPPORTED_BIZ_TYPES');
    expect(source).toContain("'MONITOR_DEVICE'");
    expect(source).toContain("popupTypeName: '实测点'");
    expect(source).toContain("'PIPELINE_NODE'");
    expect(source).toContain("popupTypeName: '排水节点'");
    expect(source).toContain("'ENTERPRISE'");
    expect(source).toContain("popupTypeName: '排水户'");
    expect(source).toContain("'OUTFALL'");
    expect(source).toContain("popupTypeName: '河道排口'");
    expect(source).toContain("'PIPELINE'");
    expect(source).toContain("popupTypeName: '管网'");
    expect(source).toContain("'MARKER'");
    expect(source).toContain("popupTypeName: '用户标注点'");
    expect(source).not.toContain("'EMERGENCY_POOL'");
    expect(source).not.toContain("'RIVER'");
    expect(source).not.toContain("'HYDRAULIC_FACILITY'");
  });

  it('configures required popup regions and tabs', () => {
    const source = readModuleSource('popup-config.ts');

    expect(source).toContain('titleFields');
    expect(source).toContain('coreFields');
    expect(source).toContain('tabs');
    expect(source).toContain("'基础信息'");
    expect(source).toContain("'实时监测数据'");
    expect(source).toContain("'关联信息'");
    expect(source).toContain("'现场图片'");
    expect(source).toContain("'处理记录'");
    expect(source).toContain("'管网节点列表'");
    expect(source).toContain("'上下游拓扑'");
    expect(source).toContain("'附件资料'");
    expect(source).toContain('businessDetail');
  });

  it('exposes helpers for detail records and favorite matching', () => {
    const source = readModuleSource('popup-config.ts');

    expect(source).toContain('export function getMapPopupConfig');
    expect(source).toContain('export function getMapPopupDetailRecord');
    expect(source).toContain('export function getMapPopupFavoriteId');
    expect(source).toContain('export function isMapPopupSupportedBizType');
    expect(source).toContain('String(favorite.bizId) === String(bizId)');
  });
});
```

- [ ] **Step 2: Run test and verify it fails**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-config.test.ts
```

Expected: FAIL because `popup-config.ts` does not exist.

- [ ] **Step 3: Add six-type config**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-config.ts`:

```ts
import type {
  GisMapPopupBizType,
  GisMapPopupFavorite,
  GisMapPopupFeatureDetail,
} from '@/api/gis/map-popup-simulator/model';
import type { ID } from '@/api/common';

export interface MapPopupFieldConfig {
  field: string;
  label: string;
}

export interface MapPopupTabConfig {
  key:
    | 'attachments'
    | 'base'
    | 'deviceList'
    | 'emergencyPools'
    | 'history'
    | 'markerRelations'
    | 'monitoring'
    | 'operationRecords'
    | 'outfalls'
    | 'pipelineNodes'
    | 'relations'
    | 'topology'
    | 'warnings';
  label: string;
}

export interface MapPopupBusinessDetailConfig {
  component: string;
  idField: string;
}

export interface MapPopupTypeConfig {
  bizType: GisMapPopupBizType;
  businessDetail: MapPopupBusinessDetailConfig;
  codeField: string;
  coreFields: MapPopupFieldConfig[];
  idField: string;
  nameField: string;
  popupTypeName: string;
  tabs: MapPopupTabConfig[];
  titleFields: MapPopupFieldConfig[];
}

export const MAP_POPUP_SUPPORTED_BIZ_TYPES: GisMapPopupBizType[] = [
  'MONITOR_DEVICE',
  'PIPELINE_NODE',
  'ENTERPRISE',
  'OUTFALL',
  'PIPELINE',
  'MARKER',
];

export const MAP_POPUP_CONFIGS: Record<GisMapPopupBizType, MapPopupTypeConfig> =
  {
    ENTERPRISE: {
      bizType: 'ENTERPRISE',
      businessDetail: {
        component: 'enterprise-detail-modal',
        idField: 'enterpriseId',
      },
      codeField: 'enterpriseCode',
      coreFields: [
        { field: 'enterpriseName', label: '企业名称' },
        { field: 'enterpriseCode', label: '企业编号' },
        { field: 'industry', label: '所属行业' },
        { field: 'deptName', label: '所属区域' },
        { field: 'drainagePermitNo', label: '排水许可编号' },
      ],
      idField: 'enterpriseId',
      nameField: 'enterpriseName',
      popupTypeName: '排水户',
      tabs: [
        { key: 'base', label: '基础信息' },
        { key: 'outfalls', label: '排口信息' },
        { key: 'emergencyPools', label: '应急池信息' },
        { key: 'monitoring', label: '监测数据汇总' },
        { key: 'warnings', label: '预警记录' },
        { key: 'attachments', label: '附件资料' },
      ],
      titleFields: [
        { field: 'enterpriseName', label: '名称' },
        { field: 'enterpriseCode', label: '编号' },
      ],
    },
    MARKER: {
      bizType: 'MARKER',
      businessDetail: {
        component: 'marker-detail-modal',
        idField: 'markerId',
      },
      codeField: 'markerCode',
      coreFields: [
        { field: 'markerName', label: '标注点名称' },
        { field: 'markerType', label: '标注类型' },
        { field: 'markerTime', label: '标注时间' },
        { field: 'deptName', label: '所属区域' },
        { field: 'processStatus', label: '状态' },
      ],
      idField: 'markerId',
      nameField: 'markerName',
      popupTypeName: '用户标注点',
      tabs: [
        { key: 'base', label: '基础信息' },
        { key: 'attachments', label: '现场图片' },
        { key: 'operationRecords', label: '处理记录' },
        { key: 'markerRelations', label: '关联信息' },
      ],
      titleFields: [
        { field: 'markerName', label: '名称' },
        { field: 'markerCode', label: '编号' },
      ],
    },
    MONITOR_DEVICE: {
      bizType: 'MONITOR_DEVICE',
      businessDetail: {
        component: 'monitor-device-detail-modal',
        idField: 'deviceId',
      },
      codeField: 'deviceCode',
      coreFields: [
        { field: 'deviceCode', label: '实测点编号' },
        { field: 'deviceName', label: '实测点名称' },
        { field: 'deptName', label: '所属区域' },
        { field: 'deviceType', label: '监测类型' },
        { field: 'lastCollectTime', label: '最新监测时间' },
      ],
      idField: 'deviceId',
      nameField: 'deviceName',
      popupTypeName: '实测点',
      tabs: [
        { key: 'base', label: '基础信息' },
        { key: 'monitoring', label: '实时监测数据' },
        { key: 'deviceList', label: '设备清单' },
        { key: 'history', label: '历史数据' },
        { key: 'attachments', label: '附件资料' },
      ],
      titleFields: [
        { field: 'deviceName', label: '名称' },
        { field: 'deviceCode', label: '编号' },
      ],
    },
    OUTFALL: {
      bizType: 'OUTFALL',
      businessDetail: {
        component: 'outfall-detail-modal',
        idField: 'outfallId',
      },
      codeField: 'outfallCode',
      coreFields: [
        { field: 'outfallCode', label: '排口编号' },
        { field: 'outfallName', label: '排口名称' },
        { field: 'outfallType', label: '排口类型' },
        { field: 'dischargeType', label: '排放类型' },
        { field: 'designDischarge', label: '设计排放量' },
      ],
      idField: 'outfallId',
      nameField: 'outfallName',
      popupTypeName: '河道排口',
      tabs: [
        { key: 'base', label: '基础信息' },
        { key: 'monitoring', label: '实时监测数据' },
        { key: 'relations', label: '关联信息' },
        { key: 'topology', label: '上下游拓扑' },
        { key: 'history', label: '历史数据' },
        { key: 'warnings', label: '预警记录' },
        { key: 'attachments', label: '现场图片' },
      ],
      titleFields: [
        { field: 'outfallName', label: '名称' },
        { field: 'outfallCode', label: '编号' },
      ],
    },
    PIPELINE: {
      bizType: 'PIPELINE',
      businessDetail: {
        component: 'pipeline-detail-modal',
        idField: 'pipelineId',
      },
      codeField: 'pipelineCode',
      coreFields: [
        { field: 'pipelineCode', label: '管网编号' },
        { field: 'pipelineName', label: '管网名称' },
        { field: 'pipelineType', label: '管网类型' },
        { field: 'deptName', label: '所属区域' },
        { field: 'length', label: '总长度' },
      ],
      idField: 'pipelineId',
      nameField: 'pipelineName',
      popupTypeName: '管网',
      tabs: [
        { key: 'base', label: '基础信息' },
        { key: 'pipelineNodes', label: '管网节点列表' },
        { key: 'monitoring', label: '监测数据汇总' },
        { key: 'topology', label: '管网拓扑图' },
        { key: 'history', label: '历史运维记录' },
        { key: 'attachments', label: '附件资料' },
      ],
      titleFields: [
        { field: 'pipelineName', label: '名称' },
        { field: 'pipelineCode', label: '编号' },
      ],
    },
    PIPELINE_NODE: {
      bizType: 'PIPELINE_NODE',
      businessDetail: {
        component: 'pipeline-node-detail-modal',
        idField: 'nodeId',
      },
      codeField: 'nodeCode',
      coreFields: [
        { field: 'nodeCode', label: '节点编号' },
        { field: 'nodeType', label: '节点类型' },
        { field: 'pipelineId', label: '所属管网' },
        { field: 'wellDepth', label: '井深' },
        { field: 'pipeDiameter', label: '管径' },
      ],
      idField: 'nodeId',
      nameField: 'pipelineNodeName',
      popupTypeName: '排水节点',
      tabs: [
        { key: 'base', label: '基础信息' },
        { key: 'monitoring', label: '实时监测数据' },
        { key: 'topology', label: '上下游拓扑' },
        { key: 'relations', label: '关联设施' },
        { key: 'history', label: '历史数据' },
        { key: 'attachments', label: '现场图片' },
      ],
      titleFields: [
        { field: 'pipelineNodeName', label: '名称' },
        { field: 'nodeCode', label: '编号' },
      ],
    },
  };

export function isMapPopupSupportedBizType(
  bizType?: null | string,
): bizType is GisMapPopupBizType {
  return MAP_POPUP_SUPPORTED_BIZ_TYPES.includes(bizType as GisMapPopupBizType);
}

export function getMapPopupConfig(bizType?: null | string) {
  return isMapPopupSupportedBizType(bizType)
    ? MAP_POPUP_CONFIGS[bizType]
    : undefined;
}

export function getMapPopupDetailRecord(detail?: GisMapPopupFeatureDetail) {
  return detail?.detail ?? {};
}

export function getMapPopupDisplayName(detail?: GisMapPopupFeatureDetail) {
  const config = getMapPopupConfig(detail?.bizType);
  const record = getMapPopupDetailRecord(detail);
  return (
    (config ? record[config.nameField] : undefined) ||
    detail?.name ||
    detail?.featureId ||
    '-'
  );
}

export function getMapPopupDisplayCode(detail?: GisMapPopupFeatureDetail) {
  const config = getMapPopupConfig(detail?.bizType);
  const record = getMapPopupDetailRecord(detail);
  return (config ? record[config.codeField] : undefined) || detail?.code || '-';
}

export function getMapPopupFavoriteId(
  favorites: GisMapPopupFavorite[],
  bizType?: null | string,
  bizId?: ID,
) {
  return favorites.find(
    (favorite) =>
      favorite.bizType === bizType && String(favorite.bizId) === String(bizId),
  )?.favoriteId;
}
```

- [ ] **Step 4: Run config test and verify it passes**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-config.test.ts
```

Expected: PASS, 3 tests passed.

- [ ] **Step 5: Run Task 1 and Task 2 tests together**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-api.test.ts src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-config.test.ts
```

Expected: PASS, 5 tests passed.

- [ ] **Step 6: Commit**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git add src/views/gisControl/map-popup-simulator/popup-config.ts src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-config.test.ts
git commit -m "配置GIS六类地图弹窗"
```

---

### Task 3: Popup Detail Drawer

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-source.test.ts`

**Interfaces:**
- Consumes:
  - `mapPopupFeatureDetail`, `mapPopupRelations`, `mapPopupNearby`, `mapPopupAddFavorite`, `mapPopupRemoveFavorites`
  - `GisMapPopupDrawerContext`, `GisMapPopupFavorite`
  - `MAP_POPUP_CONFIGS` helpers
  - Existing marker panels `MarkerAttachmentPanel`, `MarkerProcessRecordPanel`
- Produces:
  - Drawer emits `favoriteChanged`
  - Drawer emits `openBusinessDetail`

- [ ] **Step 1: Create failing drawer source test**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-source.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { dirname, resolve } from 'node:path';
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const moduleDir = resolve(testDir, '..');

function readModuleSource(fileName: string) {
  return readFileSync(resolve(moduleDir, fileName), 'utf8');
}

describe('GIS map popup simulator drawer source', () => {
  it('renders the four required popup regions and core operations', () => {
    const drawerPath = resolve(moduleDir, 'map-popup-detail-drawer.vue');
    expect(existsSync(drawerPath)).toBe(true);

    const source = readModuleSource('map-popup-detail-drawer.vue');

    expect(source).toContain('标题区');
    expect(source).toContain('核心信息区');
    expect(source).toContain('详情标签区');
    expect(source).toContain('操作按钮区');
    expect(source).toContain('查看业务详情');
    expect(source).toContain('收藏');
    expect(source).toContain('取消收藏');
    expect(source).toContain('模拟定位');
    expect(source).toContain('刷新数据');
  });

  it('contains all customer tabs and lazy loading state', () => {
    const source = readModuleSource('map-popup-detail-drawer.vue');

    expect(source).toContain('activeTabKey');
    expect(source).toContain('loadedTabKeys');
    expect(source).toContain('handleTabChange');
    expect(source).toContain('基础信息');
    expect(source).toContain('实时监测数据');
    expect(source).toContain('设备清单');
    expect(source).toContain('历史数据');
    expect(source).toContain('附件资料');
    expect(source).toContain('上下游拓扑');
    expect(source).toContain('关联设施');
    expect(source).toContain('关联信息');
    expect(source).toContain('排口信息');
    expect(source).toContain('应急池信息');
    expect(source).toContain('管网节点列表');
    expect(source).toContain('现场图片');
    expect(source).toContain('处理记录');
  });

  it('uses existing map helper endpoints and marker panels without importing the real map', () => {
    const source = readModuleSource('map-popup-detail-drawer.vue');

    expect(source).toContain('mapPopupFeatureDetail');
    expect(source).toContain('mapPopupRelations');
    expect(source).toContain('mapPopupNearby');
    expect(source).toContain('mapPopupAddFavorite');
    expect(source).toContain('mapPopupRemoveFavorites');
    expect(source).toContain('MarkerAttachmentPanel');
    expect(source).toContain('MarkerProcessRecordPanel');
    expect(source).not.toContain('gisControl/home');
    expect(source).not.toContain('components/map');
    expect(source).not.toContain("from '@/api/gis/map");
  });
});
```

- [ ] **Step 2: Run test and verify it fails**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-source.test.ts
```

Expected: FAIL because `map-popup-detail-drawer.vue` does not exist.

- [ ] **Step 3: Add drawer implementation**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue` with this structure:

```vue
<script setup lang="ts">
import type {
  GisMapPopupDrawerContext,
  GisMapPopupFavorite,
  GisMapPopupFeatureDetail,
  GisMapPopupNearby,
  GisMapPopupRelations,
} from '@/api/gis/map-popup-simulator/model';
import type { ID } from '@/api/common';

import { computed, ref } from 'vue';

import {
  mapPopupAddFavorite,
  mapPopupFeatureDetail,
  mapPopupNearby,
  mapPopupRelations,
  mapPopupRemoveFavorites,
} from '@/api/gis/map-popup-simulator';
import { useVbenDrawer } from '@/components';
import {
  Alert,
  Button,
  Descriptions,
  Empty,
  Space,
  TabPane,
  Table,
  Tabs,
  Tag,
} from 'antdv-next';

import MarkerAttachmentPanel from '../marker/marker-attachment-panel.vue';
import MarkerProcessRecordPanel from '../marker/marker-process-record-panel.vue';
import {
  getMapPopupConfig,
  getMapPopupDetailRecord,
  getMapPopupDisplayCode,
  getMapPopupDisplayName,
  getMapPopupFavoriteId,
} from './popup-config';

const props = defineProps<{ favorites: GisMapPopupFavorite[] }>();
const emit = defineEmits<{
  favoriteChanged: [];
  openBusinessDetail: [payload: { bizId: ID; bizType: string }];
}>();

const context = ref<GisMapPopupDrawerContext>();
const detail = ref<GisMapPopupFeatureDetail>();
const relations = ref<GisMapPopupRelations>();
const nearby = ref<GisMapPopupNearby>();
const loading = ref(false);
const tabLoading = ref(false);
const error = ref('');
const activeTabKey = ref('base');
const loadedTabKeys = ref<string[]>([]);
const locateMessage = ref('');

const config = computed(() => getMapPopupConfig(detail.value?.bizType));
const detailRecord = computed(() => getMapPopupDetailRecord(detail.value));
const displayName = computed(() => getMapPopupDisplayName(detail.value));
const displayCode = computed(() => getMapPopupDisplayCode(detail.value));
const currentFavoriteId = computed(() =>
  getMapPopupFavoriteId(
    props.favorites,
    detail.value?.bizType,
    detail.value?.bizId,
  ),
);
const isFavorite = computed(() => currentFavoriteId.value !== undefined);
const title = computed(() =>
  config.value
    ? `${displayName.value} | ${config.value.popupTypeName}编号：${displayCode.value}`
    : '地图弹窗详情',
);
const coreItems = computed(() =>
  (config.value?.coreFields || []).map((field) => ({
    label: field.label,
    value: formatValue(detailRecord.value[field.field] ?? detail.value?.summary?.[field.field]),
  })),
);
const baseItems = computed(() =>
  Object.entries(detailRecord.value).map(([key, value]) => ({
    key,
    label: key,
    content: formatValue(value),
  })),
);
const relationsColumns = [
  { dataIndex: 'name', title: '名称' },
  { dataIndex: 'bizType', title: '类型', width: 120 },
  { dataIndex: 'code', title: '编号', width: 140 },
  { dataIndex: 'status', title: '状态', width: 100 },
  { dataIndex: 'longitude', title: '经度', width: 120 },
  { dataIndex: 'latitude', title: '纬度', width: 120 },
];
const nearbyColumns = [
  { dataIndex: 'name', title: '名称' },
  { dataIndex: 'bizType', title: '类型', width: 120 },
  { dataIndex: 'distanceMeters', title: '距离', width: 110 },
  { dataIndex: 'status', title: '状态', width: 100 },
  { dataIndex: 'longitude', title: '经度', width: 120 },
  { dataIndex: 'latitude', title: '纬度', width: 120 },
];

const [BasicDrawer, drawerApi] = useVbenDrawer({
  onClosed() {
    resetState();
  },
  async onOpenChange(isOpen) {
    if (!isOpen) return;
    context.value = drawerApi.getData() as GisMapPopupDrawerContext;
    await loadDetail();
  },
});

function formatValue(value: unknown) {
  return value === null || value === undefined || value === '' ? '-' : String(value);
}

function resetState() {
  context.value = undefined;
  detail.value = undefined;
  relations.value = undefined;
  nearby.value = undefined;
  loading.value = false;
  tabLoading.value = false;
  error.value = '';
  activeTabKey.value = 'base';
  loadedTabKeys.value = [];
  locateMessage.value = '';
}

async function loadDetail() {
  if (!context.value) return;
  loading.value = true;
  error.value = '';
  try {
    detail.value = await mapPopupFeatureDetail(
      context.value.bizType,
      context.value.bizId,
    );
    activeTabKey.value = config.value?.tabs[0]?.key || 'base';
    loadedTabKeys.value = [activeTabKey.value];
  } catch {
    error.value = '加载要素详情失败';
  } finally {
    loading.value = false;
  }
}

async function handleTabChange(key: string) {
  activeTabKey.value = key;
  if (!loadedTabKeys.value.includes(key)) {
    loadedTabKeys.value.push(key);
  }
  if (['relations', 'markerRelations', 'outfalls', 'emergencyPools', 'pipelineNodes'].includes(key)) {
    await loadRelations();
  }
  if (['relations', 'markerRelations'].includes(key)) {
    await loadNearby();
  }
}

async function loadRelations() {
  if (!detail.value?.bizType || !detail.value.bizId || relations.value) return;
  tabLoading.value = true;
  try {
    relations.value = await mapPopupRelations(detail.value.bizType, detail.value.bizId);
  } finally {
    tabLoading.value = false;
  }
}

async function loadNearby() {
  if (!detail.value?.bizType || !detail.value.bizId || nearby.value) return;
  tabLoading.value = true;
  try {
    nearby.value = await mapPopupNearby({
      bizId: detail.value.bizId,
      bizType: detail.value.bizType,
      latitude: detail.value.latitude,
      longitude: detail.value.longitude,
    });
  } finally {
    tabLoading.value = false;
  }
}

async function handleFavorite() {
  if (!detail.value?.bizType || !detail.value.bizId) return;
  if (currentFavoriteId.value) {
    await mapPopupRemoveFavorites([currentFavoriteId.value]);
  } else {
    await mapPopupAddFavorite({
      bizId: detail.value.bizId,
      bizType: detail.value.bizType,
      favoriteName: displayName.value,
    });
  }
  emit('favoriteChanged');
}

function handleLocate() {
  if (!detail.value?.located) {
    locateMessage.value = '当前要素缺少可用坐标或 geometry';
    return;
  }
  locateMessage.value = `已模拟定位到当前要素：${detail.value.featureId || '-'}，${formatValue(detail.value.longitude)}，${formatValue(detail.value.latitude)}`;
}

function handleBusinessDetail() {
  if (!detail.value?.bizType || !detail.value.bizId) return;
  emit('openBusinessDetail', {
    bizId: detail.value.bizId,
    bizType: detail.value.bizType,
  });
}

function isLoaded(key: string) {
  return loadedTabKeys.value.includes(key);
}
</script>

<template>
  <BasicDrawer :footer="false" :size="720" :title="title">
    <div class="flex h-full flex-col">
      <Alert v-if="error" :message="error" show-icon type="error">
        <template #action>
          <Button size="small" @click="loadDetail">重试</Button>
        </template>
      </Alert>

      <div v-if="detail && config" class="min-h-0 flex-1 space-y-4 overflow-y-auto pb-4">
        <section aria-label="标题区" class="space-y-2">
          <Space wrap>
            <Tag color="blue">{{ config.popupTypeName }}</Tag>
            <Tag :color="detail.located ? 'green' : 'default'">
              {{ detail.located ? '可定位' : '不可定位' }}
            </Tag>
            <Tag v-if="detail.status">{{ detail.status }}</Tag>
          </Space>
          <div class="text-lg font-medium">{{ displayName }}</div>
        </section>

        <section aria-label="核心信息区" class="grid grid-cols-1 gap-2 md:grid-cols-2">
          <div
            v-for="item in coreItems"
            :key="item.label"
            class="rounded border border-gray-200 p-3"
          >
            <div class="text-xs text-gray-500">{{ item.label }}</div>
            <div class="mt-1 break-all text-sm font-medium">{{ item.value }}</div>
          </div>
        </section>

        <section aria-label="详情标签区">
          <Tabs :active-key="activeTabKey" @change="(key) => handleTabChange(String(key))">
            <TabPane v-for="tab in config.tabs" :key="tab.key" :tab="tab.label">
              <template v-if="isLoaded(tab.key)">
                <Descriptions
                  v-if="tab.key === 'base'"
                  :column="1"
                  :items="baseItems"
                  bordered
                  size="small"
                />
                <MarkerAttachmentPanel
                  v-else-if="tab.key === 'attachments' && detail.bizType === 'MARKER'"
                  :marker-id="detail.bizId"
                />
                <MarkerProcessRecordPanel
                  v-else-if="tab.key === 'operationRecords' && detail.bizType === 'MARKER'"
                  :marker-id="detail.bizId"
                />
                <div
                  v-else-if="['relations', 'markerRelations', 'outfalls', 'emergencyPools', 'pipelineNodes'].includes(tab.key)"
                  class="space-y-3"
                >
                  <div
                    v-for="group in relations?.groups || []"
                    v-show="group.items?.length"
                    :key="group.relationType || group.relationName"
                  >
                    <div class="mb-2 font-medium">
                      {{ group.relationName || group.relationType || '关联信息' }}
                    </div>
                    <Table
                      :columns="relationsColumns"
                      :data-source="group.items || []"
                      :loading="tabLoading"
                      :pagination="false"
                      bordered
                      row-key="featureId"
                      size="small"
                    />
                  </div>
                  <Empty
                    v-if="!tabLoading && !(relations?.groups || []).some((group) => group.items?.length)"
                    description="暂无关联信息"
                  />
                </div>
                <div v-else-if="tab.key === 'monitoring'" class="space-y-3">
                  <Alert message="当前暂无实时采集数据" show-icon type="info" />
                  <Table
                    :columns="[
                      { dataIndex: 'metric', title: '监测指标' },
                      { dataIndex: 'value', title: '当前值' },
                      { dataIndex: 'unit', title: '单位' },
                      { dataIndex: 'time', title: '采集时间' },
                      { dataIndex: 'status', title: '状态' },
                    ]"
                    :data-source="[]"
                    :pagination="false"
                    bordered
                    size="small"
                  />
                </div>
                <div v-else-if="tab.key === 'deviceList'">
                  <Table
                    :columns="[
                      { dataIndex: 'name', title: '设备名称' },
                      { dataIndex: 'code', title: '设备编号' },
                      { dataIndex: 'status', title: '在线状态' },
                      { dataIndex: 'lastCollectTime', title: '最新采集时间' },
                    ]"
                    :data-source="[
                      {
                        code: detailRecord.deviceCode,
                        lastCollectTime: detailRecord.lastCollectTime,
                        name: detailRecord.deviceName,
                        status: detailRecord.healthStatus || detailRecord.status,
                      },
                    ]"
                    :pagination="false"
                    bordered
                    size="small"
                  />
                </div>
                <Alert
                  v-else-if="['topology', 'history', 'warnings'].includes(tab.key)"
                  message="当前后台模拟页仅预留该区域，后续接入拓扑、历史数据或预警接口后展示"
                  show-icon
                  type="info"
                />
                <Alert
                  v-else
                  message="请通过查看业务详情进入原业务页面查看该类资料"
                  show-icon
                  type="info"
                />
              </template>
            </TabPane>
          </Tabs>
        </section>

        <Alert v-if="locateMessage" :message="locateMessage" show-icon type="success" />
      </div>

      <div aria-label="操作按钮区" class="border-t border-gray-200 pt-3">
        <Space wrap>
          <Button :disabled="!detail" @click="handleBusinessDetail">查看业务详情</Button>
          <Button
            v-access:code="['gis:map:favorite']"
            :disabled="!detail"
            @click="handleFavorite"
          >
            {{ isFavorite ? '取消收藏' : '收藏' }}
          </Button>
          <Button :disabled="!detail" @click="handleLocate">模拟定位</Button>
          <Button :disabled="!detail" :loading="loading" @click="loadDetail">刷新数据</Button>
        </Space>
      </div>
    </div>
  </BasicDrawer>
</template>
```

- [ ] **Step 4: Run source test and verify it passes**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-source.test.ts
```

Expected: PASS, 3 tests passed.

- [ ] **Step 5: Run simulator tests together**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__
```

Expected: PASS, 8 tests passed.

- [ ] **Step 6: Commit**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git add src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-source.test.ts
git commit -m "实现GIS地图弹窗模拟抽屉"
```

---

### Task 4: Simulator Page And Business Detail Handoff

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-source.test.ts`

**Interfaces:**
- Consumes:
  - `mapPopupSearch`, `mapPopupFavoriteList`
  - `MapPopupDetailDrawer`
  - Existing business detail modal components:
    - `enterprise-detail-modal.vue`
    - `outfall-detail-modal.vue`
    - `pipeline-detail-modal.vue`
    - `pipeline-node-detail-modal.vue`
    - `monitor-device-detail-modal.vue`
    - `marker-detail-modal.vue`
- Produces:
  - Route component for `gisControl/map-popup-simulator/index`

- [ ] **Step 1: Extend source test for page shell**

Append this test to `map-popup-simulator-source.test.ts`:

```ts
  it('renders the simulator page search, favorite, recent, drawer, and business detail handoff', () => {
    const pagePath = resolve(moduleDir, 'index.vue');
    expect(existsSync(pagePath)).toBe(true);

    const source = readModuleSource('index.vue');

    expect(source).toContain('地图弹窗模拟');
    expect(source).toContain('要素检索');
    expect(source).toContain('我的收藏');
    expect(source).toContain('最近打开');
    expect(source).toContain('mapPopupSearch');
    expect(source).toContain('mapPopupFavoriteList');
    expect(source).toContain('MapPopupDetailDrawer');
    expect(source).toContain('EnterpriseDetailModalComponent');
    expect(source).toContain('OutfallDetailModalComponent');
    expect(source).toContain('PipelineDetailModalComponent');
    expect(source).toContain('PipelineNodeDetailModalComponent');
    expect(source).toContain('MonitorDeviceDetailModalComponent');
    expect(source).toContain('MarkerDetailModalComponent');
    expect(source).not.toContain('gisControl/home');
    expect(source).not.toContain('components/map');
    expect(source).not.toContain("from '@/api/gis/map");
  });
```

- [ ] **Step 2: Run test and verify it fails**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-source.test.ts
```

Expected: FAIL because `index.vue` does not exist.

- [ ] **Step 3: Add simulator page**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/index.vue`:

```vue
<script setup lang="ts">
import type {
  GisMapPopupBizType,
  GisMapPopupDrawerContext,
  GisMapPopupFavorite,
  GisMapPopupSearchGroup,
  GisMapPopupSearchItem,
} from '@/api/gis/map-popup-simulator/model';
import type { ID } from '@/api/common';

import { computed, onMounted, reactive, ref } from 'vue';

import {
  mapPopupFavoriteList,
  mapPopupSearch,
} from '@/api/gis/map-popup-simulator';
import { Page, useVbenDrawer, useVbenModal } from '@/components';
import {
  Button,
  CheckboxGroup,
  Empty,
  Input,
  List,
  ListItem,
  Space,
  Spin,
  Tag,
} from 'antdv-next';

import EnterpriseDetailModalComponent from '../enterprise/enterprise-detail-modal.vue';
import MarkerDetailModalComponent from '../marker/marker-detail-modal.vue';
import MonitorDeviceDetailModalComponent from '../monitor-device/monitor-device-detail-modal.vue';
import OutfallDetailModalComponent from '../outfall/outfall-detail-modal.vue';
import PipelineDetailModalComponent from '../pipeline/pipeline-detail-modal.vue';
import PipelineNodeDetailModalComponent from '../pipeline-node/pipeline-node-detail-modal.vue';
import MapPopupDetailDrawer from './map-popup-detail-drawer.vue';
import {
  MAP_POPUP_CONFIGS,
  MAP_POPUP_SUPPORTED_BIZ_TYPES,
  getMapPopupConfig,
  isMapPopupSupportedBizType,
} from './popup-config';

const searchForm = reactive({
  bizTypes: [...MAP_POPUP_SUPPORTED_BIZ_TYPES],
  keyword: '',
});
const searching = ref(false);
const favoriteLoading = ref(false);
const searchGroups = ref<GisMapPopupSearchGroup[]>([]);
const favorites = ref<GisMapPopupFavorite[]>([]);
const recentItems = ref<GisMapPopupSearchItem[]>([]);

const bizTypeOptions = computed(() =>
  MAP_POPUP_SUPPORTED_BIZ_TYPES.map((bizType) => ({
    label: MAP_POPUP_CONFIGS[bizType].popupTypeName,
    value: bizType,
  })),
);
const hasResults = computed(() =>
  searchGroups.value.some((group) => (group.items?.length || 0) > 0),
);

const [MapPopupDetailDrawer, drawerApi] = useVbenDrawer({
  connectedComponent: MapPopupDetailDrawer,
});
const [EnterpriseDetailModal, enterpriseDetailApi] = useVbenModal({
  connectedComponent: EnterpriseDetailModalComponent,
});
const [OutfallDetailModal, outfallDetailApi] = useVbenModal({
  connectedComponent: OutfallDetailModalComponent,
});
const [PipelineDetailModal, pipelineDetailApi] = useVbenModal({
  connectedComponent: PipelineDetailModalComponent,
});
const [PipelineNodeDetailModal, pipelineNodeDetailApi] = useVbenModal({
  connectedComponent: PipelineNodeDetailModalComponent,
});
const [MonitorDeviceDetailModal, monitorDeviceDetailApi] = useVbenModal({
  connectedComponent: MonitorDeviceDetailModalComponent,
});
const [MarkerDetailModal, markerDetailApi] = useVbenModal({
  connectedComponent: MarkerDetailModalComponent,
});

async function handleSearch() {
  searching.value = true;
  try {
    const result = await mapPopupSearch({
      bizTypes: searchForm.bizTypes as GisMapPopupBizType[],
      keyword: searchForm.keyword.trim(),
      pageNum: 1,
      pageSize: 50,
    });
    searchGroups.value = normalizeSearchGroups(result.groups, result.items);
  } finally {
    searching.value = false;
  }
}

function handleReset() {
  searchForm.keyword = '';
  searchForm.bizTypes = [...MAP_POPUP_SUPPORTED_BIZ_TYPES];
  searchGroups.value = [];
}

async function loadFavorites() {
  favoriteLoading.value = true;
  try {
    favorites.value = await mapPopupFavoriteList();
  } finally {
    favoriteLoading.value = false;
  }
}

function normalizeSearchGroups(
  groups?: GisMapPopupSearchGroup[],
  items?: GisMapPopupSearchItem[],
) {
  if (groups?.length) {
    return groups.filter((group) => isMapPopupSupportedBizType(group.bizType));
  }
  const grouped = new Map<GisMapPopupBizType, GisMapPopupSearchItem[]>();
  for (const item of items || []) {
    if (!isMapPopupSupportedBizType(item.bizType)) continue;
    const current = grouped.get(item.bizType) || [];
    current.push(item);
    grouped.set(item.bizType, current);
  }
  return [...grouped.entries()].map(([bizType, groupItems]) => ({
    bizType,
    bizTypeName: getMapPopupConfig(bizType)?.popupTypeName,
    items: groupItems,
    total: groupItems.length,
  }));
}

function openPopup(item: GisMapPopupSearchItem | GisMapPopupFavorite, openedFrom: GisMapPopupDrawerContext['openedFrom']) {
  if (!isMapPopupSupportedBizType(item.bizType) || !item.bizId) {
    window.message.warning('当前要素暂未纳入六类弹窗模拟范围');
    return;
  }
  addRecent(item);
  drawerApi.setData({
    bizId: item.bizId,
    bizType: item.bizType,
    openedFrom,
  });
  drawerApi.open();
}

function addRecent(item: GisMapPopupSearchItem | GisMapPopupFavorite) {
  if (!item.bizType || !item.bizId) return;
  recentItems.value = [
    item,
    ...recentItems.value.filter(
      (recent) =>
        recent.bizType !== item.bizType ||
        String(recent.bizId) !== String(item.bizId),
    ),
  ].slice(0, 10);
}

function openBusinessDetail(payload: { bizId: ID; bizType: string }) {
  const apiMap = {
    ENTERPRISE: enterpriseDetailApi,
    MARKER: markerDetailApi,
    MONITOR_DEVICE: monitorDeviceDetailApi,
    OUTFALL: outfallDetailApi,
    PIPELINE: pipelineDetailApi,
    PIPELINE_NODE: pipelineNodeDetailApi,
  } as const;
  if (!isMapPopupSupportedBizType(payload.bizType)) return;
  const modalApi = apiMap[payload.bizType];
  modalApi.setData({ id: payload.bizId });
  modalApi.open();
}

function getTypeName(bizType?: string) {
  return getMapPopupConfig(bizType)?.popupTypeName || bizType || '-';
}

onMounted(loadFavorites);
</script>

<template>
  <Page :auto-content-height="true">
    <div class="flex h-full flex-col gap-4">
      <section class="bg-card rounded-lg p-4" aria-label="要素检索">
        <div class="mb-3 text-[16px] font-medium">地图弹窗模拟</div>
        <Space direction="vertical" class="w-full" :size="12">
          <Input
            v-model:value="searchForm.keyword"
            allow-clear
            placeholder="输入名称、编号等关键词"
            @press-enter="handleSearch"
          />
          <CheckboxGroup
            v-model:value="searchForm.bizTypes"
            :options="bizTypeOptions"
          />
          <Space>
            <Button :loading="searching" type="primary" @click="handleSearch">
              搜索
            </Button>
            <Button @click="handleReset">重置</Button>
          </Space>
        </Space>
      </section>

      <div class="grid min-h-0 flex-1 grid-cols-1 gap-4 xl:grid-cols-[1fr_320px]">
        <section class="bg-card min-h-0 overflow-y-auto rounded-lg p-4" aria-label="检索结果">
          <Spin :spinning="searching">
            <div class="mb-3 text-[16px] font-medium">检索结果</div>
            <Empty v-if="!hasResults" description="请输入条件后搜索六类要素" />
            <div v-for="group in searchGroups" :key="group.bizType" class="mb-4">
              <div class="mb-2 font-medium">
                {{ getTypeName(group.bizType) }}
                <span class="text-gray-500">({{ group.total || group.items?.length || 0 }})</span>
              </div>
              <List bordered :data-source="group.items || []" size="small">
                <template #renderItem="{ item }">
                  <ListItem class="cursor-pointer" @click="openPopup(item, 'search')">
                    <Space wrap>
                      <Tag color="blue">{{ getTypeName(item.bizType) }}</Tag>
                      <span class="font-medium">{{ item.name || item.featureId }}</span>
                      <span class="text-gray-500">{{ item.code || '-' }}</span>
                      <Tag :color="item.located ? 'green' : 'default'">
                        {{ item.located ? '可定位' : '不可定位' }}
                      </Tag>
                    </Space>
                  </ListItem>
                </template>
              </List>
            </div>
          </Spin>
        </section>

        <aside class="flex min-h-0 flex-col gap-4">
          <section class="bg-card min-h-0 flex-1 overflow-y-auto rounded-lg p-4" aria-label="我的收藏">
            <div class="mb-3 flex items-center justify-between">
              <span class="text-[16px] font-medium">我的收藏</span>
              <Button size="small" :loading="favoriteLoading" @click="loadFavorites">
                刷新
              </Button>
            </div>
            <Spin :spinning="favoriteLoading">
              <Empty v-if="favorites.length === 0" description="暂无收藏" />
              <List v-else :data-source="favorites" size="small">
                <template #renderItem="{ item }">
                  <ListItem class="cursor-pointer" @click="openPopup(item, 'favorite')">
                    <div class="w-full">
                      <div class="font-medium">{{ item.favoriteName || item.name }}</div>
                      <div class="text-xs text-gray-500">
                        {{ getTypeName(item.bizType) }} / {{ item.code || item.featureId }}
                      </div>
                    </div>
                  </ListItem>
                </template>
              </List>
            </Spin>
          </section>

          <section class="bg-card min-h-0 flex-1 overflow-y-auto rounded-lg p-4" aria-label="最近打开">
            <div class="mb-3 text-[16px] font-medium">最近打开</div>
            <Empty v-if="recentItems.length === 0" description="暂无最近打开" />
            <List v-else :data-source="recentItems" size="small">
              <template #renderItem="{ item }">
                <ListItem class="cursor-pointer" @click="openPopup(item, 'recent')">
                  <div class="w-full">
                    <div class="font-medium">{{ item.name || item.featureId }}</div>
                    <div class="text-xs text-gray-500">
                      {{ getTypeName(item.bizType) }} / {{ item.code || '-' }}
                    </div>
                  </div>
                </ListItem>
              </template>
            </List>
          </section>
        </aside>
      </div>
    </div>

    <MapPopupDetailDrawer
      :favorites="favorites"
      @favorite-changed="loadFavorites"
      @open-business-detail="openBusinessDetail"
    />
    <EnterpriseDetailModal />
    <OutfallDetailModal />
    <PipelineDetailModal />
    <PipelineNodeDetailModal />
    <MonitorDeviceDetailModal />
    <MarkerDetailModal />
  </Page>
</template>
```

- [ ] **Step 4: Run source tests and verify they pass**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-source.test.ts
```

Expected: PASS, 4 tests passed.

- [ ] **Step 5: Run all simulator tests**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__
```

Expected: PASS, 9 tests passed.

- [ ] **Step 6: Commit**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git add src/views/gisControl/map-popup-simulator/index.vue src/views/gisControl/map-popup-simulator/__tests__/map-popup-simulator-source.test.ts
git commit -m "新增GIS地图弹窗模拟页面"
```

---

### Task 5: Menu SQL And Documentation

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/script/sql/gis.sql`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`

**Interfaces:**
- Consumes:
  - Frontend component path `gisControl/map-popup-simulator/index`
  - Existing permission `gis:map:query`
- Produces:
  - SQL menu row for backend dynamic routes.
  - Updated docs and task status.

- [ ] **Step 1: Add a failing SQL/documentation source check manually**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
rg -n "地图弹窗模拟|map-popup-simulator|GIS-CHANGE-0055" script/sql/gis.sql docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md
```

Expected before edits: `GIS-CHANGE-0055` exists, but `script/sql/gis.sql` does not contain `map-popup-simulator`.

- [ ] **Step 2: Add menu SQL**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/script/sql/gis.sql`.

Insert after the GIS 首页 menu row:

```sql
insert into sys_menu values(1762500000000010060, '地图弹窗模拟', 2065264435655626754, 6, 'map-popup-simulator', 'gisControl/map-popup-simulator/index', '', 'N', 'Y', 'C', '0', '0', 'gis:map:query', 'map', '', '', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS地图弹窗模拟页面');
```

If the local SQL uses a different GIS root parent than `2065264435655626754`, keep the same parent used by `GIS首页`.

- [ ] **Step 3: Update phase2 README plan/task rows**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`.

Add a plan index row near the other plans:

```md
| 计划 | [后台地图弹窗模拟页实施计划](../plans/2026-06-30-gis-phase2-map-popup-simulator.md) | 二期后台补充实施拆解：地图弹窗模拟 API、六类弹窗配置、抽屉、模拟页、菜单和验证 |
```

Add a task ledger row after 第 16 步 or near the phase2 backend page rows:

```md
| 后台运营页面 | 后台地图弹窗模拟页 | 新增后台“地图弹窗模拟”页面，在真实地图暂未接入时通过检索和收藏模拟地图点击，右侧抽屉按实测点、排水节点、排水户、河道排口、管网、用户标注点六类展示完整地图弹窗；实测点由现有监测设备数据承接，不修改真实 GIS 地图页 | [设计](../specs/2026-06-30-gis-phase2-map-popup-simulator-design.md)、[计划](../plans/2026-06-30-gis-phase2-map-popup-simulator.md) / [GIS-CHANGE-0055](../GIS-DESIGN-CHANGES.md) | 前端仓库为本计划实现提交号；后端 SQL 为本计划菜单提交号 | 实现完成后记录前端目标测试、GIS 路径过滤 typecheck、SQL 静态检查和前后端 `diff --check` | 🔄 进行中 |
```

- [ ] **Step 4: Update global design change**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`.

Update the `GIS-CHANGE-0055` result text to include this implementation plan:

```md
已新增后台地图弹窗模拟页设计文档和实施计划；页面将通过检索或收藏模拟地图点击，右侧抽屉按六类要素展示标题区、核心信息区、详情标签区和操作按钮区；现阶段“实测点”由现有 `MONITOR_DEVICE` 监测设备数据承接，页面文案显示为“实测点”；不修改真实 GIS 地图页，不新增后端接口
```

Keep status `🔄 处理中` until implementation verification is complete.

- [ ] **Step 5: Verify docs and SQL**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
rg -n "地图弹窗模拟|map-popup-simulator|2026-06-30-gis-phase2-map-popup-simulator" script/sql/gis.sql docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md
git diff --check -- script/sql/gis.sql docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md
```

Expected: `rg` finds the SQL/menu/doc rows, `git diff --check` has no output.

- [ ] **Step 6: Commit**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
git add script/sql/gis.sql docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md
git commit -m "接入GIS地图弹窗模拟菜单"
```

---

### Task 6: Final Verification And Documentation Closeout

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`

**Interfaces:**
- Consumes:
  - All prior implementation commits.
- Produces:
  - Final verification evidence and completed task status.

- [ ] **Step 1: Run frontend simulator and helper tests**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__ src/views/gisControl/_shared/__tests__/map-helper-api.test.ts src/views/gisControl/_shared/__tests__/map-helper-panels.test.ts
```

Expected: PASS for simulator tests plus existing map-helper tests.

- [ ] **Step 2: Run GIS path filtered typecheck**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm typecheck 2>&1 | rg "src/(api/gis|views/gisControl)"
```

Expected: no output. If global typecheck fails only in non-GIS baseline files, document that exact fact; do not claim full typecheck passes.

- [ ] **Step 3: Run backend SQL and whitespace checks**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
rg -n "地图弹窗模拟|map-popup-simulator|gis:map:query" script/sql/gis.sql
git diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
```

Expected: SQL row exists, both `diff --check` commands have no output.

- [ ] **Step 4: Run optional backend target tests if dependencies resolve**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
mvn -pl ruoyi-modules/ruoyi-gis -am -Dtest=GisMapFeatureDetailPolicyTest,GisMapFavoritePolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest test
```

Expected: PASS if Maven dependencies resolve. If it fails with unresolved artifacts such as `org.eclipse.imagen:imagen-core:0.9.0`, document the dependency resolution blocker and do not treat it as an implementation failure.

- [ ] **Step 5: Update docs with final status**

Modify `docs/superpowers/gis-phase2/README.md`:

- Change the `后台地图弹窗模拟页` task status from `🔄 进行中` to `✅ 已完成`.
- Replace “待实现后回填...” with actual verification evidence from Steps 1-4.
- Add frontend and SQL commit hashes from prior tasks.

Modify `docs/superpowers/GIS-DESIGN-CHANGES.md`:

- Change `GIS-CHANGE-0055` status from `🔄 处理中` to `✅ 已处理`.
- Append implementation commit hashes and final verification evidence.

- [ ] **Step 6: Verify final docs**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
rg -n "待实现后回填|🔄 进行中|GIS-CHANGE-0055.*🔄" docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md
git diff --check -- docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md
```

Expected: `rg` has no matches for unfinished simulator status, `git diff --check` has no output.

- [ ] **Step 7: Commit closeout docs**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
git add docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md
git commit -m "收口GIS地图弹窗模拟页文档"
```

---

## Self-Review

- Spec coverage: The plan covers the standalone simulator page, six popup types, `MONITOR_DEVICE` as 实测点, existing map APIs, favorite/unfavorite, simulated locate, business detail handoff, marker images/process records, menu SQL, no real map imports, lazy tab state, and verification.
- Scope check: The plan does not add backend business endpoints and does not touch real map display directories. Backend work is limited to menu SQL.
- Placeholder scan: The plan contains no unfinished implementation markers or vague open-ended action steps.
- Type consistency: `GisMapPopupBizType`, API wrapper names, drawer context, config helper names, and emitted events are defined before consumers use them.
- Verification: Each task has a focused failing test or source check before implementation and a concrete pass command after implementation.
