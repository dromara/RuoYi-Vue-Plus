# GIS 前端移除三期共享 CRUD 与共享搜索表单设计

## 1. 需求概述

前端计划移除 `phase3-crud-page` 组件，并将所有使用页面改为独立使用原生 Antdv/VXE 组件；同时移除 `GisNativeSearchForm` 共享搜索表单，每个业务模块在自己的目录中维护 `*-search.vue`。

本次变更只调整页面组织方式和组件边界，不改变后端 API、请求参数、权限码、字典、列表字段、表单字段或业务交互语义。

## 2. 已确认范围

### 2.1 必须迁移

以下 10 个三期页面移除 `Phase3CrudPage`，在页面内独立实现列表页：

- `device-raw-data`
- `device-collect-task`
- `warning-record`
- `device-control-action`
- `device-access-config`
- `warning-rule`
- `device-metric-config`
- `mqtt-topic-rule`
- `control-command`
- `video-channel`

以下现有 GIS 搜索页面不再引用 `_shared/native-search-form.vue`，改为本模块 `*-search.vue` 直接使用原生 Antdv 表单控件：

- `change-log`
- `device-bind`
- `emergency-pool`
- `enterprise`
- `export-log`
- `hydraulic-facility`
- `import-log`
- `marker`
- `monitor-device`
- `outfall`
- `pipeline-node`
- `pipeline`
- `river`
- `topology-edge`

三期页面新增独立搜索组件：

- 10 个 CRUD 页面各自新增 `<module>-search.vue`；
- `dashboard` 新增 `dashboard-search.vue`；
- `monitor-data` 新增 `monitor-data-search.vue`。

### 2.2 不在本次删除范围

- `GisNativeForm`、`native-form.vue` 和 `native-form.ts` 保留，用于新增/编辑弹窗以及监测数据写入表单；
- `_shared/relation-selector.vue`、`SearchButtonGroup`、`tableSeachClass`、字典渲染和 VXE 默认配置保留；
- 后端接口、数据库、路由菜单和权限码不变；
- 不新增新的 CRUD 或搜索共享抽象。

## 3. 页面架构

### 3.1 独立 CRUD 页面

每个三期 CRUD 页面直接拥有以下职责：

1. `Page` 页面容器和 `Spin` 加载状态；
2. 本模块搜索组件 ref、查询提交/重置处理和 `useTableQuery`；
3. `withDefaultVxeGridOptions`、分页请求、复选框保留和选中行同步；
4. 本模块增删改、详情、批量删除、状态切换和行操作；
5. `useVbenModal`、`GisNativeForm` 和 `Descriptions` 详情弹窗；
6. 本模块特殊 toolbar action、更多菜单、轮询或业务弹窗。

实现结构参考 `enterprise/index.vue` 和 `outfall/index.vue`。页面可以共享底层工具函数，但不能重新建立一个承担完整 CRUD 生命周期的通用页面组件。

### 3.2 独立搜索组件

每个 `*-search.vue` 直接维护自己的表单模型和 schema，使用：

- `Form`、`Card`、`SearchButtonGroup`、`tableSeachClass`；
- `Input`、`Select`、`DatePicker.RangePicker`、`GisRelationSelector` 等原生/业务选择控件；
- `getValues()` 暴露经过清理和时间范围转换的查询参数；
- `resetFields()` 或等价方法供父页面在查询 reload 时使用；
- `submit` 和 `reset` 事件保持现有页面调用约定。

时间范围字段统一在各自搜索组件内转换：默认映射到 `params.beginTime`/`params.endTime`；看板时间范围映射为顶层 `beginTime`/`endTime`。空范围删除原字段，日期格式继续使用 `formatDateTime`。

## 4. 行为兼容要求

- 查询仍使用分页参数 `pageNum/pageSize`，不会丢失搜索条件；
- 回车提交、搜索折叠、重置和日期范围序列化行为保持一致；
- 复选框使用当前页与 reserve 行合并，批量操作后清理两类选中状态；
- 详情、编辑、新增、删除、批量删除、状态切换、更多操作和权限指令保持原编码；
- `device-collect-task`、`device-control-action`、`device-access-config`、`warning-rule`、`device-metric-config`、`mqtt-topic-rule`、`video-channel` 的新增编辑表单继续使用 `GisNativeForm`；
- `warning-record` 的批量处置、`control-command` 的执行弹窗/日志抽屉和 `device-access-config` 的测试/清理上报记录行为不变；
- 配置了轮询的页面保留 `onActivated`、`onDeactivated`、`onBeforeUnmount` 生命周期清理，未配置轮询的页面不新增轮询。

## 5. 文件边界

### 5.1 删除文件

- `nanda-gis-web/src/views/gisControl/phase3/shared/phase3-crud-page.vue`
- `nanda-gis-web/src/views/gisControl/phase3/shared/types.ts`（确认无其他生产引用后删除）
- `nanda-gis-web/src/views/gisControl/_shared/native-search-form.vue`

### 5.2 修改/新增文件

- 10 个三期 CRUD `index.vue`；
- 现有 GIS `*-search.vue` 包装组件；
- 三期 10 个新搜索组件、`dashboard-search.vue`、`monitor-data-search.vue`；
- 三期契约测试、warning/control/mqtt 相关结构测试；
- 必要时新增页面搜索行为测试，防止重新引用共享搜索组件或旧 adapter。

## 6. 测试设计

测试先行增加迁移契约：

1. 全仓 `src/views/gisControl` 不包含 `Phase3CrudPage`、`phase3-crud-page.vue`、`GisNativeSearchForm` 和 `_shared/native-search-form.vue` 引用；
2. 10 个三期页面直接包含 `Page`、`VxeGrid`、`GisNativeSearchForm` 不再适用，改为引用本地 `*-search.vue`；
3. 每个三期搜索组件直接包含 `SearchButtonGroup`、原生 `Form` 和本模块 schema/表单模型；
4. 原有 API、权限、字典、地图边界和禁止旧 adapter 的契约继续通过；
5. 对时间范围搜索组件覆盖空范围、有效范围和目标字段映射；
6. 对特殊页面保留批量处置、执行日志、轮询和业务操作的源码契约。

验证顺序：先运行新增迁移测试确认失败，再逐组迁移；每组完成后运行对应 Vitest，最终运行 GIS 前端聚焦测试、修改路径 ESLint、触达路径 typecheck 和 `git diff --check`。

## 7. 非目标与风险

- 不把 `GisNativeForm` 一并删除；如果后续要移除，需要另行设计原生编辑表单迁移；
- 不修改所有 GIS 页面视觉布局，只保持现有表格优先布局并消除共享页面组件耦合；
- 页面内联会增加重复代码，接受这一成本以换取页面职责清晰和独立演进；
- 搜索组件数量增加，必须通过契约测试确保每个模块的字段、事件和时间映射不丢失；
- 迁移期间不得直接删除共享文件，必须先消除全部生产和测试引用并完成残留扫描。

## 8. 验收

- `rg` 全仓扫描无 `Phase3CrudPage`、`phase3-crud-page.vue`、`GisNativeSearchForm` 和 `_shared/native-search-form.vue` 残留；
- 10 个三期 CRUD 页面和所有原有 GIS 搜索页面均可独立编译，使用原生页面/表单结构；
- 现有聚焦 Vitest、修改路径 ESLint、触达路径 typecheck 和 `git diff --check` 通过；
- 既有查询、分页、搜索重置、时间过滤、权限、增删改、详情、批量操作、状态切换、轮询和特殊业务动作行为不回退。
