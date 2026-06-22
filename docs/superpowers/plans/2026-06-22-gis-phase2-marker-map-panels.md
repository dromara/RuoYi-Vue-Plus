# GIS 二期第 14 步标注详情地图辅助面板 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `nanda-gis-web` 标注点详情弹窗内新增关联设施和周边设施两个只读页签，复用已完成的 `/gis/map/relations` 与 `/gis/map/nearby` 后端接口。

**Architecture:** 前端继续以 `api/gis/marker` 作为标注后台页面唯一接口入口，在该模块内封装地图辅助查询，避免标注详情直接依赖 `api/gis/map`。详情页签保持 `marker-detail-modal.vue` 负责编排，新建 `marker-map-relations-panel.vue` 和 `marker-map-nearby-panel.vue` 分别承载只读表格、加载、空状态和重试。后端不新增路由，仅复跑地图关联、周边和标注目标测试。

**Tech Stack:** Vue 3、TypeScript、Vben Admin 5、antdv-next、Vitest、RuoYi-Plus GIS 后端、Java 25、Maven。

## Global Constraints

- 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home`。
- 不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`。
- 不实现地图定位、高亮、地图弹窗、地图点选、图层联动或测量工具。
- 不新增顶层菜单。
- 不新增后端关联设施或周边设施路由。
- 不在本步扩展企业、排口、河道、管网等其他业务详情弹窗。
- 不实现关联设施编辑、绑定、解绑、拓扑维护或导航跳转。
- 新增面板只读，不提供编辑、绑定、解绑或地图跳转能力。
- 默认周边查询半径固定为 `500` 米。
- GIS 相关后端验证使用 JDK25。
- Git 提交信息使用中文。

---

## File Structure

- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/model.d.ts`
  增加标注详情地图辅助面板的最小响应类型，不从 `api/gis/map` 复制或导入类型。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/index.ts`
  增加 `markerMapRelations`、`markerMapNearby` 两个封装函数，固定 `bizType=MARKER`，周边半径固定 `500`。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts`
  覆盖新增类型、API 路径、函数名、`MARKER` 和 `radius: 500`。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-map-relations-panel.vue`
  关联设施只读面板，负责调用关联接口、分组表格、空状态、失败提示和重试。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-map-nearby-panel.vue`
  周边设施只读面板，负责调用周边接口、中心点/半径摘要、分组表格、空状态、失败提示和重试。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`
  在现有基础信息、处理记录、图片附件后追加关联设施和周边设施页签。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`
  覆盖详情页签、组件引用、只读面板源码要点和禁止地图目录导入。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
  第 14 步实现完成后回填实现提交和验证结果。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
  增加第 14 步计划索引，完成后回填提交和验收记录。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
  完成后追加当前进度。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
  完成后追加四段式复盘。

---

### Task 1: 地图辅助 API 契约

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/index.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts`

**Interfaces:**
- Consumes:
  - Existing backend route `GET /gis/map/relations` with query `{ bizType: 'MARKER', bizId: markerId }`.
  - Existing backend route `GET /gis/map/nearby` with query `{ longitude, latitude, radius: 500 }` or `{ bizType: 'MARKER', bizId: markerId, radius: 500 }`.
- Produces:
  - `GisMarkerMapSummaryVO`
  - `GisMarkerMapRelationGroupVO`
  - `GisMarkerMapRelationsVO`
  - `GisMarkerMapNearbyItemVO`
  - `GisMarkerMapNearbyGroupVO`
  - `GisMarkerMapNearbyVO`
  - `markerMapRelations(markerId: ID): Promise<GisMarkerMapRelationsVO>`
  - `markerMapNearby(marker: Pick<GisMarkerVO, 'markerId' | 'longitude' | 'latitude'>): Promise<GisMarkerMapNearbyVO>`

- [ ] **Step 1: Extend failing API source test**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts`.

In `wraps marker backend endpoints`, append these assertions after `markerAttachmentRemove`:

```ts
    expect(markerApi).toContain("mapRelations = '/gis/map/relations'");
    expect(markerApi).toContain("mapNearby = '/gis/map/nearby'");
    expect(markerApi).toContain('export function markerMapRelations');
    expect(markerApi).toContain('export function markerMapNearby');
    expect(markerApi).toContain("bizType: 'MARKER'");
    expect(markerApi).toContain('radius: MARKER_NEARBY_RADIUS_METERS');
    expect(markerApi).toContain('const MARKER_NEARBY_RADIUS_METERS = 500');
```

In `exposes marker model fields used by the admin page`, append:

```ts
    expect(markerModel).toContain('export interface GisMarkerMapSummaryVO');
    expect(markerModel).toContain('featureId?: string');
    expect(markerModel).toContain('bizType?: string');
    expect(markerModel).toContain('bizId?: number | string');
    expect(markerModel).toContain('layerCode?: string');
    expect(markerModel).toContain('name?: string');
    expect(markerModel).toContain('code?: string');
    expect(markerModel).toContain('located?: boolean');
    expect(markerModel).toContain('summary?: Record<string, unknown>');
    expect(markerModel).toContain(
      'export interface GisMarkerMapRelationGroupVO',
    );
    expect(markerModel).toContain('relationType?: string');
    expect(markerModel).toContain('relationName?: string');
    expect(markerModel).toContain('total?: number');
    expect(markerModel).toContain('export interface GisMarkerMapRelationsVO');
    expect(markerModel).toContain('source?: GisMarkerMapSummaryVO');
    expect(markerModel).toContain(
      'groups?: GisMarkerMapRelationGroupVO[]',
    );
    expect(markerModel).toContain('export interface GisMarkerMapNearbyItemVO');
    expect(markerModel).toContain('distanceMeters?: number');
    expect(markerModel).toContain('export interface GisMarkerMapNearbyGroupVO');
    expect(markerModel).toContain('bizTypeName?: string');
    expect(markerModel).toContain('count?: number');
    expect(markerModel).toContain('export interface GisMarkerMapNearbyVO');
    expect(markerModel).toContain('centerLongitude?: number');
    expect(markerModel).toContain('centerLatitude?: number');
    expect(markerModel).toContain('radiusMeters?: number');
```

- [ ] **Step 2: Run API test to verify RED**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts
```

Expected: FAIL because `markerMapRelations`、`markerMapNearby` and the map panel model types do not exist.

- [ ] **Step 3: Add map panel model types**

Append this code to `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/model.d.ts`:

```ts
export interface GisMarkerMapSummaryVO {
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

export interface GisMarkerMapRelationGroupVO {
  relationType?: string;
  relationName?: string;
  total?: number;
  items?: GisMarkerMapSummaryVO[];
}

export interface GisMarkerMapRelationsVO {
  source?: GisMarkerMapSummaryVO;
  groups?: GisMarkerMapRelationGroupVO[];
}

export interface GisMarkerMapNearbyItemVO extends GisMarkerMapSummaryVO {
  distanceMeters?: number;
}

export interface GisMarkerMapNearbyGroupVO {
  bizType?: string;
  bizTypeName?: string;
  count?: number;
  items?: GisMarkerMapNearbyItemVO[];
}

export interface GisMarkerMapNearbyVO {
  source?: GisMarkerMapSummaryVO;
  centerLongitude?: number;
  centerLatitude?: number;
  radiusMeters?: number;
  total?: number;
  groups?: GisMarkerMapNearbyGroupVO[];
}
```

- [ ] **Step 4: Add map panel API wrappers**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/index.ts`.

Extend the model import:

```ts
import type {
  GisMarkerAttachmentVO,
  GisMarkerForm,
  GisMarkerMapNearbyVO,
  GisMarkerMapRelationsVO,
  GisMarkerProcessRecordForm,
  GisMarkerProcessRecordVO,
  GisMarkerQuery,
  GisMarkerVO,
} from './model';
```

Add this constant after imports:

```ts
const MARKER_NEARBY_RADIUS_METERS = 500;
```

Add enum entries:

```ts
  mapNearby = '/gis/map/nearby',
  mapRelations = '/gis/map/relations',
```

Append these functions after `markerAttachmentRemove`:

```ts
export function markerMapRelations(markerId: ID) {
  return alovaInstance.get<GisMarkerMapRelationsVO>(Api.mapRelations, {
    params: {
      bizId: markerId,
      bizType: 'MARKER',
    },
  });
}

export function markerMapNearby(
  marker: Pick<GisMarkerVO, 'latitude' | 'longitude' | 'markerId'>,
) {
  const hasCoordinate =
    marker.longitude !== undefined &&
    marker.longitude !== null &&
    marker.latitude !== undefined &&
    marker.latitude !== null;

  return alovaInstance.get<GisMarkerMapNearbyVO>(Api.mapNearby, {
    params: hasCoordinate
      ? {
          latitude: marker.latitude,
          longitude: marker.longitude,
          radius: MARKER_NEARBY_RADIUS_METERS,
        }
      : {
          bizId: marker.markerId,
          bizType: 'MARKER',
          radius: MARKER_NEARBY_RADIUS_METERS,
        },
  });
}
```

- [ ] **Step 5: Run API test to verify GREEN**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts
```

Expected: PASS. The output should include `1 passed` test file.

- [ ] **Step 6: Commit API contract**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
git add apps/web-antd/src/api/gis/marker/model.d.ts apps/web-antd/src/api/gis/marker/index.ts apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts
git commit -m "新增GIS标注地图辅助接口"
```

---

### Task 2: 详情只读面板和页签

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-map-relations-panel.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-map-nearby-panel.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`

**Interfaces:**
- Consumes:
  - `markerMapRelations(markerId: ID): Promise<GisMarkerMapRelationsVO>`
  - `markerMapNearby(marker: Pick<GisMarkerVO, 'markerId' | 'longitude' | 'latitude'>): Promise<GisMarkerMapNearbyVO>`
  - `GisMarkerVO`
- Produces:
  - `MarkerMapRelationsPanel` prop `{ markerId?: number | string }`
  - `MarkerMapNearbyPanel` prop `{ marker?: GisMarkerVO }`
  - `marker-detail-modal.vue` tabs: 基础信息、处理记录、图片附件、关联设施、周边设施

- [ ] **Step 1: Extend failing schema source test**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`.

In `uses marker backend api and configured permissions without map imports`, append these assertions after `MarkerAttachmentPanel`:

```ts
    expect(detailSource).toContain('关联设施');
    expect(detailSource).toContain('周边设施');
    expect(detailSource).toContain('MarkerMapRelationsPanel');
    expect(detailSource).toContain('MarkerMapNearbyPanel');
```

Append this test inside the existing `describe('GIS marker detail child resource panels', () => {` block:

```ts
  it('provides read-only map helper panels without map page imports', () => {
    const relationsSource = readFileSync(
      resolve(markerDir, 'marker-map-relations-panel.vue'),
      'utf8',
    );
    const nearbySource = readFileSync(
      resolve(markerDir, 'marker-map-nearby-panel.vue'),
      'utf8',
    );

    expect(relationsSource).toContain('markerMapRelations');
    expect(relationsSource).toContain('关联设施');
    expect(relationsSource).toContain('relationName');
    expect(relationsSource).toContain('暂无关联设施');
    expect(relationsSource).toContain('加载关联设施失败');
    expect(relationsSource).toContain('重试');
    expect(relationsSource).not.toContain('gisControl/home');
    expect(relationsSource).not.toContain('api/gis/map');

    expect(nearbySource).toContain('markerMapNearby');
    expect(nearbySource).toContain('周边设施');
    expect(nearbySource).toContain('distanceMeters');
    expect(nearbySource).toContain('暂无周边设施');
    expect(nearbySource).toContain('暂无可用中心点');
    expect(nearbySource).toContain('加载周边设施失败');
    expect(nearbySource).toContain('重试');
    expect(nearbySource).not.toContain('gisControl/home');
    expect(nearbySource).not.toContain('api/gis/map');
  });
```

- [ ] **Step 2: Run schema test to verify RED**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
```

Expected: FAIL because `marker-map-relations-panel.vue` and `marker-map-nearby-panel.vue` do not exist and detail modal does not reference the new panels.

- [ ] **Step 3: Create relations panel**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-map-relations-panel.vue`:

```vue
<script setup lang="ts">
import type {
  GisMarkerMapRelationGroupVO,
  GisMarkerMapSummaryVO,
} from '#/api/gis/marker/model';

import { computed, onMounted, ref, watch } from 'vue';

import { Alert, Button, Empty, Space, Table, Tag } from 'antdv-next';

import { markerMapRelations } from '#/api/gis/marker';

const props = defineProps<{ markerId?: number | string }>();

const loading = ref(false);
const error = ref('');
const source = ref<GisMarkerMapSummaryVO>();
const groups = ref<GisMarkerMapRelationGroupVO[]>([]);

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
  if (!props.markerId) return;
  loading.value = true;
  error.value = '';
  try {
    const result = await markerMapRelations(props.markerId);
    source.value = result.source;
    groups.value = result.groups || [];
  } catch (cause) {
    error.value = '加载关联设施失败';
  } finally {
    loading.value = false;
  }
}

watch(() => props.markerId, loadRelations);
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
        <span class="text-gray-500">({{ group.total || group.items?.length || 0 }})</span>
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

- [ ] **Step 4: Create nearby panel**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-map-nearby-panel.vue`:

```vue
<script setup lang="ts">
import type {
  GisMarkerMapNearbyGroupVO,
  GisMarkerMapNearbyVO,
  GisMarkerVO,
} from '#/api/gis/marker/model';

import { computed, onMounted, ref, watch } from 'vue';

import { Alert, Button, Empty, Space, Table } from 'antdv-next';

import { markerMapNearby } from '#/api/gis/marker';

const props = defineProps<{ marker?: GisMarkerVO }>();

const loading = ref(false);
const error = ref('');
const result = ref<GisMarkerMapNearbyVO>();
const groups = ref<GisMarkerMapNearbyGroupVO[]>([]);

const hasGroups = computed(() =>
  groups.value.some((group) => (group.items?.length || 0) > 0),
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
  if (!props.marker?.markerId) return;
  loading.value = true;
  error.value = '';
  try {
    const data = await markerMapNearby(props.marker);
    result.value = data;
    groups.value = data.groups || [];
  } catch (cause) {
    error.value = '加载周边设施失败';
  } finally {
    loading.value = false;
  }
}

watch(() => props.marker?.markerId, loadNearby);
onMounted(loadNearby);
</script>

<template>
  <div class="space-y-4">
    <Alert v-if="error" :message="error" show-icon type="error">
      <template #action>
        <Button size="small" @click="loadNearby">重试</Button>
      </template>
    </Alert>

    <div
      v-if="result?.centerLongitude && result?.centerLatitude"
      class="rounded border border-gray-200 p-3 text-sm"
    >
      <Space wrap>
        <span>中心点：{{ formatCoordinate(result.centerLongitude) }}，{{ formatCoordinate(result.centerLatitude) }}</span>
        <span>半径：{{ result.radiusMeters || 500 }} 米</span>
        <span>总数：{{ result.total || 0 }}</span>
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
        <span class="text-gray-500">({{ group.count || group.items?.length || 0 }})</span>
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

- [ ] **Step 5: Wire panels into detail tabs**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`.

Add imports:

```ts
import MarkerMapNearbyPanel from './marker-map-nearby-panel.vue';
import MarkerMapRelationsPanel from './marker-map-relations-panel.vue';
```

Append these tab panes after the 图片附件 tab:

```vue
      <Tabs.TabPane key="relations" tab="关联设施">
        <MarkerMapRelationsPanel :marker-id="detail.markerId" />
      </Tabs.TabPane>
      <Tabs.TabPane key="nearby" tab="周边设施">
        <MarkerMapNearbyPanel :marker="detail" />
      </Tabs.TabPane>
```

- [ ] **Step 6: Run schema test to verify GREEN**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
```

Expected: PASS. The output should include `1 passed` test file.

- [ ] **Step 7: Commit detail panels**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
git add apps/web-antd/src/views/gisControl/marker/marker-map-relations-panel.vue apps/web-antd/src/views/gisControl/marker/marker-map-nearby-panel.vue apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
git commit -m "新增GIS标注详情地图辅助面板"
```

---

### Task 3: 回归验证和文档收口

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes:
  - Task 1 commit hash from `nanda-gis-web`.
  - Task 2 commit hash from `nanda-gis-web`.
  - Frontend test command output.
  - Backend Maven target test output.
- Produces:
  - Updated GIS design change row `GIS-CHANGE-0036`.
  - Updated phase2 task row for 第 14 步.
  - Updated phase2 validation record for frontend, backend and diff checks.
  - Updated GIS skill progress and pitfall note.

- [ ] **Step 1: Run full frontend marker regression**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

Expected: PASS. Record the number of test files and tests from Vitest output.

- [ ] **Step 2: Run backend target regression**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMarkerPolicyTest,GisMarkerServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS. Record the number of test classes and tests from Maven output.

- [ ] **Step 3: Run diff checks**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check
```

Expected: both commands print no output.

- [ ] **Step 4: Update phase2 README**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`.

Add this plan row after the 第 13 步 plan row in 文档索引:

```md
| 计划 | [标注详情地图辅助面板实施计划](../plans/2026-06-22-gis-phase2-marker-map-panels.md) | 二期第 14 步实施拆解：标注地图辅助 API、关联设施面板、周边设施面板、详情页签、验证复盘 |
```

Replace the 第 14 步 task row with a completed row that keeps these exact fixed clauses:

```md
| 后台运营页面 | 第 14 步标注详情地图辅助面板 | 在标注点详情弹窗内增加关联设施和周边设施只读页签，复用 `/gis/map/relations` 与 `/gis/map/nearby`，不新增顶层菜单，不修改 GIS 地图页 | [设计](../specs/2026-06-22-gis-phase2-marker-map-panels-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-map-panels.md) / [GIS-CHANGE-0036](../GIS-DESIGN-CHANGES.md) |
```

Then complete the remaining cells using the two frontend commit hashes from Task 1 and Task 2, the Vitest file/test counts from Step 1, the Maven class/test counts from Step 2, and the `diff --check` result from Step 3.

Add three validation records after the 第 13 步 diff 空白检查记录. Use the exact commands from Steps 1-3, record the observed counts from command output, and use these fixed descriptions:

```md
覆盖标注点 API、详情页签、关联设施面板、周边设施面板、GIS 字典和关联选择器 schema
复核地图服务、关联设施、周边设施和标注基础能力
前端仓库和后端文档仓库均无输出
```

- [ ] **Step 5: Update global design change row**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`.

Replace `GIS-CHANGE-0036` with a completed row. Keep the existing source, scope and change type cells unchanged. In the result cell, state all of these facts with the observed commit hashes and test counts from Steps 1-3:

```md
已在标注点详情弹窗内增加关联设施和周边设施只读页签；关联设施复用 `/gis/map/relations`，周边设施复用 `/gis/map/nearby` 且默认半径 500 米；不新增顶层菜单，不修改 GIS 地图页或地图 API 前端目录
```

End the row status with `✅ 已处理`.

- [ ] **Step 6: Update GIS skill progress**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`.

Append to `## 当前进度`:

```md
- 2026-06-22：GIS 二期第 14 步标注点详情地图辅助面板完成；`nanda-gis-web` 在标注点详情弹窗内增加关联设施和周边设施只读页签，复用 `/gis/map/relations` 与 `/gis/map/nearby`，不新增顶层菜单，不修改 GIS 地图页或地图 API 前端目录。
```

- [ ] **Step 7: Add pitfall note**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`.

Append:

```md
## 2026-06-22 标注详情地图辅助面板不要依赖地图前端目录

**现象**：标注详情需要展示关联设施和周边设施，但二期前端地图代码已转人工处理，如果直接复用 `api/gis/map` 或 `gisControl/home`，会重新触碰已冻结的地图前端范围。

**根因**：`/gis/map/relations` 和 `/gis/map/nearby` 是后端地图能力，但本步接入口是后台详情弹窗；后端接口归属和前端展示目录不能混为一谈。

**解决方案**：在 `api/gis/marker` 内封装标注详情专用的 `markerMapRelations` 和 `markerMapNearby`，面板放在 `views/gisControl/marker` 下，只做只读表格和重试，不引入地图页、图层、定位或高亮代码。

**相关文件**：`apps/web-antd/src/api/gis/marker/index.ts`、`apps/web-antd/src/api/gis/marker/model.d.ts`、`apps/web-antd/src/views/gisControl/marker/marker-map-relations-panel.vue`、`apps/web-antd/src/views/gisControl/marker/marker-map-nearby-panel.vue`、`apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`。
```

- [ ] **Step 8: Run documentation scans**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
pattern='实''际提交|X ''个|Y ''个|A ''个|B ''个|待''提交|本次''提交|设计''中|进行''中'
rg -n "$pattern" docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
```

Expected: no output for the newly edited 第 14 步 sections. Existing unrelated historical matches must be inspected before deciding they are acceptable.

- [ ] **Step 9: Run backend repository diff check**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check
```

Expected: no output.

- [ ] **Step 10: Commit backend documentation**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
git add docs/superpowers/plans/2026-06-22-gis-phase2-marker-map-panels.md docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "收口GIS标注详情地图辅助面板文档"
```

---

## Self-Review Checklist

- Spec coverage:
  - API 封装和最小类型由 Task 1 覆盖。
  - 关联设施面板、周边设施面板和详情页签由 Task 2 覆盖。
  - 不触碰地图页和地图 API 目录由 Task 2 测试断言覆盖。
  - 前端、后端和 diff 验证由 Task 3 覆盖。
  - 台账、全局设计变更、技能进度和复盘由 Task 3 覆盖。
- Type consistency:
  - `GisMarkerMapSummaryVO` 对齐后端 `GisMapSearchItemVo`。
  - `GisMarkerMapRelationsVO.groups` 对齐后端 `GisMapRelationGroupVo`。
  - `GisMarkerMapNearbyVO.groups` 和 `distanceMeters` 对齐后端 `GisMapNearbyResultVo`、`GisMapNearbyItemVo`。
  - `markerMapRelations` 和 `markerMapNearby` 与面板组件引用一致。
- Scope check:
  - 本计划只处理标注详情内两个只读页签，不扩展其他业务详情页，不新增后端路由，不实现地图交互。
