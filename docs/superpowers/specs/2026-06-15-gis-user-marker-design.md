# GIS 用户自定义标注后端闭环设计

## 1. 背景与目标

最新《管网GIS平台》需求文档第四章要求支持用户在地图上创建、编辑、删除自定义标注点，上传现场图片，维护处理状态，并按权限控制可见范围。当前 GIS 后端已具备统一空间要素、图层图例、全局检索、弹窗详情和资料归档能力，但“用户标注专题”仅在图层和图例中占位，尚未接入真实业务表。

本轮目标是补齐用户标注的后端业务闭环：

- 支持用户标注点的新增、编辑、删除、查询、导出。
- 支持标注附件元数据维护，图片和视频文件本体复用系统 OSS。
- 支持标注处理记录维护和状态流转。
- 新增、修改、删除标注时同步统一空间要素，供地图图层和全局检索使用。
- 弹窗详情支持 `user_annotation` 要素，返回基础信息、现场图片、处理记录和关联信息入口。

## 2. 非目标

本轮不实现前端地图绘制交互、移动端离线草稿、图片压缩、视频转码、空间邻近自动关联、消息通知和前端弹窗 UI。接口返回的数据结构会为这些能力预留清晰边界，后续前端或移动端可以直接接入。

## 3. 数据模型

### 3.1 gis_user_marker

用户标注主表保存地图标注点的核心业务信息。

建议字段：

- `marker_id`：标注ID。
- `dept_id`：所属组织/园区ID。
- `enterprise_id`：所属企业ID，普通巡查标注可为空。
- `marker_code`：标注编号，系统内唯一。
- `marker_name`：标注名称。
- `marker_type`：标注类型，例如问题点、巡查点、其他。
- `description`：详细描述。
- `location_desc`：位置描述。
- `longitude`、`latitude`、`coordinate_system`：坐标信息。
- `status`：处理状态，例如待处理、处理中、已处理、已关闭。
- `visible_scope`：可见范围，例如本人、同企业、全平台。
- `marker_time`：标注时间。
- `create_dept`、`create_by`、`create_time`、`update_by`、`update_time`、`del_flag`、`remark`：通用审计字段。

约束：

- `marker_code` 唯一。
- 新增和修改时校验经纬度范围。
- 删除采用逻辑删除，并同步停用或删除统一空间要素。
- `marker_type`、`status`、`visible_scope` 使用枚举类维护。

### 3.2 gis_marker_attachment

附件表保存标注上传图片、视频的 OSS 元数据关系。

建议字段：

- `attachment_id`：附件ID。
- `marker_id`：标注ID。
- `oss_id`：OSS 文件ID。
- `attachment_type`：附件类型，图片或视频。
- `file_name`：文件名称。
- `sort_order`：排序。
- `status`、`create_dept`、`create_by`、`create_time`、`update_by`、`update_time`、`del_flag`、`remark`：通用审计字段。

约束：

- 新增附件前校验标注存在。
- 删除标注前先逻辑删除附件关系，不物理删除 OSS 文件。
- 附件类型使用枚举类维护。

### 3.3 gis_marker_handle

处理记录表保存标注从发现到处理完成的处置过程。

建议字段：

- `handle_id`：处理记录ID。
- `marker_id`：标注ID。
- `handle_status`：处理后状态。
- `handle_content`：处理内容。
- `handle_result`：处理结果。
- `handle_time`：处理时间。
- `handler_id`：处理人ID。
- `handler_name`：处理人名称快照。
- `status`、`create_dept`、`create_by`、`create_time`、`update_by`、`update_time`、`del_flag`、`remark`：通用审计字段。

约束：

- 新增处理记录前校验标注存在。
- 新增处理记录时同步更新标注主表 `status`。
- 删除标注前逻辑删除处理记录。

## 4. 枚举设计

新增枚举位于 `org.dromara.gis.enums`：

- `GisMarkerTypeEnum`：标注类型，`problem` 问题点、`inspection` 巡查点、`other` 其他。
- `GisMarkerStatusEnum`：标注处理状态，`pending` 待处理、`processing` 处理中、`handled` 已处理、`closed` 已关闭。
- `GisMarkerVisibleScopeEnum`：可见范围，`self` 本人、`enterprise` 同企业、`platform` 全平台。
- `GisMarkerAttachmentTypeEnum`：附件类型，`image` 图片、`video` 视频。

所有业务代码使用枚举 `getCode()`，避免新增局部硬编码。

## 5. 接口设计

### 5.1 标注主接口

新增 `GisUserMarkerController`，接口前缀 `/gis/marker`：

- `GET /list`：分页查询标注列表。
- `POST /export`：导出标注列表。
- `GET /{markerId}`：查询标注详情。
- `POST`：新增标注。
- `PUT`：修改标注。
- `DELETE /{markerIds}`：删除标注。

权限标识：

- `gis:marker:list`
- `gis:marker:query`
- `gis:marker:add`
- `gis:marker:edit`
- `gis:marker:remove`
- `gis:marker:export`

### 5.2 附件接口

新增 `GisMarkerAttachmentController`，接口前缀 `/gis/marker-attachment`：

- `GET /list`：按标注查询附件。
- `GET /{attachmentId}`：查询附件详情。
- `POST`：新增附件关系。
- `PUT`：修改附件排序或备注。
- `DELETE /{attachmentIds}`：删除附件关系。

### 5.3 处理记录接口

新增 `GisMarkerHandleController`，接口前缀 `/gis/marker-handle`：

- `GET /list`：按标注查询处理记录。
- `GET /{handleId}`：查询处理记录详情。
- `POST`：新增处理记录并更新标注状态。
- `DELETE /{handleIds}`：删除处理记录。

处理记录默认不提供修改接口，避免处置历史被随意改写。确需修正时可新增一条更正记录。

## 6. 空间要素与地图接入

`GisUserMarkerServiceImpl` 在新增和修改标注成功后调用 `IGisSpatialFeatureService.upsertByBusiness`，写入：

- `feature_type = user_annotation`
- `business_id = marker_id`
- `feature_code = marker_code`
- `feature_name = marker_name`
- `address = location_desc`
- `longitude`、`latitude`、`coordinate_system`
- `dept_id`、`enterprise_id`、`status`

删除标注时同步处理统一空间要素，避免地图和全局检索出现已删除标注。实现方式优先沿用当前 GIS 服务已形成的空间要素同步模式。

`script/sql/gis.sql` 中用户标注图层需要从占位改为已接入：

- `business_table = gis_user_marker`
- `implemented_flag = 1`

## 7. 弹窗接入

`GisMapDisplayServiceImpl` 增加 `user_annotation` 分支，弹窗返回：

- 标题区：标注名称、标注编号、状态。
- 核心信息：标注类型、标注人、标注时间、所属区域、GPS 坐标。
- 基础信息：标注类型、标注人、标注时间、位置描述、详细描述、备注。
- 标签页：
  - `basic`：基础信息。
  - `attachments`：现场图片/视频，懒加载 `/gis/marker-attachment/list?markerId={businessId}`。
  - `handles`：处理记录，懒加载 `/gis/marker-handle/list?markerId={businessId}`。
  - `related`：关联信息，本轮先返回预留入口，后续接空间邻近关系。

`gis_popup_config` 初始化 `user_annotation` 的弹窗配置树，保持弹窗业务数据可维护。

## 8. 权限与可见范围

本轮采用保守后端策略：

- 标准接口继续使用 `@SaCheckPermission` 做功能权限。
- 列表查询支持 `dept_id`、`enterprise_id`、`status`、`marker_type`、`visible_scope`、关键词筛选。
- `visible_scope=self` 的标注只允许创建人查看和维护。
- `visible_scope=enterprise` 的标注只允许同企业或具备平台权限的用户查看。
- `visible_scope=platform` 的标注允许具备 `gis:marker:list` 权限的用户查看。

如果当前测试上下文无法稳定模拟登录用户，本轮先把可见范围判断封装在独立私有方法或服务方法内，并用可注入的当前用户信息来源隔离，避免权限规则散落在 Controller。

## 9. 校验与异常

新增和修改标注时校验：

- 标注名称、标注类型、经度、纬度、可见范围不能为空。
- 经度范围为 `-180` 到 `180`，纬度范围为 `-90` 到 `90`。
- 标注编号唯一。
- 枚举字段必须在对应枚举范围内。

新增附件时校验：

- 标注存在且未删除。
- OSS ID 不能为空。
- 附件类型必须合法。

新增处理记录时校验：

- 标注存在且未删除。
- 处理状态必须合法。
- 处理内容不能为空。

所有业务异常使用清晰中文提示。

## 10. 测试策略

新增或扩展目标测试：

- `GisUserMarkerServiceImplTest`
  - 新增标注同步写入统一空间要素。
  - 修改标注同步更新统一空间要素。
  - 重复标注编号时报业务异常。
  - 经纬度越界时报业务异常。
  - 删除标注时清理附件、处理记录并处理空间要素。
- `GisMarkerAttachmentServiceImplTest`
  - 新增附件前校验标注存在。
  - 删除附件只删除关系不删除 OSS 文件。
- `GisMarkerHandleServiceImplTest`
  - 新增处理记录后同步标注状态。
  - 非法处理状态时报业务异常。
- `GisMapDisplayServiceImplTest`
  - `user_annotation` 弹窗返回基础信息、附件和处理记录懒加载地址。

验证命令沿用 `ruoyi-gis` 目标测试和模块编译。若遇到 Mapstruct Plus 写 `~/.msp/incrementMark` 或 Mockito inline 自附加失败，按仓库已知问题在沙箱外运行相同 Maven 命令。

## 11. 分期边界

本轮完成后，用户标注在后端具备完整维护闭环，并能出现在地图要素、全局检索和弹窗详情中。后续独立切片再补：

- 前端地图绘制、拖拽编辑、手机端拍照上传。
- 标注附件预览、图片压缩和视频处理。
- 周边管网、排口、节点、应急设施的空间邻近自动关联。
- 离线草稿和冲突合并。
