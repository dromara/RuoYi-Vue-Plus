# Enterprise Map Popup Detail Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 调整地图弹窗模拟页的排水户详情抽屉，使其按企业详情、排口、应急池、监测汇总、预警记录、附件和企业操作按钮展示。

**Architecture:** 保持 `map-popup-simulator` 现有抽屉结构不拆大组件，在 `ENTERPRISE` 分支内增加专属字段、卡片、筛选和操作。父页面继续负责真实业务 modal、删除和导出，抽屉只发事件。排口和应急池新增通过现有业务 modal 打开，并通过 `presetValues` 注入企业上下文。

**Tech Stack:** Vue 3、TypeScript、Vite、antdv-next、Vitest、alova、Vben modal/drawer 本地封装。

## Global Constraints

- 根目录：`nanda-gis-web`。
- 技术栈：Vue 3、TypeScript、Vite 8、pnpm 11、antdv-next、VXE Table、Pinia、Vue Router、alova + axios。
- Node 版本：`^22.18.0 || ^24.0.0`。包管理器：`pnpm@11.2.2`。
- 不改造后端接口。
- 不改变管网、管网节点、排口、监测设备、标注点等其他地图弹窗的现有行为。
- 不引入新的表格组件或重型依赖。
- 不在详情抽屉中导入完整 GIS 地图页面。
- 测试先行：生产代码变更前先写失败测试，并确认失败原因是目标行为尚未实现。

---

## File Structure

- Modify: `src/views/gisControl/map-popup-simulator/popup-config.ts`
  - 负责排水户核心字段、基础字段和通用字段标签。
- Modify: `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
  - 负责排水户专属排口/应急池卡片、监测汇总筛选、预警记录筛选、企业操作按钮和事件发射。
- Modify: `src/views/gisControl/map-popup-simulator/index.vue`
  - 负责注册企业、排口、应急池业务 modal，并处理编辑、删除、导出、新增关联设施事件。
- Modify: `src/views/gisControl/outfall/outfall-modal.vue`
  - 负责新增排口时消费可选 `presetValues`。
- Modify: `src/views/gisControl/emergency-pool/emergency-pool-modal.vue`
  - 负责新增应急池时消费可选 `presetValues`。
- Create: `src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts`
  - 通过源码契约测试锁定排水户详情配置、抽屉行为和父页面联动。

---

### Task 1: 排水户配置和源码契约测试

**Files:**
- Create: `src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts`
- Modify: `src/views/gisControl/map-popup-simulator/popup-config.ts`

**Interfaces:**
- Consumes: `MAP_POPUP_CONFIGS.ENTERPRISE`
- Produces: 排水户 `coreFields`、`baseFields` 和字段标签，供 `map-popup-detail-drawer.vue` 的 `coreItems`、`baseItems` 使用。

- [ ] **Step 1: Write the failing test**

Create `src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts` with this initial content:

```ts
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

import { describe, expect, it } from 'vitest';

const simulatorDir = resolve(import.meta.dirname, '..');

describe('enterprise map popup detail drawer', () => {
  const configSource = () =>
    readFileSync(resolve(simulatorDir, 'popup-config.ts'), 'utf8');
  const drawerSource = () =>
    readFileSync(resolve(simulatorDir, 'map-popup-detail-drawer.vue'), 'utf8');
  const indexSource = () =>
    readFileSync(resolve(simulatorDir, 'index.vue'), 'utf8');

  function enterpriseConfigBlock() {
    const source = configSource();
    return source.slice(
      source.indexOf('ENTERPRISE: {'),
      source.indexOf('  MARKER: {'),
    );
  }

  it('declares enterprise core and base fields required by the drawer', () => {
    const block = enterpriseConfigBlock();

    for (const label of [
      '企业名称',
      '企业编号',
      '所属区域',
      '排水许可编号',
      '排口数量',
      '应急池数量',
    ]) {
      expect(block).toContain(`label: '${label}'`);
    }

    for (const label of [
      '统一社会信用代码',
      '所属行业',
      '企业地址',
      '法定代表人',
      '联系人',
      '联系电话',
      '排水许可有效期',
      '企业边界GPS坐标',
      '经营范围',
      '备注信息',
    ]) {
      expect(block).toContain(`label: '${label}'`);
    }

    expect(block).toContain("field: 'outfallCount'");
    expect(block).toContain("field: 'emergencyPoolCount'");
    expect(block).toContain("field: 'remark'");
  });
});
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts
```

Expected: FAIL because `所属区域`、`outfallCount`、`emergencyPoolCount`、`备注信息` are not yet in the enterprise config.

- [ ] **Step 3: Update enterprise popup config**

In `src/views/gisControl/map-popup-simulator/popup-config.ts`, replace the `ENTERPRISE.baseFields` and `ENTERPRISE.coreFields` arrays with:

```ts
    baseFields: [
      { field: 'creditCode', label: '统一社会信用代码' },
      { field: 'industry', label: '所属行业' },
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
      {
        field: 'boundaryGps',
        fields: ['boundaryJson'],
        format: 'boundaryGps',
        label: '企业边界GPS坐标',
      },
      { field: 'businessScope', label: '经营范围' },
      { field: 'remark', label: '备注信息' },
    ],
```

```ts
    coreFields: [
      { field: 'enterpriseName', label: '企业名称' },
      { field: 'enterpriseCode', label: '企业编号' },
      { field: 'deptName', label: '所属区域' },
      { field: 'drainagePermitNo', label: '排水许可编号' },
      { field: 'outfallCount', label: '排口数量' },
      { field: 'emergencyPoolCount', label: '应急池数量' },
    ],
```

Add common labels inside `MAP_POPUP_COMMON_FIELD_LABELS`:

```ts
  emergencyPoolCount: '应急池数量',
  outfallCount: '排口数量',
```

- [ ] **Step 4: Run test to verify it passes**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts
```

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts src/views/gisControl/map-popup-simulator/popup-config.ts
git commit -m "test(map-popup): 覆盖排水户弹窗字段配置"
```

---

### Task 2: 排口和应急池专属卡片与详情跳转

**Files:**
- Modify: `src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts`
- Modify: `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Modify: `src/views/gisControl/map-popup-simulator/index.vue`

**Interfaces:**
- Consumes: `mapPopupRelations('ENTERPRISE', detail.value.bizId)` and relation summaries.
- Produces:
  - `getEnterpriseOutfallCardFields(record: GisMapPopupSummary): MapPopupCardField[]`
  - `getEnterpriseEmergencyPoolCardFields(record: GisMapPopupSummary): MapPopupCardField[]`
  - `handleOpenRelationBusinessDetail(record: GisMapPopupSummary, bizType: 'EMERGENCY_POOL' | 'OUTFALL'): void`

- [ ] **Step 1: Extend the failing test**

Append these test cases to `enterprise-detail-drawer.test.ts`:

```ts
  it('renders enterprise outfall and emergency pool cards with detail links', () => {
    const source = drawerSource();
    const outfallsBlock = source.slice(
      source.indexOf("tab.key === 'outfalls'"),
      source.indexOf("tab.key === 'emergencyPools'"),
    );
    const poolsBlock = source.slice(
      source.indexOf("tab.key === 'emergencyPools'"),
      source.indexOf("tab.key === 'history' && detail.bizType === 'PIPELINE'"),
    );

    expect(source).toContain('getEnterpriseOutfallCardFields');
    expect(source).toContain('getEnterpriseEmergencyPoolCardFields');
    expect(source).toContain('handleOpenRelationBusinessDetail');
    expect(source).toContain("bizType: 'OUTFALL'");
    expect(source).toContain("bizType: 'EMERGENCY_POOL'");

    for (const label of [
      '排口编号',
      '排口类型',
      '排放去向',
      'GPS坐标',
      '设计排放量',
      '当前实时流量',
      '在线状态',
    ]) {
      expect(source).toContain(`title: '${label}'`);
    }

    for (const label of [
      '应急池编号',
      '名称',
      '位置',
      '总容量',
      '可用容量',
      '可用状态',
      'GPS坐标',
    ]) {
      expect(source).toContain(`title: '${label}'`);
    }

    expect(outfallsBlock).toContain(
      "handleOpenRelationBusinessDetail(item, 'OUTFALL')",
    );
    expect(poolsBlock).toContain(
      "handleOpenRelationBusinessDetail(item, 'EMERGENCY_POOL')",
    );
  });

  it('parent page can open outfall and emergency pool business detail modals', () => {
    const source = indexSource();

    expect(source).toContain('EmergencyPoolDetailModalComponent');
    expect(source).toContain('emergencyPoolDetailApi');
    expect(source).toContain('EMERGENCY_POOL: emergencyPoolDetailApi');
    expect(source).toContain('OUTFALL: outfallDetailApi');
  });
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts
```

Expected: FAIL because the drawer does not have enterprise-specific relation card helpers or emergency pool detail modal wiring.

- [ ] **Step 3: Add relation card helpers and click handler**

In `map-popup-detail-drawer.vue`, add the business detail type near the local interfaces:

```ts
type MapPopupRelationBusinessDetailType = 'EMERGENCY_POOL' | 'OUTFALL';
```

Add helper functions before `getRelationCardFields`:

```ts
function getSummaryField(record: GisMapPopupSummary, field: string) {
  return (
    (record.summary?.[field] as unknown) ??
    (record as Record<string, unknown>)[field]
  );
}

function getEnterpriseOutfallCardFields(
  record: GisMapPopupSummary,
): MapPopupCardField[] {
  return [
    { title: '排口编号', value: record.code || getSummaryField(record, 'outfallCode') },
    { title: '排口类型', value: getSummaryField(record, 'outfallType') },
    { title: '排放去向', value: getSummaryField(record, 'dischargeDestination') },
    {
      title: 'GPS坐标',
      value: formatCoordinate(
        record.longitude ?? (getSummaryField(record, 'longitude') as number),
        record.latitude ?? (getSummaryField(record, 'latitude') as number),
      ),
    },
    { title: '设计排放量', value: getSummaryField(record, 'designDischarge') },
    {
      title: '当前实时流量',
      value:
        getSummaryField(record, 'currentRealtimeFlow') ??
        getSummaryField(record, 'realtimeFlow') ??
        getSummaryField(record, 'currentFlow'),
    },
    {
      title: '在线状态',
      value:
        getSummaryField(record, 'onlineStatus') ??
        getSummaryField(record, 'healthStatus') ??
        record.status,
    },
  ];
}

function getEnterpriseEmergencyPoolCardFields(
  record: GisMapPopupSummary,
): MapPopupCardField[] {
  return [
    { title: '应急池编号', value: record.code || getSummaryField(record, 'poolCode') },
    { title: '名称', value: record.name || getSummaryField(record, 'poolName') },
    { title: '位置', value: getSummaryField(record, 'address') },
    { title: '总容量', value: getSummaryField(record, 'totalCapacity') },
    { title: '可用容量', value: getSummaryField(record, 'availableCapacity') },
    { title: '可用状态', value: getSummaryField(record, 'availableStatus') },
    {
      title: 'GPS坐标',
      value: formatCoordinate(
        record.longitude ?? (getSummaryField(record, 'longitude') as number),
        record.latitude ?? (getSummaryField(record, 'latitude') as number),
      ),
    },
  ];
}
```

Add the click handler near `handleOpenPipelineNodePopup`:

```ts
function handleOpenRelationBusinessDetail(
  record: GisMapPopupSummary,
  bizType: MapPopupRelationBusinessDetailType,
) {
  if (!record.bizId) {
    window.message.warning('当前关联对象缺少业务ID，无法打开详情');
    return;
  }
  emit('openBusinessDetail', {
    bizId: record.bizId,
    bizType,
  });
}
```

- [ ] **Step 4: Render enterprise relation cards**

In the relation card template block in `map-popup-detail-drawer.vue`, add enterprise link buttons before the generic title:

```vue
<Button
  v-if="detail.bizType === 'ENTERPRISE' && tab.key === 'outfalls'"
  size="small"
  type="link"
  @click="handleOpenRelationBusinessDetail(item, 'OUTFALL')"
>
  {{ getSummaryTitle(item) }}
</Button>
<Button
  v-else-if="detail.bizType === 'ENTERPRISE' && tab.key === 'emergencyPools'"
  size="small"
  type="link"
  @click="handleOpenRelationBusinessDetail(item, 'EMERGENCY_POOL')"
>
  {{ getSummaryTitle(item) }}
</Button>
```

Update the card fields expression:

```vue
v-for="field in tab.key === 'pipelineNodes'
  ? getPipelineNodeCardFields(item)
  : detail.bizType === 'ENTERPRISE' && tab.key === 'outfalls'
    ? getEnterpriseOutfallCardFields(item)
    : detail.bizType === 'ENTERPRISE' && tab.key === 'emergencyPools'
      ? getEnterpriseEmergencyPoolCardFields(item)
      : getRelationCardFields(item)"
```

- [ ] **Step 5: Wire emergency pool detail modal in the parent page**

In `index.vue`, import the detail component:

```ts
import EmergencyPoolDetailModalComponent from '../emergency-pool/emergency-pool-detail-modal.vue';
```

Register the modal after `OutfallDetailModal`:

```ts
const [EmergencyPoolDetailModal, emergencyPoolDetailApi] = useVbenModal({
  connectedComponent: EmergencyPoolDetailModalComponent,
});
```

Extend `openBusinessDetail`:

```ts
  const apiMap = {
    EMERGENCY_POOL: emergencyPoolDetailApi,
    ENTERPRISE: enterpriseDetailApi,
    MARKER: markerDetailApi,
    MONITOR_DEVICE: monitorDeviceDetailApi,
    OUTFALL: outfallDetailApi,
    PIPELINE: pipelineDetailApi,
    PIPELINE_NODE: pipelineNodeDetailApi,
  } as const;
  if (!Object.prototype.hasOwnProperty.call(apiMap, payload.bizType)) return;
  const modalApi = apiMap[payload.bizType as keyof typeof apiMap];
```

Add the modal in the template near other modals:

```vue
<EmergencyPoolDetailModal />
```

- [ ] **Step 6: Run test to verify it passes**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts
```

Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue src/views/gisControl/map-popup-simulator/index.vue
git commit -m "feat(map-popup): 增加排水户关联设施详情跳转"
```

---

### Task 3: 监测汇总和预警记录筛选

**Files:**
- Modify: `src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts`
- Modify: `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`

**Interfaces:**
- Consumes: `warningRecordList(params?: GisWarningRecordQuery)` from `@/api/gis/warning-record`.
- Produces:
  - `enterpriseMonitoringTimeRange: Ref<[string, string] | undefined>`
  - `enterpriseWarningTimeRange: Ref<[string, string] | undefined>`
  - `enterpriseWarningStatus: Ref<string | undefined>`
  - `loadEnterpriseWarningRecords(): Promise<void>`

- [ ] **Step 1: Extend the failing test**

Append these test cases:

```ts
  it('renders enterprise monitoring summary with time range filter', () => {
    const source = drawerSource();
    const monitoringBlock = source.slice(
      source.indexOf("tab.key === 'monitoring' && detail.bizType === 'ENTERPRISE'"),
      source.indexOf("tab.key === 'deviceList'"),
    );

    expect(source).toContain('enterpriseMonitoringTimeRange');
    expect(source).toContain('enterpriseMonitoringSearchExpanded');
    expect(source).toContain('enterpriseMonitoringSummaryCards');
    expect(source).toContain('toggleEnterpriseMonitoringSearch');
    expect(monitoringBlock).toContain('<RangePicker');
    expect(monitoringBlock).toContain('总排放量');
    expect(monitoringBlock).toContain('主要污染物指标');
    expect(monitoringBlock).toContain('超标情况');
  });

  it('loads enterprise warning records with status and time filters', () => {
    const source = drawerSource();
    const warningsBlock = source.slice(
      source.indexOf("tab.key === 'warnings' && detail.bizType === 'ENTERPRISE'"),
      source.indexOf("v-else-if=\"['history', 'warnings'].includes(tab.key)\""),
    );

    expect(source).toContain("import { warningRecordList } from '@/api/gis/warning-record'");
    expect(source).toContain('enterpriseWarningStatus');
    expect(source).toContain('enterpriseWarningTimeRange');
    expect(source).toContain('loadEnterpriseWarningRecords');
    expect(source).toContain('warningRecordList({');
    expect(source).toContain('enterpriseId: detail.value.bizId');
    expect(source).toContain('beginTime: range[0]');
    expect(source).toContain('endTime: range[1]');
    expect(warningsBlock).toContain('<Select');
    expect(warningsBlock).toContain('<RangePicker');
    expect(warningsBlock).toContain('预警时间');
    expect(warningsBlock).toContain('预警类型');
    expect(warningsBlock).toContain('预警内容');
    expect(warningsBlock).toContain('处置状态');
    expect(warningsBlock).toContain('处置结果');
  });
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts
```

Expected: FAIL because enterprise monitoring and warning branches are absent.

- [ ] **Step 3: Add imports and state**

In `map-popup-detail-drawer.vue`, add imports:

```ts
import type { GisWarningRecordVO } from '@/api/gis/warning-record/model';

import { warningRecordList } from '@/api/gis/warning-record';
import {
  getGisOptionLabel,
  gisWarningStatusOptions,
  gisWarningTypeOptions,
} from '../_shared/options';
```

Add `Select` to the `antdv-next` import list.

Add refs near pipeline operation state:

```ts
const enterpriseMonitoringTimeRange = ref<[string, string]>();
const enterpriseMonitoringSearchExpanded = ref(false);
const enterpriseWarningTimeRange = ref<[string, string]>();
const enterpriseWarningStatus = ref<string>();
const enterpriseWarningRecords = ref<GisWarningRecordVO[]>([]);
const enterpriseWarningLoading = ref(false);
const enterpriseWarningSearchExpanded = ref(false);
```

Reset them in `resetState()`:

```ts
  enterpriseMonitoringTimeRange.value = undefined;
  enterpriseMonitoringSearchExpanded.value = false;
  enterpriseWarningTimeRange.value = undefined;
  enterpriseWarningStatus.value = undefined;
  enterpriseWarningRecords.value = [];
  enterpriseWarningLoading.value = false;
  enterpriseWarningSearchExpanded.value = false;
```

- [ ] **Step 4: Add enterprise monitoring and warning helpers**

Add computed cards near `monitoringSummaryCards`:

```ts
const enterpriseMonitoringSummaryCards = computed<MapPopupCard[]>(() => {
  if (detail.value?.bizType !== 'ENTERPRISE') return [];
  const record = detailRecord.value;
  return [
    {
      fields: [
        { title: '总排放量', value: record.totalDischarge ?? record.dischargeTotal },
        {
          title: '主要污染物指标',
          value:
            record.mainPollutants ??
            record.mainPollutantMetrics ??
            record.pollutantMetrics,
        },
        {
          title: '超标情况',
          value:
            record.exceedStatus ??
            record.exceedingStatus ??
            record.exceedCount,
        },
        { title: '排口数量', value: record.outfallCount },
        { title: '监测点数量', value: record.monitorDeviceCount ?? record.deviceCount },
        { title: '最新采集时间', value: record.lastCollectTime ?? record.updateTime },
      ],
      key: `${detail.value.bizType}-${detail.value.bizId || detail.value.code}-enterprise-monitoring`,
      title: '企业监测数据汇总',
    },
  ];
});
```

Add functions near pipeline operation search functions:

```ts
function toggleEnterpriseMonitoringSearch() {
  enterpriseMonitoringSearchExpanded.value =
    !enterpriseMonitoringSearchExpanded.value;
}

function resetEnterpriseMonitoringTimeRange() {
  enterpriseMonitoringTimeRange.value = undefined;
}

function toggleEnterpriseWarningSearch() {
  enterpriseWarningSearchExpanded.value = !enterpriseWarningSearchExpanded.value;
}

async function loadEnterpriseWarningRecords() {
  if (detail.value?.bizType !== 'ENTERPRISE' || !detail.value.bizId) {
    enterpriseWarningRecords.value = [];
    return;
  }
  const range = enterpriseWarningTimeRange.value;
  enterpriseWarningLoading.value = true;
  try {
    enterpriseWarningRecords.value = (
      await warningRecordList({
        enterpriseId: detail.value.bizId,
        warningStatus: enterpriseWarningStatus.value,
        ...(range && range.length === 2
          ? {
              beginTime: range[0],
              endTime: range[1],
            }
          : {}),
      } as Record<string, unknown>)
    ).rows || [];
  } catch {
    enterpriseWarningRecords.value = [];
  } finally {
    enterpriseWarningLoading.value = false;
  }
}

async function resetEnterpriseWarningFilters() {
  enterpriseWarningStatus.value = undefined;
  enterpriseWarningTimeRange.value = undefined;
  await loadEnterpriseWarningRecords();
}

function getEnterpriseWarningCardFields(
  record: GisWarningRecordVO,
): MapPopupCardField[] {
  return [
    { title: '预警时间', value: record.latestTriggerTime || record.triggerTime },
    {
      title: '预警类型',
      value: getGisOptionLabel(gisWarningTypeOptions, record.warningType),
    },
    { title: '预警内容', value: record.warningTitle || record.thresholdDesc },
    {
      title: '处置状态',
      value: getGisOptionLabel(gisWarningStatusOptions, record.warningStatus),
    },
    { title: '处置结果', value: record.processContent || record.remark },
  ];
}
```

Update `handleTabChange`:

```ts
  if (key === 'monitoring' && detail.value?.bizType === 'ENTERPRISE') {
    await loadRelations();
  }
  if (key === 'warnings' && detail.value?.bizType === 'ENTERPRISE') {
    await loadEnterpriseWarningRecords();
  }
```

- [ ] **Step 5: Render enterprise monitoring and warning tabs**

Add an enterprise monitoring branch before the generic monitoring branch:

```vue
<div
  v-else-if="tab.key === 'monitoring' && detail.bizType === 'ENTERPRISE'"
  class="space-y-3"
>
  <Space wrap>
    <Button @click="toggleEnterpriseMonitoringSearch">
      <FilterOutlined />
      筛选
    </Button>
  </Space>
  <Form
    v-if="enterpriseMonitoringSearchExpanded"
    class="pipeline-operation-search-form"
    layout="vertical"
  >
    <FormItem label="统计时间">
      <RangePicker
        v-model:value="enterpriseMonitoringTimeRange"
        class="w-full"
        show-time
        value-format="YYYY-MM-DD HH:mm:ss"
      />
    </FormItem>
    <FormItem class="mb-0">
      <Space wrap>
        <Button html-type="button" type="primary">查询</Button>
        <Button html-type="button" @click="resetEnterpriseMonitoringTimeRange">
          重置
        </Button>
      </Space>
    </FormItem>
  </Form>
  <div class="map-popup-card-list">
    <div
      v-for="card in enterpriseMonitoringSummaryCards"
      :key="card.key"
      class="map-popup-list-card"
    >
      <div class="mb-3 text-sm font-medium">{{ card.title }}</div>
      <div class="map-popup-card-fields">
        <div
          v-for="field in card.fields"
          :key="field.title"
          class="map-popup-card-field"
        >
          <div class="map-popup-muted text-xs">{{ field.title }}</div>
          <div class="mt-1 text-sm break-all">
            {{ formatValue(field.value) }}
          </div>
        </div>
      </div>
    </div>
  </div>
</div>
```

Add an enterprise warnings branch before the generic history/warnings alert:

```vue
<div
  v-else-if="tab.key === 'warnings' && detail.bizType === 'ENTERPRISE'"
  class="space-y-3"
>
  <Space wrap>
    <Button @click="toggleEnterpriseWarningSearch">
      <FilterOutlined />
      筛选
    </Button>
  </Space>
  <Form
    v-if="enterpriseWarningSearchExpanded"
    class="pipeline-operation-search-form"
    layout="vertical"
  >
    <FormItem label="处置状态">
      <Select
        v-model:value="enterpriseWarningStatus"
        allow-clear
        :options="gisWarningStatusOptions"
        placeholder="请选择处置状态"
      />
    </FormItem>
    <FormItem label="预警时间">
      <RangePicker
        v-model:value="enterpriseWarningTimeRange"
        class="w-full"
        show-time
        value-format="YYYY-MM-DD HH:mm:ss"
      />
    </FormItem>
    <FormItem class="mb-0">
      <Space wrap>
        <Button
          html-type="button"
          type="primary"
          @click="loadEnterpriseWarningRecords"
        >
          查询
        </Button>
        <Button html-type="button" @click="resetEnterpriseWarningFilters">
          重置
        </Button>
      </Space>
    </FormItem>
  </Form>
  <Spin :spinning="enterpriseWarningLoading">
    <div v-if="enterpriseWarningRecords.length" class="map-popup-card-list">
      <div
        v-for="record in enterpriseWarningRecords"
        :key="record.warningId"
        class="map-popup-list-card"
      >
        <div class="mb-3 text-sm font-medium break-all">
          {{ record.warningTitle || record.warningCode || '预警记录' }}
        </div>
        <div class="map-popup-card-fields">
          <div
            v-for="field in getEnterpriseWarningCardFields(record)"
            :key="field.title"
            class="map-popup-card-field"
          >
            <div class="map-popup-muted text-xs">{{ field.title }}</div>
            <div class="mt-1 text-sm break-all">
              {{ formatValue(field.value) }}
            </div>
          </div>
        </div>
      </div>
    </div>
    <Empty v-else description="暂无预警记录" />
  </Spin>
</div>
```

- [ ] **Step 6: Run test to verify it passes**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts
```

Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue
git commit -m "feat(map-popup): 增加排水户监测与预警筛选"
```

---

### Task 4: 排水户操作按钮和父页面业务操作

**Files:**
- Modify: `src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts`
- Modify: `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Modify: `src/views/gisControl/map-popup-simulator/index.vue`

**Interfaces:**
- Produces drawer event:
  - `openBusinessCreate(payload: { bizType: 'EMERGENCY_POOL' | 'OUTFALL'; presetValues: Record<string, unknown> }): void`
- Consumes enterprise APIs:
  - `enterpriseRemove(enterpriseIds: IDS)`
  - `enterpriseExport(data: GisEnterpriseQuery)`

- [ ] **Step 1: Extend the failing test**

Append:

```ts
  it('renders required enterprise action buttons and emits create events', () => {
    const source = drawerSource();
    const enterpriseActionsBlock = source.slice(
      source.indexOf("detail?.bizType === 'ENTERPRISE'"),
      source.indexOf("detail?.bizType === 'PIPELINE'"),
    );

    for (const label of [
      '编辑',
      '删除',
      '导出企业数据',
      '查看企业边界地图定位',
      '刷新数据',
      '新增排口',
      '新增应急池',
    ]) {
      expect(enterpriseActionsBlock).toContain(label);
    }

    expect(source).toContain('openBusinessCreate');
    expect(source).toContain('handleCreateEnterpriseRelation');
    expect(source).toContain("handleCreateEnterpriseRelation('OUTFALL')");
    expect(source).toContain("handleCreateEnterpriseRelation('EMERGENCY_POOL')");
  });

  it('parent page wires enterprise edit delete export and create relation modals', () => {
    const source = indexSource();

    expect(source).toContain("import { enterpriseExport, enterpriseRemove } from '@/api/gis/enterprise'");
    expect(source).toContain('EnterpriseModalComponent');
    expect(source).toContain('OutfallModalComponent');
    expect(source).toContain('EmergencyPoolModalComponent');
    expect(source).toContain('enterpriseModalApi.setData({');
    expect(source).toContain('enterpriseRemove([payload.bizId])');
    expect(source).toContain("buildEnterpriseExportFileName('企业信息')");
    expect(source).toContain('handleMapPopupBusinessCreate');
    expect(source).toContain('outfallModalApi.setData({');
    expect(source).toContain('emergencyPoolModalApi.setData({');
  });
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts
```

Expected: FAIL because enterprise-specific operation buttons and parent wiring are absent.

- [ ] **Step 3: Add create event and enterprise action helpers**

In `map-popup-detail-drawer.vue`, add:

```ts
type MapPopupBusinessCreateType = 'EMERGENCY_POOL' | 'OUTFALL';
```

Extend `defineEmits`:

```ts
  openBusinessCreate: [
    payload: {
      bizType: MapPopupBusinessCreateType;
      presetValues: Record<string, unknown>;
    },
  ];
```

Add helper:

```ts
function getEnterprisePresetValues() {
  const record = detailRecord.value;
  return {
    deptId: record.deptId,
    deptName: record.deptName,
    enterpriseId: detail.value?.bizId ?? record.enterpriseId,
    enterpriseName: record.enterpriseName ?? detail.value?.name,
  };
}

function handleCreateEnterpriseRelation(bizType: MapPopupBusinessCreateType) {
  emit('openBusinessCreate', {
    bizType,
    presetValues: getEnterprisePresetValues(),
  });
}
```

- [ ] **Step 4: Add enterprise operation buttons**

Before the `PIPELINE` footer template, add:

```vue
<template v-if="detail?.bizType === 'ENTERPRISE'">
  <Button
    v-access:code="['gis:enterprise:edit']"
    :disabled="!detail"
    @click="handleBusinessEdit"
  >
    编辑
  </Button>
  <Popconfirm
    placement="top"
    title="确认删除该企业记录吗？"
    @confirm="handleBusinessDelete"
  >
    <Button
      v-access:code="['gis:enterprise:remove']"
      :disabled="!detail"
      danger
    >
      删除
    </Button>
  </Popconfirm>
  <Button
    v-access:code="['gis:enterprise:export']"
    :disabled="!detail"
    @click="handleBusinessExport"
  >
    导出企业数据
  </Button>
  <Button :disabled="!detail" @click="handleLocate">
    查看企业边界地图定位
  </Button>
  <Button :disabled="!detail" :loading="loading" @click="loadDetail">
    刷新数据
  </Button>
  <Button
    v-access:code="['gis:outfall:add']"
    :disabled="!detail"
    @click="handleCreateEnterpriseRelation('OUTFALL')"
  >
    新增排口
  </Button>
  <Button
    v-access:code="['gis:emergency-pool:add']"
    :disabled="!detail"
    @click="handleCreateEnterpriseRelation('EMERGENCY_POOL')"
  >
    新增应急池
  </Button>
</template>
```

Change the following pipeline block from `v-if` to `v-else-if`:

```vue
<template v-else-if="detail?.bizType === 'PIPELINE'">
```

- [ ] **Step 5: Wire enterprise APIs and relation create modals in parent page**

In `index.vue`, add imports:

```ts
import { enterpriseExport, enterpriseRemove } from '@/api/gis/enterprise';
import EmergencyPoolModalComponent from '../emergency-pool/emergency-pool-modal.vue';
import EnterpriseModalComponent from '../enterprise/enterprise-modal.vue';
import OutfallModalComponent from '../outfall/outfall-modal.vue';
```

Register modals:

```ts
const [EnterpriseModal, enterpriseModalApi] = useVbenModal({
  connectedComponent: EnterpriseModalComponent,
  openAutoFocus: true,
});
const [OutfallModal, outfallModalApi] = useVbenModal({
  connectedComponent: OutfallModalComponent,
  openAutoFocus: true,
});
const [EmergencyPoolModal, emergencyPoolModalApi] = useVbenModal({
  connectedComponent: EmergencyPoolModalComponent,
  openAutoFocus: true,
});
```

Add enterprise export helper next to pipeline export helper:

```ts
const {
  buildExportFileName: buildEnterpriseExportFileName,
  exportBlob: exportEnterpriseBlob,
} = useBlobExport(enterpriseExport);
```

Update edit/delete/export handlers:

```ts
function handleMapPopupBusinessEdit(payload: { bizId: ID; bizType: string }) {
  if (payload.bizType === 'ENTERPRISE') {
    enterpriseModalApi.setData({
      id: payload.bizId,
      mode: 'edit',
    });
    enterpriseModalApi.open();
    return;
  }
  if (payload.bizType !== 'PIPELINE') {
    openBusinessDetail(payload);
    return;
  }
  pipelineModalApi.setData({
    id: payload.bizId,
    mode: 'edit',
  });
  pipelineModalApi.open();
}
```

```ts
function handleMapPopupBusinessDelete(payload: { bizId: ID; bizType: string }) {
  if (!['ENTERPRISE', 'PIPELINE'].includes(payload.bizType)) return;
  window.modal.confirm({
    content:
      payload.bizType === 'ENTERPRISE'
        ? '确认删除当前企业记录吗？'
        : '确认删除当前管网记录吗？',
    okType: 'danger',
    onOk: async () => {
      if (payload.bizType === 'ENTERPRISE') {
        await enterpriseRemove([payload.bizId]);
      } else {
        await pipelineRemove([payload.bizId]);
      }
      await drawerApi.close();
      await handleSearch();
    },
    title: '提示',
  });
}
```

```ts
function handleMapPopupBusinessExport(payload: { bizId: ID; bizType: string }) {
  if (payload.bizType === 'ENTERPRISE') {
    exportEnterpriseBlob({
      data: { enterpriseId: payload.bizId },
      fileName: buildEnterpriseExportFileName('企业信息'),
    });
    return;
  }
  if (payload.bizType !== 'PIPELINE') return;
  exportBlob({
    data: { pipelineId: payload.bizId },
    fileName: buildExportFileName('管网信息'),
  });
}
```

Add create handler:

```ts
function handleMapPopupBusinessCreate(payload: {
  bizType: 'EMERGENCY_POOL' | 'OUTFALL';
  presetValues: Record<string, unknown>;
}) {
  if (payload.bizType === 'OUTFALL') {
    outfallModalApi.setData({
      mode: 'add',
      presetValues: payload.presetValues,
    });
    outfallModalApi.open();
    return;
  }
  emergencyPoolModalApi.setData({
    mode: 'add',
    presetValues: payload.presetValues,
  });
  emergencyPoolModalApi.open();
}
```

Bind the event on both drawer components:

```vue
@open-business-create="handleMapPopupBusinessCreate"
```

Add modals in template:

```vue
<EnterpriseModal @reload="handleSearch" />
<OutfallModal @reload="handleSearch" />
<EmergencyPoolModal @reload="handleSearch" />
```

- [ ] **Step 6: Run test to verify it passes**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts
```

Expected: PASS.

- [ ] **Step 7: Commit**

```bash
git add src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue src/views/gisControl/map-popup-simulator/index.vue
git commit -m "feat(map-popup): 补齐排水户操作按钮"
```

---

### Task 5: 排口和应急池新增弹窗消费企业预填

**Files:**
- Modify: `src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts`
- Modify: `src/views/gisControl/outfall/outfall-modal.vue`
- Modify: `src/views/gisControl/emergency-pool/emergency-pool-modal.vue`

**Interfaces:**
- Consumes modal data:
  - `{ mode?: 'add' | 'edit'; id?: number | string; presetValues?: Partial<GisOutfallVO> }`
  - `{ mode?: 'add' | 'edit'; id?: number | string; presetValues?: Partial<GisEmergencyPoolVO> }`
- Produces: add mode applies `presetValues` through `formApi.setValues`.

- [ ] **Step 1: Extend the failing test**

Append:

```ts
  it('outfall and emergency pool add modals consume preset enterprise values', () => {
    const outfallSource = readFileSync(
      resolve(simulatorDir, '../outfall/outfall-modal.vue'),
      'utf8',
    );
    const poolSource = readFileSync(
      resolve(simulatorDir, '../emergency-pool/emergency-pool-modal.vue'),
      'utf8',
    );

    expect(outfallSource).toContain('presetValues?: Partial<GisOutfallVO>');
    expect(outfallSource).toContain('if (mode.value === \\'add\\' && data.presetValues)');
    expect(outfallSource).toContain('await formApi.setValues(data.presetValues)');

    expect(poolSource).toContain(
      'presetValues?: Partial<GisEmergencyPoolVO>',
    );
    expect(poolSource).toContain('if (mode.value === \\'add\\' && data.presetValues)');
    expect(poolSource).toContain('await formApi.setValues(data.presetValues)');
  });
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts
```

Expected: FAIL because the two modals do not accept `presetValues`.

- [ ] **Step 3: Update outfall modal**

In `outfall-modal.vue`, import the VO type:

```ts
import type { GisOutfallVO } from '@/api/gis/outfall/model';
```

Update modal data type:

```ts
      const data = modalApi.getData() as {
        id?: number | string;
        mode?: 'add' | 'edit';
        name?: string;
        presetValues?: Partial<GisOutfallVO>;
      };
```

After the `if (data.id)` block and before `setupGisBusinessCodePreview`, add:

```ts
      if (mode.value === 'add' && data.presetValues) {
        await formApi.setValues(data.presetValues);
      }
```

- [ ] **Step 4: Update emergency pool modal**

In `emergency-pool-modal.vue`, import the VO type:

```ts
import type { GisEmergencyPoolVO } from '@/api/gis/emergency-pool/model';
```

Update modal data type:

```ts
      const data = modalApi.getData() as {
        id?: number | string;
        mode?: 'add' | 'edit';
        name?: string;
        presetValues?: Partial<GisEmergencyPoolVO>;
      };
```

After the `if (data.id)` block and before `setupGisBusinessCodePreview`, add:

```ts
      if (mode.value === 'add' && data.presetValues) {
        await formApi.setValues(data.presetValues);
      }
```

- [ ] **Step 5: Run test to verify it passes**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts src/views/gisControl/outfall/outfall-modal.vue src/views/gisControl/emergency-pool/emergency-pool-modal.vue
git commit -m "feat(gis): 支持新增排口应急池预填企业"
```

---

### Task 6: Full Verification

**Files:**
- No production file changes unless verification reveals a concrete issue.

**Interfaces:**
- Consumes completed tasks 1-5.
- Produces verified working tree with focused tests and typecheck passing.

- [ ] **Step 1: Run existing simulator tests**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__
```

Expected: PASS for all map popup simulator tests.

- [ ] **Step 2: Run typecheck**

Run:

```bash
pnpm typecheck
```

Expected: PASS with no TypeScript errors.

- [ ] **Step 3: Inspect diff**

Run:

```bash
git diff --stat HEAD
git diff HEAD -- src/views/gisControl/map-popup-simulator src/views/gisControl/outfall/outfall-modal.vue src/views/gisControl/emergency-pool/emergency-pool-modal.vue
```

Expected: diff only contains排水户地图弹窗、父页面联动、排口/应急池预填和相关测试 changes.

- [ ] **Step 4: Commit final fixes if verification required changes**

If Step 1 or Step 2 required code fixes, commit only those fixes:

```bash
git add <fixed-files>
git commit -m "fix(map-popup): 修正排水户弹窗验证问题"
```

If no fixes were required, do not create an empty commit.

---

## Self-Review

- Spec coverage: Tasks 1-5 cover信息区、基础信息、排口、应急池、监测汇总、预警记录、附件沿用、操作按钮、详情跳转、查询筛选和新增预填。Task 6 covers focused tests and typecheck.
- Placeholder scan: The plan contains no unresolved markers or vague implementation steps. Each production change step includes concrete code.
- Type consistency: Drawer create event uses `MapPopupBusinessCreateType = 'EMERGENCY_POOL' | 'OUTFALL'`; parent handler consumes the same union. Detail jump uses `MapPopupRelationBusinessDetailType = 'EMERGENCY_POOL' | 'OUTFALL'`; parent `openBusinessDetail` accepts string and maps `EMERGENCY_POOL` to `emergencyPoolDetailApi`.
