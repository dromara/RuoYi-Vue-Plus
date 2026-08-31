# GIS 一期进度台账

> 本文档是 GIS 一期的阶段进度台账，用于区分后端进度、前端进度、待确认事项和验收记录。
>
> 详细设计和实施步骤仍保留在 `docs/superpowers/specs` 与 `docs/superpowers/plans`，本页只做可视化台账和索引。
> 所有跨阶段或不明确属于某一期的设计变更，统一记录到 [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md)。

## 使用规则

- 每次新增、调整或撤销需求时，先或同步更新 [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md)。
- 每次完成一个可验收任务时，同步更新“后端任务台账”或“前端任务台账”的状态、提交和验证结果。
- 每次出现影响实现方向的取舍时，先判断是否为全局设计决策；全局决策写入 [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md)，仅影响一期执行的事项写入本台账。
- 每次有依赖外部配置、菜单、部署、联调或产品确认的问题时，追加到“待确认事项”。
- 状态统一使用：✅ 已完成、🔄 进行中、⏸️ 暂缓、⚠️ 有限制、❌ 未开始。

## 文档索引

| 类型 | 文档 | 说明 |
| --- | --- | --- |
| 后端设计 | [基础主数据设计](../specs/2026-06-16-gis-phase1-basic-master-data-design.md) | 企业、河道、管网 |
| 后端设计 | [关联数据设计](../specs/2026-06-16-gis-phase1-associated-data-design.md) | 排口、应急池、水利设施、排水节点 |
| 后端设计 | [设备与绑定设计](../specs/2026-06-16-gis-phase1-monitor-device-bind-design.md) | 监测设备、设备绑定 |
| 后端设计 | [监测设备编辑安装位置绑定更新设计](../specs/2026-07-24-gis-monitor-device-bind-edit-design.md) | 编辑设备更换安装位置时直接更新原绑定并保留绑定 ID（该能力已由 GIS-CHANGE-0184 整体下线） |
| 前后端设计 | [设备绑定职责收口设计](../specs/2026-08-31-gis-device-bind-adjustment-design.md) | 设备新增/修改移除绑定逻辑、设备响应多绑定列表、启用绑定清空解绑时间 |
| 前端设计 | [前端后台管理界面设计](../specs/2026-06-17-gis-phase1-frontend-design.md) | 一期后台管理前端 |
| 前后端设计 | [关联选择器扩展设计](../specs/2026-06-18-gis-relation-selector-expanded-design.md) | 关联选择器资源配置拆分、管网/设备/排口/应急池/水利设施/排水节点选择器、查询多选后端支持 |
| 后端设计 | [关联对象返回设计](../specs/2026-06-18-gis-relation-object-response-design.md) | 关联 ID 响应额外返回实际业务对象字段 |
| 前后端设计 | [所属园区字段收口设计](../specs/2026-06-23-gis-dept-park-refactor-design.md) | GIS 业务“所属区域”统一调整为“所属园区”，字段继续使用 `deptId/dept_id` |
| 前后端设计 | [管网节点与起终点选择设计](../specs/2026-06-24-gis-pipeline-node-endpoint-design.md) | 排水节点产品口径调整为节点管理，新增管网端点类型，管网起点/终点节点改为弹窗选择并补齐后端校验 |
| 后端设计 | [企业导入按名称更新设计](../specs/2026-08-22-gis-enterprise-import-name-upsert-design.md) | 企业 Excel 按全库企业名称匹配，重复记录更新而非新增 |
| 后端设计 | [排口导入所属对象名称转ID设计](../specs/2026-08-24-gis-outfall-import-target-name-to-id-design.md) | 排口导入“所属对象”按“所属对象类型”查对应表名称转ID |
| 后端设计 | [排口上游排水户拓扑分析设计](../specs/2026-08-26-gis-outfall-drainage-user-topology-analysis-design.md) | 按排口节点沿启用管网追溯上游节点并返回排水户清单 |
| 全局变更 | [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md) | 所有阶段、所有模块的设计变更统一入口 |
| 后端计划 | [基础主数据计划](../plans/2026-06-16-gis-phase1-basic-master-data.md) | 第 1 步后端任务 |
| 后端计划 | [关联数据计划](../plans/2026-06-16-gis-phase1-associated-data.md) | 第 2 步后端任务 |
| 后端计划 | [设备与绑定计划](../plans/2026-06-16-gis-phase1-monitor-device-bind.md) | 第 3 步后端任务 |
| 后端计划 | [导入导出计划](../plans/2026-06-16-gis-phase1-excel-import-export.md) | 第 4 步后端任务 |
| 后端计划 | [日志审计计划](../plans/2026-06-16-gis-phase1-audit-logs.md) | 第 5 步后端任务 |
| 后端计划 | [权限验收计划](../plans/2026-06-17-gis-phase1-permission-acceptance.md) | 一期权限验收 |
| 后端计划 | [排口上游排水户拓扑分析计划](../plans/2026-08-26-gis-outfall-drainage-user-topology-analysis.md) | 排口沿启用管网追溯上游节点并返回排水户清单 |
| 前端计划 | [前端后台管理计划](../plans/2026-06-17-gis-phase1-frontend.md) | 一期前端任务 |

## 总体状态

| 方向 | 状态 | 当前结论 | 主要限制 |
| --- | --- | --- | --- |
| 后端 | ✅ 已完成 | 9 类核心要素、导入导出、三类日志和审计闭环已落地 | 导入错误清单下载、预校验确认、异步导入、导出文件持久化暂缓 |
| 前端 | ✅ 已完成 | 12 类后台页面、GIS API、共享导入、独立详情弹窗、日志详情和关联入口已落地 | 需在目标环境执行 GIS 菜单 SQL 并给业务角色授权 |
| 联调 | ⚠️ 有限制 | 接口路径、权限和菜单初始化 SQL 已按后端 Controller 对齐 | 仍需在目标环境确认脚本执行、角色授权和真实数据 |
| 验收 | ⚠️ 有限制 | 前端构建通过，GIS 路径 typecheck 过滤无新增错误 | 前端全量 typecheck 存在项目既有基线问题 |

## 后端任务台账

| 阶段 | 任务 | 任务说明 | 设计/计划 | 实现提交 | 验证记录 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| 基础主数据 | 基础 SQL | 新增 `gis_enterprise`、`gis_river`、`gis_pipeline` 三张表，补齐中文注释、索引、逻辑删除字段 | [设计](../specs/2026-06-16-gis-phase1-basic-master-data-design.md) / [计划 Task 1](../plans/2026-06-16-gis-phase1-basic-master-data.md#task-1建立-gis-基础主数据-sql) | `ec7b50692` | SQL 类型策略检查、主模块编译 | ✅ 已完成 |
| 基础主数据 | 基础枚举 | 新增通用状态、河道等级、管网类型枚举 | [计划 Task 2](../plans/2026-06-16-gis-phase1-basic-master-data.md#task-2补齐基础枚举) | `ec7b50692` | `GisEnumTypePolicyTest` | ✅ 已完成 |
| 基础主数据 | 企业 CRUD 闭环 | 企业分页、列表、详情、新增、修改、状态、删除保护，历史空间要素同步已从一期收口移除 | [计划 Task 3](../plans/2026-06-16-gis-phase1-basic-master-data.md#task-3实现企业基础信息闭环) | `ec7b50692` | `GisEnterpriseServiceImplTest`、主模块编译 | ✅ 已完成 |
| 基础主数据 | 排水户等级维护 | 一般/重点排水户改为在排水户基础信息与表内维护：`gis_enterprise` 新增 `drainage_user_level` 字段，新增 `gis_drainage_user_level` 字典（NORMAL 一般 / KEY 重点），新增、编辑、导入导出均支持维护，企业统计接口一般/重点排水户数量按真实等级统计 | [变更 `GIS-CHANGE-0180`](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisDrainageUserLevelContractTest`、`GisEnterpriseServiceImplTest`、`GisStatisticsControllerPolicyTest` 通过；JDK25 `ruoyi-gis` 编译与 `git diff --check` 通过 | ✅ 已完成 |
| 基础主数据 | 排口统计口径修正 | 排口统计的污水/雨水排口按企业类排口（企业、公建、小区）统计，两者之和等于企业排口总数，不再统计河道排口 | [变更 `GIS-CHANGE-0181`](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisStatisticsOutfallPolicyTest`、`GisStatisticsControllerPolicyTest` 及既有回归通过；实测企业排口 743 = 污水 357 + 雨水 386；JDK25 `ruoyi-gis` 编译与 `git diff --check` 通过 | ✅ 已完成 |
| 基础主数据 | 雨水篦独立节点类型 | 新增独立节点类型 RAIN_GRATE（雨水篦），设施统计与图层导入不再靠名称/附属物含“篦”筛选，改为按节点类型；历史数据按名称含“篦”清洗为 RAIN_GRATE | [变更 `GIS-CHANGE-0183`](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 开发库已执行增量脚本：RAIN_GRATE 7421、雨水井 6027、污水井 4300，幂等验证通过；`GisStatisticsFacilityPolicyTest`、`GisLayerServiceImplTest` 及聚焦回归通过；JDK25 `ruoyi-gis` 编译与 `git diff --check` 通过 | ✅ 已完成 |
| 基础主数据 | 统计接口增强 | 河道统计每条河道返回排口数量与河道长度；新增设施统计接口统计雨水井、雨水篦、污水井、泵站、节制闸、监测设备数量 | [变更 `GIS-CHANGE-0182`](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisStatisticsFacilityPolicyTest`、`GisStatisticsControllerPolicyTest` 及既有回归通过；实测雨水井 6027、雨水篦 7415、污水井 4306、泵站 1、节制闸 1、监测设备 17；JDK25 `ruoyi-gis` 编译与 `git diff --check` 通过 | ✅ 已完成 |
| 基础主数据 | 河道 CRUD 闭环 | 河道分页、列表、详情、新增、修改、状态、删除保护 | [计划 Task 4](../plans/2026-06-16-gis-phase1-basic-master-data.md#task-4实现河道基础信息闭环) | `ec7b50692` | `GisRiverServiceImplTest`、主模块编译 | ✅ 已完成 |
| 基础主数据 | 管网 CRUD 闭环 | 管网页面所需后端分页、列表、详情、新增、修改、状态、删除保护 | [计划 Task 5](../plans/2026-06-16-gis-phase1-basic-master-data.md#task-5实现管网基础信息闭环) | `ec7b50692` | `GisPipelineServiceImplTest`、主模块编译 | ✅ 已完成 |
| 基础主数据 | 管网埋深拆分起终点 | 管网“埋设深度”拆分为“起点埋深”“终点埋深”两个字段；已确认不保留历史数据，全量 SQL 与增量 SQL 同步调整 | [变更 `GIS-CHANGE-0167`](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisPipelineBurialDepthPolicyTest`（后端聚焦测试通过）；前端 `pipeline-burial-depth.test.ts` 通过 | ✅ 已完成 |
| 基础主数据 | 管网与节点基础信息字段补充 | 管线节点新增归属信息（市政）、材质、井室类型（三通井）、是否满水、探测单位、探测日期，节点类型增加三通井；管网新增归属信息、施工方式（明挖/顶管/拖拉管），前后端、全量与增量 SQL、地图弹窗展示同步 | [设计](../specs/2026-08-26-gis-pipeline-basic-fields-design.md) / [计划](../plans/2026-08-26-gis-pipeline-basic-fields.md) / [变更 `GIS-CHANGE-0171`](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端 `GisPipelineBasicFieldsPolicyTest` 7 个及枚举/埋深/导入契约聚焦测试通过（仅既有 2 个基线失败）；前端 5 个聚焦测试 20 个通过，修改路径 ESLint 无新增诊断，typecheck 仅既有基线 | ✅ 已完成 |
| 基础主数据 | 第 1 步交付复盘 | diff 检查、SQL 类型检查、编译验证、GIS 复盘更新 | [计划 Task 6](../plans/2026-06-16-gis-phase1-basic-master-data.md#task-6验证文档和提交) | `ec7b50692` | `git diff --check`、`mvn ... compile` | ✅ 已完成 |
| 关联数据 | 关联数据测试先行 | 补充排口、应急池、水利设施、排水节点和删除保护测试 | [设计](../specs/2026-06-16-gis-phase1-associated-data-design.md) / [计划 Task 1](../plans/2026-06-16-gis-phase1-associated-data.md#task-1测试先行) | `c05829380` | 目标测试红绿验证 | ✅ 已完成 |
| 关联数据 | 排口 CRUD 闭环 | 排口 SQL、枚举、分层代码、业务校验和 Controller | [计划 Task 2](../plans/2026-06-16-gis-phase1-associated-data.md#task-2实现排口后端闭环) | `c05829380` | `GisOutfallServiceImplTest` | ✅ 已完成 |
| 关联数据 | 应急池 CRUD 闭环 | 应急池 SQL、枚举、分层代码、企业归属校验和 Controller | [计划 Task 3](../plans/2026-06-16-gis-phase1-associated-data.md#task-3实现应急池后端闭环) | `c05829380` | `GisEmergencyPoolServiceImplTest` | ✅ 已完成 |
| 关联数据 | 水利设施 CRUD 闭环 | 河道水利设施 SQL、枚举、分层代码、业务校验和 Controller | [计划 Task 4](../plans/2026-06-16-gis-phase1-associated-data.md#task-4实现河道水利设施后端闭环) | `c05829380` | `GisHydraulicFacilityServiceImplTest` | ✅ 已完成 |
| 关联数据 | 水利设施关联设备聚合详情 | 按设施 ID 返回基础信息，并从启用设备绑定中按泵站、电柜、视频设备类型分组返回完整设备对象 | [设计](../specs/2026-08-20-gis-hydraulic-facility-device-metrics-design.md) / [计划](../plans/2026-08-20-gis-hydraulic-facility-device-metrics.md) / [GIS-CHANGE-0136](../GIS-DESIGN-CHANGES.md) | 当前工作区 | `GisHydraulicFacilityDetailServiceTest,GisPhase3ControllerPolicyTest` 覆盖设施不存在、启用绑定、重复去重、多类型分组和路由权限 | ✅ 已完成 |
| 关联数据 | 水利设施设备最新指标 | 设施详情中的每个泵站、电柜、视频设备同时返回设备对象和分钟级最新指标列表 | [设计](../specs/2026-08-20-gis-hydraulic-facility-latest-metrics-design.md) / [计划](../plans/2026-08-20-gis-hydraulic-facility-latest-metrics.md) / [GIS-CHANGE-0137](../GIS-DESIGN-CHANGES.md) | 当前工作区 | `GisHydraulicFacilityDetailServiceTest` 覆盖指标返回、无指标保留设备和跨类型设备只查询一次 latest | ✅ 已完成 |
| 关联数据 | 排水节点 CRUD 闭环 | 排水节点 SQL、枚举、分层代码、业务校验和 Controller | [计划 Task 5](../plans/2026-06-16-gis-phase1-associated-data.md#task-5实现排水节点后端闭环) | `c05829380` | `GisPipelineNodeServiceImplTest` | ✅ 已完成 |
| 关联数据 | 主数据删除保护强化 | 企业、河道、管网删除前校验真实关联数据 | [计划 Task 6](../plans/2026-06-16-gis-phase1-associated-data.md#task-6强化主数据删除保护) | `c05829380` | 主数据删除保护测试 | ✅ 已完成 |
| 关联数据 | 第 2 步交付复盘 | diff 检查、SQL 类型检查、目标测试、编译、GIS 复盘更新 | [计划 Task 7](../plans/2026-06-16-gis-phase1-associated-data.md#task-7最终验证复盘和提交) | `c05829380` | `git diff --check`、目标测试、主模块编译 | ✅ 已完成 |
| 设备与绑定 | 设备绑定测试先行 | 新增监测设备、设备绑定服务测试和枚举策略测试 | [设计](../specs/2026-06-16-gis-phase1-monitor-device-bind-design.md) / [计划 Task 1](../plans/2026-06-16-gis-phase1-monitor-device-bind.md#task-1测试先行) | `b1c19e03f` | 目标测试红绿验证 | ✅ 已完成 |
| 设备与绑定 | SQL、枚举和分层代码 | 新增 `gis_monitor_device`、`gis_device_bind`，补齐设备相关枚举和标准分层 | [计划 Task 2](../plans/2026-06-16-gis-phase1-monitor-device-bind.md#task-2sql枚举和分层代码) | `b1c19e03f` | 编译和枚举策略测试 | ✅ 已完成 |
| 设备与绑定 | 业务规则与删除保护 | 设备唯一性、坐标、枚举校验，绑定重复校验，解除绑定，删除保护 | [计划 Task 3](../plans/2026-06-16-gis-phase1-monitor-device-bind.md#task-3业务规则与删除保护) | `b1c19e03f` | `GisMonitorDeviceServiceImplTest`、`GisDeviceBindServiceImplTest` | ✅ 已完成 |
| 设备与绑定 | 第 3 步交付复盘 | 目标测试、主模块编译、diff 和 SQL 类型检查、GIS 复盘更新 | [计划 Task 4](../plans/2026-06-16-gis-phase1-monitor-device-bind.md#task-4验证与复盘) | `b1c19e03f` | 目标测试、主模块编译 | ✅ 已完成 |
| 设备与绑定 | 监测设备表单内绑定 | 新增/修改监测设备时可选填写 `bindTargetType/bindTargetId` 维护当前启用绑定；不传不影响已有绑定，只传一项报错；设备查询响应返回当前启用绑定用于编辑回显 | [GIS-CHANGE-0089](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisMonitorDeviceServiceImplTest,GisDeviceStatusServiceImplTest` 共 13 个测试通过；`mvn -pl ruoyi-modules/ruoyi-gis -DskipTests compile` 通过；`git diff --check` 通过 | ✅ 已完成 |
| 设备与绑定 | 编辑安装位置更新原绑定 | 编辑监测设备更换安装位置时保留当前绑定 `bindId`，直接修改目标类型、目标 ID 和绑定时间，不再停用原记录后新增 | [设计](../specs/2026-07-24-gis-monitor-device-bind-edit-design.md) / [计划](../plans/2026-07-24-gis-monitor-device-bind-edit.md) / [GIS-CHANGE-0115](../GIS-DESIGN-CHANGES.md) | `ac5dcfd61` | 设备离线阈值测试对齐 60 分钟后，`GisMonitorDeviceServiceImplTest,GisDeviceBindServiceImplTest` 共 27 个测试通过；17 个 Reactor 模块主代码编译通过；`git diff --check` 和旧逻辑扫描无输出 | ✅ 已完成 |
| 设备与绑定 | 设备绑定职责收口与多绑定响应 | 设备新增/修改移除“位置类型/安装位置”字段与顺手绑定逻辑（GIS-CHANGE-0089/0115 的表单内绑定能力整体下线），绑定完全由设备绑定管理控制；设备详情/列表响应改 `bindTargets` 启用绑定列表（类型/ID/名称/编码，详情每项“名称(编码)”逗号分隔）；绑定状态改回启用时清空 `unbind_time` | [设计](../specs/2026-08-31-gis-device-bind-adjustment-design.md) / [变更 `GIS-CHANGE-0184`](../GIS-DESIGN-CHANGES.md) | 后端 `ab1c56450`、`72012d47c`；前端仓库 `491915ad1` | 后端 `GisMonitorDeviceServiceImplTest`(19)、`GisDeviceBindServiceImplTest`(11) 及监测写入/地图/目标解析回归(59) 通过，全量 832 个仅 8 个既有基线失败（干净树复核一致）；前端 monitor-device 9 个测试通过、改动路径 typecheck 无诊断；`git diff --check` 通过 | ✅ 已完成 |
| 导入导出 | 9 类要素导出接口 | 9 个 Controller 增加 `POST /export` | [计划 Task 1](../plans/2026-06-16-gis-phase1-excel-import-export.md#task-1补齐-9-类要素导出接口) | `cf366b15d` | 路由静态核对返回 9 条 | ✅ 已完成 |
| 导入导出 | 9 类模板下载接口 | 9 个 Controller 增加 `GET /template`，BO 补 Excel 表头 | [计划 Task 2](../plans/2026-06-16-gis-phase1-excel-import-export.md#task-2补齐-9-类要素模板下载接口) | `cf366b15d` | 路由静态核对返回 9 条 | ✅ 已完成 |
| 导入导出 | 9 类导入接口 | 9 个 Controller 增加 `POST /import`，统一调用导入服务 | [计划 Task 3](../plans/2026-06-16-gis-phase1-excel-import-export.md#task-3补齐-9-类要素导入接口) | `cf366b15d` | 路由静态核对返回 9 条 | ✅ 已完成 |
| 导入导出 | VO 导出字段注解 | 9 类 VO 补齐 `@ExcelProperty`，统一空间要素不纳入本步 | [计划 Task 4](../plans/2026-06-16-gis-phase1-excel-import-export.md#task-4补齐-vo-导出字段注解) | `cf366b15d` | `GisSpatialFeature` diff 核对无输出 | ✅ 已完成 |
| 导入导出 | 导入服务测试 | 覆盖成功导入、解析错误短路、业务错误聚合 | [计划 Task 5](../plans/2026-06-16-gis-phase1-excel-import-export.md#task-5补齐导入服务测试) | `cf366b15d` | `GisExcelImportServiceTest` | ✅ 已完成 |
| 导入导出 | 第 4 步交付复盘 | 主代码编译、diff 检查、状态核对、GIS 复盘更新 | [计划 Task 6](../plans/2026-06-16-gis-phase1-excel-import-export.md#task-6复盘与交付验证) | `cf366b15d` | `mvn ... compile`、`git diff --check` | ✅ 已完成 |
| 导入导出 | 排口导入导出口径统一 | 排口导入“所属对象”列按“所属对象类型”查对应业务表名称转ID，转换失败原因透出；导出字典字段同步转中文标签 | [设计](../specs/2026-08-24-gis-outfall-import-target-name-to-id-design.md) / 变更 `GIS-CHANGE-0159`、`GIS-CHANGE-0160` | 待提交 | `GisTargetObjectNameResolverTest`、`GisTargetObjectExcelConverterTest`、`GisOutfallExcelImportPolicyTest`、`GisRelationObjectVoPolicyTest`；`ruoyi-gis` 全量 626 个测试通过 | ✅ 已完成 |
| 导入导出 | 排口所属对象类型字典独立 | 排口“所属对象类型”单独使用 `gis_outfall_target_type`（河道/公建/小区/企业），选择器按类型切换河道/排水户并过滤排水户类型，排水户选择器展示类型列，导入按新字典解析 | [变更 `GIS-CHANGE-0161`](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisOutfallTargetTypeSqlPolicyTest`、`GisTargetObjectNameResolverTest`、`GisOutfallServiceImplTest`、`GisMapServiceImplTest`、`GisTopologyServiceImplTest`、`GisEnterpriseServiceImplTest`；`ruoyi-gis` 全量 683 个测试通过；前端排口 schema 与共享关系选择器测试通过 | ✅ 已完成 |
| 关联查询 | 排口上游排水户拓扑分析设计 | 新增排口专用查询接口，沿启用管网追溯全部上游节点，按节点筛选三类排水户并返回精简排水户信息（仅基础与空间定位字段），同时返回管网流向线（起终点坐标、长度、材质、埋深） | [设计](../specs/2026-08-26-gis-outfall-drainage-user-topology-analysis-design.md) / [计划](../plans/2026-08-26-gis-outfall-drainage-user-topology-analysis.md) / [变更 `GIS-CHANGE-0168`](../GIS-DESIGN-CHANGES.md) / [变更 `GIS-CHANGE-0169`](../GIS-DESIGN-CHANGES.md) / [变更 `GIS-CHANGE-0170`](../GIS-DESIGN-CHANGES.md) | `37989e0a0`、`7b96f1487`、`cd8e1961a`、`526ea56d4`、`63bcfdcf4`、`820f21379` | `GisOutfallDrainageUserTopologyServiceTest` 19 个、`GisOutfallTopologyControllerPolicyTest` 及既有排口/拓扑回归通过；JDK25 编译与 `git diff --check` 通过 | ✅ 已完成 |
| 关联查询 | 通过排水户获取排口 | 新增 `GET /gis/outfall/drainage-user/{enterpriseId}`，按 `gis_outfall.target_id` 直接返回排水户关联排口，不限制所属对象类型，权限复用 `gis:outfall:list` | [设计](../specs/2026-08-27-gis-outfall-by-drainage-user-design.md) / [计划](../plans/2026-08-27-gis-outfall-by-drainage-user.md) / [变更 `GIS-CHANGE-0177`](../GIS-DESIGN-CHANGES.md) | 待提交 | `GisOutfallByDrainageUserServiceTest` 5 个、`GisOutfallByDrainageUserControllerPolicyTest` 及既有排口/拓扑回归通过；JDK25 编译与 `git diff --check` 通过 | ✅ 已完成 |
| 日志审计 | 日志表与枚举 | 新增导入日志、导出日志、变更日志三张表和 3 个枚举 | [计划 Task 1](../plans/2026-06-16-gis-phase1-audit-logs.md#task-1日志表与枚举) | `43dd867b2` | 编译和 SQL 核对 | ✅ 已完成 |
| 日志审计 | 日志查询分层 | 三类日志 Entity、BO、VO、Mapper、Service、Controller | [计划 Task 2](../plans/2026-06-16-gis-phase1-audit-logs.md#task-2日志查询分层) | `43dd867b2` | 日志列表和详情接口核对 | ✅ 已完成 |
| 日志审计 | 导入导出日志接入 | 导入成功/失败和 9 类导出操作写日志 | [计划 Task 3](../plans/2026-06-16-gis-phase1-audit-logs.md#task-3导入导出日志接入) | `43dd867b2` | `GisExcelImportServiceTest`、`GisAuditLogServiceTest` | ✅ 已完成 |
| 日志审计 | 业务变更日志接入 | 9 类新增、修改、状态变更、删除/解除绑定写变更日志 | [计划 Task 4](../plans/2026-06-16-gis-phase1-audit-logs.md#task-4业务变更日志接入) | `43dd867b2` | 审计服务测试、路由核对 | ✅ 已完成 |
| 日志审计 | 第 5 步测试与验证 | 日志服务测试、导入服务测试、主代码编译和路由核对 | [计划 Task 5](../plans/2026-06-16-gis-phase1-audit-logs.md#task-5测试与验证) | `43dd867b2` | `Tests run: 5`、`BUILD SUCCESS` | ✅ 已完成 |
| 后端配置 | 菜单和字典初始化 SQL | 在 `script/sql/gis.sql` 补齐 GIS 一期动态菜单、按钮权限和 17 组系统字典数据 | [菜单和字典 SQL 计划](../plans/2026-06-17-gis-phase1-menu-dict-sql.md) / [GIS-CHANGE-0005](../GIS-DESIGN-CHANGES.md) | `46bfe0004` | 2026-06-21 复核：13 个 GIS 组件路径、一期页面和地图入口权限码、17 组字典类型已在 SQL 中覆盖；`git diff --check` 通过 | ✅ 已完成 |
| 关联查询 | 关联对象查询多选扩展 | 为排水节点和设备绑定补齐查询专用数组字段，按 `pipelineIds`、`deviceIds`、`targetIds` 支持 `IN` 查询；已有企业/河道数组查询保持不回退 | [设计](../specs/2026-06-18-gis-relation-selector-expanded-design.md) / [GIS-CHANGE-0016](../GIS-DESIGN-CHANGES.md) | `739763812` | 主代码编译 `BUILD SUCCESS`；2026-06-21 后端目标测试复测 61 个通过 | ✅ 已完成 |
| 响应增强 | 关联对象响应补全 | 排口、应急池、水利设施、排水节点、设备绑定在保留关联 ID 的同时，额外返回对应实际业务 VO 对象；设备绑定 `target` 按 `targetType` 动态返回，嵌套对象不递归补全 | [设计](../specs/2026-06-18-gis-relation-object-response-design.md) / [GIS-CHANGE-0017](../GIS-DESIGN-CHANGES.md) | `c79d19f94`、`84a66195b`、`2114e934b`、`ace13d733`；文档 `43c9eac24` | 主代码编译；关联对象补全目标测试 | ✅ 已完成 |
| 导入导出 | 关联字段导出名称化 | 排口、应急池、水利设施、排水节点、设备绑定导出隐藏关联 ID，新增并填充关联名称字段；导入模板和导入解析继续使用 BO 的 ID 字段 | [GIS-CHANGE-0018](../GIS-DESIGN-CHANGES.md) | `19e7ec45a`、`563988cbf` | 主代码编译；导出/导入注解策略测试 | ✅ 已完成 |
| 权限验收 | 部门数据权限隔离 | 9 类核心业务 Mapper 的列表、分页、详情、更新和删除入口统一按 `dept_id` 接入 RuoYi-Plus 数据权限；状态修改改走 `updateById`；导入导出复用受权限约束的服务链路 | [权限验收计划](../plans/2026-06-17-gis-phase1-permission-acceptance.md) / [GIS-CHANGE-0024](../GIS-DESIGN-CHANGES.md) | `6ca2c74f6` | `GisPermissionIsolationPolicyTest,GisEnterpriseServiceImplTest,GisDeviceBindServiceImplTest` 17 个测试通过；主代码编译通过；`git diff --check` 通过 | ✅ 已完成 |
| 归属字段调整 | 所属园区字段收口 | 9 类核心业务的“所属区域”统一调整为“所属园区”，业务归属字段继续使用 `deptId/dept_id`，前端改为部门类别 `region` 的部门树下拉 | [设计](../specs/2026-06-23-gis-dept-park-refactor-design.md) / [GIS-CHANGE-0039](../GIS-DESIGN-CHANGES.md) | 后端 `ada4299e3`、`56eedb986`；前端仓库 `b5856f3b1`、`a3ac0b9a1`、`2c3a78a08`、`1fb56c95e` | 后端 17 个目标测试类、111 个测试通过；前端 17 个测试文件、118 个测试通过；GIS 路径过滤 typecheck 无输出；旧字段静态清理和 diff 空白检查无输出 | ✅ 已完成 |
| 权限验收 | GIS园区树权限码 | `/system/user/deptTree` 新增 `gis:dept:tree` 权限并与原 `system:user:list` 按 OR 校验，GIS 角色可单独授权所属园区选项查询能力 | [GIS-CHANGE-0105](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `SysUserPermissionPolicyTest` 2 个测试通过；`git diff --check` 通过 | ✅ 已完成 |
| 管网节点调整 | 管网节点口径与起终点选择 | 将“排水节点管理”产品口径调整为“节点管理/管网节点管理”，新增“管网端点”节点类型，管网起点和终点改为弹窗选择并补齐后端校验 | [设计](../specs/2026-06-24-gis-pipeline-node-endpoint-design.md) / [计划](../plans/2026-06-24-gis-pipeline-node-endpoint.md) / [GIS-CHANGE-0040](../GIS-DESIGN-CHANGES.md) | 后端 `e44dae0c2`、`02d013796`、`b7d4055c5`；前端仓库 `197e72464`、`72fec0339` | 后端 4 个目标测试类、21 个测试通过；后端主代码编译通过；前端 4 个测试文件、27 个测试通过；GIS 路径过滤 typecheck 无输出；前后端 `git diff --check` 无输出 | ✅ 已完成 |
| 导入导出 | 管网和节点导入所属园区解析 | 管网、节点 Excel 导入时从当前登录部门向上查找最近 `deptCategory=region` 的部门 ID，作为写入 `deptId` 的所属园区 ID | [GIS-CHANGE-0068](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisPipelineServiceImplTest,GisPipelineNodeServiceImplTest` 共 18 个测试通过；`git diff --check` 通过 | ✅ 已完成 |
| 导入导出 | 管网导入长度补算 | 管网 Excel 导入优先使用 `length`；`length` 为空时按起点和终点节点经纬度计算两点距离并写入管网长度 | [GIS-CHANGE-0069](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisPipelineServiceImplTest` 新增 Excel 长度优先和空值坐标补算回归测试 | ✅ 已完成 |
| 导入导出 | 管网导入坐标合法性校验 | 管网 Excel 导入按节点坐标补算长度前校验经纬度范围，非法经纬度不参与距离计算 | [GIS-CHANGE-0070](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisPipelineServiceImplTest` 新增非法经度和非法纬度回归测试；管网和节点导入目标测试 21 个通过 | ✅ 已完成 |
| 导入导出 | 企业导入按名称更新 | 企业 Excel 按全库企业名称去空格精确匹配，重复记录更新原企业，未匹配记录继续新增；同批重复以后者覆盖 | [设计](../specs/2026-08-22-gis-enterprise-import-name-upsert-design.md) / [计划](../plans/2026-08-22-gis-enterprise-import-name-upsert.md) / [GIS-CHANGE-0149](../GIS-DESIGN-CHANGES.md) | 当前工作区 | JDK 25 `GisEnterpriseServiceImplTest,GisPermissionIsolationPolicyTest,GisExcelImportServiceTest` 共 24 个通过；企业导入不再调用 `insertByBo`；`git diff --check` 通过 | ✅ 已完成 |

## 前端任务台账

| 阶段 | 任务 | 任务说明 | 设计/计划 | 实现提交 | 验证记录 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| 准备 | 前端写入权限和模式核对 | 核对 `nanda-gis-web` 状态、Vben V5 页面模式、导入导出工具和动态路由约束 | [设计](../specs/2026-06-17-gis-phase1-frontend-design.md) / [计划 Task 1](../plans/2026-06-17-gis-phase1-frontend.md#task-1-前端写入权限和现有模式核对) | 无独立提交 | 仓库状态和模式核对 | ✅ 已完成 |
| 共享能力 | GIS 枚举选项 | 定义通用状态、业务枚举、日志枚举和 value-to-label 工具 | [计划 Task 2](../plans/2026-06-17-gis-phase1-frontend.md#task-2-gis-共享前端能力) | `ea2933c0` | `options.test.ts` 2 个测试通过 | ✅ 已完成 |
| 共享能力 | GIS 列渲染工具 | 封装状态、枚举、经纬度、JSON 摘要等表格渲染 | [计划 Task 2](../plans/2026-06-17-gis-phase1-frontend.md#task-2-gis-共享前端能力) | `ea2933c0` | GIS 路径 typecheck 过滤无新增错误 | ✅ 已完成 |
| 共享能力 | GIS 字典数据接入 | GIS 本地枚举导出改为引用后端系统字典；表单下拉、列表和详情枚举展示统一使用字典数据 | [GIS-CHANGE-0009](../GIS-DESIGN-CHANGES.md) | 前端仓库 `e54b3e387`；后端文档 `6a159058a` | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__` 通过；全量 typecheck 仍受既有基线问题阻塞 | ✅ 已完成 |
| 共享能力 | GIS 关联对象选择器 | 企业、河道 ID 统一通过弹窗检索选择，组件支持单选/多选、完整行返回、按 ID/行对象回显、输入框内联 `x` 清空、点击行勾选、状态 Tag 展示；查询栏企业/河道支持多选数组查询，新增/编辑弹窗保持单选 | [设计](../specs/2026-06-17-gis-relation-selector-design.md) / [计划](../plans/2026-06-17-gis-relation-selector.md) / [GIS-CHANGE-0010](../GIS-DESIGN-CHANGES.md) / [GIS-CHANGE-0011](../GIS-DESIGN-CHANGES.md) / [GIS-CHANGE-0012](../GIS-DESIGN-CHANGES.md) / [GIS-CHANGE-0013](../GIS-DESIGN-CHANGES.md) | 前端仓库 `2d29c89d1`、`e2bf7bb45`；后端 `fd7fb6efc`、`9143d06c2` | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__` 通过；后端目标测试已于 2026-06-21 复测通过 | ✅ 已完成 |
| 共享能力 | GIS 关联选择器资源化扩展 | 拆分企业/河道资源差异到独立配置，新增管网、设备、排口、应急池、水利设施、排水节点选择器能力；设备绑定目标选择使用动态组件并随 `targetType` 切换 | [设计](../specs/2026-06-18-gis-relation-selector-expanded-design.md) / [GIS-CHANGE-0016](../GIS-DESIGN-CHANGES.md) | 前端仓库 Tasks 1-3 已完成并 review 通过 | GIS shared tests 7/7 suites、73/73 tests passed；filtered typecheck 对 GIS/api/adapter 无错误输出 | ✅ 已完成 |
| 共享能力 | GIS 关联字段名称展示 | 排口、应急池、水利设施、排水节点、设备绑定列表和详情中的关联字段展示名称，不再直接展示 ID；缺关联对象时回退 ID | [GIS-CHANGE-0018](../GIS-DESIGN-CHANGES.md) | 前端仓库 `e7ed866e4`；后端 `19e7ec45a`、`563988cbf` | GIS relation display/detail/action-column 目标单测；旧 ID 标签静态核对 | ✅ 已完成 |
| 共享能力 | 模板下载和导入上传 | 封装模板下载、Excel 导入上传，复用现有请求链路 | [计划 Task 2](../plans/2026-06-17-gis-phase1-frontend.md#task-2-gis-共享前端能力) | `ea2933c0` | 前端构建通过 | ✅ 已完成 |
| 共享能力 | 通用导入 Modal | 支持模板下载、单文件上传、导入成功刷新列表 | [计划 Task 2](../plans/2026-06-17-gis-phase1-frontend.md#task-2-gis-共享前端能力) | `ea2933c0` | 前端构建通过 | ✅ 已完成 |
| API | 9 类核心要素 API 和类型 | 企业、排口、应急池、河道、水利设施、管网、排水节点、监测设备、设备绑定 API 与类型 | [计划 Task 3](../plans/2026-06-17-gis-phase1-frontend.md#task-3-9-类核心要素-api-和类型) | `be67e474` | `/gis/` 路由静态核对 | ✅ 已完成 |
| 页面 | 企业页面 | 企业列表、搜索、详情、新增、编辑、状态、删除、模板、导入、导出、关联查看 | [计划 Task 4](../plans/2026-06-17-gis-phase1-frontend.md#task-4-基础主数据页面) | `8171c983` | 权限码静态核对、构建通过 | ✅ 已完成 |
| 页面 | 河道页面 | 河道列表、搜索、详情、新增、编辑、状态、删除、模板、导入、导出、关联查看 | [计划 Task 4](../plans/2026-06-17-gis-phase1-frontend.md#task-4-基础主数据页面) | `8171c983` | 权限码静态核对、构建通过 | ✅ 已完成 |
| 页面 | 管网页面 | 管网列表、搜索、详情、新增、编辑、状态、删除、模板、导入、导出、关联查看 | [计划 Task 4](../plans/2026-06-17-gis-phase1-frontend.md#task-4-基础主数据页面) | `8171c983` | 权限码静态核对、构建通过 | ✅ 已完成 |
| 页面 | 排口页面 | 排口列表、搜索、详情、新增、编辑、状态、删除、模板、导入、导出、绑定设备、变更日志 | [计划 Task 5](../plans/2026-06-17-gis-phase1-frontend.md#task-5-关联数据页面) | `90309ac6` | 权限码静态核对、构建通过 | ✅ 已完成 |
| 页面 | 应急池页面 | 应急池列表、搜索、详情、新增、编辑、状态、删除、模板、导入、导出、绑定设备、变更日志 | [计划 Task 5](../plans/2026-06-17-gis-phase1-frontend.md#task-5-关联数据页面) | `90309ac6` | 权限码静态核对、构建通过 | ✅ 已完成 |
| 页面 | 水利设施页面 | 水利设施列表、搜索、详情、新增、编辑、状态、删除、模板、导入、导出、绑定设备、变更日志 | [计划 Task 5](../plans/2026-06-17-gis-phase1-frontend.md#task-5-关联数据页面) | `90309ac6` | 权限码静态核对、构建通过 | ✅ 已完成 |
| 页面 | 节点页面 | 节点列表、搜索、详情、新增、编辑、状态、删除、模板、导入、导出、绑定设备、变更日志；底层继续复用 `gis_pipeline_node` 和 `/gis/pipelineNode` | [计划 Task 5](../plans/2026-06-17-gis-phase1-frontend.md#task-5-关联数据页面) / [GIS-CHANGE-0040](../GIS-DESIGN-CHANGES.md) | 前端仓库 `90309ac6`、`72fec0339`；后端 `e44dae0c2` | 权限码静态核对、构建通过；节点管理文案回归测试通过 | ✅ 已完成 |
| 页面 | 管网起终点节点选择 | 管网新增/编辑表单的起点节点和终点节点改为节点选择器弹窗选择，列表和详情展示起终点节点名称，缺名称时回退 ID | [设计](../specs/2026-06-24-gis-pipeline-node-endpoint-design.md) / [计划](../plans/2026-06-24-gis-pipeline-node-endpoint.md) / [GIS-CHANGE-0040](../GIS-DESIGN-CHANGES.md) | 前端仓库 `197e72464`；后端 `02d013796`、`b7d4055c5` | 管网 schema 测试、关联选择器测试和后端保存校验测试通过；GIS 路径过滤 typecheck 无输出 | ✅ 已完成 |
| 页面 | 管网端点节点表单字段隐藏 | 节点新增/编辑弹窗在节点类型为“管网端点”时隐藏井深、管径、井室尺寸、井底高程、地面高程；其他节点类型保持展示 | [GIS-CHANGE-0041](../GIS-DESIGN-CHANGES.md) | 前端仓库本轮待提交 | 节点管理 2 个前端测试文件、2 个测试通过；GIS 路径过滤 typecheck 无 GIS 输出；前端 `git diff --check` 无输出 | ✅ 已完成 |
| 页面 | 管网节点关系收口 | 管网节点不再保存所属管网 ID；节点作为独立点位维护，管网与节点关系只通过管网起终点节点编号关联 | [GIS-CHANGE-0056](../GIS-DESIGN-CHANGES.md) | 后端 `30474861e`；前端仓库 `3062f6941` | 前端节点 schema/关系展示目标测试通过；后端目标测试受 Maven 依赖解析限制阻塞 | ✅ 已完成 |
| 页面 | 管网端点编码查询与节点删除保护 | 管网查询栏支持按起点节点编码或终点节点编码过滤；节点删除前校验是否被管网起终点引用，避免删掉仍在使用的端点节点 | [GIS-CHANGE-0057](../GIS-DESIGN-CHANGES.md) | 后端 `4e779950b`；前端仓库 `82fb18da6` | 前端管网 schema 目标测试通过；后端目标测试受 Maven 依赖解析限制阻塞 | ✅ 已完成 |
| 后端 | 业务编码流水和断号补偿 | 业务编码预览展示下一流水号但不推进；正式取号按规则步长推进并优先消费断号池；GIS 9 类带编码业务删除成功后回收编码用于断号补偿 | [GIS-CHANGE-0044](../GIS-DESIGN-CHANGES.md) | 后端本轮待提交 | 系统编码规则 13 个测试通过；GIS 9 个服务测试类 64 个测试通过 | ✅ 已完成 |
| 页面 | 监测设备页面 | 监测设备列表、搜索、详情、新增、编辑、状态、删除、模板、导入、导出、查看绑定 | [计划 Task 6](../plans/2026-06-17-gis-phase1-frontend.md#task-6-监测设备和设备绑定页面) | `c173a4d0` | 权限码静态核对、构建通过 | ✅ 已完成 |
| 页面 | 监测设备安装位置绑定化 | 监测设备新增/编辑弹窗将“安装位置”改为非必填的目标类型和绑定对象选择器；列表和详情展示当前启用绑定对象名称，原安装位置字段已从前后端模型和 SQL 移除 | [GIS-CHANGE-0089](../GIS-DESIGN-CHANGES.md) | 前端仓库本轮待提交；后端本轮待提交 | `pnpm exec vitest run --dom src/views/gisControl/monitor-device/__tests__/monitor-device-schema.test.ts` 3 个测试通过；`pnpm typecheck` 全量仍受既有非本次基线影响，`monitor-device` 路径过滤无诊断；前端 `git diff --check` 通过 | ✅ 已完成 |
| 页面 | 设备绑定页面 | 设备绑定列表、搜索、新增绑定、状态列 `ApiSwitch` 修改绑定状态、按设备/业务点位查看绑定；独立解除绑定入口已撤销 | [计划 Task 6](../plans/2026-06-17-gis-phase1-frontend.md#task-6-监测设备和设备绑定页面) / [GIS-CHANGE-0022](../GIS-DESIGN-CHANGES.md) | 前端仓库 `78812111c`；后端 `fdd4e3405` | 设备绑定状态切换单测、后端主代码编译、diff 检查 | ✅ 已完成 |
| 日志 | 日志 API 和类型 | 导入日志、导出日志、变更日志 API 和类型；只封装后端已提供的列表/详情 | [计划 Task 7](../plans/2026-06-17-gis-phase1-frontend.md#task-7-日志-api-和页面) | `6e5a3963` | `/gis/import-log`、`/gis/export-log`、`/gis/change-log` 静态核对 | ✅ 已完成 |
| 日志 | 导入日志页面 | 导入日志列表、筛选和详情展示 | [计划 Task 7](../plans/2026-06-17-gis-phase1-frontend.md#task-7-日志-api-和页面) | `6e5a3963` | 前端构建通过 | ✅ 已完成 |
| 日志 | 导出日志页面 | 导出日志列表、筛选和详情展示 | [计划 Task 7](../plans/2026-06-17-gis-phase1-frontend.md#task-7-日志-api-和页面) | `6e5a3963` | 前端构建通过 | ✅ 已完成 |
| 日志 | 变更日志页面 | 变更日志列表、筛选和 before/after 详情展示 | [计划 Task 7](../plans/2026-06-17-gis-phase1-frontend.md#task-7-日志-api-和页面) | `6e5a3963` | 前端构建通过 | ✅ 已完成 |
| 入口 | 关联查看入口 | 企业、河道、管网、监测设备和点位页面补齐关联查看入口 | [计划 Task 8](../plans/2026-06-17-gis-phase1-frontend.md#task-8-关联入口收口和动态路由路径核对) | `d97a93d3` | 关联入口文案静态核对 | ✅ 已完成 |
| 入口 | 动态菜单组件路径 README | 记录后端菜单可配置的 GIS 组件路径 | [计划 Task 8](../plans/2026-06-17-gis-phase1-frontend.md#task-8-关联入口收口和动态路由路径核对) | `d97a93d3` | README 已生成 | ✅ 已完成 |
| 交付 | 前端端到端静态验收 | GIS API、权限码、页面文件、构建和复盘核对 | [计划 Task 9](../plans/2026-06-17-gis-phase1-frontend.md#task-9-端到端静态验收和-gis-复盘) | `32ead2da5` | `pnpm build:antd` 通过；GIS 路径 typecheck 过滤无新增错误 | ✅ 已完成 |
| 交互优化 | 企业操作列收敛 | 企业状态参考角色管理改为状态栏开关；排口、应急池、变更日志合并到悬停展开的“更多”菜单 | [GIS-CHANGE-0008](../GIS-DESIGN-CHANGES.md) | 前端仓库 `01d575189`；后端文档 `01c41f507` | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts` 通过；全量 typecheck 仍受既有基线问题阻塞 | ✅ 已完成 |
| 交互优化 | 通用状态列切换统一 | 河道、管网、排口、应急池、水利设施、排水节点、监测设备状态修改参考企业管理，移到状态列 `ApiSwitch`，操作列移除启用/禁用 | [GIS-CHANGE-0014](../GIS-DESIGN-CHANGES.md) / [设计](../specs/2026-06-17-gis-status-column-switch-design.md) / [计划](../plans/2026-06-17-gis-status-column-switch.md) | 前端仓库 `f19ef044a`；后端文档 `189378ceb` | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts` 通过；GIS 路径 typecheck 过滤无输出；两个仓库 `git diff --check` 通过 | ✅ 已完成 |
| 交互优化 | 操作列更多菜单收敛 | 除详情、编辑、删除外，查看关联、绑定设备、查看绑定、变更日志等动作统一放入“更多”菜单；设备绑定解除绑定曾在该轮收敛，后续已由 [GIS-CHANGE-0022](../GIS-DESIGN-CHANGES.md) 撤销 | [GIS-CHANGE-0015](../GIS-DESIGN-CHANGES.md) / [设计](../specs/2026-06-18-gis-more-action-menu-design.md) / [计划](../plans/2026-06-18-gis-more-action-menu.md) | 前端仓库 `0d4e5fc13`；后端文档 `f0f3404a0` | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts` 通过；GIS 路径 typecheck 过滤无输出；两个仓库 `git diff --check` 通过 | ✅ 已完成 |

## 一期执行决策记录

| 日期 | 决策 | 原因 | 影响范围 | 后续触发条件 |
| --- | --- | --- | --- | --- |
| 2026-06-17 | 前端不修改公共请求封装、Vben 适配层、`packages/*` 和锁文件 | 降低一期后台页面的影响面 | 前端实现范围 | 只有公共能力确实无法满足时，单独立项 |
| 2026-06-17 | 设备绑定前端不伪造编辑和状态接口 | 后端只提供绑定新增、查询和解除语义，前端不制造不存在的能力 | 设备绑定页面 | 后端新增编辑/状态接口后再补 |
| 2026-06-17 | 关联查看先使用提示或筛选入口，不新增后端聚合接口 | 一期后端已有列表接口，避免扩大接口范围 | 企业、河道、管网、设备、点位页面 | 后续需要弹窗聚合列表时单独设计 |
| 2026-06-17 | 日志页面只做只读列表和详情 | 后端日志 Controller 当前只提供列表/详情 | 导入日志、导出日志、变更日志 | 后端新增日志导出/清理接口后再补 |
| 2026-06-18 | 设备绑定状态修改改为后端真实状态接口承接 | 用户明确撤销独立解除绑定功能，并要求绑定状态列使用 `ApiSwitch` 修改状态 | 设备绑定页面、`/gis/device-bind/status`、设备绑定权限 SQL | 后续设备绑定状态变更继续复用状态接口，不恢复解除绑定按钮或 DELETE 入口 |
| 2026-06-23 | GIS 所属园区继续使用 `deptId/dept_id` | `dept_id` 已作为一期数据权限边界，继续使用同一字段可避免业务归属和权限列分裂 | 9 类核心业务表、后台页面表单、导入导出和关联选择器 | 后续引入独立园区主数据时再重新设计 |
| 2026-06-24 | 排水节点产品口径调整为节点管理 | 当前业务确认节点用于标识管网头尾坐标点，本质可只有经纬度；“排水节点”命名和井类业务属性会误导数据录入 | `gis_pipeline_node` 页面文案、节点类型、管网起终点选择和保存校验 | 后续若重新引入排水井业务属性，再按节点类型扩展字段和校验 |
| 2026-06-24 | 管网起终点必须选择已有节点 | 起点和终点属于管网拓扑端点基础数据，手工输入 ID 容易造成不存在、跨园区或重复绑定的数据 | `gis_pipeline.start_node_id/end_node_id`、管网新增/编辑表单、节点选择器、保存校验 | 后续新增批量导入或自动生成管网端点时，也必须复用同一保存校验口径 |
| 2026-06-24 | 管网端点节点只展示基础坐标类字段 | 管网端点用于标识管网头尾位置，不具备井深、管径、井室尺寸、井底高程、地面高程等井类业务含义 | 节点管理新增/编辑弹窗、`PIPELINE_ENDPOINT` 节点类型 | 后续新增节点类型时，应按节点类型明确字段展示和校验边界 |
| 2026-06-24 | GIS 前端编码预览只做展示和锁定，不正式取号 | 正式编码必须由后端新增链路生成；前端预览用于提升新增页可见性，有规则时锁定字段可避免用户提交不符合规则的编码，无规则时仍允许为空或手工录入 | 9 类 GIS 新增/编辑弹窗、业务编码预览接口、编码字段校验 | 后续新增带编码的 GIS 表单时复用共享预览 helper，新增模式调用 `/preview`，编辑模式不重新预览 |
| 2026-06-25 | GIS 删除成功后回收可补偿业务编码 | 启用断号补偿的规则需要在业务删除后复用空出的流水号；未启用补偿或编码不匹配规则时由系统编码服务无副作用返回 | 9 类 GIS 带编码业务删除链路、业务编码断号池 | 后续新增带编码 GIS 业务表时，删除成功后同步调用 `BusinessCodeService.recycleCode` |
| 2026-08-22 | 企业 Excel 导入按全库企业名称更新 | 用户确认跨园区按企业名称唯一，重复导入更新已有记录；名称判重查询不受部门过滤，更新仍受数据权限保护 | 企业导入 Service/Mapper/Controller、导入权限契约和回归测试 | 后续若需治理历史重复数据、并发导入或数据库唯一索引，再单独设计 |

## 待确认事项

| 编号 | 事项 | 影响 | 负责人 | 当前处理建议 | 状态 |
| --- | --- | --- | --- | --- | --- |
| GIS-P1-Q001 | 后端动态菜单是否已配置 GIS 前端组件路径 | 页面文件存在但菜单可能不可见 | 后端/运维 | 已在 `script/sql/gis.sql` 提供 GIS 菜单组件路径初始化 SQL，目标环境需执行脚本 | ✅ 已处理 |
| GIS-P1-Q002 | 目标环境角色权限是否包含 `gis:*` 权限码 | 按钮和页面操作可见性 | 后端/运维 | 已在 `script/sql/gis.sql` 提供 GIS 按钮权限菜单；具体业务角色仍需在目标环境分配菜单 | ⚠️ 待环境确认 |
| GIS-P1-Q003 | 前端全量 typecheck 基线问题是否单独治理 | 影响 CI 是否能直接使用全量 typecheck | 前端 | GIS 路径过滤无新增错误；基线问题另起任务 | ⚠️ 待单独处理 |
| GIS-P1-Q004 | 导入错误清单下载、预校验确认、异步导入是否进入后续阶段 | 影响导入体验和大文件处理 | 产品/后端/前端 | 当前一期暂缓，后续独立设计 | ⏸️ 暂缓 |
| GIS-P1-Q005 | 导出文件是否需要持久化到 OSS 并支持日志回溯下载 | 影响导出日志中的文件地址可用性 | 产品/后端 | 当前只记录同步导出行为，文件持久化后续设计 | ⏸️ 暂缓 |

## 验收记录

| 日期 | 方向 | 验收项 | 命令或方式 | 结果 | 说明 |
| --- | --- | --- | --- | --- | --- |
| 2026-06-16 | 后端 | 基础主数据编译 | `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests clean compile` | ✅ 通过 | 第 1 步主代码编译验证 |
| 2026-06-16 | 后端 | 关联数据编译 | `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests clean compile` | ✅ 通过 | 第 2 步主代码编译验证 |
| 2026-06-16 | 后端 | 设备与绑定编译 | `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` | ✅ 通过 | 第 3 步主代码编译验证 |
| 2026-06-16 | 后端 | 导入导出服务测试 | `GisExcelImportServiceTest` | ✅ 通过 | 3 个测试通过 |
| 2026-06-16 | 后端 | 日志审计服务测试 | `GisExcelImportServiceTest,GisAuditLogServiceTest` | ✅ 通过 | 5 个测试通过 |
| 2026-06-17 | 前端 | GIS 枚举单测 | `pnpm test:unit apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts` | ✅ 通过 | 1 个文件、2 个测试通过 |
| 2026-06-17 | 前端 | GIS 路径类型检查 | `vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0` 后过滤 GIS 路径 | ✅ 通过 | `src/views/gisControl` 和 `src/api/gis` 无错误输出 |
| 2026-06-17 | 前端 | 前端全量 typecheck | `pnpm -F @vben/web-antd run typecheck` | ⚠️ 有限制 | 受项目既有 `tsconfig.json baseUrl TS5101` 等基线问题影响 |
| 2026-06-17 | 前端 | 前端构建 | `pnpm build:antd` | ✅ 通过 | 11/11 Turbo 任务成功，生成 `apps/web-antd/dist.zip` |
| 2026-06-17 | 前端 | GIS API 静态核对 | `rg "/gis/" apps/web-antd/src/api/gis` | ✅ 通过 | GIS API 路由存在 |
| 2026-06-17 | 前端 | GIS 权限码静态核对 | `rg "v-access:code=\\['gis:" apps/web-antd/src/views/gisControl` | ✅ 通过 | GIS 页面权限码存在 |
| 2026-06-17 | 前端 | GIS 详情页独立拆分 | 企业、河道、管网、排口、应急池、水利设施、排水节点、监测设备、设备绑定改为独立详情弹窗 | `pnpm vitest apps/web-antd/src/views/gisControl/_shared/__tests__ --run`、`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0` | ✅ 通过 | GIS 共享单测通过；全量 typecheck 仅剩项目既有基线错误 |
| 2026-06-17 | 后端 | 企业空间要素范围收口 | `git diff --check`、目标测试、主代码编译 | ✅ 通过 | 已移除企业保存链路里的历史空间要素同步；2026-06-21 使用 JDK25 复测 `GisEnterpriseServiceImplTest`，8 个测试通过 |
| 2026-06-17 | 前端 | 企业操作列交互收敛 | 状态列插槽、操作列宽度、更多菜单静态核对 | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`、`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0` | ⚠️ 有限制 | 单测 13 个通过；全量 typecheck 未出现企业页面新增错误，但仍被 map_3d、tree-select-panel、workflow、演示目录等既有基线问题阻塞 |
| 2026-06-17 | 前端 | GIS 字典数据接入 | 共享 options 字典来源、GIS 渲染和字典枚举常量核对 | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__`、`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0`、`git -C nanda-gis-web diff --check` | ⚠️ 有限制 | GIS 共享单测 4 个文件、21 个测试通过；diff 空白检查通过；全量 typecheck 仅剩项目既有基线错误 |
| 2026-06-17 | 前端 | GIS 企业/河道弹窗选择 | 选择器单选/多选、完整行返回、回显逻辑和页面 schema 静态核对 | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__`、`git diff --check`、`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0` | ⚠️ 有限制 | GIS 共享单测 5 个文件、25 个测试通过；diff 空白检查通过；全量 typecheck 仍被既有 map_3d、tree-select-panel、workflow、演示目录、common-ui code-mirror 问题阻塞，输出中无 GIS 路径和本次适配器错误 |
| 2026-06-17 | 前端 | GIS 关联选择器确认交互修正 | 单选/多选均显示 checkbox，并通过确定/取消提交或放弃；单选只保留一个勾选项 | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__`、`git diff --check`、`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \| rg "src/views/gisControl\|src/api/gis\|src/adapter/component"` | ✅ 通过 | GIS 共享单测 5 个文件、27 个测试通过；diff 空白检查通过；GIS/适配器路径 typecheck 过滤无输出 |
| 2026-06-17 | 前端 | GIS 关联选择器打开与清空交互 | 默认仅“选择”按钮打开弹窗，可配置输入框点击打开；清空改为输入框内联 `x` | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__`、`git diff --check`、`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \| rg "src/views/gisControl\|src/api/gis\|src/adapter/component"` | ✅ 通过 | GIS 共享单测 5 个文件、28 个测试通过；diff 空白检查通过；GIS/适配器路径 typecheck 过滤无输出 |
| 2026-06-17 | 前端 | GIS 关联选择器清除与行点击修正 | 输入框内联 `x` 明确可见；点击表格行可切换 checkbox 临时选中状态，点击 checkbox 不触发行点击二次反选 | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__`、`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \| rg "src/views/gisControl\|src/api/gis\|src/adapter/component"` | ✅ 通过 | GIS 共享单测 5 个文件、31 个测试通过；行点击绑定已从 `custom-row` 修正为 `on-row`；GIS/适配器路径 typecheck 过滤无输出 |
| 2026-06-17 | 前端 | GIS 关联选择器状态 Tag 展示 | 弹窗列表状态列使用 `#bodyCell` 插槽渲染 Tag，`0` 固定显示绿色“正常”，`1` 固定显示灰色“禁用” | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__`、`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \| rg "src/views/gisControl\|src/api/gis\|src/adapter/component"` | ✅ 通过 | GIS 共享单测 5 个文件、34 个测试通过；GIS/适配器路径 typecheck 过滤无输出 |
| 2026-06-17 | 前后端 | GIS 查询栏企业/河道多选 | 排口、应急池、水利设施查询栏企业/河道使用多选数组参数，后端按 `IN` 查询 | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__`、`mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`、目标后端单测命令 | ✅ 通过 | GIS 共享单测 6 个文件、36 个测试通过；后端目标测试已于 2026-06-21 使用 JDK25 复测通过 |
| 2026-06-17 | 前端 | GIS 通用状态列切换 | 河道、管网、排口、应急池、水利设施、排水节点、监测设备状态修改移到状态列 `ApiSwitch`，操作列移除启用/禁用 | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`、`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \| rg "src/views/gisControl\|src/api/gis\|src/adapter/component"`、`git diff --check` | ✅ 通过 | 状态列单测先红后绿，最终 1 个文件、20 个测试通过；GIS 路径 typecheck 过滤无输出；`nanda-gis` 和 `nanda-gis-web` 空白检查均通过 |
| 2026-06-18 | 前端 | GIS 更多菜单操作列收敛 | 除详情、编辑、删除外，查看关联、绑定设备、查看绑定、变更日志、解除绑定等动作放入“更多”菜单 | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts`、`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \| rg "src/views/gisControl\|src/api/gis\|src/adapter/component"`、`git diff --check` | ✅ 通过 | 操作列单测先红后绿，最终 1 个文件、38 个测试通过；GIS 路径 typecheck 过滤无输出；`nanda-gis` 和 `nanda-gis-web` 空白检查均通过 |
| 2026-06-18 | 前端 | GIS 关联选择器资源化扩展 | `cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web && pnpm vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__` | ✅ 通过 | GIS shared tests 7/7 suites、73/73 tests passed |
| 2026-06-18 | 前端 | GIS 关联选择器资源化扩展 | `cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web && pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \| rg "src/views/gisControl\|src/api/gis\|src/adapter/component"` | ✅ 通过 | `rg` 无匹配输出，filtered typecheck 对 `src/views/gisControl`、`src/api/gis`、`src/adapter/component` 无错误 |
| 2026-06-18 | 后端 | GIS 关联查询多选扩展 | `cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis && JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` | ✅ 通过 | Maven `BUILD SUCCESS`，后端主代码编译通过 |
| 2026-06-18 | 后端 | GIS 关联查询多选扩展 | `cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis && JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineNodeServiceImplTest,GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 2026-06-21 使用 JDK25 复测纳入 61 个后端目标测试，全部通过 |
| 2026-06-18 | 后端 | GIS 关联对象响应补全编译 | `cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis && JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` | ✅ 通过 | Maven `BUILD SUCCESS`，后端主代码编译通过 |
| 2026-06-18 | 后端 | GIS 关联对象响应补全目标测试 | `cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis && JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisRelationResponseAssemblerTest,GisRelationObjectVoPolicyTest,GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisPipelineNodeServiceImplTest,GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 2026-06-21 使用 JDK25 复测纳入 61 个后端目标测试，全部通过 |
| 2026-06-18 | 后端 | GIS 关联对象响应补全空白检查 | `cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis && git diff --check` | ✅ 通过 | 无输出 |
| 2026-06-18 | 前端 | GIS 关联字段名称展示 | `cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web && pnpm exec vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-display.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/detail.test.tsx apps/web-antd/src/views/gisControl/_shared/__tests__/action-column.test.ts` | ✅ 通过 | 列表和详情 formatter 覆盖通过，旧 ID 标签静态核对无输出 |
| 2026-06-18 | 后端 | GIS 关联字段导出名称化 | `cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis && JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` | ✅ 通过 | 主代码编译通过；2026-06-21 后端关联对象与导出相关目标测试复测通过 |
| 2026-06-18 | 前端 | GIS 表单弹窗二次打开和设备绑定状态列 | `pnpm exec vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__`、`git diff --check` | ✅ 通过 | GIS 共享单测 9 个文件、86 个测试通过；前端 diff 空白检查通过 |
| 2026-06-18 | 前端 | GIS 路径类型检查核对 | `pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0` | ⚠️ 有限制 | 全量 typecheck 仍失败在既有 `map_3d`、`tree-select-panel`、`workflow`、演示目录和 `code-mirror` 基线；输出未出现 `src/views/gisControl` 或 `src/api/gis` |
| 2026-06-18 | 后端 | 设备绑定状态接口编译与目标测试 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests=true compile`、`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests=false -Dmaven.test.skip=false -Dsurefire.failIfNoSpecifiedTests=false -Dtest=GisDeviceBindServiceImplTest test`、`git diff --check` | ✅ 通过 | 主代码编译和后端 diff 空白检查通过；2026-06-21 使用 JDK25 复测纳入 61 个后端目标测试，全部通过 |
| 2026-06-21 | 后端 | GIS 后端历史目标测试复测 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineNodeServiceImplTest,GisDeviceBindServiceImplTest,GisRelationResponseAssemblerTest,GisRelationObjectVoPolicyTest,GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisMapPolicyTest,GisMapLayerConfigServiceImplTest,GisMapFeatureAssemblerTest,GisMapServiceImplTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 12 个测试类、61 个测试通过；同时单独复测 `GisEnterpriseServiceImplTest`，8 个测试通过 |
| 2026-06-18 | 前端 | GIS 关联选择器去状态过滤 | `pnpm exec vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__`、`git diff --check` | ✅ 通过 | GIS 共享单测 9 个文件、87 个测试通过；关联选择器查询构建不再提交 `status` 参数，弹窗状态筛选控件已移除 |
| 2026-06-21 | 后端 | GIS 一期权限隔离验收 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPermissionIsolationPolicyTest,GisEnterpriseServiceImplTest,GisDeviceBindServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 17 个测试通过，覆盖 Mapper 数据权限注解、导入导出服务链路、企业和设备绑定状态修改 `updateById` 路径 |
| 2026-06-21 | 后端 | GIS 一期权限验收主代码编译 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests=true compile`、`git diff --check` | ✅ 通过 | Maven `BUILD SUCCESS`；diff 空白检查无输出；状态更新绕过搜索无匹配输出 |
| 2026-06-23 | 前后端 | GIS 所属园区字段收口 | 后端目标测试、前端 GIS 回归、过滤 typecheck、旧字段静态搜索、前后端 `git diff --check` | ✅ 通过 | 后端 17 个目标测试类、111 个测试通过；前端 17 个测试文件、118 个测试通过；`src/views/gisControl`、`src/api/gis`、`src/api/system/user` 过滤 typecheck 无输出；旧字段静态搜索无输出 |
| 2026-06-24 | 前后端 | 管网节点口径与起终点选择 | 后端目标测试、后端主代码编译、前端 GIS 回归、过滤 typecheck、前后端 `git diff --check` | ✅ 通过 | 后端 `GisPipelineServiceImplTest`、`GisPipelineNodeServiceImplTest`、`GisRelationObjectVoPolicyTest`、`GisEnumTypePolicyTest` 共 21 个测试通过，主代码编译 `BUILD SUCCESS`；前端 `pipeline-schema`、`pipeline-node-copy`、`relation-selector`、`relation-selector-schema` 共 27 个测试通过；GIS 路径过滤 typecheck 无输出；前后端 diff 空白检查无输出 |
| 2026-06-24 | 前端 | 管网端点节点表单字段隐藏 | `NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/pipeline-node/__tests__/pipeline-node-schema.test.ts apps/web-antd/src/views/gisControl/pipeline-node/__tests__/pipeline-node-copy.test.ts`；GIS 路径过滤 typecheck；`git diff --check` | ✅ 通过 | 节点管理 2 个前端测试文件、2 个测试通过；过滤 typecheck 对 `src/views/gisControl`、`src/api/gis`、`src/adapter/component` 无错误输出；前端 diff 空白检查无输出 |
| 2026-06-24 | 前端 | GIS 新增表单业务编码预览 | `NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/business-code-preview.test.ts apps/web-antd/src/views/gisControl/marker/__tests__/marker-schema.test.ts apps/web-antd/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts apps/web-antd/src/views/gisControl/pipeline-node/__tests__/pipeline-node-schema.test.ts`；`pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0`；`git diff --check` | ⚠️ 有限制 | 前端 4 个测试文件、16 个测试通过；全量 typecheck 仍失败在既有 `map_3d`、`tree-select-panel`、`workflow`、演示目录和 `code-mirror` 基线，输出无 `src/views/gisControl` 或业务编码文件错误；前端 diff 空白检查无输出 |
| 2026-06-25 | 后端 | 业务编码流水和断号补偿 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-system -am -DskipTests=false -Dmaven.test.skip=false -Dtest=SysBusinessCodeRuleServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`；`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests=false -Dmaven.test.skip=false -Dtest=GisEnterpriseServiceImplTest,GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisRiverServiceImplTest,GisHydraulicFacilityServiceImplTest,GisPipelineServiceImplTest,GisPipelineNodeServiceImplTest,GisMonitorDeviceServiceImplTest,GisMarkerServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 系统编码规则 13 个测试通过；GIS 9 个服务测试类、64 个测试通过，覆盖企业删除后编码回收和原有删除校验 |
| 2026-06-21 | 后端配置 | GIS 一期菜单和字典 SQL 台账收口 | `rg -o "gisControl/[A-Za-z0-9_-]+/index" script/sql/gis.sql`、`rg -o "gis:[A-Za-z0-9:-]+" script/sql/gis.sql`、`rg -o "'gis_[a-z_]+[_a-z]*'" script/sql/gis.sql`、`git diff --check` | ✅ 通过 | SQL 覆盖前端 README 的 13 个组件路径、一期页面和地图入口权限码、17 组 GIS 字典类型；本次仅修正台账状态，不改 SQL |
| 2026-08-20 | 后端 | 水利设施关联设备聚合详情 | `JAVA_HOME=$(/usr/libexec/java_home -v 25) bash mvnw -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -DskipTests=false -Dtest=GisHydraulicFacilityDetailServiceTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 水利设施详情按启用绑定查询，泵站、电柜、视频设备按逗号分隔类型分类，重复设备去重，禁用设备不进入详情 |
| 2026-08-20 | 后端 | 水利设施设备最新指标 | `JAVA_HOME=$(/usr/libexec/java_home -v 25) bash mvnw -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -DskipTests=false -Dtest=GisHydraulicFacilityDetailServiceTest -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 关联设备同时返回设备对象和分钟级 latest 指标；无指标仍保留设备；跨类型设备只查询一次 latest |

## 新前端迁移补充记录

| 日期 | 范围 | 设计/计划 | 迁移内容 | 验证记录 | 状态 |
| --- | --- | --- | --- | --- | --- |
| 2026-06-25 | 一期后台业务管理页面 | [设计](../specs/2026-06-25-gis-web-new-migration-design.md) / [计划](../plans/2026-06-25-gis-web-new-migration.md) / [GIS-CHANGE-0052](../GIS-DESIGN-CHANGES.md) | 已将旧前端一期核心要素、导入导出、三类日志、设备绑定、关联选择器、详情弹窗和共享测试迁移到 `nand-gis-web-new/src/views/gisControl` 与 `src/api/gis`；按新前端 `system` 原生模式重转为 `VxeGrid + withDefaultVxeGridOptions + useTableQuery`、独立 `*-search.vue`、原生 `antdv-next Form` 弹窗；已删除 `src/adapter` 兼容层；不迁移 `gisControl/home` | `pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__ src/views/gisControl/marker/__tests__ src/views/gisControl/pipeline-node/__tests__ src/views/gisControl/topology-edge/__tests__`：22 个文件、165 个测试通过；GIS 路径过滤 `vue-tsc` 无输出；静态检查无 `@/adapter`、地图页和旧路径残留；前端和后端文档仓库 `git diff --check` 无输出；全量 `vue-tsc` 仍失败在非 GIS 基线 | ✅ 已完成 |

## 后续维护模板

### 新增任务台账模板

```md
| 阶段 | 任务 | 任务说明 | 设计/计划 | 实现提交 | 验证记录 | 状态 |
```

### 新增一期执行决策模板

```md
| YYYY-MM-DD | 决策内容 | 决策原因 | 影响范围 | 后续触发条件 |
```

### 新增待确认事项模板

```md
| 编号 | 事项 | 影响 | 负责人 | 当前处理建议 | 状态 |
```
