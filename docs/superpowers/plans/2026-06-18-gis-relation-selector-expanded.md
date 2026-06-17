# GIS Relation Selector Expanded Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 GIS 关联选择器扩展为资源配置驱动的通用弹窗选择能力，并补齐排水节点、设备绑定的查询多选后端支持。

**Architecture:** 前端拆出 `relation-resources.ts` 承载企业、河道、管网、设备、排口、应急池、水利设施、排水节点资源配置，`relation-selector.vue` 只依赖资源抽象。设备绑定新增动态目标选择器，按 `targetType` 映射选择资源。后端为排水节点和设备绑定 BO 增加查询专用数组字段，并在查询 wrapper 中按 `IN` 条件承接。

**Tech Stack:** Vue 3、TypeScript、Ant Design Vue、Vben Form、Vitest、Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito。

## Global Constraints

- 默认使用中文文档和中文用户可见文案。
- GIS 业务后端改动只在 `ruoyi-modules/ruoyi-gis` 中进行。
- GIS 前端改动只触碰 `nanda-gis-web/apps/web-antd/src/api/gis`、`src/views/gisControl`、`src/adapter/component` 中本功能相关文件。
- 查询区关联对象字段统一使用多选数组字段；新增/编辑弹窗继续使用单值字段。
- 设备绑定 `MEASURE_POINT` 本轮没有对应资源选择器，动态目标选择器应禁用并提示“当前目标类型暂不支持弹窗选择”。
- 前端全量 typecheck 存在既有基线问题，验收时以 GIS/适配器路径过滤无新增错误为准。
- 后端目标测试可能被既有抽象类测试编译问题阻塞，主代码编译必须通过。

---

## File Structure

- `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-resources.ts`
  - 新建。集中定义 8 类 GIS 关联选择资源、目标类型、资源查询构造、设备绑定目标类型映射。
- `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.ts`
  - 修改。保留选择器纯逻辑、通用类型和展示函数，从资源模块读取配置，不再内置企业/河道资源。
- `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.vue`
  - 修改。组件继续承担通用弹窗交互，列和检索字段从资源配置读取。
- `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/device-bind-target-selector.vue`
  - 新建。设备绑定专用动态选择器，按 `targetType` 渲染内部 `GisRelationSelector`。
- `nanda-gis-web/apps/web-antd/src/adapter/component/index.ts`
  - 修改。注册 `GisDeviceBindTargetSelector`，并补齐 props 类型。
- `nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/data.tsx`
  - 修改。查询区 `pipelineIds` 多选管网，弹窗 `pipelineId` 单选管网。
- `nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/data.tsx`
  - 修改。查询区 `deviceIds` 多选设备、`targetIds` 动态多选；新增弹窗 `deviceId` 单选设备、`targetId` 动态单选。
- `nanda-gis-web/apps/web-antd/src/api/gis/pipeline-node/model.d.ts`
  - 修改。新增 `pipelineIds?: Array<number | string>`。
- `nanda-gis-web/apps/web-antd/src/api/gis/device-bind/model.d.ts`
  - 修改。新增 `deviceIds?: Array<number | string>`、`targetIds?: Array<number | string>`。
- `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`
  - 修改。覆盖 8 类资源、设备绑定目标类型映射和 `MEASURE_POINT` 不支持。
- `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts`
  - 修改。覆盖排水节点、设备绑定 schema 接入。
- `nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/device-bind-target-selector.test.ts`
  - 新建。覆盖动态目标选择器的禁用、目标映射和切换清空逻辑。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineNodeBo.java`
  - 修改。新增 `pipelineIds` 查询专用字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceBindBo.java`
  - 修改。新增 `deviceIds`、`targetIds` 查询专用字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java`
  - 修改。`pipelineId` 单值为空时使用 `pipelineIds` `IN` 查询。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceBindServiceImpl.java`
  - 修改。`deviceId`、`targetId` 单值为空时使用数组字段 `IN` 查询。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java`
  - 修改。新增 `pipelineIds` 查询测试。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceBindServiceImplTest.java`
  - 修改。新增 `deviceIds`、`targetIds` 查询测试。
- `docs/superpowers/GIS-DESIGN-CHANGES.md`
  - 修改。完成后将 `GIS-CHANGE-0016` 状态改为已处理。
- `docs/superpowers/gis-phase1/README.md`
  - 修改。完成后更新任务状态和验收记录。
- `.codex/skills/gis/SKILL.md`
  - 修改。完成后更新当前进度和已知问题。
- `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
  - 修改。完成后追加复盘。

---

### Task 1: 前端资源配置拆分

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-resources.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-selector.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`

**Interfaces:**
- Produces: `GisRelationTarget`, `GisRelationResource`, `getGisRelationResource(target)`, `getGisDeviceBindTargetRelationTarget(targetType)`, `isSupportedGisDeviceBindTargetType(targetType)`.
- Consumes: Existing API functions `enterpriseList/info`, `riverList/info`, `pipelineList/info`, `monitorDeviceList/info`, `outfallList/info`, `emergencyPoolList/info`, `hydraulicFacilityList/info`, `pipelineNodeList/info`.

- [ ] **Step 1: Write failing resource configuration tests**

Add these assertions to `relation-selector.test.ts`:

```ts
it('exposes all supported GIS relation resources', () => {
  const expectedTargets = [
    ['enterprise', 'enterpriseId', 'enterpriseCode', 'enterpriseName', '选择企业'],
    ['river', 'riverId', 'riverCode', 'riverName', '选择河道'],
    ['pipeline', 'pipelineId', 'pipelineCode', 'pipelineName', '选择管网'],
    ['monitorDevice', 'deviceId', 'deviceCode', 'deviceName', '选择监测设备'],
    ['outfall', 'outfallId', 'outfallCode', 'outfallName', '选择排口'],
    ['emergencyPool', 'poolId', 'poolCode', 'poolName', '选择应急池'],
    ['hydraulicFacility', 'facilityId', 'facilityCode', 'facilityName', '选择水利设施'],
    ['pipelineNode', 'nodeId', 'nodeCode', 'nodeName', '选择排水节点'],
  ] as const;

  expectedTargets.forEach(([target, idField, codeField, nameField, title]) => {
    expect(getGisRelationResource(target)).toMatchObject({
      codeField,
      idField,
      nameField,
      title,
    });
  });
});

it('maps device bind target types to selector targets', () => {
  expect(getGisDeviceBindTargetRelationTarget('ENTERPRISE')).toBe('enterprise');
  expect(getGisDeviceBindTargetRelationTarget('RIVER')).toBe('river');
  expect(getGisDeviceBindTargetRelationTarget('PIPELINE')).toBe('pipeline');
  expect(getGisDeviceBindTargetRelationTarget('OUTFALL')).toBe('outfall');
  expect(getGisDeviceBindTargetRelationTarget('EMERGENCY_POOL')).toBe('emergencyPool');
  expect(getGisDeviceBindTargetRelationTarget('HYDRAULIC_FACILITY')).toBe('hydraulicFacility');
  expect(getGisDeviceBindTargetRelationTarget('PIPELINE_NODE')).toBe('pipelineNode');
  expect(getGisDeviceBindTargetRelationTarget('MEASURE_POINT')).toBeUndefined();
  expect(isSupportedGisDeviceBindTargetType('MEASURE_POINT')).toBe(false);
});

it('formats newly supported relation resources for display', () => {
  expect(formatGisRelationLabel('pipeline', { pipelineCode: 'GW001', pipelineName: '雨水管网' })).toBe('雨水管网 / GW001');
  expect(formatGisRelationLabel('monitorDevice', { deviceCode: 'SB001', deviceName: '液位计' })).toBe('液位计 / SB001');
  expect(formatGisRelationLabel('outfall', { outfallCode: 'PK001', outfallName: '一号排口' })).toBe('一号排口 / PK001');
  expect(formatGisRelationLabel('emergencyPool', { poolCode: 'YJC001', poolName: '事故池' })).toBe('事故池 / YJC001');
  expect(formatGisRelationLabel('hydraulicFacility', { facilityCode: 'SL001', facilityName: '闸门' })).toBe('闸门 / SL001');
  expect(formatGisRelationLabel('pipelineNode', { nodeCode: 'JD001', nodeName: '检查井' })).toBe('检查井 / JD001');
});
```

- [ ] **Step 2: Run frontend helper tests and confirm failure**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts
```

Expected: FAIL because `getGisDeviceBindTargetRelationTarget` and the new relation targets do not exist.

- [ ] **Step 3: Create `relation-resources.ts`**

Implement:

```ts
import type { ID, PageResult } from '#/api/common';
import type { GisEnterpriseQuery } from '#/api/gis/enterprise/model';
import type { GisRiverQuery } from '#/api/gis/river/model';
import type { GisPipelineQuery } from '#/api/gis/pipeline/model';
import type { GisMonitorDeviceQuery } from '#/api/gis/monitor-device/model';
import type { GisOutfallQuery } from '#/api/gis/outfall/model';
import type { GisEmergencyPoolQuery } from '#/api/gis/emergency-pool/model';
import type { GisHydraulicFacilityQuery } from '#/api/gis/hydraulic-facility/model';
import type { GisPipelineNodeQuery } from '#/api/gis/pipeline-node/model';

import { enterpriseInfo, enterpriseList } from '#/api/gis/enterprise';
import { riverInfo, riverList } from '#/api/gis/river';
import { pipelineInfo, pipelineList } from '#/api/gis/pipeline';
import { monitorDeviceInfo, monitorDeviceList } from '#/api/gis/monitor-device';
import { outfallInfo, outfallList } from '#/api/gis/outfall';
import { emergencyPoolInfo, emergencyPoolList } from '#/api/gis/emergency-pool';
import { hydraulicFacilityInfo, hydraulicFacilityList } from '#/api/gis/hydraulic-facility';
import { pipelineNodeInfo, pipelineNodeList } from '#/api/gis/pipeline-node';

export type GisRelationTarget =
  | 'emergencyPool'
  | 'enterprise'
  | 'hydraulicFacility'
  | 'monitorDevice'
  | 'outfall'
  | 'pipeline'
  | 'pipelineNode'
  | 'river';

export interface GisRelationSearchModel {
  code?: string;
  name?: string;
  regionName?: string;
  status?: string;
}

export type GisRelationRow = Record<string, any>;

export interface GisRelationResource {
  codeField: string;
  codeLabel: string;
  detail: (id: ID) => Promise<GisRelationRow>;
  idField: string;
  list: (params: Record<string, any>) => Promise<PageResult<GisRelationRow>>;
  nameField: string;
  nameLabel: string;
  queryBuilder: (
    search: GisRelationSearchModel,
    page: { pageNum: number; pageSize: number },
  ) =>
    | GisEmergencyPoolQuery
    | GisEnterpriseQuery
    | GisHydraulicFacilityQuery
    | GisMonitorDeviceQuery
    | GisOutfallQuery
    | GisPipelineNodeQuery
    | GisPipelineQuery
    | GisRiverQuery;
  regionField: string;
  target: GisRelationTarget;
  title: string;
}

function cleanSearchText(value?: string) {
  const text = value?.trim();
  return text ? text : undefined;
}

function buildCommonQuery(search: GisRelationSearchModel, page: { pageNum: number; pageSize: number }) {
  return {
    pageNum: page.pageNum,
    pageSize: page.pageSize,
    regionName: cleanSearchText(search.regionName),
    status: search.status || undefined,
  };
}

const resources: Record<GisRelationTarget, GisRelationResource> = {
  enterprise: {
    codeField: 'enterpriseCode',
    codeLabel: '企业编号',
    detail: enterpriseInfo as (id: ID) => Promise<GisRelationRow>,
    idField: 'enterpriseId',
    list: enterpriseList as (params: Record<string, any>) => Promise<PageResult<GisRelationRow>>,
    nameField: 'enterpriseName',
    nameLabel: '企业名称',
    queryBuilder: (search, page) => ({
      ...buildCommonQuery(search, page),
      enterpriseCode: cleanSearchText(search.code),
      enterpriseName: cleanSearchText(search.name),
    }),
    regionField: 'regionName',
    target: 'enterprise',
    title: '选择企业',
  },
  river: {
    codeField: 'riverCode',
    codeLabel: '河道编号',
    detail: riverInfo as (id: ID) => Promise<GisRelationRow>,
    idField: 'riverId',
    list: riverList as (params: Record<string, any>) => Promise<PageResult<GisRelationRow>>,
    nameField: 'riverName',
    nameLabel: '河道名称',
    queryBuilder: (search, page) => ({
      ...buildCommonQuery(search, page),
      riverCode: cleanSearchText(search.code),
      riverName: cleanSearchText(search.name),
    }),
    regionField: 'regionName',
    target: 'river',
    title: '选择河道',
  },
  pipeline: {
    codeField: 'pipelineCode',
    codeLabel: '管网编号',
    detail: pipelineInfo as (id: ID) => Promise<GisRelationRow>,
    idField: 'pipelineId',
    list: pipelineList as (params: Record<string, any>) => Promise<PageResult<GisRelationRow>>,
    nameField: 'pipelineName',
    nameLabel: '管网名称',
    queryBuilder: (search, page) => ({
      ...buildCommonQuery(search, page),
      pipelineCode: cleanSearchText(search.code),
      pipelineName: cleanSearchText(search.name),
    }),
    regionField: 'regionName',
    target: 'pipeline',
    title: '选择管网',
  },
  monitorDevice: {
    codeField: 'deviceCode',
    codeLabel: '设备编号',
    detail: monitorDeviceInfo as (id: ID) => Promise<GisRelationRow>,
    idField: 'deviceId',
    list: monitorDeviceList as (params: Record<string, any>) => Promise<PageResult<GisRelationRow>>,
    nameField: 'deviceName',
    nameLabel: '设备名称',
    queryBuilder: (search, page) => ({
      pageNum: page.pageNum,
      pageSize: page.pageSize,
      deviceCode: cleanSearchText(search.code),
      deviceName: cleanSearchText(search.name),
      status: search.status || undefined,
    }),
    regionField: 'installLocation',
    target: 'monitorDevice',
    title: '选择监测设备',
  },
  outfall: {
    codeField: 'outfallCode',
    codeLabel: '排口编号',
    detail: outfallInfo as (id: ID) => Promise<GisRelationRow>,
    idField: 'outfallId',
    list: outfallList as (params: Record<string, any>) => Promise<PageResult<GisRelationRow>>,
    nameField: 'outfallName',
    nameLabel: '排口名称',
    queryBuilder: (search, page) => ({
      ...buildCommonQuery(search, page),
      outfallCode: cleanSearchText(search.code),
      outfallName: cleanSearchText(search.name),
    }),
    regionField: 'regionName',
    target: 'outfall',
    title: '选择排口',
  },
  emergencyPool: {
    codeField: 'poolCode',
    codeLabel: '应急池编号',
    detail: emergencyPoolInfo as (id: ID) => Promise<GisRelationRow>,
    idField: 'poolId',
    list: emergencyPoolList as (params: Record<string, any>) => Promise<PageResult<GisRelationRow>>,
    nameField: 'poolName',
    nameLabel: '应急池名称',
    queryBuilder: (search, page) => ({
      ...buildCommonQuery(search, page),
      poolCode: cleanSearchText(search.code),
      poolName: cleanSearchText(search.name),
    }),
    regionField: 'regionName',
    target: 'emergencyPool',
    title: '选择应急池',
  },
  hydraulicFacility: {
    codeField: 'facilityCode',
    codeLabel: '设施编号',
    detail: hydraulicFacilityInfo as (id: ID) => Promise<GisRelationRow>,
    idField: 'facilityId',
    list: hydraulicFacilityList as (params: Record<string, any>) => Promise<PageResult<GisRelationRow>>,
    nameField: 'facilityName',
    nameLabel: '设施名称',
    queryBuilder: (search, page) => ({
      ...buildCommonQuery(search, page),
      facilityCode: cleanSearchText(search.code),
      facilityName: cleanSearchText(search.name),
    }),
    regionField: 'regionName',
    target: 'hydraulicFacility',
    title: '选择水利设施',
  },
  pipelineNode: {
    codeField: 'nodeCode',
    codeLabel: '节点编号',
    detail: pipelineNodeInfo as (id: ID) => Promise<GisRelationRow>,
    idField: 'nodeId',
    list: pipelineNodeList as (params: Record<string, any>) => Promise<PageResult<GisRelationRow>>,
    nameField: 'nodeName',
    nameLabel: '节点名称',
    queryBuilder: (search, page) => ({
      ...buildCommonQuery(search, page),
      nodeCode: cleanSearchText(search.code),
      nodeName: cleanSearchText(search.name),
    }),
    regionField: 'regionName',
    target: 'pipelineNode',
    title: '选择排水节点',
  },
};

export function getGisRelationResource(target: GisRelationTarget) {
  return resources[target];
}

const deviceBindTargetMap: Partial<Record<string, GisRelationTarget>> = {
  EMERGENCY_POOL: 'emergencyPool',
  ENTERPRISE: 'enterprise',
  HYDRAULIC_FACILITY: 'hydraulicFacility',
  OUTFALL: 'outfall',
  PIPELINE: 'pipeline',
  PIPELINE_NODE: 'pipelineNode',
  RIVER: 'river',
};

export function getGisDeviceBindTargetRelationTarget(targetType?: string) {
  return targetType ? deviceBindTargetMap[targetType] : undefined;
}

export function isSupportedGisDeviceBindTargetType(targetType?: string) {
  return getGisDeviceBindTargetRelationTarget(targetType) !== undefined;
}
```

- [ ] **Step 4: Update `relation-selector.ts` imports**

Remove enterprise/river API imports from `relation-selector.ts`, import types and `getGisRelationResource` from `relation-resources.ts`, then re-export the resource functions:

```ts
import type { ID } from '#/api/common';
import type {
  GisRelationRow,
  GisRelationSearchModel,
  GisRelationTarget,
} from './relation-resources';

export type {
  GisRelationResource,
  GisRelationRow,
  GisRelationSearchModel,
  GisRelationTarget,
} from './relation-resources';
export {
  getGisDeviceBindTargetRelationTarget,
  getGisRelationResource,
  isSupportedGisDeviceBindTargetType,
} from './relation-resources';
```

Keep the existing pure helper functions unchanged except that `getGisRelationResource(target)` now comes from the resource module.

- [ ] **Step 5: Run frontend helper tests**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts
```

Expected: PASS.

---

### Task 2: 前端动态目标选择器和组件注册

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/device-bind-target-selector.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/device-bind-target-selector.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/adapter/component/index.ts`

**Interfaces:**
- Consumes: `getGisDeviceBindTargetRelationTarget(targetType)`, `GisRelationSelector`.
- Produces: Vben form component `GisDeviceBindTargetSelector`.

- [ ] **Step 1: Write dynamic selector source tests**

Create `device-bind-target-selector.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { resolve } from 'node:path';
import { readFileSync } from 'node:fs';

describe('GIS device bind target selector component', () => {
  it('uses relation selector as the dynamic inner component', () => {
    const source = readFileSync(
      resolve(
        process.cwd(),
        'apps/web-antd/src/views/gisControl/_shared/device-bind-target-selector.vue',
      ),
      'utf8',
    );

    expect(source).toContain('GisRelationSelector');
    expect(source).toContain('getGisDeviceBindTargetRelationTarget');
    expect(source).toContain('当前目标类型暂不支持弹窗选择');
    expect(source).toContain('请先选择目标类型');
  });

  it('clears selected target when target type changes', () => {
    const source = readFileSync(
      resolve(
        process.cwd(),
        'apps/web-antd/src/views/gisControl/_shared/device-bind-target-selector.vue',
      ),
      'utf8',
    );

    expect(source).toContain(\"emit('update:value', props.multiple ? [] : undefined)\");
    expect(source).toContain(\"emit('update:selectedRows', props.multiple ? [] : undefined)\");
  });
});
```

- [ ] **Step 2: Run dynamic selector test and confirm failure**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/device-bind-target-selector.test.ts
```

Expected: FAIL because `device-bind-target-selector.vue` does not exist.

- [ ] **Step 3: Implement `device-bind-target-selector.vue`**

Create:

```vue
<script setup lang="ts">
import type { ID } from '#/api/common';
import type {
  GisRelationChangePayload,
  GisRelationSelectedRows,
} from './relation-selector';

import { computed, watch } from 'vue';

import GisRelationSelector from './relation-selector.vue';
import {
  getGisDeviceBindTargetRelationTarget,
  isSupportedGisDeviceBindTargetType,
} from './relation-selector';

defineOptions({ name: 'GisDeviceBindTargetSelector' });

const props = withDefaults(
  defineProps<{
    disabled?: boolean;
    multiple?: boolean;
    selectedRows?: GisRelationSelectedRows;
    targetType?: string;
    value?: ID | ID[] | null;
  }>(),
  {
    disabled: false,
    multiple: false,
    selectedRows: undefined,
    targetType: undefined,
    value: undefined,
  },
);

const emit = defineEmits<{
  change: [value: GisRelationChangePayload];
  'update:selectedRows': [value: GisRelationChangePayload];
  'update:value': [value: ID | ID[] | undefined];
}>();

const relationTarget = computed(() =>
  getGisDeviceBindTargetRelationTarget(props.targetType),
);
const supported = computed(() =>
  isSupportedGisDeviceBindTargetType(props.targetType),
);
const placeholder = computed(() => {
  if (!props.targetType) {
    return '请先选择目标类型';
  }
  if (!supported.value) {
    return '当前目标类型暂不支持弹窗选择';
  }
  return '请选择绑定对象';
});

watch(
  () => props.targetType,
  (_value, oldValue) => {
    if (oldValue !== undefined) {
      emit('update:value', props.multiple ? [] : undefined);
      emit('update:selectedRows', props.multiple ? [] : undefined);
      emit('change', props.multiple ? [] : undefined);
    }
  },
);
</script>

<template>
  <GisRelationSelector
    v-if="relationTarget"
    :disabled="disabled"
    :multiple="multiple"
    :placeholder="placeholder"
    :selected-rows="selectedRows"
    :target="relationTarget"
    :value="value"
    @change="emit('change', $event)"
    @update:selected-rows="emit('update:selectedRows', $event)"
    @update:value="emit('update:value', $event)"
  />
  <GisRelationSelector
    v-else
    disabled
    :multiple="multiple"
    :placeholder="placeholder"
    target="enterprise"
    :value="multiple ? [] : undefined"
  />
</template>
```

- [ ] **Step 4: Register component adapter**

In `src/adapter/component/index.ts`:

```ts
import type { GisDeviceBindTargetSelectorProps } from '#/views/gisControl/_shared/device-bind-target-selector';
```

If Vue SFC props type cannot be imported from the SFC, define the prop interface in `relation-selector.ts` instead:

```ts
export interface GisDeviceBindTargetSelectorProps {
  disabled?: boolean;
  multiple?: boolean;
  selectedRows?: GisRelationSelectedRows;
  targetType?: string;
  value?: GisRelationValue;
}
```

Then add:

```ts
const GisDeviceBindTargetSelector = defineAsyncComponent(
  () => import('#/views/gisControl/_shared/device-bind-target-selector.vue'),
);
```

Add `'GisDeviceBindTargetSelector'` to `StrictComponentType`, add `GisDeviceBindTargetSelector: GisDeviceBindTargetSelectorProps;` to `ComponentPropsMapDef`, and add `GisDeviceBindTargetSelector,` to the `components` object.

- [ ] **Step 5: Run dynamic selector and helper tests**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/device-bind-target-selector.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts
```

Expected: PASS.

---

### Task 3: 前端页面 schema 接入多资源选择器

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/data.tsx`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/device-bind/data.tsx`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/pipeline-node/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/device-bind/model.d.ts`

**Interfaces:**
- Consumes: `GisRelationSelector`, `GisDeviceBindTargetSelector`.
- Produces: query schemas with `pipelineIds`, `deviceIds`, `targetIds`; modal schemas with single-value selectors.

- [ ] **Step 1: Extend schema tests**

Add imports:

```ts
import {
  modalSchema as deviceBindModalSchema,
  querySchema as deviceBindQuerySchema,
} from '../../device-bind/data';
import {
  modalSchema as pipelineNodeModalSchema,
  querySchema as pipelineNodeQuerySchema,
} from '../../pipeline-node/data';
```

Add tests:

```ts
it('uses pipeline selector for pipeline node query and modal forms', () => {
  expect(getRelationField(pipelineNodeQuerySchema, 'pipelineIds')?.component).toBe('GisRelationSelector');
  expect(getRelationField(pipelineNodeQuerySchema, 'pipelineIds')?.componentProps).toMatchObject({
    multiple: true,
    target: 'pipeline',
  });
  expect(getRelationField(pipelineNodeModalSchema, 'pipelineId')?.component).toBe('GisRelationSelector');
  expect(getRelationField(pipelineNodeModalSchema, 'pipelineId')?.componentProps).toMatchObject({
    target: 'pipeline',
  });
});

it('uses device and dynamic target selectors for device bind forms', () => {
  expect(getRelationField(deviceBindQuerySchema, 'deviceIds')?.component).toBe('GisRelationSelector');
  expect(getRelationField(deviceBindQuerySchema, 'deviceIds')?.componentProps).toMatchObject({
    multiple: true,
    target: 'monitorDevice',
  });
  expect(getRelationField(deviceBindQuerySchema, 'targetIds')?.component).toBe('GisDeviceBindTargetSelector');
  expect(getRelationField(deviceBindQuerySchema, 'targetIds')?.componentProps).toMatchObject({
    multiple: true,
  });
  expect(getRelationField(deviceBindModalSchema, 'deviceId')?.component).toBe('GisRelationSelector');
  expect(getRelationField(deviceBindModalSchema, 'deviceId')?.componentProps).toMatchObject({
    target: 'monitorDevice',
  });
  expect(getRelationField(deviceBindModalSchema, 'targetId')?.component).toBe('GisDeviceBindTargetSelector');
});
```

Update `getRelationField` type union to include:

```ts
'deviceId' | 'deviceIds' | 'pipelineId' | 'pipelineIds' | 'targetId' | 'targetIds'
```

- [ ] **Step 2: Run schema tests and confirm failure**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

Expected: FAIL because the schemas still use `InputNumber` and single-value query fields.

- [ ] **Step 3: Update frontend query types**

In `pipeline-node/model.d.ts`, change query interface to:

```ts
export interface GisPipelineNodeQuery
  extends PageQuery,
    Partial<GisPipelineNodeVO> {
  pipelineIds?: Array<number | string>;
}
```

In `device-bind/model.d.ts`, change query interface to:

```ts
export interface GisDeviceBindQuery
  extends PageQuery,
    Partial<GisDeviceBindVO> {
  deviceIds?: Array<number | string>;
  targetIds?: Array<number | string>;
}
```

- [ ] **Step 4: Update `pipeline-node/data.tsx`**

Replace query `pipelineId`:

```ts
{
  component: 'GisRelationSelector',
  componentProps: { multiple: true, target: 'pipeline' },
  fieldName: 'pipelineIds',
  label: '所属管网',
},
```

Replace modal `pipelineId`:

```ts
{
  component: 'GisRelationSelector',
  componentProps: { target: 'pipeline' },
  fieldName: 'pipelineId',
  label: '所属管网',
},
```

- [ ] **Step 5: Update `device-bind/data.tsx`**

Replace query `deviceId`:

```ts
{
  component: 'GisRelationSelector',
  componentProps: { multiple: true, target: 'monitorDevice' },
  fieldName: 'deviceIds',
  label: '设备',
},
```

Keep `targetType` select before `targetIds`, and replace query `targetId`:

```ts
{
  component: 'GisDeviceBindTargetSelector',
  componentProps: (formModel: Record<string, any>) => ({
    multiple: true,
    targetType: formModel.targetType,
  }),
  dependencies: {
    triggerFields: ['targetType'],
  },
  fieldName: 'targetIds',
  label: '绑定对象',
},
```

Replace modal `deviceId`:

```ts
{
  component: 'GisRelationSelector',
  componentProps: { target: 'monitorDevice' },
  fieldName: 'deviceId',
  label: '设备',
  rules: 'required',
},
```

Replace modal `targetId`:

```ts
{
  component: 'GisDeviceBindTargetSelector',
  componentProps: (formModel: Record<string, any>) => ({
    targetType: formModel.targetType,
  }),
  dependencies: {
    triggerFields: ['targetType'],
  },
  fieldName: 'targetId',
  label: '绑定对象',
  rules: 'required',
},
```

- [ ] **Step 6: Run schema and helper tests**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/device-bind-target-selector.test.ts
```

Expected: PASS.

---

### Task 4: 后端查询多选支持

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisPipelineNodeBo.java`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceBindBo.java`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceBindServiceImpl.java`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceBindServiceImplTest.java`

**Interfaces:**
- Produces: `GisPipelineNodeBo.pipelineIds`, `GisDeviceBindBo.deviceIds`, `GisDeviceBindBo.targetIds`.
- Consumes: MyBatis-Plus `LambdaQueryWrapper.in(...)`.

- [ ] **Step 1: Add backend tests**

In `GisPipelineNodeServiceImplTest`, add:

```java
@Test
void queryListSupportsPipelineIdsWhenSinglePipelineIdIsEmpty() {
    GisPipelineNodeBo bo = new GisPipelineNodeBo();
    bo.setPipelineIds(List.of(3L, 4L));

    service.queryList(bo);

    verify(pipelineNodeMapper).selectVoList(any());
}
```

Also add `import java.util.List;`.

In `GisDeviceBindServiceImplTest`, add:

```java
@Test
void queryListSupportsDeviceIdsAndTargetIdsWhenSingleIdsAreEmpty() {
    GisDeviceBindBo bo = new GisDeviceBindBo();
    bo.setDeviceIds(List.of(21L, 22L));
    bo.setTargetType("OUTFALL");
    bo.setTargetIds(List.of(11L, 12L));

    service.queryList(bo);

    verify(deviceBindMapper).selectVoList(any());
}
```

These tests are primarily compile guards for the new BO fields and query path.

- [ ] **Step 2: Run target backend tests and confirm failure**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineNodeServiceImplTest,GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `setPipelineIds`, `setDeviceIds`, and `setTargetIds` do not exist.

- [ ] **Step 3: Add BO fields**

In `GisPipelineNodeBo.java`, add `import java.util.List;` and after `pipelineId`:

```java
/**
 * 所属管网ID列表。
 */
private List<Long> pipelineIds;
```

In `GisDeviceBindBo.java`, add `import java.util.List;` and after `deviceId`:

```java
/**
 * 设备ID列表。
 */
private List<Long> deviceIds;
```

After `targetId`:

```java
/**
 * 绑定对象ID列表。
 */
private List<Long> targetIds;
```

- [ ] **Step 4: Update query wrappers**

In `GisPipelineNodeServiceImpl.buildQueryWrapper`, replace:

```java
.eq(bo.getPipelineId() != null, GisPipelineNode::getPipelineId, bo.getPipelineId())
```

with:

```java
.eq(bo.getPipelineId() != null, GisPipelineNode::getPipelineId, bo.getPipelineId())
.in(bo.getPipelineId() == null && bo.getPipelineIds() != null && !bo.getPipelineIds().isEmpty(),
    GisPipelineNode::getPipelineId, bo.getPipelineIds())
```

In `GisDeviceBindServiceImpl.buildQueryWrapper`, replace:

```java
.eq(bo.getDeviceId() != null, GisDeviceBind::getDeviceId, bo.getDeviceId())
.eq(StringUtils.isNotBlank(bo.getTargetType()), GisDeviceBind::getTargetType, bo.getTargetType())
.eq(bo.getTargetId() != null, GisDeviceBind::getTargetId, bo.getTargetId())
```

with:

```java
.eq(bo.getDeviceId() != null, GisDeviceBind::getDeviceId, bo.getDeviceId())
.in(bo.getDeviceId() == null && bo.getDeviceIds() != null && !bo.getDeviceIds().isEmpty(),
    GisDeviceBind::getDeviceId, bo.getDeviceIds())
.eq(StringUtils.isNotBlank(bo.getTargetType()), GisDeviceBind::getTargetType, bo.getTargetType())
.eq(bo.getTargetId() != null, GisDeviceBind::getTargetId, bo.getTargetId())
.in(bo.getTargetId() == null && bo.getTargetIds() != null && !bo.getTargetIds().isEmpty(),
    GisDeviceBind::getTargetId, bo.getTargetIds())
```

- [ ] **Step 5: Run target backend tests**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineNodeServiceImplTest,GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS for these target tests, unless existing project-wide test compilation baselines block execution. If blocked, run compile in Step 6 and record the blocker.

- [ ] **Step 6: Run GIS module compile**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: BUILD SUCCESS.

---

### Task 5: 前端最终验证和类型核对

**Files:**
- No new files.
- Validate all files changed by Tasks 1-3.

**Interfaces:**
- Consumes: completed frontend implementation.
- Produces: verification evidence.

- [ ] **Step 1: Run GIS shared tests**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__
```

Expected: PASS.

- [ ] **Step 2: Run frontend diff check**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git diff --check
```

Expected: no output.

- [ ] **Step 3: Run filtered typecheck**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/gisControl|src/api/gis|src/adapter/component"
```

Expected: no output. If the command exits 1 because `rg` finds no matches, treat that as success; any matched GIS/adapter error must be fixed.

---

### Task 6: 文档、复盘和收尾

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase1/README.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: verification output from Tasks 4-5.
- Produces: updated design change status, phase ledger, skill memory and pitfalls.

- [ ] **Step 1: Update design change log**

In `GIS-DESIGN-CHANGES.md`, change `GIS-CHANGE-0016` status from `🔄 处理中` to `✅ 已处理`, and update result text to include implemented selectors and backend array queries.

- [ ] **Step 2: Update phase ledger**

In `gis-phase1/README.md`, set:

- `关联查询 | 关联对象查询多选扩展` to `✅ 已完成`.
- `共享能力 | GIS 关联选择器资源化扩展` to `✅ 已完成`.
- Add a verification row dated `2026-06-18` with the exact commands and results from Tasks 4-5.

- [ ] **Step 3: Update GIS skill progress**

In `.codex/skills/gis/SKILL.md`, append to “当前进度”:

```md
- 2026-06-18：GIS 关联选择器完成资源配置拆分，企业、河道、管网、设备、排口、应急池、水利设施、排水节点统一复用通用弹窗选择内核；排水节点和设备绑定查询区支持关联对象多选，设备绑定目标对象通过动态组件随 `targetType` 切换。
```

Append any new known issue discovered during verification to “已知问题”。If no new issue appears, do not invent one.

- [ ] **Step 4: Append pitfalls retrospective**

In `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`, append:

```md
## 关联选择器资源化扩展与设备绑定动态目标选择

**现象**：企业/河道选择器继续扩展会把每类资源的 API、字段、检索条件和展示列都堆到通用组件中；设备绑定 `targetId` 还需要随 `targetType` 切换目标资源。

**根因**：原实现只面向企业和河道，资源差异与弹窗交互混在同一个模块里；设备绑定目标类型是业务枚举，不适合在页面 schema 中散落复杂条件。

**解决方案**：拆出 `relation-resources.ts` 管理资源配置，通用选择器只消费抽象资源；新增 `GisDeviceBindTargetSelector` 根据 `targetType` 动态映射资源，不支持的 `MEASURE_POINT` 保持禁用提示；后端为查询区数组字段补齐 `IN` 查询。

**相关文件**：`relation-resources.ts`、`relation-selector.vue`、`device-bind-target-selector.vue`、`device-bind/data.tsx`、`pipeline-node/data.tsx`、`GisPipelineNodeBo.java`、`GisDeviceBindBo.java`、`GisPipelineNodeServiceImpl.java`、`GisDeviceBindServiceImpl.java`
```

- [ ] **Step 5: Run final diff checks in both repos**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
git diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
```

Expected: no output.

- [ ] **Step 6: Summarize final status**

Prepare final response with:

- Implemented files grouped by backend/frontend/docs.
- Verification commands and results.
- Known blockers, if any.

---

## Self-Review

- Spec coverage: resource config split is covered by Task 1; dynamic device bind target selector by Task 2; page schema integration by Task 3; backend array query fields by Task 4; verification by Task 5; docs and retrospective by Task 6.
- Placeholder scan: no red-flag placeholder text remains.
- Type consistency: `GisRelationTarget`, `GisRelationResource`, `GisRelationRow`, `GisRelationSearchModel`, `GisDeviceBindTargetSelectorProps`, `pipelineIds`, `deviceIds`, and `targetIds` are defined before later tasks consume them.
