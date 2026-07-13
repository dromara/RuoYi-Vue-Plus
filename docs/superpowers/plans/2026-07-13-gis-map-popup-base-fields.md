# GIS Map Popup Base Fields Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make the six GIS map popup simulator base tabs display only the customer-specified fields in the required order, with frontend-only composite formatting and pipeline-node direction derivation from existing APIs.

**Architecture:** Add ordered `baseFields` metadata to the existing six-type popup configuration, place all composite display behavior in a focused formatter module, and make the drawer build descriptions exclusively from that metadata. For pipeline nodes, reuse the existing relation and feature-detail endpoints, load related pipeline details in parallel, and classify them by `startNodeId` and `endNodeId` without changing backend contracts.

**Tech Stack:** Vue 3, TypeScript, Vite 8, antdv-next, alova, Vitest, pnpm 11.2.2.

## Global Constraints

- Modify only `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web` business code; do not change backend Java or SQL.
- Do not modify the existing user change in `nanda-gis-web/vite.config.ts`.
- Node version remains `^22.18.0 || ^24.0.0`; package manager remains `pnpm@11.2.2`.
- Do not add dependencies.
- Keep the existing core information cards, non-base tabs, favorite action, simulated locate action, refresh action, and business-detail handoff unchanged.
- The base tab must show only configured fields, in configured order. Empty or unavailable values display `-`.
- Do not import the real GIS map page, `src/components/map`, or `src/api/gis/map`.
- Use TDD for every behavior change: failing focused test, minimal implementation, passing test, then commit.

---

## File Structure

- Modify `src/views/gisControl/map-popup-simulator/popup-config.ts`
  - Define base-field metadata types and the exact ordered fields for all six popup types.
- Create `src/views/gisControl/map-popup-simulator/popup-formatters.ts`
  - Format ordinary/configured values, date ranges, coordinates, GeoJSON bounds, pipeline endpoints, marker creator display, and pipeline-node direction lists.
- Modify `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
  - Render configured base items and load pipeline-node direction data through existing APIs.
- Create `src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts`
  - Protect exact labels, counts, and order for all six popup types.
- Create `src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts`
  - Verify composite formatting, GeoJSON handling, fallback behavior, and pipeline direction classification.
- Create `src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`
  - Protect drawer integration boundaries and prevent regression to automatic detail-object expansion.

---

### Task 1: Define Exact Ordered Base Fields

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-config.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts`

**Interfaces:**
- Produces: `MapPopupBaseFieldFormat`, `MapPopupBaseFieldConfig`, and `MapPopupTypeConfig.baseFields`.
- Consumes: existing `MAP_POPUP_CONFIGS` and six `GisMapPopupBizType` values.

- [ ] **Step 1: Write the failing base-field configuration test**

Create `src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts`:

```ts
import { describe, expect, it, vi } from 'vitest';

vi.mock('@/utils/dict', () => ({
  getDictOptions: (dictName: string) => [
    {
      label: `${dictName}-label`,
      value: `${dictName}-value`,
    },
  ],
}));

import { MAP_POPUP_CONFIGS } from '../popup-config';

const expectedLabels = {
  ENTERPRISE: [
    '统一社会信用代码',
    '企业地址',
    '法定代表人',
    '联系人',
    '联系电话',
    '排水许可有效期',
    '经营范围',
    '企业边界GPS',
  ],
  MARKER: [
    '标注点类型',
    '标注人',
    '标注时间',
    'GPS坐标',
    '所属区域',
    '详情描述',
    '可见范围',
  ],
  MONITOR_DEVICE: [
    '实测点类型',
    '经纬度',
    '安装时间',
    '运维单位',
    '联系人',
    '联系电话',
  ],
  OUTFALL: [
    '排口类型',
    '排放去向',
    '接入河道名称',
    '桩号',
    '管径',
    '管底高程',
    '许可排放量',
    '建设时间',
    '运维单位',
    '联系人',
    '联系电话',
    '备注信息',
  ],
  PIPELINE: [
    '管网类型',
    '起点-终点',
    '管材',
    '埋设深度',
    '验收时间',
    '运维单位',
    '联系人',
    '联系电话',
  ],
  PIPELINE_NODE: [
    '节点类型',
    '井室尺寸',
    '井底高程',
    '地面高程',
    '接入管信息',
    '接出管信息',
    '建设时间',
    '运维单位',
  ],
} as const;

describe('GIS map popup base field config', () => {
  it.each(Object.entries(expectedLabels))(
    '%s exposes only the required base fields in order',
    (bizType, labels) => {
      expect(
        MAP_POPUP_CONFIGS[
          bizType as keyof typeof MAP_POPUP_CONFIGS
        ].baseFields.map((item) => item.label),
      ).toEqual(labels);
    },
  );

  it('declares composite formatters for derived values', () => {
    expect(MAP_POPUP_CONFIGS.ENTERPRISE.baseFields.at(-1)?.format).toBe(
      'boundaryGps',
    );
    expect(MAP_POPUP_CONFIGS.PIPELINE_NODE.baseFields[4]?.format).toBe(
      'nodeInletPipelines',
    );
    expect(MAP_POPUP_CONFIGS.PIPELINE_NODE.baseFields[5]?.format).toBe(
      'nodeOutletPipelines',
    );
  });
});
```

- [ ] **Step 2: Run the test and verify it fails**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts
```

Expected: FAIL because `MapPopupTypeConfig` and `MAP_POPUP_CONFIGS` do not contain `baseFields`.

- [ ] **Step 3: Add base-field types and exact configuration**

Add these interfaces near `MapPopupFieldConfig` in `popup-config.ts`:

```ts
export type MapPopupBaseFieldFormat =
  | 'boundaryGps'
  | 'coordinate'
  | 'dateRange'
  | 'markerCreator'
  | 'nodeInletPipelines'
  | 'nodeOutletPipelines'
  | 'pipelineEndpoints';

export interface MapPopupBaseFieldConfig extends MapPopupFieldConfig {
  fields?: string[];
  format?: MapPopupBaseFieldFormat;
}
```

Add `baseFields: MapPopupBaseFieldConfig[];` to `MapPopupTypeConfig`, then add the following property to each configuration object:

```ts
// ENTERPRISE
baseFields: [
  { field: 'creditCode', label: '统一社会信用代码' },
  { field: 'address', label: '企业地址' },
  { field: 'legalPerson', label: '法定代表人' },
  { field: 'contactPerson', label: '联系人' },
  { field: 'contactPhone', label: '联系电话' },
  {
    field: 'drainagePermitValidity',
    fields: ['drainagePermitStartDate', 'drainagePermitEndDate'],
    format: 'dateRange',
    label: '排水许可有效期',
  },
  { field: 'businessScope', label: '经营范围' },
  {
    field: 'boundaryGps',
    fields: ['boundaryJson'],
    format: 'boundaryGps',
    label: '企业边界GPS',
  },
],

// MARKER
baseFields: [
  { field: 'markerType', label: '标注点类型' },
  {
    field: 'markerCreator',
    fields: [
      'createUserName',
      'creatorName',
      'createByName',
      'createUserId',
      'createBy',
    ],
    format: 'markerCreator',
    label: '标注人',
  },
  { field: 'markerTime', label: '标注时间' },
  {
    field: 'gpsCoordinate',
    fields: ['longitude', 'latitude'],
    format: 'coordinate',
    label: 'GPS坐标',
  },
  { field: 'deptName', label: '所属区域' },
  { field: 'description', label: '详情描述' },
  { field: 'visibilityScope', label: '可见范围' },
],

// MONITOR_DEVICE
baseFields: [
  { field: 'deviceType', label: '实测点类型' },
  {
    field: 'coordinate',
    fields: ['longitude', 'latitude'],
    format: 'coordinate',
    label: '经纬度',
  },
  { field: 'installDate', label: '安装时间' },
  { field: 'operationUnit', label: '运维单位' },
  { field: 'contactPerson', label: '联系人' },
  { field: 'contactPhone', label: '联系电话' },
],

// OUTFALL
baseFields: [
  { field: 'outfallType', label: '排口类型' },
  { field: 'dischargeDestination', label: '排放去向' },
  { field: 'riverId', label: '接入河道名称' },
  { field: 'stakeNo', label: '桩号' },
  { field: 'pipeDiameter', label: '管径' },
  { field: 'pipeBottomElevation', label: '管底高程' },
  { field: 'permittedDischarge', label: '许可排放量' },
  { field: 'constructionDate', label: '建设时间' },
  { field: 'operationUnit', label: '运维单位' },
  { field: 'contactPerson', label: '联系人' },
  { field: 'contactPhone', label: '联系电话' },
  { field: 'remark', label: '备注信息' },
],

// PIPELINE
baseFields: [
  { field: 'pipelineType', label: '管网类型' },
  {
    field: 'pipelineEndpoints',
    fields: ['startNodeName', 'startNodeId', 'endNodeName', 'endNodeId'],
    format: 'pipelineEndpoints',
    label: '起点-终点',
  },
  { field: 'pipeMaterial', label: '管材' },
  { field: 'buriedDepth', label: '埋设深度' },
  { field: 'acceptanceDate', label: '验收时间' },
  { field: 'operationUnit', label: '运维单位' },
  { field: 'contactPerson', label: '联系人' },
  { field: 'contactPhone', label: '联系电话' },
],

// PIPELINE_NODE
baseFields: [
  { field: 'nodeType', label: '节点类型' },
  { field: 'chamberSize', label: '井室尺寸' },
  { field: 'bottomElevation', label: '井底高程' },
  { field: 'groundElevation', label: '地面高程' },
  {
    field: 'nodeInletPipelines',
    format: 'nodeInletPipelines',
    label: '接入管信息',
  },
  {
    field: 'nodeOutletPipelines',
    format: 'nodeOutletPipelines',
    label: '接出管信息',
  },
  { field: 'constructionDate', label: '建设时间' },
  { field: 'operationUnit', label: '运维单位' },
],
```

- [ ] **Step 4: Run the configuration test**

Run the command from Step 2.

Expected: PASS with 7 tests.

- [ ] **Step 5: Commit the configuration contract**

```bash
git add src/views/gisControl/map-popup-simulator/popup-config.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts
git commit -m "feat(gis): 配置模拟弹窗基础字段"
```

---

### Task 2: Add Composite Formatting And Direction Classification

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-formatters.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts`

**Interfaces:**
- Consumes: `MapPopupTypeConfig.baseFields`, `getMapPopupFieldValue`, and `GisMapPopupFeatureDetail`.
- Produces:
  - `MapPopupDerivedValues`
  - `buildMapPopupBaseItems(config, record, derivedValues)`
  - `classifyNodePipelines(nodeCode, pipelineDetails)`

- [ ] **Step 1: Write failing formatter tests**

Create `src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts` with focused cases:

```ts
import { describe, expect, it, vi } from 'vitest';

vi.mock('@/utils/dict', () => ({
  getDictOptions: (dictName: string) => [
    {
      label: `${dictName}-label`,
      value: `${dictName}-value`,
    },
  ],
}));

import {
  buildMapPopupBaseItems,
  classifyNodePipelines,
  formatBoundaryGps,
  formatCoordinate,
  formatDateRange,
} from '../popup-formatters';
import { MAP_POPUP_CONFIGS } from '../popup-config';

describe('GIS map popup formatters', () => {
  it('formats date ranges and missing endpoints', () => {
    expect(formatDateRange('2026-01-01', '2026-12-31')).toBe(
      '2026-01-01 至 2026-12-31',
    );
    expect(formatDateRange('2026-01-01', undefined)).toBe(
      '2026-01-01 至 -',
    );
    expect(formatDateRange(undefined, undefined)).toBe('-');
  });

  it('formats longitude and latitude with hemispheres', () => {
    expect(formatCoordinate(120.152, 30.283)).toBe(
      '120.1520°E,30.2830°N',
    );
    expect(formatCoordinate(-120.152, -30.283)).toBe(
      '120.1520°W,30.2830°S',
    );
    expect(formatCoordinate(undefined, 30.283)).toBe('-');
  });

  it('calculates Polygon and MultiPolygon bounds', () => {
    expect(
      formatBoundaryGps(
        JSON.stringify({
          coordinates: [
            [
              [120.152, 30.283],
              [120.155, 30.286],
              [120.152, 30.283],
            ],
          ],
          type: 'Polygon',
        }),
      ),
    ).toBe('120.1520°E,30.2830°N ~ 120.1550°E,30.2860°N');

    expect(
      formatBoundaryGps({
        coordinates: [
          [[[120.15, 30.28], [120.16, 30.29]]],
          [[[120.14, 30.27], [120.17, 30.3]]],
        ],
        type: 'MultiPolygon',
      }),
    ).toBe('120.1400°E,30.2700°N ~ 120.1700°E,30.3000°N');
    expect(
      formatBoundaryGps({
        geometry: {
          coordinates: [[[120.152, 30.283], [120.155, 30.286]]],
          type: 'Polygon',
        },
        properties: {},
        type: 'Feature',
      }),
    ).toBe('120.1520°E,30.2830°N ~ 120.1550°E,30.2860°N');
    expect(formatBoundaryGps('{invalid')).toBe('-');
  });

  it('keeps dictionary fields on the existing label conversion path', () => {
    const items = buildMapPopupBaseItems(
      MAP_POPUP_CONFIGS.OUTFALL,
      { outfallType: 'gis_outfall_type-value' },
      {},
    );
    expect(items[0]?.content).toBe('gis_outfall_type-label');
  });

  it('builds only configured enterprise base items', () => {
    const items = buildMapPopupBaseItems(
      MAP_POPUP_CONFIGS.ENTERPRISE,
      {
        address: '测试路1号',
        creditCode: '91330000TEST',
        enterpriseCode: 'QY001',
        status: '0',
      },
      {},
    );

    expect(items.map((item) => item.label)).toEqual(
      MAP_POPUP_CONFIGS.ENTERPRISE.baseFields.map((item) => item.label),
    );
    expect(items.some((item) => item.label === '企业编号')).toBe(false);
    expect(items.find((item) => item.label === '联系人')?.content).toBe('-');
  });

  it('formats pipeline endpoints from names with id fallback support', () => {
    const items = buildMapPopupBaseItems(
      MAP_POPUP_CONFIGS.PIPELINE,
      {
        endNodeId: 'NODE-02',
        startNodeName: '一号节点',
      },
      {},
    );
    expect(items.find((item) => item.label === '起点-终点')?.content).toBe(
      '一号节点 - NODE-02',
    );
  });

  it('classifies related pipelines by current node code', () => {
    expect(
      classifyNodePipelines('NODE-02', [
        {
          bizType: 'PIPELINE',
          code: 'PIPE-IN',
          detail: {
            endNodeId: 'NODE-02',
            pipelineCode: 'PIPE-IN',
            pipelineName: '接入管网',
            startNodeId: 'NODE-01',
          },
          name: '接入管网',
        },
        {
          bizType: 'PIPELINE',
          code: 'PIPE-OUT',
          detail: {
            endNodeId: 'NODE-03',
            pipelineCode: 'PIPE-OUT',
            pipelineName: '接出管网',
            startNodeId: 'NODE-02',
          },
          name: '接出管网',
        },
      ]),
    ).toEqual({
      inlet: ['接入管网（PIPE-IN）'],
      outlet: ['接出管网（PIPE-OUT）'],
    });
  });
});
```

- [ ] **Step 2: Run the formatter test and verify it fails**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts
```

Expected: FAIL because `popup-formatters.ts` does not exist.

- [ ] **Step 3: Implement the formatter module**

Create `popup-formatters.ts` with these public contracts and behavior:

```ts
import type { GisMapPopupFeatureDetail } from '@/api/gis/map-popup-simulator/model';

import type {
  MapPopupBaseFieldConfig,
  MapPopupTypeConfig,
} from './popup-config';

import { getMapPopupFieldValue } from './popup-config';

export interface MapPopupDerivedValues {
  nodeInletPipelines?: string[];
  nodeOutletPipelines?: string[];
}

export interface NodePipelineDirections {
  inlet: string[];
  outlet: string[];
}

function isEmpty(value: unknown) {
  return value === null || value === undefined || value === '';
}

function firstPresent(record: Record<string, any>, fields: string[] = []) {
  for (const field of fields) {
    const value = record[field];
    if (!isEmpty(value)) return value;
  }
  return undefined;
}

function formatHemisphere(value: number, positive: string, negative: string) {
  return `${Math.abs(value).toFixed(4)}°${value >= 0 ? positive : negative}`;
}

export function formatCoordinate(longitude: unknown, latitude: unknown) {
  if (isEmpty(longitude) || isEmpty(latitude)) return '-';
  const lon = Number(longitude);
  const lat = Number(latitude);
  if (!Number.isFinite(lon) || !Number.isFinite(lat)) return '-';
  return `${formatHemisphere(lon, 'E', 'W')},${formatHemisphere(lat, 'N', 'S')}`;
}

export function formatDateRange(start: unknown, end: unknown) {
  if (isEmpty(start) && isEmpty(end)) return '-';
  return `${isEmpty(start) ? '-' : String(start)} 至 ${isEmpty(end) ? '-' : String(end)}`;
}

function collectCoordinates(value: unknown, result: Array<[number, number]>) {
  if (Array.isArray(value)) {
    if (
      value.length >= 2 &&
      typeof value[0] === 'number' &&
      Number.isFinite(value[0]) &&
      typeof value[1] === 'number' &&
      Number.isFinite(value[1])
    ) {
      result.push([value[0], value[1]]);
      return;
    }
    value.forEach((item) => collectCoordinates(item, result));
    return;
  }
  if (!value || typeof value !== 'object') return;
  const object = value as Record<string, unknown>;
  if (object.type === 'FeatureCollection') {
    collectCoordinates(object.features, result);
    return;
  }
  if (object.type === 'Feature') {
    collectCoordinates(object.geometry, result);
    return;
  }
  collectCoordinates(object.coordinates, result);
}

export function formatBoundaryGps(boundary: unknown) {
  try {
    const parsed = typeof boundary === 'string' ? JSON.parse(boundary) : boundary;
    const coordinates: Array<[number, number]> = [];
    collectCoordinates(parsed, coordinates);
    if (!coordinates.length) return '-';
    const longitudes = coordinates.map(([longitude]) => longitude);
    const latitudes = coordinates.map(([, latitude]) => latitude);
    return `${formatCoordinate(Math.min(...longitudes), Math.min(...latitudes))} ~ ${formatCoordinate(Math.max(...longitudes), Math.max(...latitudes))}`;
  } catch {
    return '-';
  }
}

function formatPipelineEndpoints(record: Record<string, any>) {
  const start = firstPresent(record, ['startNodeName', 'startNodeId']);
  const end = firstPresent(record, ['endNodeName', 'endNodeId']);
  if (isEmpty(start) && isEmpty(end)) return '-';
  return `${isEmpty(start) ? '-' : String(start)} - ${isEmpty(end) ? '-' : String(end)}`;
}

function formatBaseField(
  config: MapPopupTypeConfig,
  field: MapPopupBaseFieldConfig,
  record: Record<string, any>,
  derivedValues: MapPopupDerivedValues,
) {
  switch (field.format) {
    case 'boundaryGps':
      return formatBoundaryGps(firstPresent(record, field.fields));
    case 'coordinate':
      return formatCoordinate(record.longitude, record.latitude);
    case 'dateRange':
      return formatDateRange(
        record[field.fields?.[0] || ''],
        record[field.fields?.[1] || ''],
      );
    case 'markerCreator': {
      const value = firstPresent(record, field.fields);
      return isEmpty(value) ? '-' : String(value);
    }
    case 'nodeInletPipelines':
      return derivedValues.nodeInletPipelines?.join('、') || '-';
    case 'nodeOutletPipelines':
      return derivedValues.nodeOutletPipelines?.join('、') || '-';
    case 'pipelineEndpoints':
      return formatPipelineEndpoints(record);
    default:
      return getMapPopupFieldValue(
        config,
        field.field,
        record[field.field],
        record,
      );
  }
}

export function buildMapPopupBaseItems(
  config: MapPopupTypeConfig,
  record: Record<string, any>,
  derivedValues: MapPopupDerivedValues,
) {
  return config.baseFields.map((field) => ({
    key: field.field,
    label: field.label,
    content: formatBaseField(config, field, record, derivedValues),
  }));
}

function pipelineLabel(detail: GisMapPopupFeatureDetail) {
  const record = detail.detail || {};
  const name = record.pipelineName || detail.name;
  const code = record.pipelineCode || detail.code;
  if (isEmpty(name) && isEmpty(code)) return '-';
  if (isEmpty(name)) return String(code);
  if (isEmpty(code)) return String(name);
  return `${name}（${code}）`;
}

export function classifyNodePipelines(
  nodeCode: unknown,
  pipelineDetails: GisMapPopupFeatureDetail[],
): NodePipelineDirections {
  if (isEmpty(nodeCode)) return { inlet: [], outlet: [] };
  const currentCode = String(nodeCode);
  const inlet = new Set<string>();
  const outlet = new Set<string>();
  pipelineDetails.forEach((detail) => {
    const record = detail.detail || {};
    const label = pipelineLabel(detail);
    if (label === '-') return;
    if (String(record.endNodeId ?? '') === currentCode) inlet.add(label);
    if (String(record.startNodeId ?? '') === currentCode) outlet.add(label);
  });
  return { inlet: [...inlet], outlet: [...outlet] };
}
```

- [ ] **Step 4: Run formatter and configuration tests**

```bash
pnpm test:unit -- \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts
```

Expected: PASS with 14 tests.

- [ ] **Step 5: Commit formatter behavior**

```bash
git add src/views/gisControl/map-popup-simulator/popup-formatters.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts
git commit -m "feat(gis): 格式化模拟弹窗基础信息"
```

---

### Task 3: Render Configured Fields And Derive Node Pipeline Directions

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`

**Interfaces:**
- Consumes: `buildMapPopupBaseItems`, `classifyNodePipelines`, `mapPopupRelations`, and `mapPopupFeatureDetail`.
- Produces: drawer base-tab rendering driven only by `config.baseFields`, plus `nodeInletPipelines` and `nodeOutletPipelines` derived state.

- [ ] **Step 1: Write the failing drawer boundary test**

Create `src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts`:

```ts
import { readFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

import { describe, expect, it } from 'vitest';

const source = readFileSync(
  resolve(dirname(fileURLToPath(import.meta.url)), '..', 'map-popup-detail-drawer.vue'),
  'utf8',
);

describe('GIS map popup base drawer', () => {
  it('renders configured base items instead of expanding every detail field', () => {
    expect(source).toContain('buildMapPopupBaseItems');
    expect(source).toContain(':items="baseItems"');
    expect(source).not.toContain('Object.entries(detailRecord.value)');
  });

  it('derives node pipeline directions through existing APIs', () => {
    expect(source).toContain('mapPopupRelations');
    expect(source).toContain("mapPopupFeatureDetail('PIPELINE'");
    expect(source).toContain('Promise.allSettled');
    expect(source).toContain('classifyNodePipelines');
  });
});
```

- [ ] **Step 2: Run the drawer test and verify it fails**

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
```

Expected: FAIL because the drawer still uses `Object.entries(detailRecord.value)` and does not classify node pipelines.

- [ ] **Step 3: Replace automatic base-item expansion**

In `map-popup-detail-drawer.vue`, import the formatter contracts:

```ts
import type { MapPopupDerivedValues } from './popup-formatters';

import {
  buildMapPopupBaseItems,
  classifyNodePipelines,
} from './popup-formatters';
```

Add derived state beside the existing refs:

```ts
const nodePipelineValues = ref<MapPopupDerivedValues>({});
```

Replace the existing `baseItems` computed value with:

```ts
const baseItems = computed(() =>
  config.value
    ? buildMapPopupBaseItems(
        config.value,
        detailRecord.value,
        nodePipelineValues.value,
      )
    : [],
);
```

In `resetState()`, reset `nodePipelineValues.value = {};`.

- [ ] **Step 4: Add pipeline relation loading for nodes**

Add these functions below `loadDetail()`:

```ts
function relatedPipelineItems(data?: GisMapPopupRelations) {
  return (data?.groups || [])
    .flatMap((group) => group.items || [])
    .filter((item) => item.bizType === 'PIPELINE' && item.bizId !== undefined);
}

async function loadNodePipelineValues() {
  if (
    detail.value?.bizType !== 'PIPELINE_NODE' ||
    !detail.value.bizId ||
    !detailRecord.value.nodeCode
  ) {
    return;
  }
  try {
    const relationData =
      relations.value ||
      (await mapPopupRelations('PIPELINE_NODE', detail.value.bizId));
    relations.value = relationData;
    const results = await Promise.allSettled(
      relatedPipelineItems(relationData).map((item) =>
        mapPopupFeatureDetail('PIPELINE', item.bizId!),
      ),
    );
    const directions = classifyNodePipelines(
      detailRecord.value.nodeCode,
      results
        .filter(
          (result): result is PromiseFulfilledResult<GisMapPopupFeatureDetail> =>
            result.status === 'fulfilled',
        )
        .map((result) => result.value),
    );
    nodePipelineValues.value = {
      nodeInletPipelines: directions.inlet,
      nodeOutletPipelines: directions.outlet,
    };
  } catch {
    nodePipelineValues.value = {};
  }
}
```

At the end of the successful branch in `loadDetail()`, after initializing the active tab, add:

```ts
await loadNodePipelineValues();
```

Do not alter `loadRelations()` behavior; the node loader stores its response in `relations.value`, so opening the existing relations tab reuses the already-loaded data.

- [ ] **Step 5: Run all popup base tests**

```bash
pnpm test:unit -- \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
```

Expected: PASS with 16 tests.

- [ ] **Step 6: Run focused type checking**

```bash
pnpm typecheck
```

Expected: exit code 0. If known repository baseline errors remain, verify that this command returns no diagnostics containing `map-popup-simulator`, and record the baseline diagnostics separately without modifying unrelated files.

- [ ] **Step 7: Commit drawer integration**

```bash
git add src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
git commit -m "feat(gis): 调整模拟弹窗基础信息"
```

---

### Task 4: Final Regression Verification

**Files:**
- Verify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator`
- Verify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/vite.config.ts`

**Interfaces:**
- Consumes: all Task 1-3 commits.
- Produces: verified frontend-only implementation with no unrelated file changes.

- [ ] **Step 1: Run the complete simulator test set**

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__
```

Expected: all simulator tests pass.

- [ ] **Step 2: Run GIS shared regression tests affected by dictionary rendering**

```bash
pnpm test:unit -- \
  src/views/gisControl/_shared/__tests__/options.test.ts \
  src/views/gisControl/_shared/__tests__/detail.test.tsx
```

Expected: all selected shared tests pass.

- [ ] **Step 3: Check formatting and changed-file scope**

```bash
git diff --check HEAD~3..HEAD
git status --short
git diff --name-only HEAD~3..HEAD
```

Expected:

- `git diff --check` prints no output.
- `vite.config.ts` remains only the user's pre-existing unstaged change and is absent from the three implementation commits.
- Changed implementation paths are limited to `src/views/gisControl/map-popup-simulator`.

- [ ] **Step 4: Inspect the final implementation diff**

```bash
git diff HEAD~3..HEAD -- \
  src/views/gisControl/map-popup-simulator/popup-config.ts \
  src/views/gisControl/map-popup-simulator/popup-formatters.ts \
  src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
  src/views/gisControl/map-popup-simulator/__tests__
```

Expected: six exact base-field lists, formatter utilities, node direction loading, and the three focused test files; no backend, SQL, real-map, package, or build configuration changes.
