# GIS 二期核心业务详情地图辅助面板 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备详情弹窗内增加关联设施与周边设施只读页签。

**Architecture:** 新增 GIS 共享地图辅助 API 和两个共享只读面板，8 个业务详情弹窗只传 `bizType`、`bizId` 和可选坐标。共享 API 直接调用已存在的 `/gis/map/relations` 与 `/gis/map/nearby`，不导入 `api/gis/map`，不触碰 GIS 地图页。

**Tech Stack:** Vue 3、TypeScript、Vben Admin 5、antdv-next、Vitest、RuoYi-Plus GIS 后端、Java 25、Maven。

## Global Constraints

- 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home`。
- 不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`。
- 不新增后端地图关联设施或周边设施路由。
- 不新增顶层菜单、按钮权限或菜单 SQL。
- 不接入设备绑定详情弹窗；设备绑定不是 `GisMapBizTypeEnum` 中的地图业务对象。
- 不重复实现标注点详情页签；标注点已在第 14 步完成，本步只允许后续计划中迁移复用共享面板，不作为验收必要条件。
- 不实现移动端页面、地图定位、高亮、地图跳转、测距、测面积或轻量拓扑维护。
- 新增面板只读，不提供编辑、绑定、解绑、拓扑维护或地图跳转能力。
- 周边设施默认半径固定为 `500` 米。
- GIS 相关后端验证使用 JDK25。
- Git 提交信息使用中文。

---

## File Structure

- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map-helper/model.d.ts`
  定义后台详情辅助面板所需的最小地图摘要、关联设施和周边设施响应类型。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map-helper/index.ts`
  封装 `gisMapHelperRelations`、`gisMapHelperNearby`，固定半径常量 `GIS_MAP_HELPER_NEARBY_RADIUS_METERS = 500`。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/map-helper-relations-panel.vue`
  关联设施只读面板，负责加载、源要素摘要、分组表格、空状态、失败提示和重试。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/map-helper-nearby-panel.vue`
  周边设施只读面板，负责加载、中心点摘要、分组表格、空状态、缺少中心点提示、失败提示和重试。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-api.test.ts`
  源码级约束共享 API 路径、函数、类型、半径常量、坐标优先和源要素降级。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-panels.test.ts`
  源码级约束共享面板加载、空状态、失败提示、重试、表格字段和禁止地图目录导入。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/business-detail-map-panels.test.ts`
  源码级约束 8 个业务详情弹窗页签、共享组件、`bizType`、主键和禁止地图目录导入。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/enterprise-detail-modal.vue`
  接入 `ENTERPRISE + enterpriseId`。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/outfall-detail-modal.vue`
  接入 `OUTFALL + outfallId`。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/emergency-pool-detail-modal.vue`
  接入 `EMERGENCY_POOL + poolId`。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/river/river-detail-modal.vue`
  接入 `RIVER + riverId`，不传点坐标。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/hydraulic-facility-detail-modal.vue`
  接入 `HYDRAULIC_FACILITY + facilityId`。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/pipeline-detail-modal.vue`
  接入 `PIPELINE + pipelineId`，不传点坐标。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue`
  接入 `PIPELINE_NODE + nodeId`。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/monitor-device-detail-modal.vue`
  接入 `MONITOR_DEVICE + deviceId`。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
  完成后回填计划提交、实现提交和验证结果。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
  增加计划索引，完成后回填第 15 步提交和验收记录。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
  完成后追加当前进度和必要已知问题。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
  完成后追加四段式复盘。

---

### Task 1: 共享地图辅助 API 契约

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-api.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map-helper/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map-helper/index.ts`

**Interfaces:**
- Consumes:
  - Existing route `GET /gis/map/relations` with `{ bizType, bizId }`.
  - Existing route `GET /gis/map/nearby` with `{ longitude, latitude, radius }` or `{ bizType, bizId, radius }`.
- Produces:
  - `GisMapHelperSummaryVO`
  - `GisMapHelperRelationGroupVO`
  - `GisMapHelperRelationsVO`
  - `GisMapHelperNearbyItemVO`
  - `GisMapHelperNearbyGroupVO`
  - `GisMapHelperNearbyVO`
  - `GisMapHelperNearbySource`
  - `gisMapHelperRelations(bizType: string, bizId: ID): Promise<GisMapHelperRelationsVO>`
  - `gisMapHelperNearby(source: GisMapHelperNearbySource): Promise<GisMapHelperNearbyVO>`

- [x] **Step 1: Write failing API source test**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-api.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { dirname, resolve } from 'node:path';
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const webSrcDir = resolve(testDir, '..', '..', '..', '..');
const apiDir = resolve(webSrcDir, 'api', 'gis', 'map-helper');

function readApiSource(fileName: string) {
  return readFileSync(resolve(apiDir, fileName), 'utf8');
}

describe('GIS shared map helper api', () => {
  it('declares the map helper model types used by business detail panels', () => {
    const modelPath = resolve(apiDir, 'model.d.ts');
    expect(existsSync(modelPath)).toBe(true);

    const model = readApiSource('model.d.ts');

    expect(model).toContain('export interface GisMapHelperSummaryVO');
    expect(model).toContain('featureId?: string');
    expect(model).toContain('bizType?: string');
    expect(model).toContain('bizId?: number | string');
    expect(model).toContain('layerCode?: string');
    expect(model).toContain('name?: string');
    expect(model).toContain('code?: string');
    expect(model).toContain('longitude?: number');
    expect(model).toContain('latitude?: number');
    expect(model).toContain('located?: boolean');
    expect(model).toContain('summary?: Record<string, unknown>');
    expect(model).toContain('export interface GisMapHelperRelationGroupVO');
    expect(model).toContain('relationType?: string');
    expect(model).toContain('relationName?: string');
    expect(model).toContain('items?: GisMapHelperSummaryVO[]');
    expect(model).toContain('export interface GisMapHelperRelationsVO');
    expect(model).toContain('source?: GisMapHelperSummaryVO');
    expect(model).toContain('groups?: GisMapHelperRelationGroupVO[]');
    expect(model).toContain('export interface GisMapHelperNearbyItemVO');
    expect(model).toContain('distanceMeters?: number');
    expect(model).toContain('export interface GisMapHelperNearbyGroupVO');
    expect(model).toContain('bizTypeName?: string');
    expect(model).toContain('export interface GisMapHelperNearbyVO');
    expect(model).toContain('centerLongitude?: number');
    expect(model).toContain('centerLatitude?: number');
    expect(model).toContain('radiusMeters?: number');
    expect(model).toContain('export interface GisMapHelperNearbySource');
  });

  it('wraps map helper endpoints without importing the map frontend module', () => {
    const apiPath = resolve(apiDir, 'index.ts');
    expect(existsSync(apiPath)).toBe(true);

    const api = readApiSource('index.ts');

    expect(api).toContain("mapRelations = '/gis/map/relations'");
    expect(api).toContain("mapNearby = '/gis/map/nearby'");
    expect(api).toContain('export function gisMapHelperRelations');
    expect(api).toContain('export function gisMapHelperNearby');
    expect(api).toContain('const GIS_MAP_HELPER_NEARBY_RADIUS_METERS = 500');
    expect(api).toContain('radius: GIS_MAP_HELPER_NEARBY_RADIUS_METERS');
    expect(api).toContain('bizType');
    expect(api).toContain('bizId');
    expect(api).toContain('longitude');
    expect(api).toContain('latitude');
    expect(api).not.toContain("from '#/api/gis/map");
    expect(api).not.toContain('src/api/gis/map');
  });
});
```

- [x] **Step 2: Run API test to verify RED**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-api.test.ts
```

Expected: FAIL because `apps/web-antd/src/api/gis/map-helper` does not exist.

- [x] **Step 3: Add map helper model types**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map-helper/model.d.ts`:

```ts
import type { ID } from '#/api/common';

export interface GisMapHelperSummaryVO {
  featureId?: string;
  bizType?: string;
  bizId?: number | string;
  layerCode?: string;
  name?: string;
  code?: string;
  status?: string;
  longitude?: number;
  latitude?: number;
  geometryType?: string;
  geometry?: string;
  located?: boolean;
  summary?: Record<string, unknown>;
}

export interface GisMapHelperRelationGroupVO {
  relationType?: string;
  relationName?: string;
  total?: number;
  items?: GisMapHelperSummaryVO[];
}

export interface GisMapHelperRelationsVO {
  source?: GisMapHelperSummaryVO;
  groups?: GisMapHelperRelationGroupVO[];
}

export interface GisMapHelperNearbyItemVO extends GisMapHelperSummaryVO {
  distanceMeters?: number;
}

export interface GisMapHelperNearbyGroupVO {
  bizType?: string;
  bizTypeName?: string;
  count?: number;
  items?: GisMapHelperNearbyItemVO[];
}

export interface GisMapHelperNearbyVO {
  source?: GisMapHelperSummaryVO;
  centerLongitude?: number;
  centerLatitude?: number;
  radiusMeters?: number;
  total?: number;
  groups?: GisMapHelperNearbyGroupVO[];
}

export interface GisMapHelperNearbySource {
  bizType: string;
  bizId?: ID;
  longitude?: number;
  latitude?: number;
}
```

- [x] **Step 4: Add map helper API wrappers**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map-helper/index.ts`:

```ts
import type {
  GisMapHelperNearbySource,
  GisMapHelperNearbyVO,
  GisMapHelperRelationsVO,
} from './model';

import type { ID } from '#/api/common';

import { alovaInstance } from '#/utils/http';

const GIS_MAP_HELPER_NEARBY_RADIUS_METERS = 500;

enum Api {
  mapNearby = '/gis/map/nearby',
  mapRelations = '/gis/map/relations',
}

export function gisMapHelperRelations(bizType: string, bizId: ID) {
  return alovaInstance.get<GisMapHelperRelationsVO>(Api.mapRelations, {
    params: {
      bizId,
      bizType,
    },
  });
}

export function gisMapHelperNearby(source: GisMapHelperNearbySource) {
  const hasCoordinate =
    source.longitude !== undefined &&
    source.longitude !== null &&
    source.latitude !== undefined &&
    source.latitude !== null;

  return alovaInstance.get<GisMapHelperNearbyVO>(Api.mapNearby, {
    params: hasCoordinate
      ? {
          latitude: source.latitude,
          longitude: source.longitude,
          radius: GIS_MAP_HELPER_NEARBY_RADIUS_METERS,
        }
      : {
          bizId: source.bizId,
          bizType: source.bizType,
          radius: GIS_MAP_HELPER_NEARBY_RADIUS_METERS,
        },
  });
}
```

- [x] **Step 5: Run API test to verify GREEN**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-api.test.ts
```

Expected: PASS with 2 tests.

- [x] **Step 6: Commit Task 1**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/api/gis/map-helper apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-api.test.ts
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "新增GIS详情地图辅助API"
```

---

### Task 2: 共享只读面板

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-panels.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/map-helper-relations-panel.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/map-helper-nearby-panel.vue`

**Interfaces:**
- Consumes:
  - `gisMapHelperRelations(bizType: string, bizId: ID)`
  - `gisMapHelperNearby(source: GisMapHelperNearbySource)`
  - `GisMapHelperRelationGroupVO`
  - `GisMapHelperNearbyGroupVO`
  - `GisMapHelperSummaryVO`
- Produces:
  - `MapHelperRelationsPanel` props: `{ bizType?: string; bizId?: number | string }`
  - `MapHelperNearbyPanel` props: `{ bizType?: string; bizId?: number | string; longitude?: number; latitude?: number }`

- [x] **Step 1: Write failing panel source test**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-panels.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { dirname, resolve } from 'node:path';
import { existsSync, readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const sharedDir = resolve(testDir, '..');

function readSharedSource(fileName: string) {
  return readFileSync(resolve(sharedDir, fileName), 'utf8');
}

describe('GIS shared map helper panels', () => {
  it('provides a read-only relations panel without map page imports', () => {
    const panelPath = resolve(sharedDir, 'map-helper-relations-panel.vue');
    expect(existsSync(panelPath)).toBe(true);

    const source = readSharedSource('map-helper-relations-panel.vue');

    expect(source).toContain('gisMapHelperRelations');
    expect(source).toContain('bizType?: string');
    expect(source).toContain('bizId?: number | string');
    expect(source).toContain('关联设施');
    expect(source).toContain('relationName');
    expect(source).toContain('暂无关联设施');
    expect(source).toContain('加载关联设施失败');
    expect(source).toContain('重试');
    expect(source).toContain("dataIndex: 'longitude'");
    expect(source).toContain("dataIndex: 'latitude'");
    expect(source).not.toContain('gisControl/home');
    expect(source).not.toContain('api/gis/map');
  });

  it('provides a read-only nearby panel without map page imports', () => {
    const panelPath = resolve(sharedDir, 'map-helper-nearby-panel.vue');
    expect(existsSync(panelPath)).toBe(true);

    const source = readSharedSource('map-helper-nearby-panel.vue');

    expect(source).toContain('gisMapHelperNearby');
    expect(source).toContain('bizType?: string');
    expect(source).toContain('bizId?: number | string');
    expect(source).toContain('longitude?: number');
    expect(source).toContain('latitude?: number');
    expect(source).toContain('周边设施');
    expect(source).toContain('distanceMeters');
    expect(source).toContain('暂无可用中心点');
    expect(source).toContain('暂无周边设施');
    expect(source).toContain('加载周边设施失败');
    expect(source).toContain('重试');
    expect(source).not.toContain('gisControl/home');
    expect(source).not.toContain('api/gis/map');
  });
});
```

- [x] **Step 2: Run panel test to verify RED**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-panels.test.ts
```

Expected: FAIL because the two shared panel files do not exist.

- [x] **Step 3: Add relations panel**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/map-helper-relations-panel.vue`:

```vue
<script setup lang="ts">
import type {
  GisMapHelperRelationGroupVO,
  GisMapHelperSummaryVO,
} from '#/api/gis/map-helper/model';

import { computed, onMounted, ref, watch } from 'vue';

import { Alert, Button, Empty, Space, Table, Tag } from 'antdv-next';

import { gisMapHelperRelations } from '#/api/gis/map-helper';

const props = defineProps<{ bizType?: string; bizId?: number | string }>();

const loading = ref(false);
const error = ref('');
const source = ref<GisMapHelperSummaryVO>();
const groups = ref<GisMapHelperRelationGroupVO[]>([]);

const hasGroups = computed(() =>
  groups.value.some((group) => (group.items?.length || 0) > 0),
);

const columns = [
  { dataIndex: 'name', title: '名称' },
  { dataIndex: 'code', title: '编号', width: 140 },
  { dataIndex: 'bizType', title: '业务类型', width: 120 },
  { dataIndex: 'status', title: '状态', width: 100 },
  { dataIndex: 'layerCode', title: '图层编码', width: 140 },
  { dataIndex: 'longitude', title: '经度', width: 120 },
  { dataIndex: 'latitude', title: '纬度', width: 120 },
];

function formatCoordinate(value?: number) {
  return typeof value === 'number' ? value.toFixed(6) : '';
}

async function loadRelations() {
  if (!props.bizType || !props.bizId) return;
  loading.value = true;
  error.value = '';
  try {
    const result = await gisMapHelperRelations(props.bizType, props.bizId);
    source.value = result.source;
    groups.value = result.groups || [];
  } catch {
    error.value = '加载关联设施失败';
  } finally {
    loading.value = false;
  }
}

watch(() => [props.bizType, props.bizId], loadRelations);
onMounted(loadRelations);
</script>

<template>
  <div class="space-y-4">
    <Alert v-if="error" :message="error" show-icon type="error">
      <template #action>
        <Button size="small" @click="loadRelations">重试</Button>
      </template>
    </Alert>

    <div v-if="source" class="rounded border border-gray-200 p-3 text-sm">
      <Space wrap>
        <span>源要素：{{ source.name || '-' }}</span>
        <span>业务类型：{{ source.bizType || '-' }}</span>
        <Tag :color="source.located ? 'green' : 'default'">
          {{ source.located ? '可定位' : '不可定位' }}
        </Tag>
      </Space>
    </div>

    <Empty
      v-if="!loading && !error && !hasGroups"
      description="暂无关联设施"
    />

    <div
      v-for="group in groups"
      v-show="group.items?.length"
      :key="group.relationType || group.relationName"
      class="space-y-2"
    >
      <div class="font-medium">
        关联设施 - {{ group.relationName || group.relationType || '未分组' }}
        <span class="text-gray-500">
          ({{ group.total || group.items?.length || 0 }})
        </span>
      </div>
      <Table
        :columns="columns"
        :data-source="group.items || []"
        :loading="loading"
        :pagination="false"
        bordered
        row-key="featureId"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'longitude'">
            {{ formatCoordinate(record.longitude) }}
          </template>
          <template v-else-if="column.dataIndex === 'latitude'">
            {{ formatCoordinate(record.latitude) }}
          </template>
        </template>
      </Table>
    </div>
  </div>
</template>
```

- [x] **Step 4: Add nearby panel**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/map-helper-nearby-panel.vue`:

```vue
<script setup lang="ts">
import type {
  GisMapHelperNearbyGroupVO,
  GisMapHelperNearbyVO,
} from '#/api/gis/map-helper/model';

import { computed, onMounted, ref, watch } from 'vue';

import { Alert, Button, Empty, Space, Table } from 'antdv-next';

import { gisMapHelperNearby } from '#/api/gis/map-helper';

const props = defineProps<{
  bizType?: string;
  bizId?: number | string;
  longitude?: number;
  latitude?: number;
}>();

const loading = ref(false);
const error = ref('');
const result = ref<GisMapHelperNearbyVO>();
const groups = ref<GisMapHelperNearbyGroupVO[]>([]);

const hasGroups = computed(() =>
  groups.value.some((group) => (group.items?.length || 0) > 0),
);
const hasCenter = computed(
  () =>
    result.value?.centerLongitude !== undefined &&
    result.value?.centerLongitude !== null &&
    result.value?.centerLatitude !== undefined &&
    result.value?.centerLatitude !== null,
);

const columns = [
  { dataIndex: 'name', title: '名称' },
  { dataIndex: 'code', title: '编号', width: 140 },
  { dataIndex: 'bizType', title: '业务类型', width: 120 },
  { dataIndex: 'status', title: '状态', width: 100 },
  { dataIndex: 'distanceMeters', title: '距离', width: 110 },
  { dataIndex: 'longitude', title: '经度', width: 120 },
  { dataIndex: 'latitude', title: '纬度', width: 120 },
];

function formatCoordinate(value?: number) {
  return typeof value === 'number' ? value.toFixed(6) : '';
}

function formatDistance(value?: number) {
  if (typeof value !== 'number') return '';
  return `${value.toFixed(0)} 米`;
}

async function loadNearby() {
  if (!props.bizType || !props.bizId) return;
  loading.value = true;
  error.value = '';
  try {
    const data = await gisMapHelperNearby({
      bizId: props.bizId,
      bizType: props.bizType,
      latitude: props.latitude,
      longitude: props.longitude,
    });
    result.value = data;
    groups.value = data.groups || [];
  } catch {
    error.value = '加载周边设施失败';
  } finally {
    loading.value = false;
  }
}

watch(
  () => [props.bizType, props.bizId, props.longitude, props.latitude],
  loadNearby,
);
onMounted(loadNearby);
</script>

<template>
  <div class="space-y-4">
    <Alert v-if="error" :message="error" show-icon type="error">
      <template #action>
        <Button size="small" @click="loadNearby">重试</Button>
      </template>
    </Alert>

    <div v-if="hasCenter" class="rounded border border-gray-200 p-3 text-sm">
      <Space wrap>
        <span>
          中心点：{{ formatCoordinate(result?.centerLongitude) }}，{{
            formatCoordinate(result?.centerLatitude)
          }}
        </span>
        <span>半径：{{ result?.radiusMeters || 500 }} 米</span>
        <span>总数：{{ result?.total || 0 }}</span>
      </Space>
    </div>
    <Alert
      v-else-if="!loading && !error && !hasGroups"
      message="暂无可用中心点"
      show-icon
      type="info"
    />

    <Empty
      v-if="!loading && !error && !hasGroups"
      description="暂无周边设施"
    />

    <div
      v-for="group in groups"
      v-show="group.items?.length"
      :key="group.bizType || group.bizTypeName"
      class="space-y-2"
    >
      <div class="font-medium">
        周边设施 - {{ group.bizTypeName || group.bizType || '未分组' }}
        <span class="text-gray-500">
          ({{ group.count || group.items?.length || 0 }})
        </span>
      </div>
      <Table
        :columns="columns"
        :data-source="group.items || []"
        :loading="loading"
        :pagination="false"
        bordered
        row-key="featureId"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.dataIndex === 'distanceMeters'">
            {{ formatDistance(record.distanceMeters) }}
          </template>
          <template v-else-if="column.dataIndex === 'longitude'">
            {{ formatCoordinate(record.longitude) }}
          </template>
          <template v-else-if="column.dataIndex === 'latitude'">
            {{ formatCoordinate(record.latitude) }}
          </template>
        </template>
      </Table>
    </div>
  </div>
</template>
```

- [x] **Step 5: Run panel test to verify GREEN**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-panels.test.ts
```

Expected: PASS with 9 tests.

- [x] **Step 6: Commit Task 2**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/_shared/__tests__/map-helper-panels.test.ts apps/web-antd/src/views/gisControl/_shared/map-helper-relations-panel.vue apps/web-antd/src/views/gisControl/_shared/map-helper-nearby-panel.vue
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "新增GIS详情地图辅助面板"
```

---

### Task 3: 8 个核心业务详情弹窗接入

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/business-detail-map-panels.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/enterprise-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/outfall-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/emergency-pool-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/river/river-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/hydraulic-facility-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/pipeline-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/monitor-device-detail-modal.vue`

**Interfaces:**
- Consumes:
  - `MapHelperRelationsPanel` props `{ bizType, bizId }`
  - `MapHelperNearbyPanel` props `{ bizType, bizId, longitude, latitude }`
- Produces:
  - 8 个业务详情弹窗均展示 `基础信息`、`关联设施`、`周边设施` 三个页签。
  - 8 个业务详情弹窗均不导入 `gisControl/home` 或 `api/gis/map`。

- [x] **Step 1: Write failing business detail source test**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/business-detail-map-panels.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { dirname, resolve } from 'node:path';
import { readFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const gisControlDir = resolve(testDir, '..', '..');

const detailCases = [
  {
    bizId: 'detail.enterpriseId',
    bizType: 'ENTERPRISE',
    file: 'enterprise/enterprise-detail-modal.vue',
    hasCoordinate: true,
  },
  {
    bizId: 'detail.outfallId',
    bizType: 'OUTFALL',
    file: 'outfall/outfall-detail-modal.vue',
    hasCoordinate: true,
  },
  {
    bizId: 'detail.poolId',
    bizType: 'EMERGENCY_POOL',
    file: 'emergency-pool/emergency-pool-detail-modal.vue',
    hasCoordinate: true,
  },
  {
    bizId: 'detail.riverId',
    bizType: 'RIVER',
    file: 'river/river-detail-modal.vue',
    hasCoordinate: false,
  },
  {
    bizId: 'detail.facilityId',
    bizType: 'HYDRAULIC_FACILITY',
    file: 'hydraulic-facility/hydraulic-facility-detail-modal.vue',
    hasCoordinate: true,
  },
  {
    bizId: 'detail.pipelineId',
    bizType: 'PIPELINE',
    file: 'pipeline/pipeline-detail-modal.vue',
    hasCoordinate: false,
  },
  {
    bizId: 'detail.nodeId',
    bizType: 'PIPELINE_NODE',
    file: 'pipeline-node/pipeline-node-detail-modal.vue',
    hasCoordinate: true,
  },
  {
    bizId: 'detail.deviceId',
    bizType: 'MONITOR_DEVICE',
    file: 'monitor-device/monitor-device-detail-modal.vue',
    hasCoordinate: true,
  },
] as const;

function readDetailSource(file: string) {
  return readFileSync(resolve(gisControlDir, file), 'utf8');
}

describe('GIS business detail map helper panels', () => {
  it.each(detailCases)(
    'adds read-only map helper tabs to $file',
    ({ bizId, bizType, file, hasCoordinate }) => {
      const source = readDetailSource(file);

      expect(source).toContain('Tabs');
      expect(source).toContain('MapHelperRelationsPanel');
      expect(source).toContain('MapHelperNearbyPanel');
      expect(source).toContain('基础信息');
      expect(source).toContain('关联设施');
      expect(source).toContain('周边设施');
      expect(source).toContain(`biz-type="${bizType}"`);
      expect(source).toContain(`:biz-id="${bizId}"`);
      if (hasCoordinate) {
        expect(source).toContain(':longitude="detail.longitude"');
        expect(source).toContain(':latitude="detail.latitude"');
      }
      expect(source).not.toContain('gisControl/home');
      expect(source).not.toContain('api/gis/map');
    },
  );

  it('does not add map helper tabs to device bind detail', () => {
    const source = readDetailSource('device-bind/device-bind-detail-modal.vue');

    expect(source).not.toContain('MapHelperRelationsPanel');
    expect(source).not.toContain('MapHelperNearbyPanel');
  });
});
```

- [x] **Step 2: Run business detail test to verify RED**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/business-detail-map-panels.test.ts
```

Expected: FAIL because the 8 detail files do not yet contain `Tabs` or shared map helper panels.

- [x] **Step 3: Update imports in all 8 detail modals**

In each of the 8 detail modal files, change:

```ts
import { Descriptions } from 'antdv-next';
```

to:

```ts
import { Descriptions, Tabs } from 'antdv-next';
```

Add these two imports after existing shared imports:

```ts
import MapHelperNearbyPanel from '../_shared/map-helper-nearby-panel.vue';
import MapHelperRelationsPanel from '../_shared/map-helper-relations-panel.vue';
```

- [x] **Step 4: Update enterprise detail template**

Replace the template in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/enterprise/enterprise-detail-modal.vue` with:

```vue
<template>
  <BasicModal class="w-[900px]" title="企业详情">
    <Tabs v-if="detail">
      <Tabs.TabPane key="basic" tab="基础信息">
        <Descriptions :column="2" :items="items" bordered size="small" />
      </Tabs.TabPane>
      <Tabs.TabPane key="relations" tab="关联设施">
        <MapHelperRelationsPanel
          :biz-id="detail.enterpriseId"
          biz-type="ENTERPRISE"
        />
      </Tabs.TabPane>
      <Tabs.TabPane key="nearby" tab="周边设施">
        <MapHelperNearbyPanel
          :biz-id="detail.enterpriseId"
          :latitude="detail.latitude"
          :longitude="detail.longitude"
          biz-type="ENTERPRISE"
        />
      </Tabs.TabPane>
    </Tabs>
  </BasicModal>
</template>
```

- [x] **Step 5: Update outfall detail template**

Replace the template in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/outfall/outfall-detail-modal.vue` with:

```vue
<template>
  <BasicModal class="w-[900px]" title="排口详情">
    <Tabs v-if="detail">
      <Tabs.TabPane key="basic" tab="基础信息">
        <Descriptions :column="2" :items="items" bordered size="small" />
      </Tabs.TabPane>
      <Tabs.TabPane key="relations" tab="关联设施">
        <MapHelperRelationsPanel
          :biz-id="detail.outfallId"
          biz-type="OUTFALL"
        />
      </Tabs.TabPane>
      <Tabs.TabPane key="nearby" tab="周边设施">
        <MapHelperNearbyPanel
          :biz-id="detail.outfallId"
          :latitude="detail.latitude"
          :longitude="detail.longitude"
          biz-type="OUTFALL"
        />
      </Tabs.TabPane>
    </Tabs>
  </BasicModal>
</template>
```

- [x] **Step 6: Update emergency pool detail template**

Replace the template in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/emergency-pool/emergency-pool-detail-modal.vue` with:

```vue
<template>
  <BasicModal class="w-[900px]" title="应急池详情">
    <Tabs v-if="detail">
      <Tabs.TabPane key="basic" tab="基础信息">
        <Descriptions :column="2" :items="items" bordered size="small" />
      </Tabs.TabPane>
      <Tabs.TabPane key="relations" tab="关联设施">
        <MapHelperRelationsPanel
          :biz-id="detail.poolId"
          biz-type="EMERGENCY_POOL"
        />
      </Tabs.TabPane>
      <Tabs.TabPane key="nearby" tab="周边设施">
        <MapHelperNearbyPanel
          :biz-id="detail.poolId"
          :latitude="detail.latitude"
          :longitude="detail.longitude"
          biz-type="EMERGENCY_POOL"
        />
      </Tabs.TabPane>
    </Tabs>
  </BasicModal>
</template>
```

- [x] **Step 7: Update river detail template**

Replace the template in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/river/river-detail-modal.vue` with:

```vue
<template>
  <BasicModal class="w-[900px]" title="河道详情">
    <Tabs v-if="detail">
      <Tabs.TabPane key="basic" tab="基础信息">
        <Descriptions :column="2" :items="items" bordered size="small" />
      </Tabs.TabPane>
      <Tabs.TabPane key="relations" tab="关联设施">
        <MapHelperRelationsPanel
          :biz-id="detail.riverId"
          biz-type="RIVER"
        />
      </Tabs.TabPane>
      <Tabs.TabPane key="nearby" tab="周边设施">
        <MapHelperNearbyPanel :biz-id="detail.riverId" biz-type="RIVER" />
      </Tabs.TabPane>
    </Tabs>
  </BasicModal>
</template>
```

- [x] **Step 8: Update hydraulic facility detail template**

Replace the template in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/hydraulic-facility/hydraulic-facility-detail-modal.vue` with:

```vue
<template>
  <BasicModal class="w-[900px]" title="水利设施详情">
    <Tabs v-if="detail">
      <Tabs.TabPane key="basic" tab="基础信息">
        <Descriptions :column="2" :items="items" bordered size="small" />
      </Tabs.TabPane>
      <Tabs.TabPane key="relations" tab="关联设施">
        <MapHelperRelationsPanel
          :biz-id="detail.facilityId"
          biz-type="HYDRAULIC_FACILITY"
        />
      </Tabs.TabPane>
      <Tabs.TabPane key="nearby" tab="周边设施">
        <MapHelperNearbyPanel
          :biz-id="detail.facilityId"
          :latitude="detail.latitude"
          :longitude="detail.longitude"
          biz-type="HYDRAULIC_FACILITY"
        />
      </Tabs.TabPane>
    </Tabs>
  </BasicModal>
</template>
```

- [x] **Step 9: Update pipeline detail template**

Replace the template in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/pipeline-detail-modal.vue` with:

```vue
<template>
  <BasicModal class="w-[900px]" title="管网详情">
    <Tabs v-if="detail">
      <Tabs.TabPane key="basic" tab="基础信息">
        <Descriptions :column="2" :items="items" bordered size="small" />
      </Tabs.TabPane>
      <Tabs.TabPane key="relations" tab="关联设施">
        <MapHelperRelationsPanel
          :biz-id="detail.pipelineId"
          biz-type="PIPELINE"
        />
      </Tabs.TabPane>
      <Tabs.TabPane key="nearby" tab="周边设施">
        <MapHelperNearbyPanel
          :biz-id="detail.pipelineId"
          biz-type="PIPELINE"
        />
      </Tabs.TabPane>
    </Tabs>
  </BasicModal>
</template>
```

- [x] **Step 10: Update pipeline node detail template**

Replace the template in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue` with:

```vue
<template>
  <BasicModal class="w-[900px]" title="排水节点详情">
    <Tabs v-if="detail">
      <Tabs.TabPane key="basic" tab="基础信息">
        <Descriptions :column="2" :items="items" bordered size="small" />
      </Tabs.TabPane>
      <Tabs.TabPane key="relations" tab="关联设施">
        <MapHelperRelationsPanel
          :biz-id="detail.nodeId"
          biz-type="PIPELINE_NODE"
        />
      </Tabs.TabPane>
      <Tabs.TabPane key="nearby" tab="周边设施">
        <MapHelperNearbyPanel
          :biz-id="detail.nodeId"
          :latitude="detail.latitude"
          :longitude="detail.longitude"
          biz-type="PIPELINE_NODE"
        />
      </Tabs.TabPane>
    </Tabs>
  </BasicModal>
</template>
```

- [x] **Step 11: Update monitor device detail template**

Replace the template in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/monitor-device/monitor-device-detail-modal.vue` with:

```vue
<template>
  <BasicModal class="w-[900px]" title="监测设备详情">
    <Tabs v-if="detail">
      <Tabs.TabPane key="basic" tab="基础信息">
        <Descriptions :column="2" :items="items" bordered size="small" />
      </Tabs.TabPane>
      <Tabs.TabPane key="relations" tab="关联设施">
        <MapHelperRelationsPanel
          :biz-id="detail.deviceId"
          biz-type="MONITOR_DEVICE"
        />
      </Tabs.TabPane>
      <Tabs.TabPane key="nearby" tab="周边设施">
        <MapHelperNearbyPanel
          :biz-id="detail.deviceId"
          :latitude="detail.latitude"
          :longitude="detail.longitude"
          biz-type="MONITOR_DEVICE"
        />
      </Tabs.TabPane>
    </Tabs>
  </BasicModal>
</template>
```

- [x] **Step 12: Run business detail test to verify GREEN**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/business-detail-map-panels.test.ts
```

Expected: PASS with 2 tests.

- [x] **Step 13: Run shared and marker regression tests**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__ apps/web-antd/src/views/gisControl/marker/__tests__
```

Expected: PASS. This confirms the new shared tests pass and marker detail behavior remains covered.

- [x] **Step 14: Commit Task 3**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/_shared/__tests__/business-detail-map-panels.test.ts apps/web-antd/src/views/gisControl/enterprise/enterprise-detail-modal.vue apps/web-antd/src/views/gisControl/outfall/outfall-detail-modal.vue apps/web-antd/src/views/gisControl/emergency-pool/emergency-pool-detail-modal.vue apps/web-antd/src/views/gisControl/river/river-detail-modal.vue apps/web-antd/src/views/gisControl/hydraulic-facility/hydraulic-facility-detail-modal.vue apps/web-antd/src/views/gisControl/pipeline/pipeline-detail-modal.vue apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue apps/web-antd/src/views/gisControl/monitor-device/monitor-device-detail-modal.vue
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "接入GIS核心业务详情地图辅助页签"
```

---

### Task 4: 验证、文档和复盘收口

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/plans/2026-06-22-gis-phase2-business-detail-map-panels.md`

**Interfaces:**
- Consumes:
  - Frontend implementation commits from Tasks 1-3.
  - Backend existing map tests.
- Produces:
  - Updated global design change `GIS-CHANGE-0037`.
  - Updated phase2 task row and acceptance records.
  - Updated GIS skill progress and pitfalls.
  - Checked task boxes in this plan.

- [x] **Step 1: Run final frontend target tests**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__ apps/web-antd/src/views/gisControl/marker/__tests__
```

Expected: PASS. Record the number of test files and tests from Vitest output.

- [x] **Step 2: Run backend map target tests**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: BUILD SUCCESS. Record the number of tests from Maven output.

- [x] **Step 3: Run diff whitespace checks**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check
```

Expected: both commands print no output and exit 0.

- [x] **Step 4: Update global design change**

In `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`, update `GIS-CHANGE-0037`:

Use this exact content pattern, replacing only the commit hash values with hashes printed by `git log --oneline` in the backend and frontend repositories:

```md
| GIS-CHANGE-0037 | 2026-06-22 | 用户 | 二期/后台运营页面 | 后台只读增强 | 用户确认第 15 步继续将关联设施和周边设施只读能力扩展到企业、排口、河道、管网等核心业务详情页；仍不采用地图展示对接 | `nanda-gis-web` 企业、排口、应急池、河道、水利设施、管网、排水节点、监测设备详情弹窗，GIS 共享地图辅助面板，二期台账、实施计划和目标测试 | 已完成第 15 步核心业务详情地图辅助面板；设计提交 `7764569bd`，计划提交 `882fb79b4` 后的计划提交号，前端实现提交为 Task 1、Task 2 和 Task 3 生成的前端仓库提交号；8 个一期核心地图业务详情页已接入“基础信息 / 关联设施 / 周边设施”页签，共享面板复用 `/gis/map/relations` 与 `/gis/map/nearby`，默认周边半径 500 米；不新增顶层菜单，不修改 GIS 地图页或地图 API 前端目录；前端目标测试、后端地图目标测试和前后端 `diff --check` 通过 | ✅ 已处理 |
```

- [x] **Step 5: Update phase2 README**

In `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`:

1. Add the plan index row next to other phase2 plans:

```md
| 计划 | [核心业务详情地图辅助面板实施计划](../plans/2026-06-22-gis-phase2-business-detail-map-panels.md) | 二期第 15 步实施拆解：共享地图辅助 API、共享面板、8 类业务详情页签、验证复盘 |
```

2. Update the task row:

Use this exact content pattern, replacing only the commit hash values with hashes printed by `git log --oneline`:

```md
| 后台运营页面 | 第 15 步核心业务详情地图辅助面板 | 将关联设施和周边设施只读页签扩展到企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备详情弹窗；通过共享面板复用 `/gis/map/relations` 与 `/gis/map/nearby`，不新增顶层菜单，不修改 GIS 地图页 | [设计](../specs/2026-06-22-gis-phase2-business-detail-map-panels-design.md)、[计划](../plans/2026-06-22-gis-phase2-business-detail-map-panels.md) / [GIS-CHANGE-0037](../GIS-DESIGN-CHANGES.md) | 设计 `7764569bd`；计划为本计划提交号；前端仓库为 Task 1、Task 2 和 Task 3 生成的提交号 | 前端目标测试通过；后端地图目标测试通过；前后端 `git diff --check` 无输出 | ✅ 已完成 |
```

3. Append acceptance records with the exact commands and observed counts from Steps 1-3.

- [x] **Step 6: Update GIS skill progress**

Append this line to `.codex/skills/gis/SKILL.md` under “当前进度”:

```md
- 2026-06-22：GIS 二期第 15 步核心业务详情地图辅助面板完成；`nanda-gis-web` 抽出 GIS 共享地图辅助 API 和只读面板，并在企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备详情弹窗内增加关联设施与周边设施页签；本步不新增顶层菜单，不修改 GIS 地图页或地图 API 前端目录。
```

- [x] **Step 7: Update pitfalls**

Append this entry to `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`:

```md
## 核心业务详情地图辅助面板共享化

**现象**：第 14 步标注详情内已经有地图辅助面板，如果第 15 步继续在企业、排口等 8 个业务详情页各复制一套，会形成重复 API 类型、重复表格字段和重复错误处理。

**根因**：标注点第一步先做私有接入是为了小步验收，但扩展到多业务详情页后，业务差异只剩 `bizType`、`bizId` 和可选坐标，面板加载和展示逻辑已经具备共享条件。

**解决方案**：新增 `api/gis/map-helper` 和 `_shared/map-helper-*.vue`，8 个业务详情弹窗只传业务类型、主键和坐标；源码级测试同时约束不导入 `api/gis/map` 和 `gisControl/home`，避免回退到前端地图目录。

**相关文件**：`apps/web-antd/src/api/gis/map-helper/index.ts`、`apps/web-antd/src/views/gisControl/_shared/map-helper-relations-panel.vue`、`apps/web-antd/src/views/gisControl/_shared/map-helper-nearby-panel.vue`、`apps/web-antd/src/views/gisControl/*/*-detail-modal.vue`
```

- [x] **Step 8: Mark plan checkboxes complete**

In `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/plans/2026-06-22-gis-phase2-business-detail-map-panels.md`, change completed task checkboxes from `- [ ]` to `- [x]` for every completed step.

- [x] **Step 9: Run documentation checks**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
rg -n "T[B]D|T[O]DO|待回[填]|本次提[交]|待提[交]|待实[施]|待编[写]" docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md docs/superpowers/plans/2026-06-22-gis-phase2-business-detail-map-panels.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
```

Expected: no output.

- [x] **Step 10: Commit Task 4**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md docs/superpowers/plans/2026-06-22-gis-phase2-business-detail-map-panels.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "收口GIS核心业务详情地图辅助面板文档"
```

---

## Self-Review Checklist

- Spec coverage: Tasks 1-3 cover shared API, shared panels, and 8 business detail modals; Task 4 covers verification, phase ledger, global design change, skill progress and pitfalls.
- Scope guard: The plan does not modify `gisControl/home`, `api/gis/map`, backend routes, menus, device-bind detail, marker detail, mobile pages, map positioning, measuring, or topology.
- Type consistency: The shared API exports `GisMapHelper*` types and `gisMapHelper*` functions; shared panels consume those exact names; business modals consume `MapHelperRelationsPanel` and `MapHelperNearbyPanel`.
- Verification coverage: Frontend Vitest source checks, backend map target tests, and both frontend/backend `diff --check` are required before completion claims.
