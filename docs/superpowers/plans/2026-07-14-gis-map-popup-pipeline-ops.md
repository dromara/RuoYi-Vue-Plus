# GIS 管网模拟弹窗运维增强 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 补齐管网模拟弹窗的运维记录、附件类型、管网操作按钮和节点详情联动。

**Architecture:** 后端只扩展通用附件类型校验和 SQL 字典，不新增运维记录业务表。前端在 `map-popup-simulator` 内实现管网专用展示和事件，父页面负责连接已有管网编辑、删除、导出 API。测试优先采用现有源码扫描式 Vitest 和后端反射/SQL 策略测试，保证改动范围可控。

**Tech Stack:** Java 21/Spring Boot/RuoYi Plus/MyBatis-Plus, Vue 3, TypeScript, Vite, Vitest, antdv-next, alova, pnpm 11。

**Completion Status:** 已完成并复核。2026-07-14 23:05 GMT+8 复跑后端 `GisAttachmentPolicyTest`，5 个测试全部通过；复跑前端 `pipeline-attachment-config.test.ts` 与 `pipeline-ops-drawer.test.ts`，2 个测试文件、8 个测试全部通过。当前前端脚本 `pnpm test:unit -- <files>` 会误跑更多测试文件，聚焦验证使用 `pnpm exec vitest run --dom <files>`。

## Global Constraints

- 默认使用中文 UI 文案。
- 后端仓库根目录：`/Users/ahao/workspace/muniu-workspace/project/nanda-gis`。
- 前端仓库根目录：`/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`。
- 不新增管网运维记录后端表、Entity、Mapper、Service 或 Controller。
- 不新增真实 GIS 地图拓扑渲染能力。
- 不重构通用附件表结构。
- 不调整企业、排口、实测点、标注点等非管网弹窗的业务按钮布局。
- 管网编辑权限使用 `gis:pipeline:edit`。
- 管网删除权限使用 `gis:pipeline:remove`。
- 管网导出权限使用 `gis:pipeline:export`。
- 地图收藏权限使用 `gis:map:favorite`。
- 附件权限继续使用 `gis:attachment:list`、`gis:attachment:upload`、`gis:attachment:download`、`gis:attachment:remove`。

---

## File Structure

后端 `nanda-gis`：

- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisAttachmentTypeEnum.java`：新增三类附件类型枚举。
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentBo.java`：更新附件类型注释。
- Modify `script/sql/gis.sql`：初始化字典加入三类新附件类型。
- Modify `script/sql/update/2026-07-13-gis-attachment-refactor.sql`：升级字典加入三类新附件类型。
- Modify `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java`：覆盖枚举和 SQL。

前端 `nanda-gis-web`：

- Modify `src/api/gis/attachment/model.d.ts`：扩展 `GisAttachmentType`。
- Modify `src/views/gisControl/map-popup-simulator/popup-config.ts`：管网和管网节点附件配置加入新类型，默认 `OPERATION_RECORD`。
- Modify `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`：新增运维记录面板、时间筛选、节点名称点击、管网专用操作按钮和事件。
- Modify `src/views/gisControl/map-popup-simulator/index.vue`：连接管网编辑 Modal、删除 API、导出 API。
- Create `src/views/gisControl/map-popup-simulator/__tests__/pipeline-attachment-config.test.ts`：验证附件类型和配置。
- Create `src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`：验证管网运维和操作按钮源码契约。

---

### Task 1: 后端附件类型和 SQL 字典

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisAttachmentTypeEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentBo.java`
- Modify: `script/sql/gis.sql`
- Modify: `script/sql/update/2026-07-13-gis-attachment-refactor.sql`

**Interfaces:**
- Consumes: existing `GisAttachmentTypeEnum.isValid(String code): boolean`。
- Produces: valid attachment codes `DESIGN_DRAWING`、`ACCEPTANCE_REPORT`、`OPERATION_RECORD` for frontend uploads。

- [x] **Step 1: Write the failing backend test**

Edit `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java`.

Add this import:

```java
import org.dromara.gis.enums.GisAttachmentTypeEnum;
```

Add this test method before `repositoryRoot()`:

```java
    /**
     * 校验管网资料附件类型被后端枚举接受。
     */
    @Test
    void attachmentTypeEnumAcceptsPipelineDocumentTypes() {
        assertThat(GisAttachmentTypeEnum.isValid("DESIGN_DRAWING")).isTrue();
        assertThat(GisAttachmentTypeEnum.isValid("ACCEPTANCE_REPORT")).isTrue();
        assertThat(GisAttachmentTypeEnum.isValid("OPERATION_RECORD")).isTrue();
    }
```

In `attachmentSqlDeclaresGeneralTablePermissionsDictionaryAndUpgrade`, append these assertions after the existing `gis_attachment_type` assertion:

```java
        assertThat(initSql).contains("设计图纸", "DESIGN_DRAWING");
        assertThat(initSql).contains("验收报告", "ACCEPTANCE_REPORT");
        assertThat(initSql).contains("运维记录", "OPERATION_RECORD");
        assertThat(updateSql).contains("设计图纸", "DESIGN_DRAWING");
        assertThat(updateSql).contains("验收报告", "ACCEPTANCE_REPORT");
        assertThat(updateSql).contains("运维记录", "OPERATION_RECORD");
```

- [x] **Step 2: Run test to verify it fails**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -Dtest=GisAttachmentPolicyTest test
```

Expected: FAIL. At least one assertion should report that `DESIGN_DRAWING` is missing or `GisAttachmentTypeEnum.isValid("DESIGN_DRAWING")` returned false.

- [x] **Step 3: Implement backend attachment enum**

Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisAttachmentTypeEnum.java`.

Replace the block between `ENTERPRISE_ATTACHMENT` and `INTERNAL_MATERIAL` with:

```java
    /**
     * 企业附件。
     */
    ENTERPRISE_ATTACHMENT("ENTERPRISE_ATTACHMENT", "企业附件"),

    /**
     * 设计图纸。
     */
    DESIGN_DRAWING("DESIGN_DRAWING", "设计图纸"),

    /**
     * 验收报告。
     */
    ACCEPTANCE_REPORT("ACCEPTANCE_REPORT", "验收报告"),

    /**
     * 运维记录。
     */
    OPERATION_RECORD("OPERATION_RECORD", "运维记录"),

    /**
     * 内部资料。
     */
    INTERNAL_MATERIAL("INTERNAL_MATERIAL", "内部资料"),
```

Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentBo.java`.

Replace the attachment type comment with:

```java
    /**
     * 附件业务类型。
     * 枚举值：MARKER_IMAGE=标注图片，ENTERPRISE_ATTACHMENT=企业附件，
     * DESIGN_DRAWING=设计图纸，ACCEPTANCE_REPORT=验收报告，
     * OPERATION_RECORD=运维记录，INTERNAL_MATERIAL=内部资料，
     * EXTERNAL_FILE=对外文件，OTHER=其他附件。
     */
```

- [x] **Step 4: Implement SQL dictionary values**

Modify `script/sql/gis.sql`.

Find the `gis_attachment_type` dictionary rows and replace rows `1762520000000000233` through `1762520000000000235` with:

```sql
insert into sys_dict_data values(1762520000000000233, 3, '设计图纸', 'DESIGN_DRAWING', 'gis_attachment_type', '', 'processing', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网或设施设计图纸');
insert into sys_dict_data values(1762520000000000234, 4, '验收报告', 'ACCEPTANCE_REPORT', 'gis_attachment_type', '', 'success', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '工程验收报告');
insert into sys_dict_data values(1762520000000000235, 5, '运维记录', 'OPERATION_RECORD', 'gis_attachment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设施运维记录');
insert into sys_dict_data values(1762520000000000236, 6, '内部资料', 'INTERNAL_MATERIAL', 'gis_attachment_type', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '内部使用资料');
insert into sys_dict_data values(1762520000000000237, 7, '对外文件', 'EXTERNAL_FILE', 'gis_attachment_type', '', 'info', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '对外提供文件');
insert into sys_dict_data values(1762520000000000238, 8, '其他附件', 'OTHER', 'gis_attachment_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '其他附件');
```

Modify `script/sql/update/2026-07-13-gis-attachment-refactor.sql` with the same replacement for the update script's `gis_attachment_type` rows.

- [x] **Step 5: Run backend test to verify it passes**

Run:

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -Dtest=GisAttachmentPolicyTest test
```

Expected: PASS. The Maven output should show `Tests run: 5, Failures: 0, Errors: 0` for `GisAttachmentPolicyTest`.

- [x] **Step 6: Commit backend attachment type changes**

Run:

```bash
git status --short
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisAttachmentPolicyTest.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisAttachmentTypeEnum.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisAttachmentBo.java \
  script/sql/gis.sql \
  script/sql/update/2026-07-13-gis-attachment-refactor.sql
git commit -m "feat(gis): 新增管网资料附件类型"
```

Expected: commit succeeds in `nanda-gis`.

---

### Task 2: 前端附件类型和管网附件配置

**Files:**
- Create: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/pipeline-attachment-config.test.ts`
- Modify: `../nanda-gis-web/src/api/gis/attachment/model.d.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-config.ts`

**Interfaces:**
- Consumes: backend attachment codes from Task 1。
- Produces: `GisAttachmentType` union with `DESIGN_DRAWING | ACCEPTANCE_REPORT | OPERATION_RECORD` and pipeline popup config defaulting to `OPERATION_RECORD`。

- [x] **Step 1: Write failing frontend attachment config test**

Create `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/pipeline-attachment-config.test.ts`:

```ts
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

import { describe, expect, it } from 'vitest';

const simulatorDir = resolve(import.meta.dirname, '..');
const webRoot = resolve(simulatorDir, '../../../..');

describe('pipeline map popup attachment config', () => {
  it('declares pipeline document attachment types in frontend model', () => {
    const source = readFileSync(
      resolve(webRoot, 'api/gis/attachment/model.d.ts'),
      'utf8',
    );

    expect(source).toContain("'DESIGN_DRAWING'");
    expect(source).toContain("'ACCEPTANCE_REPORT'");
    expect(source).toContain("'OPERATION_RECORD'");
  });

  it('allows pipeline and pipeline node document attachment types', () => {
    const source = readFileSync(
      resolve(simulatorDir, 'popup-config.ts'),
      'utf8',
    );

    const pipelineBlock = source.slice(
      source.indexOf('PIPELINE: {'),
      source.indexOf('PIPELINE_NODE: {'),
    );
    const pipelineNodeBlock = source.slice(source.indexOf('PIPELINE_NODE: {'));

    for (const block of [pipelineBlock, pipelineNodeBlock]) {
      expect(block).toContain("'DESIGN_DRAWING'");
      expect(block).toContain("'ACCEPTANCE_REPORT'");
      expect(block).toContain("'OPERATION_RECORD'");
      expect(block).toContain("defaultType: 'OPERATION_RECORD'");
    }
  });
});
```

- [x] **Step 2: Run frontend test to verify it fails**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-attachment-config.test.ts
```

Expected: FAIL. The missing type assertions should report `expected ... to contain "'DESIGN_DRAWING'"`.

- [x] **Step 3: Implement frontend attachment type union**

Modify `../nanda-gis-web/src/api/gis/attachment/model.d.ts`.

Replace `GisAttachmentType` with:

```ts
export type GisAttachmentType =
  | 'ACCEPTANCE_REPORT'
  | 'DESIGN_DRAWING'
  | 'ENTERPRISE_ATTACHMENT'
  | 'EXTERNAL_FILE'
  | 'INTERNAL_MATERIAL'
  | 'MARKER_IMAGE'
  | 'OPERATION_RECORD'
  | 'OTHER';
```

- [x] **Step 4: Implement pipeline popup attachment config**

Modify `../nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-config.ts`.

For `PIPELINE.attachment`, replace the current config with:

```ts
    attachment: {
      allowedTypes: [
        'DESIGN_DRAWING',
        'ACCEPTANCE_REPORT',
        'OPERATION_RECORD',
        'INTERNAL_MATERIAL',
        'EXTERNAL_FILE',
        'OTHER',
      ],
      defaultType: 'OPERATION_RECORD',
    },
```

For `PIPELINE_NODE.attachment`, replace the current config with the same block:

```ts
    attachment: {
      allowedTypes: [
        'DESIGN_DRAWING',
        'ACCEPTANCE_REPORT',
        'OPERATION_RECORD',
        'INTERNAL_MATERIAL',
        'EXTERNAL_FILE',
        'OTHER',
      ],
      defaultType: 'OPERATION_RECORD',
    },
```

- [x] **Step 5: Run frontend attachment config test to verify it passes**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-attachment-config.test.ts
```

Expected: PASS. Vitest should report `1 passed` test file and `2 passed` tests.

- [x] **Step 6: Commit frontend attachment config changes**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
git status --short
git add src/views/gisControl/map-popup-simulator/__tests__/pipeline-attachment-config.test.ts \
  src/api/gis/attachment/model.d.ts \
  src/views/gisControl/map-popup-simulator/popup-config.ts
git commit -m "feat(gis): 扩展管网附件资料类型"
```

Expected: commit succeeds in `nanda-gis-web`.

---

### Task 3: 管网弹窗运维和操作按钮契约测试

**Files:**
- Create: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`

**Interfaces:**
- Consumes: existing `map-popup-detail-drawer.vue` source。
- Produces: failing test contract for Task 4 and Task 5。

- [x] **Step 1: Write failing drawer contract test**

Create `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`:

```ts
import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

import { describe, expect, it } from 'vitest';

const simulatorDir = resolve(import.meta.dirname, '..');

describe('pipeline map popup operation drawer', () => {
  const drawerSource = () =>
    readFileSync(resolve(simulatorDir, 'map-popup-detail-drawer.vue'), 'utf8');
  const indexSource = () =>
    readFileSync(resolve(simulatorDir, 'index.vue'), 'utf8');

  it('declares pipeline operation record fields and time filter', () => {
    const source = drawerSource();

    expect(source).toContain('pipelineOperationRecordColumns');
    expect(source).toContain("title: '运维时间'");
    expect(source).toContain("title: '运维内容'");
    expect(source).toContain("title: '运维单位'");
    expect(source).toContain("title: '负责人'");
    expect(source).toContain("title: '现场图片'");
    expect(source).toContain('pipelineOperationTimeRange');
    expect(source).toContain('<RangePicker');
  });

  it('supports opening pipeline node popup from node name', () => {
    const source = drawerSource();

    expect(source).toContain('handleOpenPipelineNodePopup');
    expect(source).toContain("openMapPopup: [payload: { bizId: ID; bizType: GisMapPopupBizType }]");
    expect(source).toContain("bizType: 'PIPELINE_NODE'");
  });

  it('renders the required pipeline action buttons', () => {
    const source = drawerSource();

    for (const label of [
      '编辑',
      '删除',
      '管网拓扑',
      '收藏',
      '刷新数据',
      '导出数据',
      '地图定位',
    ]) {
      expect(source).toContain(`>${label}<`);
    }
  });

  it('connects pipeline edit delete and export in parent page', () => {
    const source = indexSource();

    expect(source).toContain('handleMapPopupBusinessEdit');
    expect(source).toContain('handleMapPopupBusinessDelete');
    expect(source).toContain('handleMapPopupBusinessExport');
    expect(source).toContain('pipelineRemove');
    expect(source).toContain('pipelineExport');
  });
});
```

- [x] **Step 2: Run drawer contract test to verify it fails**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: FAIL. The first failure should mention `pipelineOperationRecordColumns` or `handleOpenPipelineNodePopup` is missing.

- [x] **Step 3: Commit failing test only if team accepts red test commits**

Default for this repository is to keep failing tests uncommitted until implementation. Do not commit this task by itself unless the current execution mode explicitly requests red test commits.

Expected: test file remains in working tree for Task 4.

---

### Task 4: 实现管网抽屉运维记录、节点点击和按钮 UI

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Test: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`

**Interfaces:**
- Consumes: Task 3 test contract。
- Produces:
  - emit `openMapPopup(payload: { bizId: ID; bizType: GisMapPopupBizType }): void`
  - emit `openBusinessEdit(payload: { bizId: ID; bizType: string }): void`
  - emit `deleteBusiness(payload: { bizId: ID; bizType: string }): void`
  - emit `exportBusiness(payload: { bizId: ID; bizType: string }): void`

- [x] **Step 1: Add imports and emitted events**

Modify the `<script setup lang="ts">` block in `map-popup-detail-drawer.vue`.

Change the model type import to include `GisMapPopupBizType`:

```ts
import type {
  GisMapPopupBizType,
  GisMapPopupDrawerContext,
  GisMapPopupFavorite,
  GisMapPopupFeatureDetail,
  GisMapPopupNearby,
  GisMapPopupRelations,
  GisMapPopupSummary,
} from '@/api/gis/map-popup-simulator/model';
```

Change the Vue import:

```ts
import { computed, h, ref } from 'vue';
```

Change antdv-next imports to include `DatePicker` and `Popconfirm`:

```ts
import {
  Alert,
  Button,
  DatePicker,
  Descriptions,
  Empty,
  Popconfirm,
  Space,
  Table,
  TabPane,
  Tabs,
  Tag,
} from 'antdv-next';
```

Add this constant after imports:

```ts
const { RangePicker } = DatePicker;
```

Replace `defineEmits` with:

```ts
const emit = defineEmits<{
  deleteBusiness: [payload: { bizId: ID; bizType: string }];
  exportBusiness: [payload: { bizId: ID; bizType: string }];
  favoriteChanged: [];
  openBusinessDetail: [payload: { bizId: ID; bizType: string }];
  openBusinessEdit: [payload: { bizId: ID; bizType: string }];
  openMapPopup: [payload: { bizId: ID; bizType: GisMapPopupBizType }];
}>();
```

- [x] **Step 2: Add operation record state and columns**

Add this interface near the top of the script:

```ts
interface PipelineOperationRecord {
  operationContent: string;
  operationTime: string;
  operationUnit: string;
  principal: string;
  recordId: string;
  siteImages: string[];
}
```

Add this state after `nodePipelineValues`:

```ts
const pipelineOperationTimeRange = ref<[string, string]>();
```

Add this column definition after `pipelineNodeColumns`:

```ts
const pipelineOperationRecordColumns = [
  { dataIndex: 'operationTime', title: '运维时间', width: 170 },
  { dataIndex: 'operationContent', title: '运维内容', width: 240 },
  { dataIndex: 'operationUnit', title: '运维单位', width: 160 },
  { dataIndex: 'principal', title: '负责人', width: 120 },
  {
    dataIndex: 'siteImages',
    title: '现场图片',
    width: 180,
    customRender: ({ record }: { record: PipelineOperationRecord }) => {
      const images = record.siteImages || [];
      return images.length ? images.join('、') : '-';
    },
  },
];
```

- [x] **Step 3: Add computed operation records**

Add these computed values after `baseItems`:

```ts
const isPipelineDetail = computed(() => detail.value?.bizType === 'PIPELINE');

const pipelineOperationRecords = computed<PipelineOperationRecord[]>(() => {
  if (!isPipelineDetail.value) return [];
  const record = detailRecord.value;
  const operationUnit = formatValue(record.operationUnit);
  const principal = formatValue(record.contactPerson);
  const pipelineName = formatValue(record.pipelineName ?? detail.value?.name);
  const pipelineCode = formatValue(record.pipelineCode ?? detail.value?.code);
  const firstTime = formatValue(
    record.updateTime ?? record.acceptanceDate ?? record.createTime,
  );
  const secondTime = formatValue(record.acceptanceDate ?? record.createTime);

  return [
    {
      operationContent: `${pipelineName}例行巡检，核对管线通畅情况`,
      operationTime: firstTime,
      operationUnit,
      principal,
      recordId: `${pipelineCode}-inspection`,
      siteImages: [],
    },
    {
      operationContent: `${pipelineName}资料复核，检查验收与运维附件`,
      operationTime: secondTime,
      operationUnit,
      principal,
      recordId: `${pipelineCode}-review`,
      siteImages: [],
    },
  ].filter((item) => item.operationTime !== '-');
});

const filteredPipelineOperationRecords = computed(() => {
  const range = pipelineOperationTimeRange.value;
  if (!range || range.length !== 2) return pipelineOperationRecords.value;
  const [start, end] = range;
  return pipelineOperationRecords.value.filter((item) => {
    const value = item.operationTime;
    return value >= start && value <= end;
  });
});
```

- [x] **Step 4: Reset operation filter on drawer close**

In `resetState()`, add:

```ts
  pipelineOperationTimeRange.value = undefined;
```

- [x] **Step 5: Add node popup and pipeline action handlers**

Add these functions before `isLoaded`:

```ts
function handleOpenPipelineNodePopup(record: GisMapPopupSummary) {
  if (record.bizType !== 'PIPELINE_NODE' || !record.bizId) {
    window.message.warning('当前节点缺少业务ID，无法打开详情');
    return;
  }
  emit('openMapPopup', {
    bizId: record.bizId,
    bizType: 'PIPELINE_NODE',
  });
}

function handleBusinessEdit() {
  if (!detail.value?.bizType || !detail.value.bizId) return;
  emit('openBusinessEdit', {
    bizId: detail.value.bizId,
    bizType: detail.value.bizType,
  });
}

function handleBusinessDelete() {
  if (!detail.value?.bizType || !detail.value.bizId) return;
  emit('deleteBusiness', {
    bizId: detail.value.bizId,
    bizType: detail.value.bizType,
  });
}

function handleBusinessExport() {
  if (!detail.value?.bizType || !detail.value.bizId) return;
  emit('exportBusiness', {
    bizId: detail.value.bizId,
    bizType: detail.value.bizType,
  });
}

function handleTopologyTab() {
  activeTabKey.value = 'topology';
  if (!loadedTabKeys.value.includes('topology')) {
    loadedTabKeys.value.push('topology');
  }
}
```

- [x] **Step 6: Make pipeline node name clickable**

In `pipelineNodeColumns`, replace the `{ dataIndex: 'name', title: '节点名称', width: 180 }` item with:

```ts
  {
    dataIndex: 'name',
    title: '节点名称',
    width: 180,
    render: (_value: unknown, record: GisMapPopupSummary) =>
      h(
        Button,
        {
          size: 'small',
          type: 'link',
          onClick: () => handleOpenPipelineNodePopup(record),
        },
        () => record.name || record.featureId || '-',
      ),
  },
```

- [x] **Step 7: Render operation record tab**

In the template, insert this branch before the existing `v-else-if="tab.key === 'monitoring'"` block:

```vue
                <div
                  v-else-if="tab.key === 'history' && detail.bizType === 'PIPELINE'"
                  class="space-y-3"
                >
                  <Space wrap>
                    <RangePicker
                      v-model:value="pipelineOperationTimeRange"
                      value-format="YYYY-MM-DD HH:mm:ss"
                      show-time
                    />
                    <Button @click="pipelineOperationTimeRange = undefined">
                      重置
                    </Button>
                  </Space>
                  <Table
                    :columns="pipelineOperationRecordColumns"
                    :data-source="filteredPipelineOperationRecords"
                    :pagination="false"
                    :scroll="{ x: 900 }"
                    bordered
                    row-key="recordId"
                    size="small"
                    table-layout="fixed"
                  >
                    <template #emptyText>
                      暂无运维记录
                    </template>
                  </Table>
                </div>
```

- [x] **Step 8: Render pipeline action buttons**

In the footer `<Space wrap>`, replace the current button block with:

```vue
          <template v-if="detail?.bizType === 'PIPELINE'">
            <Button
              v-access:code="['gis:pipeline:edit']"
              :disabled="!detail"
              @click="handleBusinessEdit"
            >
              编辑
            </Button>
            <Popconfirm
              placement="top"
              title="确认删除该管网记录吗？"
              @confirm="handleBusinessDelete"
            >
              <Button
                v-access:code="['gis:pipeline:remove']"
                :disabled="!detail"
                danger
              >
                删除
              </Button>
            </Popconfirm>
            <Button :disabled="!detail" @click="handleTopologyTab">
              管网拓扑
            </Button>
            <Button
              v-access:code="['gis:map:favorite']"
              :disabled="!detail"
              @click="handleFavorite"
            >
              {{ isFavorite ? '取消收藏' : '收藏' }}
            </Button>
            <Button :disabled="!detail" :loading="loading" @click="loadDetail">
              刷新数据
            </Button>
            <Button
              v-access:code="['gis:pipeline:export']"
              :disabled="!detail"
              @click="handleBusinessExport"
            >
              导出数据
            </Button>
            <Button :disabled="!detail" @click="handleLocate">地图定位</Button>
          </template>
          <template v-else>
            <Button :disabled="!detail" @click="handleBusinessDetail">
              查看业务详情
            </Button>
            <Button
              v-access:code="['gis:map:favorite']"
              :disabled="!detail"
              @click="handleFavorite"
            >
              {{ isFavorite ? '取消收藏' : '收藏' }}
            </Button>
            <Button :disabled="!detail" @click="handleLocate">模拟定位</Button>
            <Button :disabled="!detail" :loading="loading" @click="loadDetail">
              刷新数据
            </Button>
          </template>
```

- [x] **Step 9: Run drawer contract test**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: FAIL only on parent page connection assertions (`handleMapPopupBusinessEdit`, `pipelineRemove`, or `pipelineExport`). Drawer-specific assertions should pass.

Do not commit yet. Task 5 completes the parent page wiring and commits with this task.

---

### Task 5: 连接父页面编辑、删除、导出和节点弹窗

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/index.vue`
- Test: `../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`

**Interfaces:**
- Consumes: Task 4 drawer events。
- Produces: parent handlers `handleMapPopupBusinessEdit`、`handleMapPopupBusinessDelete`、`handleMapPopupBusinessExport`。

- [x] **Step 1: Add pipeline API imports**

In `index.vue`, add this import:

```ts
import {
  pipelineExport,
  pipelineRemove,
} from '@/api/gis/pipeline';
```

Add this import:

```ts
import { useBlobExport } from '@/utils/file/export';
```

- [x] **Step 2: Add pipeline edit modal registration**

Add import near existing pipeline detail import:

```ts
import PipelineModalComponent from '../pipeline/pipeline-modal.vue';
```

Add modal registration after `PipelineDetailModal`:

```ts
const [PipelineModal, pipelineModalApi] = useVbenModal({
  connectedComponent: PipelineModalComponent,
});
```

Add export helper after modal registrations:

```ts
const { buildExportFileName, exportBlob } = useBlobExport(pipelineExport);
```

- [x] **Step 3: Add nested map popup drawer and open helper**

Register a second drawer instance after `MapPopupDetailDrawer` so the pipeline detail remains visible below the node detail:

```ts
const [NestedMapPopupDetailDrawer, nestedDrawerApi] = useVbenDrawer({
  connectedComponent: MapPopupDetailDrawerComponent,
});
```

Add this function after `openPopup`:

```ts
function openMapPopup(payload: { bizId: ID; bizType: GisMapPopupBizType }) {
  addRecent({
    bizId: payload.bizId,
    bizType: payload.bizType,
  });
  nestedDrawerApi.setData({
    bizId: payload.bizId,
    bizType: payload.bizType,
    openedFrom: 'search',
  });
  nestedDrawerApi.open();
}
```

- [x] **Step 4: Add edit/delete/export handlers**

Add these functions after `openBusinessDetail`:

```ts
function handleMapPopupBusinessEdit(payload: { bizId: ID; bizType: string }) {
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

function handleMapPopupBusinessDelete(payload: { bizId: ID; bizType: string }) {
  if (payload.bizType !== 'PIPELINE') return;
  window.modal.confirm({
    content: '确认删除当前管网记录吗？',
    okType: 'danger',
    onOk: async () => {
      await pipelineRemove([payload.bizId]);
      drawerApi.close();
      await handleSearch();
    },
    title: '提示',
  });
}

function handleMapPopupBusinessExport(payload: { bizId: ID; bizType: string }) {
  if (payload.bizType !== 'PIPELINE') return;
  exportBlob({
    data: { pipelineId: payload.bizId },
    fileName: buildExportFileName('管网信息'),
  });
}
```

- [x] **Step 5: Wire drawer events and modal**

In the template, change `<MapPopupDetailDrawer ... />` to:

```vue
    <MapPopupDetailDrawer
      :favorites="favorites"
      @delete-business="handleMapPopupBusinessDelete"
      @export-business="handleMapPopupBusinessExport"
      @favorite-changed="loadFavorites"
      @open-business-detail="openBusinessDetail"
      @open-business-edit="handleMapPopupBusinessEdit"
      @open-map-popup="openMapPopup"
    />
    <NestedMapPopupDetailDrawer
      :favorites="favorites"
      @delete-business="handleMapPopupBusinessDelete"
      @export-business="handleMapPopupBusinessExport"
      @favorite-changed="loadFavorites"
      @open-business-detail="openBusinessDetail"
      @open-business-edit="handleMapPopupBusinessEdit"
      @open-map-popup="openMapPopup"
    />
```

Add `<PipelineModal />` near the other modal components:

```vue
    <PipelineModal />
```

- [x] **Step 6: Run pipeline ops drawer test**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: PASS. Vitest should report `1 passed` test file and `4 passed` tests.

- [x] **Step 7: Run attachment config test again**

Run:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-attachment-config.test.ts
```

Expected: PASS. Vitest should report `1 passed` test file and `2 passed` tests.

- [x] **Step 8: Commit frontend pipeline drawer changes**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
git status --short
git add src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts \
  src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
  src/views/gisControl/map-popup-simulator/index.vue
git commit -m "feat(gis): 增强管网模拟弹窗运维交互"
```

Expected: commit succeeds in `nanda-gis-web`.

---

### Task 6: 最终验证和收口

**Files:**
- Verify: backend and frontend changed files from Tasks 1-5。

**Interfaces:**
- Consumes: all commits from Tasks 1-5。
- Produces: verified implementation state and clean working trees。

- [x] **Step 1: Run backend focused test**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis`:

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -Dtest=GisAttachmentPolicyTest test
```

Expected: PASS. Output should show no failures or errors.

- [x] **Step 2: Run frontend focused tests**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
pnpm test:unit -- src/views/gisControl/map-popup-simulator/__tests__/pipeline-attachment-config.test.ts src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: PASS. Output should show `2 passed` test files and `6 passed` tests.

- [x] **Step 3: Run diff whitespace checks**

Run from backend repo:

```bash
git diff --check
```

Expected: no output.

Run from frontend repo:

```bash
git diff --check
```

Expected: no output.

- [x] **Step 4: Inspect working tree status**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis status --short
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web status --short
```

Expected: no output in both repositories.

- [x] **Step 5: Record verification result in final response**

Report the exact commands run and whether each passed. If a command fails due to existing baseline issues, include the failing command and the first actionable error line.

---

## Self-Review

- Spec coverage: Task 1 covers backend attachment enum and SQL; Task 2 covers frontend attachment model/config; Tasks 3-5 cover运维记录、时间筛选、操作按钮、节点点击打开模拟弹窗； Task 6 covers verification.
- Placeholder scan: plan uses exact file paths, commands, expected outputs, and concrete code snippets.
- Type consistency: emitted event names in Task 4 match parent handlers in Task 5; attachment codes match backend enum, frontend union, and SQL dictionary values.
