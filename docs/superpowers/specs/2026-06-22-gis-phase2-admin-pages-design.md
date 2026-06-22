# GIS 二期后台运营页面接入设计

## 背景

GIS 二期已完成地图底座、地图检索、要素详情、收藏、关联设施、周边设施、移动标注点、标注处理记录、标注图片、标注可见范围和地图高级筛选等后端能力。前端地图展示和地图交互已按用户要求转人工处理，AI 后续不再修改 `nanda-gis-web` 的 GIS 地图展示、图层、搜索定位、高亮或弹窗相关代码。

当前需要将已完成的二期后端接口通过后台管理方式接入：不依赖地图点选和地图绘制，而是采用表格、查询表单、新增/编辑表单、详情弹窗、状态操作和子表面板的形式，让后台用户可以像企业管理一样维护和查看二期数据。

## 总体目标

- 以后台运营页面承接二期后端接口，形成可操作入口。
- 优先复用现有 `ruoyi-gis` 后端接口和 `script/sql/gis.sql` 菜单权限。
- 保持 GIS 前端后台页面风格与企业、排口、监测设备等一期页面一致。
- 避免触碰 GIS 地图页和地图相关前端代码。
- 按小步可验收方式推进，先完成标注点后台 CRUD，再逐步增强处理记录、图片、关联设施、周边设施和拓扑关系。

## 范围边界

### 包含

- 新增或完善 `nanda-gis-web/apps/web-antd/src/api/gis/*` 中的二期接口封装。
- 新增或完善 `nanda-gis-web/apps/web-antd/src/views/gisControl/*` 中的后台管理页面。
- 复用系统字典、权限码、`ApiSwitch`、`GisRelationSelector`、详情弹窗和既有 Vben/Vxe Table 页面模式。
- 必要时补充后端接口字段、查询条件、菜单 SQL 或测试，但优先不改后端。
- 同步维护全局设计变更、二期台账、实施计划和复盘文档。

### 不包含

- 不修改 `nanda-gis-web/apps/web-antd/src/views/gisControl/home`。
- 不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`。
- 不实现地图点选、地图绘制、地图弹窗、地图定位、高亮、图层联动或测量工具。
- 不做移动端页面。
- 不把所有二期接口一次性塞进一个大页面。
- 不恢复已回退的前端地图实现。

## 大范围模块设计

### 1. 标注点后台管理

标注点后台管理是第一步落地模块。它将 `/gis/marker` 标注主表 CRUD 接成后台页面，支持表格查询、新增、编辑、删除、详情、处理状态修改和企业选择。

后续可以在详情弹窗内继续增强处理记录和图片管理，但第 12 步先以标注点主数据闭环为边界。

### 2. 标注处理记录和图片管理

处理记录和图片属于标注点的子资源，不建议独立成顶层菜单。后续增强时在标注点详情弹窗中增加两个标签页：

- 处理记录：读取 `GET /gis/marker/{markerId}/process-records`，新增记录调用 `POST /gis/marker/{markerId}/process-record`。
- 图片附件：读取 `GET /gis/marker/{markerId}/attachments`，上传调用 `POST /gis/marker/{markerId}/attachments`，下载和删除复用后端鉴权接口。

这部分单独作为第 13 步更稳妥，避免第 12 步范围过大。

### 3. 地图收藏后台查看

地图收藏偏个人定位能力，不适合做全平台 CRUD。后续如需后台接入，建议做“我的收藏”列表或管理员只读排查页，重点用于检查收藏对象是否仍可定位。

### 4. 关联设施和周边设施后台辅助入口

关联设施和周边设施接口不是主数据 CRUD，更适合挂在业务对象详情页中作为只读面板。例如企业、排口、节点、设备等详情弹窗增加“关联设施”和“周边设施”页签，调用已有 `/gis/map/relations` 和 `/gis/map/nearby` 接口展示结果。

这部分适合作为第 14 步，按业务详情页逐步接入。

### 5. 轻量拓扑关系维护

轻量拓扑需要 `gis_topology_edge` 表、拓扑边 CRUD 和拓扑查询接口。它既包含后端建模，也包含后台维护页面，和标注点后台 CRUD 相对独立，适合作为后续单独大任务。

## 第 12 步小范围：标注点后台 CRUD

### 目标

新增 `gisControl/marker/index` 后台页面，复用已完成的标注点后端接口，让用户可以不进入地图页面，也能通过后台表格和表单创建、维护、查看和删除标注点。

### 前端文件

- `apps/web-antd/src/api/gis/marker/index.ts`
- `apps/web-antd/src/api/gis/marker/model.d.ts`
- `apps/web-antd/src/views/gisControl/marker/index.vue`
- `apps/web-antd/src/views/gisControl/marker/data.tsx`
- `apps/web-antd/src/views/gisControl/marker/marker-modal.vue`
- `apps/web-antd/src/views/gisControl/marker/marker-detail-modal.vue`

### 接口复用

- `GET /gis/marker/list`：分页列表。
- `GET /gis/marker/{markerId}`：详情。
- `POST /gis/marker`：新增。
- `PUT /gis/marker`：编辑。
- `PUT /gis/marker/status`：修改处理状态。
- `DELETE /gis/marker/{markerIds}`：删除。

第 12 步不接入上传、下载、处理记录新增等子资源写入；这些进入第 13 步。

### 查询区

查询条件采用后台表单：

- 标注编号 `markerCode`
- 标注名称 `markerName`
- 标注类型 `markerType`
- 处理状态 `processStatus`
- 可见范围 `visibilityScope`
- 所属区域 `regionName`
- 所属企业 `enterpriseId`
- 通用状态 `status`

所属企业选择复用 `GisRelationSelector`，不直接使用 `InputNumber` 手输企业 ID。

### 列表列

列表列保持信息密度适中：

- 复选框
- 标注编号
- 标注名称
- 标注类型
- 处理状态
- 可见范围
- 所属企业
- 所属区域
- 经度
- 纬度
- 通用状态
- 更新时间
- 操作

标注类型、处理状态、可见范围和通用状态均使用字典展示，不直接展示枚举编码。

### 新增和编辑表单

表单字段包括：

- 隐藏字段：`markerId`
- 标注名称
- 标注类型
- 详细描述
- 所属区域名称
- 所属企业
- 经度
- 纬度
- 坐标系
- 可见范围
- 通用状态
- 备注

新增时默认：

- 通用状态：启用。
- 可见范围：仅自己可见。
- 坐标系：`WGS84`。

处理状态由后端默认或状态操作维护，新增/编辑表单不强制让用户填写处理状态，避免和 `/gis/marker/status` 的状态流转入口冲突。

### 状态操作

列表提供处理状态操作，调用 `/gis/marker/status`。由于处理状态不是二值开关，不使用 `ApiSwitch`，而使用下拉菜单或弹窗选择目标状态。

通用状态仍在新增/编辑表单中维护；如果后续需要通用启停快速切换，再单独评估是否新增后端专用接口。

### 详情弹窗

详情弹窗保持只读，参考一期独立 `*-detail-modal.vue` 模式，展示：

- 标注基础信息
- 坐标信息
- 可见范围
- 处理状态
- 创建人和时间
- 备注

处理记录和图片在第 12 步只预留后续增强位置，不在本步实现子表写入和上传。

### 菜单和权限

`script/sql/gis.sql` 已包含：

- 菜单：`标注点管理`
- 组件路径：`gisControl/marker/index`
- 权限码：`gis:marker:list`、`gis:marker:query`、`gis:marker:add`、`gis:marker:edit`、`gis:marker:status`、`gis:marker:remove`

第 12 步需要核对前端按钮权限与这些权限码一致。如 SQL 中已有配置无误，不重复新增菜单 SQL。

## 字典设计

前端复用后端字典：

- `gis_marker_type`
- `gis_marker_process_status`
- `gis_marker_visibility_scope`
- `gis_common_status`

如果 `DictEnum` 尚未包含标注字典，需要补齐前端字典枚举引用，并在 `_shared/options` 中导出对应 options。

## 测试与验证

第 12 步验证包括：

- 前端 API 封装测试或路径级单测覆盖标注点列表、新增、编辑、删除、状态接口封装。
- 页面测试覆盖查询参数、弹窗打开、企业选择字段、状态操作和权限按钮基础行为。
- `pnpm` 运行 GIS 相关 Vitest。
- 后端复跑 `GisMarkerPolicyTest`、`GisMarkerServiceImplTest`，确认前端接入未推动后端协议回退。
- `git diff --check` 检查前后端文档和代码空白问题。

## 验收口径

- 后台菜单可打开标注点管理页面。
- 标注点列表可分页查询。
- 新增、编辑、删除、详情可用。
- 处理状态可从后台页面修改。
- 企业字段通过关联选择器选择，不手输企业 ID。
- 字典字段展示中文标签。
- 不修改 GIS 地图页和地图 API 前端目录。
- 二期台账、全局设计变更、实施计划和复盘同步更新。
