# GIS 附件 URL 与缩略图 OSS ID 调整设计

## 背景

GIS 通用附件已经统一到 `gis_attachment`，但当前模型仍保存 `file_url`、`thumbnail_url`，前端附件列表也展示 MIME 类型列。后续 URL 应统一来自 OSS 翻译组件或 OSS 查询 API，附件自身只保存 OSS 对象标识。

## 目标

- 后端附件持久化移除 `file_url`、`thumbnail_url`，新增 `thumbnail_oss_id`。
- 附件 VO 保留 `ossId`、`thumbnailOssId`；如需 URL，仅通过 `@Translation(type = TransConstant.OSS_ID_TO_URL, mapper = "...")` 派生。
- 前端附件列表移除 MIME 类型列，操作列固定在右侧。
- 前端附件类型移除持久化 URL 字段，新增 `thumbnailOssId`；下载继续走 `/gis/attachment/{id}/download`，缩略图/预览 URL 通过 `ossInfo` 查询。

## 后端设计

- `GisAttachment` 删除 `fileUrl`、`thumbnailUrl` 字段，增加 `thumbnailOssId`。
- `GisAttachmentVo` 删除 `contentType`、`downloadUrl` 对外列表字段，增加 `thumbnailOssId`；`fileUrl` 和 `thumbnailUrl` 仅为翻译派生字段，不参与持久化映射。
- `GisAttachmentServiceImpl` 上传时不再从 `SysOssVo.url` 写入附件实体；下载 URL 不再由服务手工拼接。
- `script/sql/gis.sql` 同步删除 URL 列并增加缩略图 OSS ID 索引。
- 新增升级 SQL 删除旧 URL 列、增加 `thumbnail_oss_id`，兼容已存在列的环境。

## 前端设计

- `GisAttachmentVO` 移除 `fileUrl`、`thumbnailUrl`、`contentType`、`downloadUrl`，新增 `thumbnailOssId`。
- 附件列表列集合改为文件名称、附件类型、扩展名、文件大小、创建时间、操作。
- 操作列设置 `fixed: 'right'`，表格横向滚动宽度随列数收敛。
- 共享附件 API 增加 `attachmentResolveUrl(ossId)`，内部复用 `ossInfo`，用于需要按 OSS ID 获取访问 URL 的前端场景。

## 验收

- 后端附件服务测试证明上传不保存 URL、VO URL 使用翻译注解、缩略图 OSS ID 字段存在。
- 前端附件 API/面板测试证明模型不再声明 URL 字段，列表无 MIME 列，操作列固定。
- 后端目标测试、前端 GIS 附件聚焦测试和静态扫描通过。
