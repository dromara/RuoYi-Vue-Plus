# GIS 二期第 9 步标注图片后端设计

## 背景

GIS 二期第 7 步已完成用户标注点主表、基础 CRUD、状态管理和地图接口集成，第 8 步已完成标注处理记录后端接口。二期需求中仍要求“标注图片上传、预览、下载、删除”和“图片访问需要鉴权，不允许通过裸 URL 越权访问”。

当前用户已明确 GIS 二期前端地图和移动端页面由人工处理，因此本步只建设标注图片后端闭环，不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮、弹窗或移动端页面代码。

## 目标

- 新增 `gis_marker_attachment` 标注图片表。
- 新增标注图片 Entity、BO、VO、Mapper、Service 和 Controller 接口。
- 复用系统 `ISysOssService` 上传、下载和删除 OSS 对象。
- 支持按标注点查询图片列表。
- 支持给标注点上传 JPEG/PNG 图片。
- 支持通过 GIS 标注权限下载图片。
- 支持删除标注图片并同步删除对应 OSS 对象。
- 限制单个标注点最多 9 张图片，单张图片最大 2MB。
- 补齐菜单按钮权限 SQL、阶段台账、全局设计变更和目标测试。

## 非目标

- 不实现前端地图弹窗、移动端标注页面、图片上传组件或图片预览组件。
- 不实现客户端图片压缩；后端只按上传后的文件大小做限制。
- 不实现真实图片水印绘制、EXIF 解析或缩略图生成。
- 不新增独立附件存储服务，继续复用系统 OSS 能力。
- 不修改系统通用 `/resource/oss` 接口协议。
- 不新增完整标注可见范围组合策略，继续通过 `IGisMarkerService.queryById(markerId)` 复用标注点查询侧权限和存在性校验。
- 不把附件对象纳入地图图层、地图检索或地图详情协议。

## 方案选择

采用“`gis_marker_attachment` 业务表 + 系统 OSS 存储 + GIS 鉴权下载接口”的方案。

原因：

- `sys_oss` 只描述文件对象，不知道文件属于哪个标注点，也不能表达每个标注点 9 张图片的业务限制。
- 仅返回 OSS 裸 URL 无法满足“无权限用户不可查看图片”的要求。
- GIS 业务表可保存 `markerId`、`ossId`、上传人、排序、水印文本等业务字段，下载时先校验标注点权限，再委托 `ISysOssService.download(ossId)` 返回文件内容。

## 数据模型

### `gis_marker_attachment` 标注图片

用于保存标注点现场图片和对应 OSS 对象关系。

字段设计：

- `attachment_id`：标注图片 ID，主键。
- `marker_id`：标注点 ID。
- `oss_id`：系统 OSS 对象 ID。
- `file_name`：文件名称，使用 OSS 原始文件名。
- `file_url`：文件地址，仅保存 OSS 上传后地址，接口列表不作为唯一鉴权入口。
- `thumbnail_url`：缩略图地址，本步预留，默认与 `file_url` 一致或为空。
- `file_size`：文件大小，单位字节。
- `content_type`：文件 MIME 类型。
- `watermark_text`：水印文本，本步只记录默认水印文本，不做图片绘制。
- `upload_user_id`：上传人 ID。
- `upload_time`：上传时间。
- `sort_order`：排序号。
- `status`：状态，沿用 GIS 通用状态，`0` 正常、`1` 禁用。
- `remark`：备注。
- `create_dept`、`create_by`、`create_time`、`update_by`、`update_time`、`del_flag`：通用审计与逻辑删除字段。

索引设计：

- `idx_gis_marker_attachment_marker_id (marker_id)`：标注点维度查询。
- `idx_gis_marker_attachment_oss_id (oss_id)`：OSS 对象维度查询。
- `idx_gis_marker_attachment_upload_user (upload_user_id)`：上传人维度查询。

本步不增加数据库外键，保持与现有 GIS 业务表一致，通过服务层校验标注点和 OSS 对象关系。

## 后端分层

- `GisMarkerAttachment`：实体对象，对应 `gis_marker_attachment`。
- `GisMarkerAttachmentBo`：查询和删除业务对象，承载 `markerId`、`attachmentId`、`status` 等字段。
- `GisMarkerAttachmentVo`：响应对象，返回图片业务字段和 `downloadUrl`。
- `GisMarkerAttachmentMapper`：继承 `BaseMapperPlus<GisMarkerAttachment, GisMarkerAttachmentVo>`。
- `IGisMarkerAttachmentService`：标注图片服务接口。
- `GisMarkerAttachmentServiceImpl`：服务实现，校验标注点、校验图片、调用 OSS、写附件记录和删除附件。
- `GisMarkerAttachmentController`：提供 `/gis/marker/{markerId}/attachments`、`/gis/marker/attachments/{attachmentId}/download` 和 `/gis/marker/attachments/{attachmentIds}`。

## 接口设计

### 标注图片列表

`GET /gis/marker/{markerId}/attachments`

权限：`gis:marker:attachment:list`

返回：`R<List<GisMarkerAttachmentVo>>`。

规则：

- `markerId` 必填。
- 调用 `IGisMarkerService.queryById(markerId)` 校验标注点存在和访问权限。
- 只返回未逻辑删除记录，按 `sortOrder`、`attachmentId` 升序返回。
- `downloadUrl` 返回 GIS 鉴权下载路径：`/gis/marker/attachments/{attachmentId}/download`。

### 上传标注图片

`POST /gis/marker/{markerId}/attachments`

权限：`gis:marker:attachment:upload`

请求：`multipart/form-data`，字段名为 `file`。

返回：`R<GisMarkerAttachmentVo>`。

规则：

- `markerId` 必填。
- 上传前校验标注点存在和访问权限。
- 文件不能为空。
- 只允许 JPEG 和 PNG：
  - MIME 类型允许 `image/jpeg`、`image/png`。
  - 文件后缀允许 `.jpg`、`.jpeg`、`.png`。
- 单张图片最大 2MB，按 `MultipartFile.getSize()` 校验。
- 单个标注点最多 9 张图片，上传前统计当前标注点图片数量。
- 上传时构造 `SysOssExt`：
  - `bizType = "gis_marker_attachment"`。
  - `refType = "GIS_MARKER"`。
  - `refId = markerId`。
  - `source = "gis"`。
  - `isTemp = false`。
- 调用 `ISysOssService.upload(file, ossExt)` 获得 `SysOssVo`。
- 写入 `gis_marker_attachment`，`ossId` 使用 `SysOssVo.ossId`。
- `watermarkText` 默认保存为：`标注点：{markerName}；上传时间：{uploadTime}；坐标：{longitude},{latitude}`。
- 上传记录保存失败时，尝试调用 `ISysOssService.deleteWithValidByIds(List.of(ossId), true)` 清理已上传 OSS 对象。

### 下载标注图片

`GET /gis/marker/attachments/{attachmentId}/download`

权限：`gis:marker:attachment:download`

返回：`ResponseEntity<byte[]>`。

规则：

- `attachmentId` 必填。
- 查询附件记录，不存在时抛出 `ServiceException("标注图片不存在")`。
- 通过附件的 `markerId` 调用 `IGisMarkerService.queryById(markerId)` 校验标注点存在和访问权限。
- 校验通过后调用 `ISysOssService.download(ossId)` 返回文件。
- 外部调用方不应绕过 GIS 下载接口直接依赖 `fileUrl`。

### 删除标注图片

`DELETE /gis/marker/attachments/{attachmentIds}`

权限：`gis:marker:attachment:remove`

返回：`R<Void>`。

规则：

- `attachmentIds` 必填。
- 对每条附件记录校验存在。
- 对每条附件记录通过 `IGisMarkerService.queryById(markerId)` 校验标注点访问权限。
- 先删除业务附件记录，再调用 `ISysOssService.deleteWithValidByIds(ossIds, true)` 删除 OSS 对象。
- 若 OSS 删除失败，业务删除结果仍以附件记录删除为准，错误由日志保留；本步不实现异步重试。

## 校验与错误处理

- 标注点 ID 为空：`ServiceException("标注点ID不能为空")`。
- 标注点不存在或无权访问：`ServiceException("标注点不存在或无权访问")`。
- 上传文件不能为空：`ServiceException("上传文件不能为空")`。
- 标注图片格式不正确：`ServiceException("标注图片格式不正确")`。
- 标注图片大小不能超过2MB：`ServiceException("标注图片大小不能超过2MB")`。
- 标注图片数量不能超过9张：`ServiceException("标注图片数量不能超过9张")`。
- 标注图片保存失败：`ServiceException("标注图片保存失败")`。
- 标注图片不存在：`ServiceException("标注图片不存在")`。

## 权限与安全

本步实现三层边界：

1. Controller 权限码控制入口能力。
2. 标注图片服务通过 `IGisMarkerService.queryById(markerId)` 复用标注点查询侧权限和存在性校验。
3. 下载只提供 GIS 业务接口，先校验附件和标注点，再委托 `ISysOssService.download(ossId)`。

`GisMarkerAttachmentVo.fileUrl` 仅作为后端 OSS 结果记录和兼容字段，不作为前端或移动端的推荐访问入口。前端和移动端应使用 `downloadUrl` 访问图片。

## SQL 与配置

`script/sql/gis.sql` 追加：

- `gis_marker_attachment` 表结构。
- `sys_menu` 增加标注图片按钮权限：
  - `gis:marker:attachment:list`
  - `gis:marker:attachment:upload`
  - `gis:marker:attachment:download`
  - `gis:marker:attachment:remove`

本步不新增系统字典。

## 验证策略

- 策略测试覆盖：
  - 标注图片 Controller 路径、HTTP 方法和权限码。
  - 标注图片 Entity、BO、VO、Mapper、Service 契约。
  - `gis.sql` 包含 `gis_marker_attachment` 表和按钮权限。
- 服务测试覆盖：
  - 上传成功会校验标注点、调用 OSS、写入附件记录并返回 `downloadUrl`。
  - 上传时限制空文件、非 JPEG/PNG、超过 2MB、超过 9 张。
  - 下载会先校验附件和标注点，再调用 OSS 下载。
  - 删除会先校验附件和标注点，再删除业务记录并调用 OSS 删除。
  - 保存业务记录失败时会清理已上传 OSS 对象。
- 最终运行 `git diff --check` 和 GIS 后端目标 Maven 测试。
