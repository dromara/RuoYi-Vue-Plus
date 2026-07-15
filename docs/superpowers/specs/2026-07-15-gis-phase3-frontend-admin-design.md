# GIS 三期前端后台管理设计

## 背景

GIS 三期后端实时监测与预警底座已经完成，包含设备接入配置、指标配置、采集任务、监测数据、设备状态、预警闭环、视频通道、远程控制指令和监测汇总接口。阶段台账此前将前端标记为暂缓，原因是本轮不建设大屏前端页面，也不修改真实 GIS 一张图。

用户已确认本轮采用“方案 A：三期后台业务管理页”。本次前端只接入后台管理和查询操作，不建设大屏，不修改 `src/views/gisControl/home`、Mars3D/Cesium、`src/components/map` 或真实地图交互。

## 目标

- 在 `nanda-gis-web` 中补齐三期后台 API 模块、类型定义和系统字典接入。
- 新增三期后台页面，组件路径对齐后端 SQL：
  - `gisControl/device-access-config/index`
  - `gisControl/device-metric-config/index`
  - `gisControl/device-collect-task/index`
  - `gisControl/monitor-data/index`
  - `gisControl/warning-rule/index`
  - `gisControl/warning-record/index`
  - `gisControl/video-channel/index`
  - `gisControl/control-command/index`
  - `gisControl/dashboard/index`
- 后台页面沿用现有 GIS 新前端模式：`Page + Spin + VxeGrid + GisNativeSearchForm + GisNativeForm + 独立详情弹窗`。
- 支持配置类 CRUD、状态切换、采集任务运行、接入配置测试、监测数据手工/模拟写入、预警处置、视频地址查看/云台模拟请求、控制指令预检/认证/发送/撤销和监测汇总查询。
- 通过聚焦 Vitest 约束字典、API 路径、权限码、schema、页面边界和不触碰地图边界。

## 非目标

- 不建设大屏前端页面，不修改 `src/views/gisControl/largeScreen`。
- 不修改真实 GIS 一张图、Mars3D/Cesium、`src/views/gisControl/home` 或 `src/components/map`。
- 不接入真实 HTTP、MQTT、Modbus、GB28181、视频平台、通知渠道或控制网关。
- 不恢复旧 `src/adapter/form.ts`、`src/adapter/vxe-table.ts`、`useVbenForm` 或 `useVbenVxeGrid`。
- 不实现复杂图表大屏，监测看板页面只做后台式汇总卡片、简单列表和查询筛选。

## 方案

### API 与字典

新增三期 API 目录，每个模块保持 `index.ts + model.d.ts`：

- `src/api/gis/device-access-config`
- `src/api/gis/device-metric-config`
- `src/api/gis/device-collect-task`
- `src/api/gis/monitor-data`
- `src/api/gis/device-status`
- `src/api/gis/warning-rule`
- `src/api/gis/warning-record`
- `src/api/gis/video-channel`
- `src/api/gis/control-command`
- `src/api/gis/dashboard`

`DictEnum` 增加后端已初始化的 20 个三期字典类型，`_shared/options.ts` 导出对应 options，并纳入 `gisDictTypes`。

### 页面分组

配置类页面：

- 设备接入配置：列表、新增、编辑、详情、删除、启停、测试连接。
- 设备指标配置：列表、新增、编辑、详情、删除、启停。
- 设备采集任务：列表、新增、编辑、详情、删除、启停、运行采集任务。
- 预警规则：列表、新增、编辑、详情、删除、启停。
- 视频通道：列表、新增、编辑、详情、删除、启停，查看播放/录像地址，发送云台模拟请求。
- 远程控制指令：列表、新增、编辑、详情、删除，支持预检、认证、发送、撤销。

数据与处置页面：

- 监测数据：同一页面内用 Tabs 分为“最新数据”和“历史数据”，共用查询表单；提供手工写入和模拟写入弹窗。
- 预警记录：列表、详情、接收、处置、关闭、标记误报。

汇总页面：

- 监测看板：后台风格页面，查询栏支持时间范围、园区、企业、设备类型和预警等级；展示汇总指标卡片、预警等级、设备状态、排水排行、预警趋势、地图态势和实时动态。所有数据来自 `/gis/dashboard/*` 接口。

### 数据流

- 列表页通过 `proxyConfig.ajax.query` 合并分页和 `GisNativeSearchForm.getValues()`。
- 范围时间通过 `GisNativeSearchForm` 的 `timeMappings` 输出 `params.beginTime/endTime`，看板按后端 `GisDashboardQueryBo` 输出顶层 `beginTime/endTime`。
- 新增/编辑弹窗使用 `destroyOnClose: false`，关闭后重置表单。
- 详情弹窗使用 `Descriptions`，不把详情塞回编辑弹窗。
- 状态列使用 `ApiSwitch`，权限码对齐后端 SQL 和 Controller。
- 关系对象优先使用既有 `GisRelationSelector`，设备字段使用 `target: 'monitorDevice'`；企业字段使用 `target: 'enterprise'`；园区字段使用 `GisParkDeptSelect`。

## 错误处理

- 增删改接口使用 `postWithMsg`、`putWithMsg`、`deleteWithMsg` 维持项目统一提示。
- 动作接口由页面按钮控制 loading 或复用 `Popconfirm` 确认。
- 视频播放地址、录像地址和控制指令返回为空时以 `window.message.warning` 提示，不在页面造假。
- 监测数据写入失败交给请求层和后端提示，不在前端吞错。

## 测试与验收

- 新增前端三期契约测试，先红后绿：
  - 字典常量和 options 接入。
  - API 路径、方法和权限动作函数。
  - 页面目录、组件路径和地图边界。
  - 关键 schema：配置类 CRUD、监测数据写入、预警处置、视频控制、控制指令和看板查询。
- 聚焦验证命令使用 `pnpm exec vitest run --dom <三期测试文件>`。
- `pnpm test:unit -- <file>` 当前会触发既有全量测试基线问题；本轮验收记录会说明该限制。
- 最终运行 `git diff --check`，并对三期相关路径做静态扫描，确保不引入旧 adapter、不修改地图页。
