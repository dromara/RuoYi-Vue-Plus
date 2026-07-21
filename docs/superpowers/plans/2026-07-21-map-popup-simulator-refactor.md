# 地图弹窗模拟页组件化重构实施计划

## 基本信息

| 项目 | 内容 |
| --- | --- |
| 日期 | 2026-07-21 |
| 阶段 | GIS 二期 |
| 范围 | 后台运营页面 / 地图弹窗模拟页 |
| 前端仓库 | `nanda-gis-web` |
| 后端记录仓库 | `nanda-gis` |
| 全局变更 | [GIS-CHANGE-0084](../GIS-DESIGN-CHANGES.md) |
| 阶段台账 | [GIS 二期进度台账](../gis-phase2/README.md) |
| 状态 | ✅ 已完成 |

## 背景

地图弹窗模拟页承担检索、收藏、最近打开、根抽屉、嵌套抽屉、业务详情弹窗、编辑弹窗、删除、导出、附件、关系、监测、预警、运维记录和底部操作按钮等职责。

重构前，`index.vue` 和 `map-popup-detail-drawer.vue` 中存在大量 `bizType` 分支判断，不同业务类型的删除、导出、编辑弹窗、附件展示和底部操作直接写在页面或抽屉模板中。该结构导致新增或调整业务类型时需要跨文件补条件，维护风险高。

## 目标

- ✅ 页面入口只负责布局编排和事件转发，不直接感知具体业务删除、导出 API。
- ✅ 搜索、收藏、最近打开和抽屉栈状态抽离为 composable。
- ✅ 搜索区、检索结果、收藏/最近打开列表抽离为局部组件。
- ✅ 业务删除、导出按注册表集中管理。
- ✅ 业务详情、编辑、新增弹窗按注册表集中分派。
- ✅ 详情抽屉底部按钮从抽屉模板迁出。
- ✅ 基础信息和附件 tab 的通用渲染从抽屉模板迁出。
- ✅ 关联设施、排口、应急池和管网节点 tab 的关系卡片渲染从抽屉模板迁出。
- ✅ 标注处理记录 tab 和排口历史数据 tab 的大块条件模板从抽屉模板迁出。
- ✅ 管网运维记录、监测面板和企业/排口预警记录的大块条件模板从抽屉模板迁出。
- ✅ 专属 tab 的业务列表、筛选状态、loading、局部弹窗和增删查操作内聚到各自组件内部。
- ✅ 增加源码边界回归测试，防止退回页面硬编码。

## 实施清单

| 序号 | 任务 | 说明 | 状态 |
| --- | --- | --- | --- |
| 1 | 新增结构性回归测试 | 新增 `simulator-refactor.test.ts`，约束页面、业务操作、弹窗分派和详情抽屉边界 | ✅ 已完成 |
| 2 | 抽离搜索状态 | 新增 `use-map-popup-search.ts`，集中处理检索、收藏、最近打开、类型名称和搜索结果归一化 | ✅ 已完成 |
| 3 | 抽离抽屉栈状态 | 新增 `use-map-popup-drawer-stack.ts`，集中处理嵌套抽屉栈创建、关闭和重置 | ✅ 已完成 |
| 4 | 抽离入口页展示组件 | 新增 `map-popup-search-panel.vue`、`map-popup-grouped-results.vue`、`map-popup-simple-list.vue` | ✅ 已完成 |
| 5 | 抽离业务操作注册表 | 新增 `business-operations.ts`，集中管理企业、排口、管网、节点的删除，以及企业、排口、管网的导出 | ✅ 已完成 |
| 6 | 重构业务弹窗分派 | `map-popup-business-dialogs.vue` 改为 `detailDialogRegistry`、`editDialogRegistry`、`createDialogRegistry` | ✅ 已完成 |
| 7 | 抽离抽屉底部动作 | 新增 `map-popup-drawer-actions.vue`，保留原权限码、按钮文案和事件协议 | ✅ 已完成 |
| 8 | 抽离通用 tab 内容 | 新增 `map-popup-tab-content.vue`，承接基础信息和附件面板渲染 | ✅ 已完成 |
| 9 | 抽离关系 tab 内容 | 新增 `map-popup-relation-groups.vue`，承接关联设施、排口、应急池和管网节点卡片渲染、关系分组过滤和详情跳转事件 | ✅ 已完成 |
| 10 | 抽离标注处理记录 tab | 新增 `map-popup-marker-process-records.vue`，承接处理记录时间轴、卡片字段、详情打开和刷新/新增按钮 | ✅ 已完成 |
| 11 | 抽离排口历史数据 tab | 新增 `map-popup-outfall-history-records.vue`，承接历史筛选、汇总卡片、历史监测卡片列表和导出按钮 | ✅ 已完成 |
| 12 | 抽离管网运维记录 tab | 新增 `map-popup-pipeline-operation-records.vue`，承接运维记录筛选、卡片字段、现场图片预览、新增和删除入口 | ✅ 已完成 |
| 13 | 抽离监测面板 | 新增 `map-popup-monitoring-panel.vue`，承接排口实时监测、企业监测汇总、通用监测汇总和设备清单渲染 | ✅ 已完成 |
| 14 | 抽离预警记录 tab | 新增 `map-popup-warning-records.vue`，承接排口/企业预警筛选、状态字典展示和卡片列表 | ✅ 已完成 |
| 15 | 内聚专属 tab 业务状态和操作 | 管网运维、排口历史、监测、预警和标注处理记录组件内部维护业务列表、筛选、loading、局部弹窗和增删查操作；`map-popup-detail-drawer.vue` 仅传 `detail`、`active` 和必要跨层事件 | ✅ 已完成 |
| 16 | 更新既有源码断言测试 | 将旧的页面级硬编码断言改为注册表和局部组件边界断言 | ✅ 已完成 |
| 17 | 聚焦验证 | 运行地图弹窗模拟页聚焦测试、ESLint、类型过滤和空白检查 | ✅ 已完成 |

## 文件变更记录

### 新增文件

| 文件 | 职责 |
| --- | --- |
| `src/views/gisControl/map-popup-simulator/use-map-popup-search.ts` | 检索、收藏、最近打开状态和结果归一化 |
| `src/views/gisControl/map-popup-simulator/use-map-popup-drawer-stack.ts` | 嵌套地图弹窗抽屉栈状态 |
| `src/views/gisControl/map-popup-simulator/business-operations.ts` | 业务删除和导出注册表 |
| `src/views/gisControl/map-popup-simulator/map-popup-search-panel.vue` | 搜索表单展示 |
| `src/views/gisControl/map-popup-simulator/map-popup-grouped-results.vue` | 分组检索结果展示 |
| `src/views/gisControl/map-popup-simulator/map-popup-simple-list.vue` | 收藏和最近打开列表展示 |
| `src/views/gisControl/map-popup-simulator/map-popup-drawer-actions.vue` | 详情抽屉底部操作按钮 |
| `src/views/gisControl/map-popup-simulator/map-popup-tab-content.vue` | 基础信息和附件 tab 通用内容 |
| `src/views/gisControl/map-popup-simulator/map-popup-relation-groups.vue` | 关系 tab 分组、卡片字段和嵌套详情跳转 |
| `src/views/gisControl/map-popup-simulator/map-popup-marker-process-records.vue` | 标注处理记录列表加载、时间轴、详情弹窗和新增处理记录入口 |
| `src/views/gisControl/map-popup-simulator/map-popup-outfall-history-records.vue` | 排口历史数据加载、筛选、汇总和卡片列表 |
| `src/views/gisControl/map-popup-simulator/map-popup-pipeline-operation-records.vue` | 管网运维记录加载、筛选、现场图片、新增弹窗和删除入口 |
| `src/views/gisControl/map-popup-simulator/map-popup-monitoring-panel.vue` | 排口实时监测加载、企业监测汇总、通用监测和设备清单 |
| `src/views/gisControl/map-popup-simulator/map-popup-warning-records.vue` | 排口/企业预警记录加载、筛选和卡片列表 |
| `src/views/gisControl/map-popup-simulator/__tests__/simulator-refactor.test.ts` | 组件边界回归测试 |

### 修改文件

| 文件 | 调整内容 |
| --- | --- |
| `src/views/gisControl/map-popup-simulator/index.vue` | 瘦身为页面编排层，移除业务删除/导出 API 直接导入和列表渲染细节 |
| `src/views/gisControl/map-popup-simulator/map-popup-business-dialogs.vue` | 改为弹窗注册表分派 |
| `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue` | 引入 `MapPopupDrawerActions`、`MapPopupTabContent`、`MapPopupRelationGroups`、`MapPopupMarkerProcessRecords`、`MapPopupOutfallHistoryRecords`、`MapPopupPipelineOperationRecords`、`MapPopupMonitoringPanel` 与 `MapPopupWarningRecords`，移除底部动作长分支、附件分支、关系卡片分支、标注处理记录分支、排口历史数据分支、管网运维记录分支、监测分支、预警分支，以及这些专属 tab 的业务列表状态、筛选状态、局部弹窗和增删查函数 |
| `src/views/gisControl/map-popup-simulator/__tests__/*.test.ts` | 旧源码断言迁移到新组件/注册表边界 |

## 验收记录

| 验证项 | 命令或方式 | 结果 | 说明 |
| --- | --- | --- | --- |
| 地图弹窗模拟聚焦测试 | `pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__` | ✅ 通过 | 9 个测试文件、48 个测试通过 |
| 目标目录 ESLint | `pnpm exec eslint src/views/gisControl/map-popup-simulator --ext .ts,.vue` | ✅ 通过 | 无 ESLint 输出 |
| 本模块类型过滤 | `pnpm exec vue-tsc --noEmit --skipLibCheck --pretty false 2>&1 \| rg "map-popup-simulator" \|\| true` | ✅ 通过 | 无 `map-popup-simulator` 相关类型错误输出 |
| 前端空白检查 | `git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check` | ✅ 通过 | 无输出 |
| 后端空白检查 | `git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check` | ✅ 通过 | 无输出 |
| 前端全量 typecheck | `pnpm typecheck` | ⚠️ 既有基线失败 | 失败集中在 `components/map/map_3d/popup/*`、`workflow/*`、`largeScreen/*` 等既有非本次范围路径；本模块过滤无诊断 |

## 后续约束

- 后续新增地图弹窗业务类型时，优先扩展注册表或业务配置，不在 `index.vue` 中新增业务类型分支。
- 关系 tab 的展示字段和打开详情逻辑继续维护在 `map-popup-relation-groups.vue`，不要重新写回 `map-popup-detail-drawer.vue`。
- 标注处理记录、排口历史数据、管网运维记录、监测面板和预警记录的展示、业务数据加载、筛选状态、loading 和局部操作继续维护在对应局部组件中，`map-popup-detail-drawer.vue` 只保留主详情加载、关系加载、抽屉状态和跨业务事件转发。
- 不能把删除、导出和编辑弹窗分派重新写回页面入口。
- 源码边界测试应保留，防止组件化边界回退。
