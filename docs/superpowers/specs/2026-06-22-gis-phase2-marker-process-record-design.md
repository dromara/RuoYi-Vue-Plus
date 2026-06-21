# GIS 二期第 8 步标注处理记录后端设计

## 背景

GIS 二期第 7 步已完成用户标注点主表、基础 CRUD、状态更新接口，并将标注点接入地图图层、检索和要素详情。第 7 步刻意未实现 `gis_marker_process_record`，但设计中已要求后续处理记录模块落地后收紧状态流转并记录处理过程。

当前用户已明确要求 GIS 二期前端地图和移动端页面由人工处理，因此本步只建设后端处理记录闭环，不修改 `nanda-gis-web`。

## 目标

- 新增 `gis_marker_process_record` 标注处理记录表。
- 新增处理记录 Entity、BO、VO、Mapper、Service 和 Controller 接口。
- 支持按标注点查询处理记录列表。
- 支持给标注点新增处理记录，并同步更新标注点处理状态。
- 让 `/gis/marker/status` 状态接口自动写入一条处理记录，避免状态变化无审计。
- 补齐菜单按钮权限 SQL、阶段台账、全局设计变更和目标测试。

## 非目标

- 不实现标注图片上传、现场图片字段落库、图片水印、预览、删除或 OSS 鉴权下载。
- 不新增移动端页面、地图弹窗、前端 API 或列表页面。
- 不实现复杂审批流、驳回流或状态机配置。
- 不实现完整可见范围组合策略，继续沿用标注点 Mapper 的部门数据权限边界。
- 不修改既有地图图层、检索、详情接口响应协议。

## 数据模型

### `gis_marker_process_record` 标注处理记录

用于保存用户标注点的处理过程和状态变化。

字段设计：

- `record_id`：处理记录 ID，主键。
- `marker_id`：标注点 ID。
- `process_user_id`：处理人 ID。
- `process_time`：处理时间。
- `process_content`：处理内容。
- `process_result`：处理结果。
- `before_status`：处理前状态。
- `after_status`：处理后状态。
- `remark`：备注。
- `create_dept`、`create_by`、`create_time`、`update_by`、`update_time`、`del_flag`：通用审计与逻辑删除字段。

索引设计：

- `idx_gis_marker_process_record_marker_id (marker_id)`：标注点维度查询。
- `idx_gis_marker_process_record_user_id (process_user_id)`：处理人维度查询。
- `idx_gis_marker_process_record_time (process_time)`：处理时间排序和筛选。

本步不增加外键约束，保持与现有 GIS 业务表一致，通过服务层校验标注点存在。

## 后端分层

- `GisMarkerProcessRecord`：实体对象，对应 `gis_marker_process_record`。
- `GisMarkerProcessRecordBo`：新增和查询业务对象，承载 `markerId`、处理内容、处理结果、处理后状态等字段。
- `GisMarkerProcessRecordVo`：响应对象，返回处理记录基础字段。
- `GisMarkerProcessRecordMapper`：继承 `BaseMapperPlus<GisMarkerProcessRecord, GisMarkerProcessRecordVo>`。
- `IGisMarkerProcessRecordService`：处理记录服务接口。
- `GisMarkerProcessRecordServiceImpl`：处理记录服务实现，校验标注点、补默认值、写记录并更新标注点状态。
- `GisMarkerProcessRecordController`：提供 `/gis/marker/{markerId}/process-records` 和 `/gis/marker/{markerId}/process-record`。

## 接口设计

### 处理记录列表

`GET /gis/marker/{markerId}/process-records`

权限：`gis:marker:processRecord:list`

返回：`R<List<GisMarkerProcessRecordVo>>`。

规则：

- `markerId` 必填。
- 标注点不存在或无权访问时返回 `ServiceException("标注点不存在或无权访问")`。
- 记录按 `processTime`、`recordId` 倒序返回。

### 新增处理记录

`POST /gis/marker/{markerId}/process-record`

权限：`gis:marker:processRecord:add`

请求体：`GisMarkerProcessRecordBo`。

规则：

- `markerId` 以路径参数为准。
- `processContent` 必填。
- `afterStatus` 必填且必须属于 `GisMarkerProcessStatusEnum`。
- `processUserId` 未传时使用当前登录用户 ID。
- `processTime` 未传时使用当前时间。
- `beforeStatus` 使用当前标注点处理状态，由后端填充。
- 写入处理记录成功后，同步把标注点 `processStatus` 更新为 `afterStatus`。

### 标注状态接口联动

既有 `PUT /gis/marker/status` 保持接口路径、权限和入参不变。

新增规则：

- 状态接口更新成功时写入处理记录。
- `beforeStatus` 使用当前标注点处理状态。
- `afterStatus` 使用请求中的 `processStatus`。
- `processContent` 使用默认文本 `更新标注处理状态`。
- `processResult` 使用默认文本 `状态更新为{状态名称}`，状态名称来自 `GisMarkerProcessStatusEnum`。

## 校验与错误处理

- 处理记录不能为空：`ServiceException("处理记录不能为空")`。
- 标注点 ID 为空：`ServiceException("标注点ID不能为空")`。
- 标注点不存在或无权访问：`ServiceException("标注点不存在或无权访问")`。
- 处理内容为空：`ServiceException("处理内容不能为空")`。
- 处理后状态为空或非法：`ServiceException("处理后状态不正确")`。
- 写入处理记录失败：`ServiceException("处理记录保存失败")`。
- 更新标注状态失败：`ServiceException("标注处理状态更新失败")`。

## 权限与可见范围

本步不新增精细可见范围策略。处理记录服务通过 `IGisMarkerService.queryById(markerId)` 校验标注点是否存在并复用标注点查询侧数据权限。若调用方无权访问标注点，处理记录列表和新增均按“标注点不存在或无权访问”处理。

## SQL 与配置

`script/sql/gis.sql` 追加：

- `gis_marker_process_record` 表结构。
- `sys_menu` 增加处理记录按钮权限：
  - `gis:marker:processRecord:list`
  - `gis:marker:processRecord:add`

不新增系统字典，处理后状态继续复用 `gis_marker_process_status`。

## 验证策略

- 策略测试覆盖：
  - 处理记录 Controller 路径和权限。
  - 处理记录 Entity、BO、VO、Mapper、Service 契约。
  - `gis.sql` 包含处理记录表和按钮权限。
- 服务测试覆盖：
  - 新增处理记录会读取标注点当前状态、写入 before/after 状态并更新标注状态。
  - 处理人和处理时间为空时填充默认值。
  - 标注点不存在、处理内容为空、处理后状态非法时拒绝保存。
  - 状态接口调用时自动写入默认处理记录。
- 最终运行 `git diff --check` 和 GIS 后端目标 Maven 测试。
