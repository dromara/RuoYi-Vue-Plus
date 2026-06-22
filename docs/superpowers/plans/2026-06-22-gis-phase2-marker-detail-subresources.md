# GIS 二期第 13 步标注点详情子资源 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `nanda-gis-web` 标注点详情弹窗内增加处理记录和图片附件页签，接入已完成的标注子资源后端接口。

**Architecture:** 前端继续复用第 12 步标注点后台页面模式，在 `api/gis/marker` 中扩展子资源 API 和类型，在 `views/gisControl/marker` 下新增处理记录、图片附件两个子组件，再由 `marker-detail-modal.vue` 用 `Tabs` 编排基础详情、处理记录和图片附件。子资源作为标注点详情的内嵌能力，不新增顶层菜单，不修改 GIS 地图页或地图 API 前端目录。

**Tech Stack:** Vue 3、TypeScript、Vben Admin 5、antdv-next、Vitest、RuoYi-Plus GIS 后端、Java 25。

## Global Constraints

- 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home`。
- 不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`。
- 不实现地图点选、地图绘制、地图弹窗、地图定位、高亮、图层联动或测量工具。
- 处理记录和图片附件必须作为标注点详情弹窗内的子资源页签，不新增顶层菜单。
- 处理记录状态字段使用 `GIS_MARKER_PROCESS_STATUS` 字典展示。
- 图片上传使用后端 `POST /gis/marker/{markerId}/attachments`，下载和删除复用后端鉴权接口。
- GIS 相关后端验证使用 JDK25。
- Git 提交信息使用中文。

---

## File Structure

- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/model.d.ts`
  增加 `GisMarkerProcessRecordVO`、`GisMarkerProcessRecordForm`、`GisMarkerAttachmentVO`。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/index.ts`
  增加处理记录列表/新增、图片列表/上传/下载/删除接口封装。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts`
  覆盖子资源 API 路径和类型。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-process-record-panel.vue`
  标注处理记录列表和新增处理记录表单。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-attachment-panel.vue`
  标注图片列表、上传、下载和删除。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`
  增加 Tabs：基础信息、处理记录、图片附件。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`
  覆盖详情弹窗页签、子组件引用、权限码和禁止地图导入。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
  追加第 13 步设计变更与验收结果。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
  增加第 13 步任务、计划索引和验收记录。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
  追加当前进度。
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
  追加四段式复盘。

---

### Task 1: 标注子资源 API 契约

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/index.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts`

**Interfaces:**
- Consumes: Existing backend routes `GET /gis/marker/{markerId}/process-records`、`POST /gis/marker/{markerId}/process-record`、`GET /gis/marker/{markerId}/attachments`、`POST /gis/marker/{markerId}/attachments`、`GET /gis/marker/attachments/{attachmentId}/download`、`DELETE /gis/marker/attachments/{attachmentIds}`.
- Produces:
  - `markerProcessRecordList(markerId: ID): Promise<GisMarkerProcessRecordVO[]>`
  - `markerProcessRecordAdd(markerId: ID, data: GisMarkerProcessRecordForm): Promise<void>`
  - `markerAttachmentList(markerId: ID): Promise<GisMarkerAttachmentVO[]>`
  - `markerAttachmentUpload(markerId: ID, file: Blob | File): Promise<GisMarkerAttachmentVO>`
  - `markerAttachmentDownload(attachmentId: ID): Promise<Blob>`
  - `markerAttachmentRemove(attachmentIds: IDS): Promise<void>`

- [x] **Step 1: Extend failing API source test**

Update `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts` first test:

```ts
    expect(markerApi).toContain('processRecords =');
    expect(markerApi).toContain('processRecord =');
    expect(markerApi).toContain('attachments =');
    expect(markerApi).toContain('attachmentDownload =');
    expect(markerApi).toContain('export function markerProcessRecordList');
    expect(markerApi).toContain('export function markerProcessRecordAdd');
    expect(markerApi).toContain('export function markerAttachmentList');
    expect(markerApi).toContain('export function markerAttachmentUpload');
    expect(markerApi).toContain('export function markerAttachmentDownload');
    expect(markerApi).toContain('export function markerAttachmentRemove');
```

Append to the model test:

```ts
    expect(markerModel).toContain('export interface GisMarkerProcessRecordVO');
    expect(markerModel).toContain('recordId: number | string');
    expect(markerModel).toContain('processContent: string');
    expect(markerModel).toContain('beforeStatus?: string');
    expect(markerModel).toContain('afterStatus?: string');
    expect(markerModel).toContain('export interface GisMarkerProcessRecordForm');
    expect(markerModel).toContain('export interface GisMarkerAttachmentVO');
    expect(markerModel).toContain('attachmentId: number | string');
    expect(markerModel).toContain('ossId?: number | string');
    expect(markerModel).toContain('fileName?: string');
    expect(markerModel).toContain('downloadUrl?: string');
```

- [x] **Step 2: Run API test to verify RED**

Run from `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts
```

Expected: FAIL because marker child resource API functions and model types do not exist.

- [x] **Step 3: Add marker child resource model types**

Append to `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/model.d.ts`:

```ts
export interface GisMarkerProcessRecordVO extends BaseEntity {
  recordId: number | string;
  markerId?: number | string;
  processUserId?: number | string;
  processTime?: string;
  processContent: string;
  processResult?: string;
  beforeStatus?: string;
  afterStatus?: string;
  remark?: string;
}

export interface GisMarkerProcessRecordForm
  extends Partial<GisMarkerProcessRecordVO> {}

export interface GisMarkerAttachmentVO extends BaseEntity {
  attachmentId: number | string;
  markerId?: number | string;
  ossId?: number | string;
  fileName?: string;
  fileUrl?: string;
  thumbnailUrl?: string;
  fileSize?: number;
  contentType?: string;
  watermarkText?: string;
  uploadUserId?: number | string;
  uploadTime?: string;
  sortOrder?: number;
  status?: string;
  remark?: string;
  downloadUrl?: string;
}
```

- [x] **Step 4: Add marker child resource API wrapper**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/marker/index.ts` imports:

```ts
import type {
  GisMarkerAttachmentVO,
  GisMarkerForm,
  GisMarkerProcessRecordForm,
  GisMarkerProcessRecordVO,
  GisMarkerQuery,
  GisMarkerVO,
} from './model';
```

Add imports:

```ts
import { ContentTypeEnum } from '#/utils/http/helper';
```

Add enum entries:

```ts
  attachmentDownload = '/gis/marker/attachments',
  attachments = '/gis/marker',
  processRecord = '/gis/marker',
  processRecords = '/gis/marker',
```

Append functions:

```ts
export function markerProcessRecordList(markerId: ID) {
  return alovaInstance.get<GisMarkerProcessRecordVO[]>(
    `${Api.processRecords}/${markerId}/process-records`,
  );
}

export function markerProcessRecordAdd(
  markerId: ID,
  data: GisMarkerProcessRecordForm,
) {
  return alovaInstance.postWithMsg<void>(
    `${Api.processRecord}/${markerId}/process-record`,
    data,
  );
}

export function markerAttachmentList(markerId: ID) {
  return alovaInstance.get<GisMarkerAttachmentVO[]>(
    `${Api.attachments}/${markerId}/attachments`,
  );
}

export function markerAttachmentUpload(markerId: ID, file: Blob | File) {
  const formData = new FormData();
  formData.append('file', file);
  return alovaInstance.postWithMsg<GisMarkerAttachmentVO>(
    `${Api.attachments}/${markerId}/attachments`,
    formData,
    {
      headers: { 'Content-Type': ContentTypeEnum.FORM_DATA },
      timeout: 60_000,
    },
  );
}

export function markerAttachmentDownload(attachmentId: ID) {
  return alovaInstance.get<Blob>(
    `${Api.attachmentDownload}/${attachmentId}/download`,
    {
      isTransformResponse: false,
      responseType: 'blob',
      timeout: 60_000,
    },
  );
}

export function markerAttachmentRemove(attachmentIds: IDS) {
  return alovaInstance.deleteWithMsg<void>(
    `${Api.attachmentDownload}/${attachmentIds}`,
  );
}
```

- [x] **Step 5: Run API test to verify GREEN**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts
```

Expected: PASS.

- [x] **Step 6: Commit Task 1**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/api/gis/marker apps/web-antd/src/views/gisControl/marker/__tests__/marker-api.test.ts
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "接入GIS标注子资源API"
```

---

### Task 2: 标注处理记录和图片附件页签组件

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-process-record-panel.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-attachment-panel.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`

**Interfaces:**
- Consumes: `markerProcessRecordList`、`markerProcessRecordAdd`、`markerAttachmentList`、`markerAttachmentUpload`、`markerAttachmentDownload`、`markerAttachmentRemove`.
- Produces:
  - `<MarkerProcessRecordPanel :marker-id="detail.markerId" />`
  - `<MarkerAttachmentPanel :marker-id="detail.markerId" />`

- [x] **Step 1: Add failing source assertions for panel components**

Append to `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`:

```ts
describe('GIS marker detail child resource panels', () => {
  it('provides process record panel with list and add operations', () => {
    const source = readFileSync(
      resolve(markerDir, 'marker-process-record-panel.vue'),
      'utf8',
    );

    expect(source).toContain('markerProcessRecordList');
    expect(source).toContain('markerProcessRecordAdd');
    expect(source).toContain("gis:marker:processRecord:add");
    expect(source).toContain('gisMarkerProcessStatusOptions');
    expect(source).not.toContain('gisControl/home');
    expect(source).not.toContain('api/gis/map');
  });

  it('provides attachment panel with upload download and remove operations', () => {
    const source = readFileSync(
      resolve(markerDir, 'marker-attachment-panel.vue'),
      'utf8',
    );

    expect(source).toContain('markerAttachmentList');
    expect(source).toContain('markerAttachmentUpload');
    expect(source).toContain('markerAttachmentDownload');
    expect(source).toContain('markerAttachmentRemove');
    expect(source).toContain("gis:marker:attachment:upload");
    expect(source).toContain("gis:marker:attachment:download");
    expect(source).toContain("gis:marker:attachment:remove");
    expect(source).not.toContain('gisControl/home');
    expect(source).not.toContain('api/gis/map');
  });
});
```

- [x] **Step 2: Run schema test to verify RED**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
```

Expected: FAIL because panel component files do not exist.

- [x] **Step 3: Add process record panel**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-process-record-panel.vue`:

```vue
<script setup lang="ts">
import type {
  GisMarkerProcessRecordForm,
  GisMarkerProcessRecordVO,
} from '#/api/gis/marker/model';

import { computed, onMounted, reactive, ref, watch } from 'vue';

import { Button, Form, Input, Select, Space, Table } from 'antdv-next';

import {
  markerProcessRecordAdd,
  markerProcessRecordList,
} from '#/api/gis/marker';

import {
  gisMarkerProcessStatusOptions,
  getGisOptionLabel,
} from '../_shared/options';

const props = defineProps<{ markerId?: number | string }>();

const loading = ref(false);
const saving = ref(false);
const records = ref<GisMarkerProcessRecordVO[]>([]);
const formState = reactive<GisMarkerProcessRecordForm>({
  afterStatus: undefined,
  processContent: '',
  processResult: '',
  remark: '',
});

const columns = [
  { dataIndex: 'processTime', title: '处理时间', width: 170 },
  { dataIndex: 'processContent', title: '处理内容' },
  { dataIndex: 'processResult', title: '处理结果' },
  { dataIndex: 'beforeStatus', title: '处理前状态', width: 120 },
  { dataIndex: 'afterStatus', title: '处理后状态', width: 120 },
  { dataIndex: 'processUserId', title: '处理人ID', width: 120 },
  { dataIndex: 'remark', title: '备注' },
];

const disabled = computed(() => !props.markerId);

async function loadRecords() {
  if (!props.markerId) return;
  loading.value = true;
  try {
    records.value = await markerProcessRecordList(props.markerId);
  } finally {
    loading.value = false;
  }
}

function resetForm() {
  formState.afterStatus = undefined;
  formState.processContent = '';
  formState.processResult = '';
  formState.remark = '';
}

async function handleAdd() {
  if (!props.markerId) return;
  if (!formState.processContent?.trim()) {
    window.message.warning('请输入处理内容');
    return;
  }
  saving.value = true;
  try {
    await markerProcessRecordAdd(props.markerId, { ...formState });
    resetForm();
    await loadRecords();
  } finally {
    saving.value = false;
  }
}

watch(() => props.markerId, loadRecords);
onMounted(loadRecords);
</script>

<template>
  <div class="space-y-4">
    <Form :model="formState" layout="vertical">
      <div class="grid grid-cols-1 gap-3 md:grid-cols-2">
        <Form.Item label="处理后状态">
          <Select
            v-model:value="formState.afterStatus"
            :disabled="disabled"
            :options="gisMarkerProcessStatusOptions"
            allow-clear
          />
        </Form.Item>
        <Form.Item label="处理结果">
          <Input v-model:value="formState.processResult" :disabled="disabled" />
        </Form.Item>
      </div>
      <Form.Item label="处理内容" required>
        <Input.TextArea
          v-model:value="formState.processContent"
          :auto-size="{ minRows: 2, maxRows: 4 }"
          :disabled="disabled"
        />
      </Form.Item>
      <Form.Item label="备注">
        <Input.TextArea
          v-model:value="formState.remark"
          :auto-size="{ minRows: 2, maxRows: 3 }"
          :disabled="disabled"
        />
      </Form.Item>
      <Space>
        <Button
          v-access:code="['gis:marker:processRecord:add']"
          :disabled="disabled"
          :loading="saving"
          type="primary"
          @click="handleAdd"
        >
          新增处理记录
        </Button>
        <Button :disabled="disabled" @click="loadRecords">刷新</Button>
      </Space>
    </Form>
    <Table
      :columns="columns"
      :data-source="records"
      :loading="loading"
      :pagination="false"
      bordered
      row-key="recordId"
      size="small"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'beforeStatus'">
          {{
            getGisOptionLabel(
              gisMarkerProcessStatusOptions,
              record.beforeStatus,
            )
          }}
        </template>
        <template v-else-if="column.dataIndex === 'afterStatus'">
          {{
            getGisOptionLabel(gisMarkerProcessStatusOptions, record.afterStatus)
          }}
        </template>
      </template>
    </Table>
  </div>
</template>
```

- [x] **Step 4: Add attachment panel**

Create `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-attachment-panel.vue`:

```vue
<script setup lang="ts">
import type { UploadFile } from 'antdv-next';
import type { GisMarkerAttachmentVO } from '#/api/gis/marker/model';

import { onMounted, ref, watch } from 'vue';

import { Button, Popconfirm, Space, Table, Upload } from 'antdv-next';

import {
  markerAttachmentDownload,
  markerAttachmentList,
  markerAttachmentRemove,
  markerAttachmentUpload,
} from '#/api/gis/marker';
import { downloadByData, downloadByUrl } from '#/utils/file/download';

const props = defineProps<{ markerId?: number | string }>();

const loading = ref(false);
const uploading = ref(false);
const attachments = ref<GisMarkerAttachmentVO[]>([]);
const fileList = ref<UploadFile[]>([]);

const columns = [
  { dataIndex: 'fileName', title: '文件名称' },
  { dataIndex: 'fileSize', title: '文件大小', width: 120 },
  { dataIndex: 'contentType', title: 'MIME类型', width: 160 },
  { dataIndex: 'uploadTime', title: '上传时间', width: 170 },
  { dataIndex: 'action', title: '操作', width: 150 },
];

async function loadAttachments() {
  if (!props.markerId) return;
  loading.value = true;
  try {
    attachments.value = await markerAttachmentList(props.markerId);
  } finally {
    loading.value = false;
  }
}

function formatFileSize(size?: number) {
  if (!size) return '';
  if (size < 1024) return `${size} B`;
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`;
  return `${(size / 1024 / 1024).toFixed(1)} MB`;
}

async function handleUpload(file: File) {
  if (!props.markerId) return false;
  uploading.value = true;
  try {
    await markerAttachmentUpload(props.markerId, file);
    fileList.value = [];
    await loadAttachments();
  } finally {
    uploading.value = false;
  }
  return false;
}

async function handleDownload(row: GisMarkerAttachmentVO) {
  if (row.downloadUrl) {
    downloadByUrl({ fileName: row.fileName, url: row.downloadUrl });
    return;
  }
  const blob = await markerAttachmentDownload(row.attachmentId);
  downloadByData(blob, row.fileName || `marker-attachment-${row.attachmentId}`);
}

async function handleRemove(row: GisMarkerAttachmentVO) {
  await markerAttachmentRemove([row.attachmentId]);
  await loadAttachments();
}

watch(() => props.markerId, loadAttachments);
onMounted(loadAttachments);
</script>

<template>
  <div class="space-y-4">
    <Space>
      <Upload
        v-access:code="['gis:marker:attachment:upload']"
        v-model:file-list="fileList"
        :before-upload="handleUpload"
        :disabled="!markerId || uploading"
        :show-upload-list="true"
        accept="image/*"
      >
        <Button :disabled="!markerId" :loading="uploading" type="primary">
          上传图片
        </Button>
      </Upload>
      <Button :disabled="!markerId" @click="loadAttachments">刷新</Button>
    </Space>
    <Table
      :columns="columns"
      :data-source="attachments"
      :loading="loading"
      :pagination="false"
      bordered
      row-key="attachmentId"
      size="small"
    >
      <template #bodyCell="{ column, record }">
        <template v-if="column.dataIndex === 'fileSize'">
          {{ formatFileSize(record.fileSize) }}
        </template>
        <template v-else-if="column.dataIndex === 'action'">
          <Space>
            <action-button
              v-access:code="['gis:marker:attachment:download']"
              @click="handleDownload(record)"
            >
              下载
            </action-button>
            <Popconfirm
              title="确认删除该图片吗？"
              @confirm="handleRemove(record)"
            >
              <action-button
                v-access:code="['gis:marker:attachment:remove']"
                danger
              >
                删除
              </action-button>
            </Popconfirm>
          </Space>
        </template>
      </template>
    </Table>
  </div>
</template>
```

- [x] **Step 5: Run schema test to verify GREEN**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
```

Expected: PASS.

- [x] **Step 6: Commit Task 2**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/marker/marker-process-record-panel.vue apps/web-antd/src/views/gisControl/marker/marker-attachment-panel.vue apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "新增GIS标注详情子资源面板"
```

---

### Task 3: 标注详情弹窗页签集成

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`

**Interfaces:**
- Consumes: `MarkerProcessRecordPanel` and `MarkerAttachmentPanel`.
- Produces: detail modal with base info, process records and attachments tabs.

- [x] **Step 1: Add failing detail modal source assertions**

Append to the `GIS marker admin page source` test in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts`:

```ts
    const detailSource = readFileSync(
      resolve(markerDir, 'marker-detail-modal.vue'),
      'utf8',
    );
    expect(detailSource).toContain('Tabs');
    expect(detailSource).toContain('基础信息');
    expect(detailSource).toContain('处理记录');
    expect(detailSource).toContain('图片附件');
    expect(detailSource).toContain('MarkerProcessRecordPanel');
    expect(detailSource).toContain('MarkerAttachmentPanel');
    expect(detailSource).not.toContain('gisControl/home');
    expect(detailSource).not.toContain('api/gis/map');
```

- [x] **Step 2: Run schema test to verify RED**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
```

Expected: FAIL because detail modal does not use tabs or child panels yet.

- [x] **Step 3: Integrate detail modal tabs**

Modify `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`.

Change import:

```ts
import { Descriptions, Tabs } from 'antdv-next';
```

Add component imports:

```ts
import MarkerAttachmentPanel from './marker-attachment-panel.vue';
import MarkerProcessRecordPanel from './marker-process-record-panel.vue';
```

Change modal width and template:

```vue
  <BasicModal class="w-[980px]" title="标注点详情">
    <Tabs v-if="detail">
      <Tabs.TabPane key="base" tab="基础信息">
        <Descriptions :column="2" :items="items" bordered size="small" />
      </Tabs.TabPane>
      <Tabs.TabPane key="processRecords" tab="处理记录">
        <MarkerProcessRecordPanel :marker-id="detail.markerId" />
      </Tabs.TabPane>
      <Tabs.TabPane key="attachments" tab="图片附件">
        <MarkerAttachmentPanel :marker-id="detail.markerId" />
      </Tabs.TabPane>
    </Tabs>
  </BasicModal>
```

- [x] **Step 4: Run schema test to verify GREEN**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
```

Expected: PASS.

- [x] **Step 5: Commit Task 3**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web add apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web commit -m "集成GIS标注详情子资源页签"
```

---

### Task 4: 验证、文档复盘和收口

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: frontend commits from Task 1-3 and verification output.
- Produces: completed 第 13 步台账、全局变更、skill 进度和复盘。

- [x] **Step 1: Run frontend marker regression**

Run:

```bash
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

Expected: PASS.

- [x] **Step 2: Run backend marker subresource regression**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerProcessRecordPolicyTest,GisMarkerProcessRecordServiceImplTest,GisMarkerAttachmentPolicyTest,GisMarkerAttachmentServiceImplTest,GisMarkerPolicyTest,GisMarkerServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [x] **Step 3: Run diff checks**

Run:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check
```

Expected: both commands have no output.

- [x] **Step 4: Update global design change**

Append a row to `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`:

```md
| GIS-CHANGE-0035 | 2026-06-22 | 下一步任务 | 二期/后台运营页面 | 子资源接入 | 第 12 步已完成标注点主数据后台 CRUD；用户继续要求完成下一步，需要将已完成的处理记录和图片附件后端接口接入后台，但仍不采用地图对接 | `nanda-gis-web` 标注点详情弹窗、标注处理记录面板、标注图片附件面板、二期台账和目标测试 | 已在标注点详情弹窗内增加基础信息、处理记录和图片附件页签；处理记录支持列表和新增，图片附件支持列表、上传、下载和删除；不新增顶层菜单，不修改 GIS 地图页或地图 API 前端目录 | ✅ 已处理 |
```

- [x] **Step 5: Update phase2 ledger**

In `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`:

- Add plan index row:

```md
| 计划 | [标注点详情子资源实施计划](../plans/2026-06-22-gis-phase2-marker-detail-subresources.md) | 二期第 13 步实施拆解：处理记录 API、图片附件 API、详情页签、验证复盘 |
```

- Add task row after 第 12 步:

```md
| 后台运营页面 | 第 13 步标注点详情子资源 | 在标注点详情弹窗内增加处理记录和图片附件页签，接入处理记录列表/新增、图片列表/上传/下载/删除接口；不新增顶层菜单，不修改 GIS 地图页 | [设计](../specs/2026-06-22-gis-phase2-admin-pages-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-detail-subresources.md) / [GIS-CHANGE-0035](../GIS-DESIGN-CHANGES.md) | 前端仓库 `bc23a60d2`、`7f581c821`、`fbdc41fab` | 前端 marker Vitest 和后端标注子资源目标测试通过 | ✅ 已完成 |
```

- Add decision row:

```md
| 2026-06-22 | 第 13 步选择建设标注点详情子资源 | 第 12 步已完成标注主数据后台 CRUD，处理记录和图片附件属于标注点子资源，更适合内嵌在详情弹窗而不是新增顶层菜单 | `nanda-gis-web` 标注详情弹窗、处理记录面板、图片附件面板和标注子资源 API | 第 13 步验收后，再继续关联设施/周边设施只读面板或其他二期后台页面 |
```

- Add acceptance rows for frontend, backend and diff checks using exact commands from Step 1-3.

- [x] **Step 6: Update GIS skill progress**

Append to `.codex/skills/gis/SKILL.md` current progress:

```md
- 2026-06-22：GIS 二期第 13 步标注点详情子资源页面完成；`nanda-gis-web` 在标注点详情弹窗内增加处理记录和图片附件页签，处理记录支持列表/新增，图片附件支持列表/上传/下载/删除；本步不新增顶层菜单，不修改 GIS 地图页或地图 API 前端目录。
```

- [x] **Step 7: Append pitfalls retrospective**

Append to `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`:

```md
## 2026-06-22 标注子资源应内嵌详情页而非新增顶层菜单

**现象**：标注处理记录和图片附件后端接口已经完成，如果按每个接口新增后台顶层菜单，会让 GIS 菜单膨胀，也会让用户脱离标注点上下文后再维护子资源。

**根因**：处理记录和图片附件都依赖 `markerId`，生命周期跟随标注点；它们不是独立主数据，而是标注点详情的从属信息。

**解决方案**：第 13 步只扩展标注点详情弹窗，增加“处理记录”和“图片附件”页签。子资源 API 放在 `api/gis/marker` 下，组件放在 `views/gisControl/marker` 下，继续禁止修改地图页和地图 API 前端目录。

**相关文件**：`apps/web-antd/src/api/gis/marker/index.ts`、`apps/web-antd/src/api/gis/marker/model.d.ts`、`apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`、`apps/web-antd/src/views/gisControl/marker/marker-process-record-panel.vue`、`apps/web-antd/src/views/gisControl/marker/marker-attachment-panel.vue`
```

- [x] **Step 8: Run documentation checks**

Run:

```bash
pattern='TB''D|TO''DO|待''定|implement'' later|本次''提交|待''提交|待''实施|fill in'' details|add'' appropriate|Write tests for the'' above|Similar to'' Task'
rg -n "$pattern" docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/specs/2026-06-22-gis-phase2-admin-pages-design.md docs/superpowers/plans/2026-06-22-gis-phase2-marker-detail-subresources.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git diff --check
```

Expected: `rg` has no matches for active 第 13 步 documents; `git diff --check` has no output.

- [x] **Step 9: Commit Task 4**

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md docs/superpowers/plans/2026-06-22-gis-phase2-marker-detail-subresources.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis commit -m "收口GIS标注详情子资源文档"
```
