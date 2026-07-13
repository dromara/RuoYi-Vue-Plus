# GIS 通用附件前端改造设计

## 1. 背景

后端已经将标注专用附件重构为 `gis_attachment` 通用附件能力，接口统一为 `/gis/attachment`，使用 `bizType + String bizId + attachmentType` 关联企业、排口、应急池、河道、水利设施、管网、管网节点、监测设备和标注点等业务对象。

当前前端仓库 `../nanda-gis-web` 仍保留旧的 `GisMarkerAttachmentVO`、`markerAttachment*` 方法、`/gis/marker/{markerId}/attachments` 路由和 `gis:marker:attachment:*` 权限。地图弹窗模拟页虽然已经为企业、排口、管网、管网节点、监测设备和标注点配置附件页签，但只有标注点真正渲染旧附件面板，其余业务仍为占位内容。

本次需要同步前端协议，并把附件面板抽为可配置的共享能力。

## 2. 目标

- 新增通用附件 API、模型和共享附件面板。
- 标注详情继续提供图片附件功能，但改用标注业务编码和 `MARKER_IMAGE` 类型。
- 地图弹窗模拟页的企业、排口、管网、管网节点、监测设备和标注点附件页签统一接入真实通用附件接口。
- 附件列表支持业务类型筛选，上传时按当前业务允许范围选择附件类型。
- 前端权限统一为 `gis:attachment:list/upload/download/remove`。
- 删除前端旧标注附件模型、函数、组件名、接口路径和权限码。

## 3. 范围

### 3.1 本次包含

- `src/api/gis/attachment` 通用附件 API 与类型。
- `src/constants/dict-enum.ts` 和 `_shared/options.ts` 的 `gis_attachment_type` 字典接入。
- `_shared/attachment-panel.vue` 通用附件面板。
- 标注详情附件页签改造。
- 地图弹窗模拟页六类业务附件页签改造。
- 相关 Vitest、类型检查和静态旧引用检查。

### 3.2 本次不包含

- 不修改真实 GIS 首页、一张图、Mars3D 或 `src/components/map`。
- 不为企业、排口、管网等普通后台 CRUD 详情弹窗新增附件页签；当前接入范围为标注详情和地图弹窗模拟页。
- 不实现缩略图生成、图片裁剪、水印绘制、批量上传、在线预览或附件编辑。
- 不新增前端静态路由、菜单 SQL 或后端接口。

## 4. 方案比较

### 4.1 方案 A：可配置共享附件面板（采用）

建立一个通用 API 和一个共享面板，通过业务类型、业务编码、默认附件类型、固定附件类型和允许附件类型控制行为。标注固定为图片，其他业务允许选择附件用途。

优点是前后端模型一致、页面复用度高、权限和错误处理集中；新增业务只需传入配置。缺点是共享面板 props 和地图弹窗配置需要明确约束。

### 4.2 方案 B：所有业务固定单一附件类型

每种业务只配置一个附件类型，组件不显示上传类型选择。

实现简单，但不能区分内部资料、对外文件和其他附件，无法完整使用后端业务类型模型。

### 4.3 方案 C：每种业务维护独立附件面板

企业、排口、管网等分别建立组件和 API 包装。

局部定制自由，但会复制上传、列表、下载、删除、权限和格式化逻辑，后续维护成本高。

## 5. API 与类型设计

新增：

```text
src/api/gis/attachment/index.ts
src/api/gis/attachment/model.d.ts
```

模型定义：

```ts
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
```

API 方法：

```ts
attachmentList(params)
attachmentUpload(params, file)
attachmentDownload(attachmentId)
attachmentRemove(attachmentIds)
```

路径精确对应后端：

- `GET /gis/attachment/list`
- `POST /gis/attachment/upload`
- `GET /gis/attachment/{attachmentId}/download`
- `DELETE /gis/attachment/{attachmentIds}`

上传使用 `FormData`，文件放在 `file` 字段，`bizType`、`bizId`、`attachmentType` 作为查询参数提交，避免依赖浏览器对 multipart 文本字段的隐式转换。

## 6. 字典设计

在 `DictEnum` 增加：

```ts
GIS_ATTACHMENT_TYPE: 'gis_attachment_type'
```

在 `_shared/options.ts` 导出稳定数组引用：

```ts
export const gisAttachmentTypeOptions = getDictOptions(
  DictEnum.GIS_ATTACHMENT_TYPE,
);
```

通用面板使用该字典展示附件类型，但上传允许类型仍由 props 限制，不能因为字典返回全部值而让普通业务上传 `MARKER_IMAGE`。

## 7. 通用附件面板设计

新增 `src/views/gisControl/_shared/attachment-panel.vue`。

核心 props：

```ts
interface Props {
  accept?: string;
  allowedAttachmentTypes: GisAttachmentType[];
  bizId?: string;
  bizType: GisAttachmentBizType;
  defaultAttachmentType: GisAttachmentType;
  emptyBizIdMessage?: string;
  fixedAttachmentType?: GisAttachmentType;
}
```

行为约束：

- `bizId` 是业务编码，不接受业务主键。
- `fixedAttachmentType` 有值时隐藏上传类型选择，并使用固定类型查询和上传。
- 非固定模式显示附件类型筛选和上传类型选择。
- 筛选选择“全部”时列表请求不传 `attachmentType`。
- 列表展示文件名称、附件类型、扩展名、文件大小、MIME 类型、创建时间和操作。
- 下载始终调用鉴权下载接口并通过 `downloadByData` 保存 Blob，不直接使用 `fileUrl` 或 `downloadUrl`。
- 删除后重新加载列表；业务编码变化时清空旧数据并重新查询。
- `bizId` 为空时显示 `Alert`，禁用上传和刷新，不调用附件接口。
- 权限统一使用 `gis:attachment:upload`、`gis:attachment:download`、`gis:attachment:remove`；列表由页面加载且后端继续校验 `gis:attachment:list`。

## 8. 业务配置

### 8.1 标注详情

标注详情传入：

```text
bizType = MARKER
bizId = detail.markerCode
fixedAttachmentType = MARKER_IMAGE
defaultAttachmentType = MARKER_IMAGE
allowedAttachmentTypes = [MARKER_IMAGE]
accept = .jpg,.jpeg,.png
```

页签继续显示“图片附件”。标注编码为空时提示“标注编号为空，无法加载附件”。旧 `markerId` 不再用于附件请求。

### 8.2 地图弹窗模拟页

扩展 `MapPopupTypeConfig`，增加可选的附件配置：

```ts
interface MapPopupAttachmentConfig {
  accept?: string;
  allowedTypes: GisAttachmentType[];
  defaultType: GisAttachmentType;
  fixedType?: GisAttachmentType;
}
```

业务配置：

| 业务 | 默认类型 | 允许类型 |
| --- | --- | --- |
| 标注 | `MARKER_IMAGE` | 固定 `MARKER_IMAGE` |
| 企业 | `ENTERPRISE_ATTACHMENT` | `ENTERPRISE_ATTACHMENT`、`INTERNAL_MATERIAL`、`EXTERNAL_FILE`、`OTHER` |
| 排口 | `OTHER` | `INTERNAL_MATERIAL`、`EXTERNAL_FILE`、`OTHER` |
| 管网 | `OTHER` | `INTERNAL_MATERIAL`、`EXTERNAL_FILE`、`OTHER` |
| 管网节点 | `OTHER` | `INTERNAL_MATERIAL`、`EXTERNAL_FILE`、`OTHER` |
| 监测设备 | `OTHER` | `INTERNAL_MATERIAL`、`EXTERNAL_FILE`、`OTHER` |

地图详情接口中的 `detail.bizId` 仍可能是业务主键，不能直接传给附件接口。附件业务编码按以下优先级取得：

1. `detailRecord[config.codeField]`
2. `detail.code`
3. 无值时停止请求并显示当前业务编号缺失提示

## 9. 数据流

```text
标注详情或地图弹窗
  -> 根据业务配置取得 bizType 和业务编码
  -> 通用附件面板加载 GET /gis/attachment/list
  -> 用户选择附件用途并上传 POST /gis/attachment/upload
  -> 上传成功后刷新列表
  -> 下载 GET /gis/attachment/{id}/download
  -> 删除 DELETE /gis/attachment/{ids} 后刷新列表
```

## 10. 错误处理

- 业务编码为空：组件内显示明确提示，不发请求。
- 上传、列表、下载、删除请求错误：沿用全局 HTTP 错误提示；组件必须在 `finally` 中恢复 loading 状态。
- 上传成功：清空 Upload 文件列表并刷新附件列表。
- 字典尚未加载：Select 使用稳定 options 数组引用，加载完成后自动更新，不在 setup 阶段同步读取默认项。
- 标注文件类型：前端 `accept` 只作为选择提示，最终格式、大小和数量仍以后端校验为准。

## 11. 测试设计

采用 TDD，先修改或新增测试并确认旧实现失败。

### 11.1 通用附件 API 契约

新增 `src/views/gisControl/_shared/__tests__/attachment-api.test.ts`，约束：

- 四个新接口路径和 HTTP 方法。
- `GisAttachmentVO` 包含 `bizType`、字符串 `bizId`、`attachmentType`、`fileExtension`，并通过 `BaseEntity` 继承 `createTime`。
- 不再出现 `GisMarkerAttachmentVO`、`markerId`、`uploadUserId`、`uploadTime`。

### 11.2 通用面板契约

新增 `src/views/gisControl/_shared/__tests__/attachment-panel.test.ts`，约束：

- 使用通用附件 API 和四项新权限。
- 使用 `downloadByData` 下载 Blob。
- 支持固定类型、允许类型、筛选和业务编码为空提示。
- 不依赖地图首页或 `src/components/map`。

### 11.3 标注详情回归

更新 `marker-api.test.ts` 和 `marker-schema.test.ts`，约束：

- marker API 和 model 不再声明附件能力。
- 标注详情使用共享附件面板、`markerCode` 和固定 `MARKER_IMAGE`。
- 旧标注附件组件、权限和路由不存在。

### 11.4 地图弹窗回归

更新 `map-popup-base-config.test.ts` 和 `map-popup-base-drawer.test.ts`，约束：

- 六类业务附件配置完整。
- 企业默认 `ENTERPRISE_ATTACHMENT`，标注固定 `MARKER_IMAGE`，其余默认 `OTHER`。
- 附件面板使用 `config.codeField` 对应业务编码，不使用 `detail.bizId` 主键。
- 所有已有附件页签渲染共享附件面板。

## 12. 验收标准

- 标注详情可以通过新接口查询、上传、下载和删除图片。
- 地图弹窗中企业、排口、管网、管网节点、监测设备和标注附件页签可以加载真实附件数据。
- 非标注业务可选择允许范围内的附件业务类型。
- 前端 GIS 目录不再出现旧标注附件模型、函数、接口路径和权限码。
- 聚焦 Vitest 全部通过。
- GIS 相关路径类型检查无新增错误。
- `git diff --check` 无输出。
