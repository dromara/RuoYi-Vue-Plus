# GIS 通用附件前端改造实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

**Goal:** 将 nanda-gis-web 的旧标注专用附件协议重构为通用附件 API 和共享面板，并接入标注详情及地图弹窗模拟页六类业务附件页签。

**Architecture:** 在 src/api/gis/attachment 建立与后端 /gis/attachment 对齐的模型和请求函数，在 src/views/gisControl/_shared/attachment-panel.vue 集中实现类型筛选、上传、列表、鉴权下载和删除。标注详情固定使用 MARKER + markerCode + MARKER_IMAGE；地图弹窗从 detailRecord[config.codeField] 取得业务编码，并按业务配置传入允许附件类型。

**Tech Stack:** Vue 3、TypeScript、Vite 8、pnpm 11.2.2、Node 22、antdv-next、alova、Vitest、Vue Test Utils。

## 全局约束

- 实际前端仓库为 ../nanda-gis-web，目标分支为 gis-v2.0.0。
- 使用 Vue 3、antdv-next 和现有 alova 请求封装，不恢复 @/adapter/form 或 @/adapter/vxe-table。
- 不修改 src/views/gisControl/home、src/components/map 或真实 GIS 地图实现。
- bizId 必须传业务编码字符串，不能传企业、标注、排口、管网、节点或设备主键。
- 标注固定使用 MARKER_IMAGE，上传选择限制为 .jpg,.jpeg,.png；文件大小和数量最终以后端校验为准。
- 企业默认 ENTERPRISE_ATTACHMENT；排口、管网、管网节点和监测设备默认 OTHER。
- 权限统一使用 gis:attachment:list/upload/download/remove。
- 不保留 GisMarkerAttachmentVO、markerAttachment*、marker-attachment-panel.vue、旧接口路径或旧权限码兼容层。
- 所有生产代码修改必须先有失败测试，执行真实 RED → GREEN 循环。
- 每个步骤使用 - [ ] ❌ 标识未完成，完成后改为 - [x] ✅。

---

### Task 1：建立通用附件 API、模型和字典契约

**Files:**
- Create: ../nanda-gis-web/src/api/gis/attachment/index.ts
- Create: ../nanda-gis-web/src/api/gis/attachment/model.d.ts
- Create: ../nanda-gis-web/src/views/gisControl/_shared/__tests__/attachment-api.test.ts
- Modify: ../nanda-gis-web/src/constants/dict-enum.ts
- Modify: ../nanda-gis-web/src/views/gisControl/_shared/options.ts
- Modify: ../nanda-gis-web/src/views/gisControl/_shared/__tests__/options.test.ts

**Interfaces:**
- Consumes: 后端 GET /gis/attachment/list、POST /gis/attachment/upload、GET /gis/attachment/{attachmentId}/download、DELETE /gis/attachment/{attachmentIds}。
- Produces: GisAttachmentBizType、GisAttachmentType、GisAttachmentVO、attachmentList、attachmentUpload、attachmentDownload、attachmentRemove、gisAttachmentTypeOptions。

- [x] ✅ **Step 1：编写失败的通用附件 API 和字典测试**

新增 attachment-api.test.ts：

~~~ts
import { existsSync, readFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

import { describe, expect, it } from 'vitest';

const sharedDir = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const apiDir = resolve(sharedDir, '../../../api/gis/attachment');
const apiFile = resolve(apiDir, 'index.ts');
const modelFile = resolve(apiDir, 'model.d.ts');
const apiSource = existsSync(apiFile)
  ? readFileSync(apiFile, 'utf8')
  : '';
const modelSource = existsSync(modelFile)
  ? readFileSync(modelFile, 'utf8')
  : '';

describe('GIS general attachment API', () => {
  it('uses the general attachment routes', () => {
    expect(apiSource).toContain("root = '/gis/attachment'");
    expect(apiSource).toContain("list = '/gis/attachment/list'");
    expect(apiSource).toContain("upload = '/gis/attachment/upload'");
    expect(apiSource).toContain('export function attachmentList');
    expect(apiSource).toContain('export function attachmentUpload');
    expect(apiSource).toContain('export function attachmentDownload');
    expect(apiSource).toContain('export function attachmentRemove');
    expect(apiSource).toContain("responseType: 'blob'");
  });

  it('declares business-code based attachment fields', () => {
    expect(modelSource).toContain('export type GisAttachmentBizType');
    expect(modelSource).toContain('export type GisAttachmentType');
    expect(modelSource).toContain(
      'export interface GisAttachmentVO extends BaseEntity',
    );
    expect(modelSource).toContain('bizId?: string');
    expect(modelSource).toContain('attachmentType?: GisAttachmentType');
    expect(modelSource).toContain('fileExtension?: string');
    expect(modelSource).not.toContain('markerId');
    expect(modelSource).not.toContain('uploadUserId');
    expect(modelSource).not.toContain('uploadTime');
  });
});
~~~

在 options.test.ts 导入 gisAttachmentTypeOptions，并增加：

~~~ts
expect(gisDictTypes).toContain('gis_attachment_type');
expect(gisAttachmentTypeOptions[0]?.value).toBe(
  'gis_attachment_type-value',
);
~~~

- [x] ✅ **Step 2：运行测试确认 RED**

~~~bash
cd ../nanda-gis-web
pnpm exec vitest run --dom \
  src/views/gisControl/_shared/__tests__/attachment-api.test.ts \
  src/views/gisControl/_shared/__tests__/options.test.ts
~~~

Expected: FAIL，原因是 src/api/gis/attachment、GIS_ATTACHMENT_TYPE 和 gisAttachmentTypeOptions 尚不存在。

- [x] ✅ **Step 3：实现通用附件模型**

model.d.ts 精确声明：

~~~ts
import type { BaseEntity } from '@/api/common';

export type GisAttachmentBizType =
  | 'EMERGENCY_POOL'
  | 'ENTERPRISE'
  | 'HYDRAULIC_FACILITY'
  | 'MARKER'
  | 'MONITOR_DEVICE'
  | 'OUTFALL'
  | 'PIPELINE'
  | 'PIPELINE_NODE'
  | 'RIVER';

export type GisAttachmentType =
  | 'ENTERPRISE_ATTACHMENT'
  | 'EXTERNAL_FILE'
  | 'INTERNAL_MATERIAL'
  | 'MARKER_IMAGE'
  | 'OTHER';

export interface GisAttachmentQuery {
  attachmentType?: GisAttachmentType;
  bizId: string;
  bizType: GisAttachmentBizType;
}

export interface GisAttachmentUploadParams extends GisAttachmentQuery {
  attachmentType: GisAttachmentType;
}

export interface GisAttachmentVO extends BaseEntity {
  attachmentId: number | string;
  attachmentType?: GisAttachmentType;
  bizId?: string;
  bizType?: GisAttachmentBizType;
  contentType?: string;
  downloadUrl?: string;
  fileExtension?: string;
  fileName?: string;
  fileSize?: number;
  fileUrl?: string;
  ossId?: number | string;
  remark?: string;
  sortOrder?: number;
  status?: string;
  thumbnailUrl?: string;
  watermarkText?: string;
}
~~~

- [x] ✅ **Step 4：实现通用附件 API 和字典**

index.ts 精确实现：

~~~ts
import type { ID, IDS } from '@/api/common';
import type {
  GisAttachmentQuery,
  GisAttachmentUploadParams,
  GisAttachmentVO,
} from './model';

import { alovaInstance } from '@/utils/http';
import { ContentTypeEnum } from '@/utils/http/helper';

enum Api {
  list = '/gis/attachment/list',
  root = '/gis/attachment',
  upload = '/gis/attachment/upload',
}

export function attachmentList(params: GisAttachmentQuery) {
  return alovaInstance.get<GisAttachmentVO[]>(Api.list, { params });
}

export function attachmentUpload(
  params: GisAttachmentUploadParams,
  file: Blob | File,
) {
  const formData = new FormData();
  formData.append('file', file);
  return alovaInstance.postWithMsg<GisAttachmentVO>(Api.upload, formData, {
    headers: { 'Content-Type': ContentTypeEnum.FORM_DATA },
    params,
    timeout: 60_000,
  });
}

export function attachmentDownload(attachmentId: ID) {
  return alovaInstance.get<Blob>(
    Api.root + '/' + attachmentId + '/download',
    {
      isTransformResponse: false,
      responseType: 'blob',
      timeout: 60_000,
    },
  );
}

export function attachmentRemove(attachmentIds: IDS) {
  return alovaInstance.deleteWithMsg<void>(
    Api.root + '/' + attachmentIds,
  );
}
~~~

在 dict-enum.ts 增加：

~~~ts
GIS_ATTACHMENT_TYPE: 'gis_attachment_type',
~~~

在 options.ts 的 gisDictTypes 加入 DictEnum.GIS_ATTACHMENT_TYPE，并导出：

~~~ts
export const gisAttachmentTypeOptions = getDictOptions(
  DictEnum.GIS_ATTACHMENT_TYPE,
);
~~~

- [x] ✅ **Step 5：运行测试确认 GREEN**

Run: Task 1 Step 2 命令。

Expected: 两个测试文件全部 PASS。

- [x] ✅ **Step 6：提交通用附件 API 和字典**

~~~bash
cd ../nanda-gis-web
git add src/api/gis/attachment \
  src/constants/dict-enum.ts \
  src/views/gisControl/_shared/options.ts \
  src/views/gisControl/_shared/__tests__/attachment-api.test.ts \
  src/views/gisControl/_shared/__tests__/options.test.ts
git commit -m "feat(gis): 增加通用附件前端接口"
~~~

---

### Task 2：实现可配置通用附件共享面板

**Files:**
- Create: ../nanda-gis-web/src/views/gisControl/_shared/attachment-panel.vue
- Create: ../nanda-gis-web/src/views/gisControl/_shared/__tests__/attachment-panel.test.ts

**Interfaces:**
- Consumes: Task 1 的通用附件 API、类型和 gisAttachmentTypeOptions。
- Produces: AttachmentPanel，接收 bizType、字符串业务编码 bizId、defaultAttachmentType、allowedAttachmentTypes、可选 fixedAttachmentType 和 accept。

- [x] ✅ **Step 1：编写失败的共享面板契约测试**

~~~ts
import { existsSync, readFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

import { describe, expect, it } from 'vitest';

const panelFile = resolve(
  dirname(fileURLToPath(import.meta.url)),
  '..',
  'attachment-panel.vue',
);
const source = existsSync(panelFile)
  ? readFileSync(panelFile, 'utf8')
  : '';

describe('GIS general attachment panel', () => {
  it('uses general attachment operations and permissions', () => {
    expect(source).toContain('attachmentList');
    expect(source).toContain('attachmentUpload');
    expect(source).toContain('attachmentDownload');
    expect(source).toContain('attachmentRemove');
    expect(source).toContain('gis:attachment:list');
    expect(source).toContain('gis:attachment:upload');
    expect(source).toContain('gis:attachment:download');
    expect(source).toContain('gis:attachment:remove');
    expect(source).toContain('downloadByData');
    expect(source).not.toContain('downloadByUrl');
  });

  it('requires a business code and supports configurable types', () => {
    expect(source).toContain('allowedAttachmentTypes');
    expect(source).toContain('defaultAttachmentType');
    expect(source).toContain('fixedAttachmentType');
    expect(source).toContain('emptyBizIdMessage');
    expect(source).toContain('gisAttachmentTypeOptions');
    expect(source).toContain('附件类型');
    expect(source).toContain('创建时间');
    expect(source).not.toContain('gisControl/home');
    expect(source).not.toContain('src/components/map');
  });
});
~~~

- [x] ✅ **Step 2：运行测试确认 RED**

~~~bash
cd ../nanda-gis-web
pnpm exec vitest run --dom \
  src/views/gisControl/_shared/__tests__/attachment-panel.test.ts
~~~

Expected: FAIL，原因是 attachment-panel.vue 尚不存在。

- [x] ✅ **Step 3：实现共享面板状态和请求逻辑**

组件脚本使用以下接口和状态：

~~~ts
import type {
  GisAttachmentBizType,
  GisAttachmentType,
  GisAttachmentVO,
} from '@/api/gis/attachment/model';
import type { UploadFile } from 'antdv-next';

import { computed, onMounted, ref, watch } from 'vue';

import {
  attachmentDownload,
  attachmentList,
  attachmentRemove,
  attachmentUpload,
} from '@/api/gis/attachment';
import { useAccess } from '@/components/access';
import { downloadByData } from '@/utils/file/download';
import {
  getGisOptionLabel,
  gisAttachmentTypeOptions,
} from './options';

interface Props {
  accept?: string;
  allowedAttachmentTypes: GisAttachmentType[];
  bizId?: string;
  bizType: GisAttachmentBizType;
  defaultAttachmentType: GisAttachmentType;
  emptyBizIdMessage?: string;
  fixedAttachmentType?: GisAttachmentType;
}

const props = withDefaults(defineProps<Props>(), {
  accept: undefined,
  bizId: undefined,
  emptyBizIdMessage: '业务编号为空，无法加载附件',
  fixedAttachmentType: undefined,
});
const { hasAccessByCodes } = useAccess();
const attachments = ref<GisAttachmentVO[]>([]);
const fileList = ref<UploadFile[]>([]);
const filterAttachmentType = ref<GisAttachmentType>();
const uploadAttachmentType = ref(props.defaultAttachmentType);
const loading = ref(false);
const uploading = ref(false);

const uploadTypeOptions = computed(() =>
  gisAttachmentTypeOptions.filter((item) =>
    props.allowedAttachmentTypes.includes(
      item.value as GisAttachmentType,
    ),
  ),
);

async function loadAttachments() {
  if (
    !props.bizId ||
    !hasAccessByCodes(['gis:attachment:list'])
  ) {
    attachments.value = [];
    return;
  }
  loading.value = true;
  try {
    attachments.value = await attachmentList({
      attachmentType:
        props.fixedAttachmentType ?? filterAttachmentType.value,
      bizId: props.bizId,
      bizType: props.bizType,
    });
  } finally {
    loading.value = false;
  }
}

async function handleUpload(file: File) {
  if (!props.bizId) return false;
  const attachmentType =
    props.fixedAttachmentType ?? uploadAttachmentType.value;
  uploading.value = true;
  try {
    await attachmentUpload(
      {
        attachmentType,
        bizId: props.bizId,
        bizType: props.bizType,
      },
      file,
    );
    fileList.value = [];
    await loadAttachments();
  } finally {
    uploading.value = false;
  }
  return false;
}

async function handleDownload(row: GisAttachmentVO) {
  const blob = await attachmentDownload(row.attachmentId);
  downloadByData(
    blob,
    row.fileName || 'attachment-' + row.attachmentId,
  );
}

async function handleRemove(row: GisAttachmentVO) {
  await attachmentRemove([row.attachmentId]);
  await loadAttachments();
}

watch(
  () => [
    props.bizId,
    props.bizType,
    props.defaultAttachmentType,
    props.fixedAttachmentType,
  ],
  () => {
    filterAttachmentType.value = props.fixedAttachmentType;
    uploadAttachmentType.value = props.defaultAttachmentType;
    void loadAttachments();
  },
);
onMounted(loadAttachments);
~~~

- [x] ✅ **Step 4：实现共享面板模板**

模板使用 antdv-next Alert、Button、Popconfirm、Select、Space、Table、Upload。bizId 为空时只显示 warning Alert；非固定模式显示“列表筛选类型”和“上传附件类型”两个 Select。表格列精确包含：

~~~ts
const columns = [
  { dataIndex: 'fileName', title: '文件名称' },
  { dataIndex: 'attachmentType', title: '附件类型', width: 140 },
  { dataIndex: 'fileExtension', title: '扩展名', width: 100 },
  { dataIndex: 'fileSize', title: '文件大小', width: 120 },
  { dataIndex: 'contentType', title: 'MIME类型', width: 160 },
  { dataIndex: 'createTime', title: '创建时间', width: 170 },
  { dataIndex: 'action', title: '操作', width: 150 },
];
~~~

模板核心结构为：

~~~vue
<Alert
  v-if="!bizId"
  :message="emptyBizIdMessage"
  show-icon
  type="warning"
/>
<Alert
  v-else-if="!hasAccessByCodes(['gis:attachment:list'])"
  message="无附件查询权限"
  show-icon
  type="warning"
/>
<div v-else class="space-y-4">
  <Space wrap>
    <Select
      v-if="!fixedAttachmentType"
      v-model:value="filterAttachmentType"
      :options="uploadTypeOptions"
      allow-clear
      placeholder="全部附件类型"
      @change="loadAttachments"
    />
    <Select
      v-if="!fixedAttachmentType"
      v-model:value="uploadAttachmentType"
      :options="uploadTypeOptions"
      placeholder="上传附件类型"
    />
    <Upload
      v-access:code="['gis:attachment:upload']"
      v-model:file-list="fileList"
      :accept="accept"
      :before-upload="handleUpload"
      :show-upload-list="true"
    >
      <Button :loading="uploading" type="primary">上传附件</Button>
    </Upload>
    <Button @click="loadAttachments">刷新</Button>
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
      <template v-if="column.dataIndex === 'action'">
        <Space>
          <action-button
            v-access:code="['gis:attachment:download']"
            @click="handleDownload(record)"
          >
            下载
          </action-button>
          <Popconfirm
            title="确认删除该附件吗？"
            @confirm="handleRemove(record)"
          >
            <action-button
              v-access:code="['gis:attachment:remove']"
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
~~~

- [x] ✅ **Step 5：运行共享面板回归确认 GREEN**

~~~bash
cd ../nanda-gis-web
pnpm exec vitest run --dom \
  src/views/gisControl/_shared/__tests__/attachment-api.test.ts \
  src/views/gisControl/_shared/__tests__/attachment-panel.test.ts \
  src/views/gisControl/_shared/__tests__/options.test.ts
~~~

Expected: 3 个测试文件全部 PASS。

- [x] ✅ **Step 6：提交共享附件面板**

~~~bash
cd ../nanda-gis-web
git add src/views/gisControl/_shared/attachment-panel.vue \
  src/views/gisControl/_shared/__tests__/attachment-panel.test.ts
git commit -m "feat(gis): 增加通用附件共享面板"
~~~

---

### Task 3：将标注详情切换到通用附件协议

**Files:**
- Modify: ../nanda-gis-web/src/api/gis/marker/index.ts
- Modify: ../nanda-gis-web/src/api/gis/marker/model.d.ts
- Modify: ../nanda-gis-web/src/views/gisControl/marker/marker-detail-modal.vue
- Delete: ../nanda-gis-web/src/views/gisControl/marker/marker-attachment-panel.vue
- Modify: ../nanda-gis-web/src/views/gisControl/marker/__tests__/marker-api.test.ts
- Modify: ../nanda-gis-web/src/views/gisControl/marker/__tests__/marker-schema.test.ts

**Interfaces:**
- Consumes: Task 2 的 AttachmentPanel。
- Produces: 使用 markerCode 和固定 MARKER_IMAGE 的标注图片附件页签；marker API/model 不再承载附件能力。

- [x] ✅ **Step 1：修改标注测试约束新协议**

marker-api.test.ts 增加：

~~~ts
expect(markerApi).not.toContain('markerAttachment');
expect(markerApi).not.toContain('/attachments');
expect(markerModel).not.toContain('GisMarkerAttachmentVO');
expect(markerModel).not.toContain('uploadUserId');
expect(markerModel).not.toContain('uploadTime');
~~~

marker-schema.test.ts 增加：

~~~ts
expect(detailSource).toContain(
  "from '../_shared/attachment-panel.vue'",
);
expect(detailSource).toContain(':biz-id="detail.markerCode"');
expect(detailSource).toContain('biz-type="MARKER"');
expect(detailSource).toContain(
  'fixed-attachment-type="MARKER_IMAGE"',
);
expect(detailSource).toContain('accept=".jpg,.jpeg,.png"');
expect(detailSource).not.toContain('MarkerAttachmentPanel');
~~~

- [x] ✅ **Step 2：运行标注测试确认 RED**

~~~bash
cd ../nanda-gis-web
pnpm exec vitest run --dom \
  src/views/gisControl/marker/__tests__/marker-api.test.ts \
  src/views/gisControl/marker/__tests__/marker-schema.test.ts
~~~

Expected: FAIL，原因是旧附件 API、模型、组件和权限仍存在，详情仍传 markerId。

- [x] ✅ **Step 3：移除 marker API 和 model 的旧附件能力**

从 marker/index.ts 删除 GisMarkerAttachmentVO import、Api.attachments、Api.attachmentDownload、四个 markerAttachment* 方法和不再使用的 ContentTypeEnum import。从 marker/model.d.ts 删除整个 GisMarkerAttachmentVO 接口，其他标注、处理记录和地图辅助类型保持不变。

- [x] ✅ **Step 4：标注详情接入共享面板并删除旧组件**

~~~vue
<TabPane key="attachments" tab="图片附件">
  <AttachmentPanel
    accept=".jpg,.jpeg,.png"
    :allowed-attachment-types="['MARKER_IMAGE']"
    :biz-id="detail.markerCode"
    biz-type="MARKER"
    default-attachment-type="MARKER_IMAGE"
    empty-biz-id-message="标注编号为空，无法加载附件"
    fixed-attachment-type="MARKER_IMAGE"
  />
</TabPane>
~~~

import 使用 ../_shared/attachment-panel.vue，删除 marker-attachment-panel.vue，不保留兼容包装。

- [x] ✅ **Step 5：运行标注和共享附件回归确认 GREEN**

~~~bash
cd ../nanda-gis-web
pnpm exec vitest run --dom \
  src/views/gisControl/_shared/__tests__/attachment-api.test.ts \
  src/views/gisControl/_shared/__tests__/attachment-panel.test.ts \
  src/views/gisControl/marker/__tests__/marker-api.test.ts \
  src/views/gisControl/marker/__tests__/marker-schema.test.ts
~~~

Expected: 4 个测试文件全部 PASS。

- [x] ✅ **Step 6：提交标注附件前端重构**

~~~bash
cd ../nanda-gis-web
git add -A src/api/gis/marker src/views/gisControl/marker
git commit -m "refactor(gis): 重构标注附件前端协议"
~~~

---

### Task 4：接入地图弹窗六类业务附件页签

**Files:**
- Modify: ../nanda-gis-web/src/views/gisControl/map-popup-simulator/popup-config.ts
- Modify: ../nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue
- Modify: ../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts
- Modify: ../nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts

**Interfaces:**
- Consumes: Task 2 的共享附件面板和 GisAttachmentType。
- Produces: MapPopupAttachmentConfig、六类业务附件配置、基于 config.codeField 的附件业务编码和真实附件页签。

- [x] ✅ **Step 1：编写失败的地图弹窗附件测试**

map-popup-base-config.test.ts 增加：

~~~ts
it('declares general attachment behavior for popup types', () => {
  expect(MAP_POPUP_CONFIGS.MARKER.attachment).toEqual({
    accept: '.jpg,.jpeg,.png',
    allowedTypes: ['MARKER_IMAGE'],
    defaultType: 'MARKER_IMAGE',
    fixedType: 'MARKER_IMAGE',
  });
  expect(MAP_POPUP_CONFIGS.ENTERPRISE.attachment.defaultType).toBe(
    'ENTERPRISE_ATTACHMENT',
  );
  for (const bizType of [
    'MONITOR_DEVICE',
    'OUTFALL',
    'PIPELINE',
    'PIPELINE_NODE',
  ] as const) {
    expect(MAP_POPUP_CONFIGS[bizType].attachment.defaultType).toBe(
      'OTHER',
    );
  }
});
~~~

map-popup-base-drawer.test.ts 增加：

~~~ts
it('renders the general attachment panel with a business code', () => {
  expect(source).toContain(
    "from '../_shared/attachment-panel.vue'",
  );
  expect(source).toContain('const attachmentBizId = computed');
  expect(source).toContain('config.value?.codeField');
  expect(source).toContain('detailRecord.value[codeField]');
  expect(source).toContain('detail.value?.code');
  expect(source).toContain("tab.key === 'attachments'");
  expect(source).toContain(':biz-id="attachmentBizId"');
  expect(source).not.toContain('MarkerAttachmentPanel');
});
~~~

- [x] ✅ **Step 2：运行地图弹窗测试确认 RED**

~~~bash
cd ../nanda-gis-web
pnpm exec vitest run --dom \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts
~~~

Expected: FAIL，原因是没有附件配置，抽屉仍只对 MARKER 渲染旧面板并传 detail.bizId。

- [x] ✅ **Step 3：扩展地图弹窗附件配置**

popup-config.ts 增加：

~~~ts
import type { GisAttachmentType } from '@/api/gis/attachment/model';

export interface MapPopupAttachmentConfig {
  accept?: string;
  allowedTypes: GisAttachmentType[];
  defaultType: GisAttachmentType;
  fixedType?: GisAttachmentType;
}
~~~

在现有 MapPopupTypeConfig 的字段列表中新增：

~~~ts
attachment: MapPopupAttachmentConfig;
~~~

配置精确规则：

- MARKER：accept=.jpg,.jpeg,.png，allowedTypes=[MARKER_IMAGE]，defaultType 和 fixedType 均为 MARKER_IMAGE。
- ENTERPRISE：allowedTypes=[ENTERPRISE_ATTACHMENT, INTERNAL_MATERIAL, EXTERNAL_FILE, OTHER]，defaultType=ENTERPRISE_ATTACHMENT。
- MONITOR_DEVICE、OUTFALL、PIPELINE、PIPELINE_NODE：allowedTypes=[INTERNAL_MATERIAL, EXTERNAL_FILE, OTHER]，defaultType=OTHER。

- [x] ✅ **Step 4：抽屉按业务编码渲染共享附件面板**

~~~ts
import AttachmentPanel from '../_shared/attachment-panel.vue';

const attachmentBizId = computed(() => {
  const codeField = config.value?.codeField;
  const value = codeField
    ? detailRecord.value[codeField] ?? detail.value?.code
    : detail.value?.code;
  return value === null || value === undefined || value === ''
    ? undefined
    : String(value);
});
~~~

~~~vue
<AttachmentPanel
  v-else-if="tab.key === 'attachments' && config.attachment"
  :accept="config.attachment.accept"
  :allowed-attachment-types="config.attachment.allowedTypes"
  :biz-id="attachmentBizId"
  :biz-type="detail.bizType"
  :default-attachment-type="config.attachment.defaultType"
  :empty-biz-id-message="
    config.popupTypeName + '编号为空，无法加载附件'
  "
  :fixed-attachment-type="config.attachment.fixedType"
/>
~~~

移除 MarkerAttachmentPanel import。标注处理记录继续只对 MARKER 渲染，其他页签逻辑保持不变。

- [x] ✅ **Step 5：运行地图弹窗和共享附件回归确认 GREEN**

~~~bash
cd ../nanda-gis-web
pnpm exec vitest run --dom \
  src/views/gisControl/_shared/__tests__/attachment-api.test.ts \
  src/views/gisControl/_shared/__tests__/attachment-panel.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts \
  src/views/gisControl/marker/__tests__/marker-api.test.ts \
  src/views/gisControl/marker/__tests__/marker-schema.test.ts
~~~

Expected: 6 个测试文件全部 PASS。

- [x] ✅ **Step 6：提交地图弹窗附件接入**

~~~bash
cd ../nanda-gis-web
git add src/views/gisControl/map-popup-simulator
git commit -m "feat(gis): 接入地图弹窗通用附件"
~~~

---

### Task 5：前端验证、治理文档和最终收口

**Files:**
- Modify: docs/superpowers/GIS-DESIGN-CHANGES.md
- Modify: docs/superpowers/gis-phase2/README.md
- Modify: docs/superpowers/GIS-INTEGRATION-PITFALLS.md
- Modify: .codex/skills/gis/SKILL.md
- Modify: docs/superpowers/plans/2026-07-13-gis-general-attachment-frontend-refactor.md

**Interfaces:**
- Consumes: Tasks 1-4 的实际前端提交和验证结果。
- Produces: 无旧协议残留、聚焦测试通过、类型检查记录和已收口治理文档。

- [x] ✅ **Step 1：运行完整聚焦测试**

~~~bash
cd ../nanda-gis-web
pnpm exec vitest run --dom \
  src/views/gisControl/_shared/__tests__/attachment-api.test.ts \
  src/views/gisControl/_shared/__tests__/attachment-panel.test.ts \
  src/views/gisControl/_shared/__tests__/options.test.ts \
  src/views/gisControl/marker/__tests__/marker-api.test.ts \
  src/views/gisControl/marker/__tests__/marker-schema.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-config.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-base-drawer.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-formatters.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/map-popup-pipeline-node-columns.test.ts
~~~

Expected: 所列 9 个测试文件、42 个测试全部 PASS，输出无失败测试。

- [x] ✅ **Step 2：执行旧协议静态清理检查**

~~~bash
cd ../nanda-gis-web
rg -n -S --glob '!**/__tests__/**' \
  'GisMarkerAttachmentVO|markerAttachment|gis:marker:attachment|marker-attachment-panel|/gis/marker/.*/attachments' \
  src/api/gis src/views/gisControl
~~~

Expected: 无输出。负向契约测试和历史文档不纳入生产代码扫描范围。

- [x] ✅ **Step 3：执行类型检查和聚焦 ESLint**

~~~bash
cd ../nanda-gis-web
pnpm typecheck
~~~

若全量类型检查仍存在项目既有非 GIS 基线错误，保留完整输出并执行：

~~~bash
pnpm exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg -n \
  'src/api/gis/(attachment|marker)|src/views/gisControl/(_shared/attachment-panel|marker|map-popup-simulator)|src/constants/dict-enum'
~~~

Expected: 本次附件相关路径无类型错误输出。

~~~bash
pnpm exec eslint \
  src/api/gis/attachment/index.ts \
  src/api/gis/attachment/model.d.ts \
  src/api/gis/marker/index.ts \
  src/api/gis/marker/model.d.ts \
  src/constants/dict-enum.ts \
  src/views/gisControl/_shared/attachment-panel.vue \
  src/views/gisControl/_shared/options.ts \
  src/views/gisControl/marker/marker-detail-modal.vue \
  src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
  src/views/gisControl/map-popup-simulator/popup-config.ts
~~~

Expected: 目标文件无 ESLint error。

- [x] ✅ **Step 4：检查两个仓库差异格式**

~~~bash
git -C ../nanda-gis-web diff --check
git diff --check
~~~

Expected: 两个命令均无输出。

- [x] ✅ **Step 5：更新设计变更、二期台账和开发复盘**

必须写入：

- GIS-CHANGE-0060 改为 ✅ 已处理，记录设计、计划、前端实现提交和测试结果。
- 二期台账补齐计划链接、前端提交、验证数量和完成状态。
- GIS-INTEGRATION-PITFALLS.md 按“现象 → 根因 → 解决方案 → 相关文件”记录地图详情主键不能直接作为附件 bizId，必须使用 config.codeField 业务编码。
- .codex/skills/gis/SKILL.md 追加通用附件前端接入进度和业务编码约束。
- 将本计划所有完成项改为 - [x] ✅。

- [x] ✅ **Step 6：提交后端治理文档收口**

~~~bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md \
  docs/superpowers/gis-phase2/README.md \
  docs/superpowers/GIS-INTEGRATION-PITFALLS.md \
  .codex/skills/gis/SKILL.md \
  docs/superpowers/plans/2026-07-13-gis-general-attachment-frontend-refactor.md
git commit -m "docs(gis): 收口通用附件前端改造"
~~~

- [x] ✅ **Step 7：最终状态核对**

~~~bash
git -C ../nanda-gis-web status --short
git status --short
git -C ../nanda-gis-web log -5 --oneline
git log -4 --oneline
~~~

Expected: 两个仓库工作区均无未提交变更；前端日志包含 API、共享面板、标注重构和地图弹窗接入提交，后端日志包含设计、计划和文档收口提交。

## 计划自检

- 规格覆盖：Task 1 覆盖 API、模型和字典；Task 2 覆盖共享面板；Task 3 覆盖标注详情；Task 4 覆盖地图弹窗六类业务；Task 5 覆盖验证和治理文档。
- 类型一致：所有附件调用统一使用 GisAttachmentBizType、字符串业务编码 bizId 和 GisAttachmentType。
- 数据流一致：标注使用 markerCode；地图弹窗使用 detailRecord[config.codeField]，不使用数字 detail.bizId。
- 权限一致：生产代码只使用 gis:attachment:list/upload/download/remove。
- 范围一致：不修改真实地图、普通业务详情弹窗、缩略图、水印、在线预览或后端接口。
- 无占位：计划没有未决占位、模糊执行描述或未定义接口。
