# GIS 一期前端后台管理界面设计

## 背景

GIS 一期后端已经完成后台数据管理能力，覆盖 9 类核心业务要素、Excel 模板/导入/导出、导入日志、导出日志和业务变更日志。前端仓库位于 `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`，当前只有 GIS 首页，没有一期后台管理 API 模块和业务页面。

本次前端按“一次做完”的完整一期后台管理闭环实现，不包含完整地图交互、大屏监管、实时监测、拓扑展示和移动标注。

## 目标

- 补齐 9 类核心要素的后台管理页面：企业、排口、应急池、河道、水利设施、管网、排水节点、监测设备、设备绑定。
- 补齐 3 类日志页面：导入日志、导出日志、业务变更日志。
- 核心要素页面支持分页查询、新增、编辑、详情、启用/禁用、删除、模板下载、导入和导出。
- 设备绑定支持新增绑定、解除绑定、按设备查看绑定、按业务点位查看绑定。
- 关联查看入口支持从企业、河道、监测设备和业务点位快速查看关联数据。
- API 路径、权限标识、主键字段和后端 `ruoyi-gis` Controller 保持一致。

## 非目标

- 不实现后端未落地的新接口。
- 不新增完整 GIS 地图编辑、图层样式配置、拓扑关系编辑和实时看板。
- 不修改 `nanda-gis-web` 公共请求封装、Vben 适配层或全局组件。
- 不手动新增动态菜单数据；业务菜单仍由后端菜单配置提供。前端只保证组件路径可被动态路由加载。

## 技术方案

采用显式页面方案：每个业务对象创建独立 API 模块、类型文件和页面目录，页面复用 Vben V5 当前项目模式。

前端文件组织：

- API：`apps/web-antd/src/api/gis/<business>/index.ts`
- 类型：`apps/web-antd/src/api/gis/<business>/model.d.ts`
- 页面：`apps/web-antd/src/views/gisControl/<business>/index.vue`
- 页面配置：`apps/web-antd/src/views/gisControl/<business>/data.tsx`
- 弹窗：`apps/web-antd/src/views/gisControl/<business>/<business>-modal.vue`
- 共享 GIS 前端能力：`apps/web-antd/src/views/gisControl/_shared`

页面统一使用：

- `Page :auto-content-height="true"`
- `useVbenVxeGrid` 和 `BasicTable`
- `useVbenModal` 管理新增/编辑/详情弹窗
- `Popconfirm` 或 `window.modal.confirm` 处理删除和解除绑定确认
- `useBlobExport` 处理导出和模板下载
- `v-access:code` 处理按钮权限

不引入旧版 RuoYi Element Plus 页面写法，不新增 CRUD 工厂式抽象。只抽取字段选项、状态展示、导入上传、状态切换、关联跳转等轻量共享能力。

## API 设计

核心要素 API 均按后端路由封装：

- 列表：`GET /gis/<route>/list`
- 详情：`GET /gis/<route>/{id}`
- 新增：`POST /gis/<route>`
- 修改：`PUT /gis/<route>`
- 状态：`PUT /gis/<route>/status`
- 删除：`DELETE /gis/<route>/{ids}`
- 导出：`POST /gis/<route>/export`
- 模板：`GET /gis/<route>/template`
- 导入：`POST /gis/<route>/import`

实际路由和权限：

| 业务 | 路由 | 主键 | 权限前缀 |
| --- | --- | --- | --- |
| 企业 | `/gis/enterprise` | `enterpriseId` | `gis:enterprise` |
| 排口 | `/gis/outfall` | `outfallId` | `gis:outfall` |
| 应急池 | `/gis/emergencyPool` | `poolId` | `gis:emergencyPool` |
| 河道 | `/gis/river` | `riverId` | `gis:river` |
| 水利设施 | `/gis/hydraulicFacility` | `facilityId` | `gis:hydraulicFacility` |
| 管网 | `/gis/pipeline` | `pipelineId` | `gis:pipeline` |
| 排水节点 | `/gis/pipelineNode` | `nodeId` | `gis:pipelineNode` |
| 监测设备 | `/gis/monitor-device` | `deviceId` | `gis:monitor-device` |
| 设备绑定 | `/gis/device-bind` | `bindId` | `gis:device-bind` |
| 导入日志 | `/gis/import-log` | `importLogId` | `gis:import-log` |
| 导出日志 | `/gis/export-log` | `exportLogId` | `gis:export-log` |
| 变更日志 | `/gis/change-log` | `changeLogId` | `gis:change-log` |

设备绑定额外封装：

- `GET /gis/device-bind/by-device/{deviceId}`
- `GET /gis/device-bind/by-target`
- `GET /gis/monitor-device/{deviceId}/binds`

日志页面只封装后端已提供的列表和详情接口，不提供新增、编辑、删除。

## 页面设计

### 业务列表页

每个核心要素页面由搜索区、表格区、工具栏和操作列组成。

搜索区保留高频字段：

- 编号、名称、所属区域/园区、状态。
- 业务枚举字段，例如排口类型、河道等级、管网类型、设备类型、健康状态。
- 关联 ID 字段，例如企业 ID、河道 ID、管网 ID、设备 ID 和绑定对象 ID。
- 日志页面增加时间范围查询。

表格列优先展示可扫描字段：

- 编号、名称、区域、类型、状态、关键数值、联系人、更新时间。
- 经纬度、GeoJSON、长文本备注等字段放入详情弹窗，不默认铺满列表。
- 操作列固定在右侧，包含详情、编辑、状态切换、删除、关联查看。

工具栏包含：

- 新增
- 模板下载
- 导入
- 导出
- 批量删除

### 表单弹窗

新增、编辑和详情共用同一 Modal 组件，通过模式控制表单是否只读。

表单按业务分组：

- 基础信息：编号、名称、类型、区域、状态。
- 关联信息：企业、河道、管网、设备、目标类型和目标 ID。
- 位置信息：地址、经度、纬度、GeoJSON。
- 运维信息：运维单位、联系人、电话、备注。
- 设备信息：设备品牌、型号、协议、健康状态、采集时间。

表单校验以前端基础必填和格式校验为主，唯一性、枚举合法性、坐标成对、非负数、删除保护等仍以后端为准。前端接收后端错误提示并展示。

### 导入导出

每个核心要素页面提供：

- 模板下载：调用 `/template`，文件名使用“业务名称导入模板”。
- 导入：使用 Upload 选择单个 Excel 文件，提交到 `/import`，成功后刷新列表。
- 导出：使用当前搜索条件调用 `/export`，文件名使用业务名称和时间戳。

导入错误由后端统一返回，前端只展示错误信息，不实现错误清单下载，因为一期后端暂未提供错误清单下载闭环。

### 关联查看

关联查看不新增后端聚合接口，使用已落地列表接口带筛选参数复用。

- 企业详情或操作列：查看排口、应急池、变更日志。
- 河道详情或操作列：查看排口、水利设施、变更日志。
- 管网详情或操作列：查看排水节点、变更日志。
- 监测设备详情或操作列：查看设备绑定。
- 排口、应急池、水利设施、管网、排水节点操作列：查看绑定设备和变更日志。

实现方式优先使用弹窗内嵌列表；如果页面复杂度过高，则使用筛选跳转到目标业务页面并带上查询参数。

## 枚举和选项

一期后端使用 Java 枚举，但前端仓库尚未看到对应系统字典配置。为保证页面一次可用，先在 GIS 前端共享目录定义本地枚举选项：

- 通用状态：启用、禁用。
- 河道等级。
- 管网类型。
- 排口类型、排放类型。
- 应急池归属类型、可用状态。
- 水利设施类型。
- 排水节点类型。
- 设备类型、协议类型、健康状态。
- 绑定对象类型、绑定状态。
- 导入结果状态、导出结果状态、变更操作类型。

本地选项只负责页面展示和选择值，值必须与后端枚举 `code` 保持一致。后续如果后端菜单或字典补齐，再把选项来源替换为 `DictEnum/getDictOptions`。

## 错误处理

- 列表、详情、保存、删除、状态切换和导入导出走现有 `alovaInstance`、`postWithMsg`、`putWithMsg`、`deleteWithMsg`、`commonExport` 和全局错误处理。
- 删除、批量删除、解除绑定、状态切换前使用确认提示。
- 保存失败不清空表单，保留用户输入。
- 导入失败关闭上传 loading，但保留弹窗，方便重新选择文件。
- 日志详情中的 JSON 内容以只读文本或格式化代码块展示；格式化失败时显示原始文本。

## 验证计划

实现完成后至少运行：

```bash
pnpm -F @vben/web-antd run typecheck
```

如改动影响路由、构建配置或公共包，再运行：

```bash
pnpm build:antd
```

同时执行静态核对：

- `rg "/gis/" apps/web-antd/src/api/gis`
- `rg "v-access:code=\\['gis:" apps/web-antd/src/views/gisControl`
- 核对 9 类核心要素均存在 list、detail、add、edit、status、remove、export、template、import API。
- 核对 3 类日志页面均存在 list 和 detail API。

## 风险和约束

- 前端仓库不在当前后端仓库的默认写权限内，实际修改 `nanda-gis-web` 时可能需要授权写入该路径。
- 业务菜单来自后端动态菜单。若后端菜单未配置组件路径，页面文件存在但菜单不可见，需要后端补菜单数据。
- 后端日志 Controller 当前只提供列表和详情，前端不会实现日志导出、删除或清空。
- 导入错误清单下载和异步导入进度不在一期后端范围，前端只展示后端同步导入结果。
- 关联对象下拉如果后端未提供轻量选择接口，先使用 ID 输入或复用分页列表选择，避免新增后端接口。
