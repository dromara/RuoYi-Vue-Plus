# GIS 二期第 7 步移动标注点后端基础设计

## 背景

GIS 二期已完成地图底座、图层数据、全要素检索、统一要素详情、地图收藏、直接关联设施查询和周边设施查询后端接口。二期需求中仍有“手机端用户标注点创建、状态管理和可见范围控制”能力，用于巡查人员或企业用户在地图上选点后提交现场问题、巡查点、隐患点等业务标注。

当前用户已明确要求 GIS 二期前端地图实现由人工处理，因此本步只建设后端标注点基础闭环，不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮、弹窗或移动端页面代码。

## 目标

- 新增 `gis_marker` 用户标注点主表和后端基础 CRUD 接口。
- 新增标注类型、标注处理状态、标注可见范围枚举和系统字典初始化数据。
- 支持标注点分页、详情、新增、修改、逻辑删除和处理状态更新。
- 将标注点作为地图点要素纳入后端地图图层数据、全要素检索和要素详情接口。
- 新增用户标注点图层配置，图层编码为 `marker`，业务类型为 `MARKER`。
- 保留创建人、所属部门、所属区域和所属企业字段，为后续精细化可见范围与企业权限策略预留数据基础。

## 非目标

- 不实现标注图片上传、预览、删除、水印、鉴权下载或 OSS 写入。
- 不实现 `gis_marker_attachment` 标注图片表。
- 不实现 `gis_marker_process_record` 处理记录表和处理记录接口。
- 不实现移动端地图页面、我的标注页面、草稿保存或离线同步。
- 不实现前端地图标注图标、状态颜色联动、弹窗或筛选面板。
- 不新增用户与企业多对多授权模型；本步先沿用 RuoYi-Plus 部门数据权限作为园区/企业归属边界。
- 不改变已有企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备接口协议。

## 数据模型

### `gis_marker` 用户标注点

用于保存移动端和地图端用户创建的标注点。

字段设计：

- `marker_id`：标注点 ID，主键。
- `dept_id`：归属部门 ID，用于承接部门数据权限。
- `marker_code`：标注编号，唯一。
- `marker_name`：标注名称。
- `marker_type`：标注类型，枚举值见“枚举设计”。
- `description`：详细描述。
- `region_name`：所属区域名称。
- `enterprise_id`：所属企业 ID，可为空。
- `longitude`：经度。
- `latitude`：纬度。
- `coordinate_system`：坐标系。
- `visibility_scope`：可见范围，枚举值见“枚举设计”。
- `process_status`：处理状态，枚举值见“枚举设计”。
- `create_user_id`：创建人 ID。
- `marker_time`：标注时间。
- `status`：数据状态，沿用 GIS 通用状态，`0` 启用、`1` 禁用。
- `remark`：备注。
- `create_dept`、`create_by`、`create_time`、`update_by`、`update_time`、`del_flag`：通用审计与逻辑删除字段。

索引设计：

- `uk_gis_marker_code (marker_code)`：标注编号唯一。
- `idx_gis_marker_dept_id (dept_id)`：部门数据权限查询。
- `idx_gis_marker_enterprise_id (enterprise_id)`：企业维度查询。
- `idx_gis_marker_create_user (create_user_id)`：我的标注查询。
- `idx_gis_marker_type_status (marker_type, process_status)`：类型和处理状态筛选。
- `idx_gis_marker_location (longitude, latitude)`：地图点位查询辅助索引。

## 枚举设计

### `GisMarkerTypeEnum`

- `PROBLEM`：问题点。
- `INSPECTION`：巡查点。
- `RISK`：隐患点。
- `EMERGENCY`：应急处置点。
- `OTHER`：其他。

系统字典类型：`gis_marker_type`。

### `GisMarkerProcessStatusEnum`

- `PENDING`：待处理。
- `PROCESSING`：处理中。
- `PROCESSED`：已处理。
- `CLOSED`：已关闭。

系统字典类型：`gis_marker_process_status`。

### `GisMarkerVisibilityScopeEnum`

- `PRIVATE`：仅自己可见。
- `ENTERPRISE`：同企业用户可见。
- `PARK`：园区内可见。
- `PUBLIC`：全平台可见。

系统字典类型：`gis_marker_visibility_scope`。

## 后端分层

新增标准 CRUD 分层：

- `GisMarker`：实体对象，对应 `gis_marker`。
- `GisMarkerBo`：查询和写入业务对象，包含新增、编辑、状态修改和查询字段。
- `GisMarkerVo`：响应对象，包含地图定位字段和必要展示字段。
- `GisMarkerMapper`：继承 `BaseMapperPlus<GisMarker, GisMarkerVo>`，并按 `dept_id` 接入部门数据权限。
- `IGisMarkerService`：标注点服务接口。
- `GisMarkerServiceImpl`：标注点服务实现，承载查询、保存前校验、状态修改和删除。
- `GisMarkerController`：`/gis/marker` 后端接口。

## 接口设计

### 标注点分页列表

`GET /gis/marker/list`

权限：`gis:marker:list`

请求参数：`GisMarkerBo` + `PageQuery`

支持查询字段：

- `markerCode`
- `markerName`
- `markerType`
- `processStatus`
- `visibilityScope`
- `enterpriseId`
- `createUserId`
- `status`

返回：`PageResult<GisMarkerVo>`。

### 标注点详情

`GET /gis/marker/{markerId}`

权限：`gis:marker:query`

返回：`GisMarkerVo`。

### 新增标注点

`POST /gis/marker`

权限：`gis:marker:add`

请求体：`GisMarkerBo`

保存规则：

- `markerName`、`markerType`、`longitude`、`latitude`、`visibilityScope` 必填。
- `markerCode` 可由调用方传入；未传时后端生成 `MK` 前缀编号。
- `processStatus` 未传时默认为 `PENDING`。
- `markerTime` 未传时默认为当前时间。
- `createUserId` 未传时使用当前登录用户 ID。
- `status` 未传时默认为 `0`。

### 修改标注点

`PUT /gis/marker`

权限：`gis:marker:edit`

请求体：`GisMarkerBo`

修改规则：

- `markerId` 必填。
- 支持修改名称、类型、描述、所属区域、所属企业、坐标、可见范围、状态和备注。
- 不通过普通编辑接口修改 `processStatus`，处理状态走独立状态接口，便于后续接入处理记录。

### 删除标注点

`DELETE /gis/marker/{markerIds}`

权限：`gis:marker:remove`

删除规则：

- 逻辑删除标注点。
- 本步不级联删除图片或处理记录，因为图片与处理记录不在本步实现范围内。

### 更新处理状态

`PUT /gis/marker/status`

权限：`gis:marker:status`

请求体字段：

- `markerId`
- `processStatus`

状态规则：

- 本步允许在 `PENDING`、`PROCESSING`、`PROCESSED`、`CLOSED` 之间直接更新。
- 后续处理记录模块落地后，再收紧状态流转和自动写入处理记录。

## 地图接口集成

### 业务类型

`GisMapBizTypeEnum` 新增：

- `MARKER("MARKER", "marker", "用户标注点")`

### 图层数据

`GET /gis/map/layer-data` 纳入 `marker` 图层：

- 只返回具备经纬度的标注点。
- 默认只返回启用标注点。
- 地图要素名称使用 `markerName`，编码使用 `markerCode`。
- `summary` 包含标注类型、处理状态、可见范围、所属区域和描述摘要。

### 全要素检索

`GET /gis/map/search` 纳入标注点：

- 支持按 `markerName`、`markerCode`、`description`、`regionName` 关键词检索。
- 结果按 `MARKER` 分组返回。
- 缺坐标标注点仍可作为检索结果返回，但 `located=false`。

### 要素详情

`GET /gis/map/feature-detail` 支持 `bizType=MARKER`：

- 返回统一地图详情壳。
- `detail` 字段返回 `GisMarkerVo`。
- 缺坐标时 `located=false`。

### 周边设施

本步不把标注点作为周边查询结果候选集；标注点作为源要素查询周边设施可在 `MARKER` 详情接入后支持，结果仍使用第 6 步已落地的企业、排口、应急池、水利设施、排水节点和监测设备点要素。

## 权限与可见范围

本步实现两层边界：

1. 标准后台接口和地图查询统一走 Mapper 数据权限，以 `dept_id` 承接部门数据范围。
2. 标注点保留 `visibilityScope`、`enterpriseId`、`createUserId` 字段，但不在本步实现跨企业、同企业用户、园区管理员和普通巡查用户的完整组合判定。

这样做的原因是：当前一期权限隔离已统一沿用 RuoYi-Plus 部门数据权限；若本步直接引入完整标注可见范围策略，需要明确企业用户身份来源、园区归属口径和移动端角色模型，范围会超过“标注主表基础闭环”。

后续触发条件：

- 移动端登录角色和企业归属模型明确后，补充标注可见范围策略。
- 图片和处理记录接口落地时，同步补充无权限用户不可查看图片和敏感详情的校验。

## 校验与错误处理

- 标注点不能为空：`ServiceException("标注点不能为空")`。
- 标注名称为空：`ServiceException("标注名称不能为空")`。
- 标注类型不支持：`ServiceException("标注类型不正确")`。
- 经纬度缺失或越界：`ServiceException("标注坐标不正确")`。
- 可见范围不支持：`ServiceException("可见范围不正确")`。
- 处理状态不支持：`ServiceException("处理状态不正确")`。
- 标注编号重复：`ServiceException("标注编号已存在")`。
- 标注点不存在或无权访问：`ServiceException("标注点不存在或无权访问")`。

## SQL 与配置

`script/sql/gis.sql` 需要追加：

- `gis_marker` 表结构。
- `gis_map_layer_config` 增加 `marker` 图层初始化数据。
- `sys_menu` 增加标注点后台菜单和按钮权限：
  - `gis:marker:list`
  - `gis:marker:query`
  - `gis:marker:add`
  - `gis:marker:edit`
  - `gis:marker:status`
  - `gis:marker:remove`
- `sys_dict_type` 和 `sys_dict_data` 增加三组标注字典。

## 验证策略

- 策略测试覆盖：
  - `GisMarkerController` 路径、权限和状态接口。
  - `GisMapBizTypeEnum` 暴露 `MARKER`。
  - `gis.sql` 包含 `gis_marker` 表、`marker` 图层、标注菜单权限和三组标注字典。
- 服务测试覆盖：
  - 新增标注点默认生成编号、默认处理状态、默认标注时间和默认创建人。
  - 重复标注编号被拒绝。
  - 非法标注类型、处理状态、可见范围和坐标被拒绝。
  - 修改标注点不通过普通编辑接口改变处理状态。
  - 状态接口更新处理状态。
- 地图服务测试覆盖：
  - 图层数据返回标注点要素。
  - 搜索返回标注点分组。
  - 要素详情返回 `MARKER` 详情。
- 最终运行 `git diff --check` 和 GIS 后端目标 Maven 测试。
