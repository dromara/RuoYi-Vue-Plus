# GIS 二期进度台账

> 本文档是 GIS 二期的阶段进度台账，用于维护二期任务状态、待确认事项和验收记录。
>
> 详细设计和实施步骤保留在 `docs/superpowers/specs` 与 `docs/superpowers/plans`，本页只做可视化台账和索引。
> 所有跨阶段或不明确属于某一期的设计变更，统一记录到 [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md)。

## 使用规则

- 每次新增、调整或撤销需求时，先或同步更新 [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md)。
- 每次完成一个可验收任务时，同步更新“任务台账”的状态、提交和验证结果。
- 每次出现影响实现方向的取舍时，先判断是否为全局设计决策；全局决策写入 [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md)，仅影响二期执行的事项写入本台账。
- 每次有依赖外部配置、地图 token、影像服务、菜单、部署、联调或产品确认的问题时，追加到“待确认事项”。
- 状态统一使用：✅ 已完成、🔄 进行中、⏸️ 暂缓、⚠️ 待确认、❌ 未开始。

## 文档索引

| 类型 | 文档 | 说明 |
| --- | --- | --- |
| 需求 | [二期需求拆解](../../requirements/gis-map-display-mobile-marker-phase2.md) | GIS 一张图、地图弹窗、检索、图层、移动标注等完整二期范围 |
| 设计 | [地图底座与图层框架设计](../specs/2026-06-18-gis-phase2-map-foundation-design.md) | 二期第 1 步：地图底座、底图接入、图层框架和图层数据接口 |
| 设计 | [地图检索与定位设计](../specs/2026-06-18-gis-phase2-map-search-location-design.md) | 二期第 2 步：全要素关键词检索、分组结果、点击定位、高亮和基础摘要联动 |
| 设计 | [地图要素详情接口设计](../specs/2026-06-21-gis-phase2-map-feature-detail-design.md) | 二期第 3 步：统一 `bizType + bizId` 地图要素详情后端接口 |
| 设计 | [地图收藏定位接口设计](../specs/2026-06-21-gis-phase2-map-favorite-design.md) | 二期第 4 步：当前用户常用点位收藏定位后端接口 |
| 设计 | [地图关联设施查询设计](../specs/2026-06-21-gis-phase2-map-relations-design.md) | 二期第 5 步：按 `bizType + bizId` 查询直接关联设施后端接口 |
| 设计 | [地图周边设施查询设计](../specs/2026-06-21-gis-phase2-map-nearby-design.md) | 二期第 6 步：按源要素或显式经纬度查询半径内周边设施后端接口 |
| 设计 | [移动标注点后端基础设计](../specs/2026-06-22-gis-phase2-marker-basic-design.md) | 二期第 7 步：用户标注点主表、基础 CRUD、状态管理和地图接口后端集成 |
| 设计 | [移动标注处理记录后端设计](../specs/2026-06-22-gis-phase2-marker-process-record-design.md) | 二期第 8 步：标注处理记录表、列表/新增接口和状态变更审计 |
| 设计 | [移动标注图片后端设计](../specs/2026-06-22-gis-phase2-marker-attachment-design.md) | 二期第 9 步：标注图片表、列表、上传、鉴权下载和删除接口 |
| 设计 | [GIS 通用附件重构设计](../specs/2026-07-13-gis-general-attachment-refactor-design.md) | 将第 9 步标注专用图片附件重构为可关联企业、管网、排口、标注等业务对象的通用附件模型，并提供存量升级 SQL |
| 设计 | [GIS 通用附件前端改造设计](../specs/2026-07-13-gis-general-attachment-frontend-refactor-design.md) | 将旧标注附件前端协议改为通用附件 API 和共享面板，并接入标注详情及地图弹窗六类业务附件页签 |
| 设计 | [移动标注可见范围控制后端设计](../specs/2026-06-22-gis-phase2-marker-visibility-design.md) | 二期第 10 步：标注点可见范围控制、写入前校验和地图标注路径过滤 |
| 设计 | [地图高级筛选后端设计](../specs/2026-06-22-gis-phase2-map-advanced-filter-design.md) | 二期第 11 步：扩展地图检索和图层数据接口筛选参数 |
| 设计 | [后台运营页面接入设计](../specs/2026-06-22-gis-phase2-admin-pages-design.md) | 二期第 12 步起：采用表格、表单和详情弹窗接入二期后端接口，先做标注点后台 CRUD |
| 设计 | [标注详情地图辅助面板设计](../specs/2026-06-22-gis-phase2-marker-map-panels-design.md) | 二期第 14 步：在标注点详情弹窗内只读展示关联设施和周边设施 |
| 设计 | [核心业务详情地图辅助面板设计](../specs/2026-06-22-gis-phase2-business-detail-map-panels-design.md) | 二期第 15 步：在 8 类一期核心业务详情弹窗内只读展示关联设施和周边设施 |
| 设计 | [轻量拓扑关系设计](../specs/2026-06-23-gis-phase2-topology-edge-design.md) | 二期第 16 步：拓扑边后端闭环、后台维护入口和只读拓扑查询接口 |
| 设计 | [业务表实时推导上下游拓扑设计](../specs/2026-07-14-gis-business-derived-topology-design.md) | 二期后台补充：管网节点、管网、排口和河道拓扑展示改为从原始业务表实时推导，不依赖拓扑表 |
| 设计 | [所属园区字段收口设计](../specs/2026-06-23-gis-dept-park-refactor-design.md) | 跨一期和二期后台页面、地图摘要、标注点的所属园区字段收口 |
| 设计 | [后台地图弹窗模拟页设计](../specs/2026-06-30-gis-phase2-map-popup-simulator-design.md) | 二期后台补充：在真实地图暂未接入时，用后台页面模拟六类核心要素完整地图弹窗 |
| 设计 | [地图弹窗管网节点扩展列设计](../specs/2026-07-13-gis-map-popup-pipeline-node-extra-columns-design.md) | 二期后台补充：管网节点列表展示合并 GPS 坐标、井深和管径 |
| 设计 | [管网模拟弹窗运维增强设计](../specs/2026-07-14-gis-map-popup-pipeline-ops-design.md) | 二期后台补充：管网运维记录、操作按钮和节点详情嵌套弹窗交互 |
| 设计 | [地图弹窗详情按业务编码查询设计](../specs/2026-07-14-gis-map-popup-detail-by-code-design.md) | 二期后台补充：真实图层和模拟弹窗使用 `bizType + bizCode` 查询详情，保留主键兼容 |
| 设计 | [管网周边设施双端点查询设计](../specs/2026-07-15-gis-map-nearby-pipeline-endpoints-design.md) | 二期后台补充：管网没有中心点，周边设施改用起点和终点节点坐标查询 |
| 设计 | [排水户地图弹窗详情调整设计](../specs/2026-07-16-enterprise-map-popup-detail-design.md) | 二期后台补充：排水户弹窗按企业信息、排口、应急池、监测汇总、预警记录、附件和企业操作按钮展示 |
| 设计 | [排水户地图弹窗后端摘要补强设计](../specs/2026-07-16-enterprise-map-popup-backend-summary-design.md) | 二期后台补充：采用方案 A 复用地图详情和关联设施接口，只补充排水户弹窗所需 `summary` 字段 |
| 计划 | [地图检索与定位实施计划](../plans/2026-06-18-gis-phase2-map-search-location.md) | 二期第 2 步实施拆解：后端检索、接口策略、前端 API、搜索面板、最终验收 |
| 计划 | [地图要素详情接口实施计划](../plans/2026-06-21-gis-phase2-map-feature-detail.md) | 二期第 3 步实施拆解：后端详情 BO/VO、统一接口、服务分派、验证复盘 |
| 计划 | [地图收藏定位接口实施计划](../plans/2026-06-21-gis-phase2-map-favorite.md) | 二期第 4 步实施拆解：后端收藏表、收藏接口、用户隔离、验证复盘 |
| 计划 | [地图关联设施查询实施计划](../plans/2026-06-21-gis-phase2-map-relations.md) | 二期第 5 步实施拆解：后端关联接口、Mapper 查询、服务分组、验证复盘 |
| 计划 | [地图周边设施查询实施计划](../plans/2026-06-21-gis-phase2-map-nearby.md) | 二期第 6 步实施拆解：后端周边接口、半径计算、分组结果、验证复盘 |
| 计划 | [移动标注点后端基础实施计划](../plans/2026-06-22-gis-phase2-marker-basic.md) | 二期第 7 步实施拆解：标注主表、CRUD、状态管理、地图接口集成和最终验收 |
| 计划 | [移动标注处理记录后端实施计划](../plans/2026-06-22-gis-phase2-marker-process-record.md) | 二期第 8 步实施拆解：处理记录契约、服务写入、状态联动、文档和最终验收 |
| 计划 | [移动标注图片后端实施计划](../plans/2026-06-22-gis-phase2-marker-attachment.md) | 二期第 9 步实施拆解：图片接口契约、上传列表、鉴权下载删除、文档和最终验收 |
| 计划 | [GIS 通用附件重构实施计划](../plans/2026-07-13-gis-general-attachment-refactor.md) | 通用附件模型、业务编码权限解析、OSS 服务重构、初始化与存量升级 SQL、最终验收 |
| 计划 | [GIS 通用附件前端改造实施计划](../plans/2026-07-13-gis-general-attachment-frontend-refactor.md) | 通用附件 API、共享面板、标注详情和地图弹窗六类业务接入、前端验证与治理收口 |
| 计划 | [移动标注可见范围控制实施计划](../plans/2026-06-22-gis-phase2-marker-visibility.md) | 二期第 10 步实施拆解：标注点服务可见性、地图标注过滤、文档回归和提交 |
| 计划 | [地图高级筛选后端实施计划](../plans/2026-06-22-gis-phase2-map-advanced-filter.md) | 二期第 11 步实施拆解：筛选接口契约、搜索过滤、图层过滤、文档回归和提交 |
| 计划 | [标注点后台 CRUD 实施计划](../plans/2026-06-22-gis-phase2-marker-admin-page.md) | 二期第 12 步实施拆解：标注点字典/API、页面 schema、表单详情弹窗、后台列表页、验证复盘 |
| 计划 | [标注点详情子资源实施计划](../plans/2026-06-22-gis-phase2-marker-detail-subresources.md) | 二期第 13 步实施拆解：处理记录 API、图片附件 API、详情页签、验证复盘 |
| 计划 | [标注详情地图辅助面板实施计划](../plans/2026-06-22-gis-phase2-marker-map-panels.md) | 二期第 14 步实施拆解：标注地图辅助 API、关联设施面板、周边设施面板、详情页签、验证复盘 |
| 计划 | [核心业务详情地图辅助面板实施计划](../plans/2026-06-22-gis-phase2-business-detail-map-panels.md) | 二期第 15 步实施拆解：共享地图辅助 API、共享面板、8 类业务详情页签、验证复盘 |
| 计划 | [轻量拓扑关系实施计划](../plans/2026-06-23-gis-phase2-topology-edge.md) | 二期第 16 步实施拆解：拓扑边后端闭环、后台维护入口、只读拓扑查询接口、验证复盘 |
| 计划 | [后台地图弹窗模拟页实施计划](../plans/2026-06-30-gis-phase2-map-popup-simulator.md) | 二期后台补充实施拆解：地图弹窗模拟 API、六类弹窗配置、抽屉、模拟页、菜单和验证 |
| 计划 | [地图弹窗管网节点扩展列实施计划](../plans/2026-07-13-gis-map-popup-pipeline-node-extra-columns.md) | 二期后台补充实施拆解：关系摘要字段、管网节点专用列、测试和验证 |
| 计划 | [管网模拟弹窗运维增强实施计划](../plans/2026-07-14-gis-map-popup-pipeline-ops.md) | 二期后台补充实施拆解：管网运维面板、节点嵌套详情、操作事件和验证 |
| 计划 | [地图弹窗详情按业务编码查询实施计划](../plans/2026-07-14-gis-map-popup-detail-by-code.md) | 二期后台补充实施拆解：九类编码解析、详情服务兼容、模拟弹窗编码调用链和验证收口 |
| 计划 | [管网周边设施双端点查询实施计划](../plans/2026-07-15-gis-map-nearby-pipeline-endpoints.md) | 二期后台补充实施拆解：后端周边查询管网端点锚点、目标测试和文档收口 |
| 计划 | [排水户地图弹窗详情调整实施计划](../plans/2026-07-16-enterprise-map-popup-detail.md) | 二期后台补充实施拆解：排水户信息区、基础信息、排口/应急池、监测汇总、预警筛选、附件和操作按钮 |
| 计划 | [排水户地图弹窗后端摘要补强实施计划](../plans/2026-07-16-enterprise-map-popup-backend-summary.md) | 二期后台补充实施拆解：企业详情数量摘要、关联排口/应急池摘要、实时流量和在线状态推导 |
| 全局变更 | [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md) | 所有阶段、所有模块的设计变更统一入口 |

## 总体状态

| 方向 | 状态 | 当前结论 | 主要限制 |
| --- | --- | --- | --- |
| 后端 | ✅ 业务表推导拓扑已完成 | `/gis/topology/{bizType}/{bizId}` 保留路径但不再依赖 `gis_topology_edge`；管网/节点从 `gis_pipeline.start_node_id/end_node_id` 和 `gis_pipeline_node.node_code` 实时推导上下游，排口/河道从企业、河道和排口业务字段推导确定关联 | 需保持业务表事实来源不回退到拓扑表；排口到管网/节点精确连接没有明确字段时不做坐标、名称或文本猜测 |
| 前端 | ✅ 拓扑只读页签已完成 | 管网节点、管网、排口、河道详情弹窗和后台地图弹窗模拟页已接入共享拓扑只读面板；虚拟拓扑边使用函数型 row key 兼容无 `edgeId` 数据 | 不修改 `nanda-gis-web` 真实地图展示目录；历史拓扑边维护页面暂保留，但不作为只读拓扑展示事实来源 |
| 联调 | ⚠️ 待确认 | 后端地图底座和检索定位接口已落地，待人工前端地图实现、目标环境 token、菜单授权和真实坐标数据联调 | 目标环境需配置 GIS 菜单、权限、地图 token、底图网络访问和业务坐标数据 |
| 验收 | ✅ 拓扑展示已验收 | 业务表推导拓扑、详情页拓扑页签和模拟弹窗拓扑页签已完成回归 | 后端 9 个目标测试类 90 个测试通过；前端 3 个测试文件 9 个测试通过，聚焦 ESLint 通过，相关路径零新增类型错误；全量 typecheck 仍保留既有基线错误 |

## 任务台账

| 阶段 | 任务 | 任务说明 | 设计/计划 | 实现提交 | 验证记录 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| 地图底座 | 第 1 步设计 | 确认二期首轮范围为地图底座、底图接入、图层框架和图层数据接口，不包含移动标注、检索和完整弹窗 | [设计](../specs/2026-06-18-gis-phase2-map-foundation-design.md)、[计划](../plans/2026-06-18-gis-phase2-map-foundation.md) | `cec14fdbf`、`6dbb5c11f` | 文档自检 | ✅ 已完成 |
| 地图底座 | 后端地图配置和图层配置 | 新增图层配置表、用户图层偏好表、图层配置维护能力和地图基础配置接口 | [计划 Task 1-2](../plans/2026-06-18-gis-phase2-map-foundation.md) | `9f469e246`、`67a631101` | `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` 通过；2026-06-21 后端目标测试复测 61 个通过 | ✅ 已完成 |
| 地图底座 | 后端图层数据接口 | 聚合一期 8 类业务对象，按图层和视野返回统一地图要素 | [计划 Task 3](../plans/2026-06-18-gis-phase2-map-foundation.md) | `5e3c67814` | `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` 通过；2026-06-21 后端目标测试复测 61 个通过 | ✅ 已完成 |
| 地图底座 | 前端 GIS 一张图页面 | 前端地图页、图层面板、图例、基础点击摘要和偏好保存已按用户要求回退，后续由人工手动实现 | [计划 Task 5-6](../plans/2026-06-18-gis-phase2-map-foundation.md) | `58950dd97`、`fe851fb07`，回退 `ff2c7ab70`、`4d084500c` | `nanda-gis-web` 文件树已回到远端基线，AI 后续不再改前端地图展示 | ⏸️ 人工处理 |
| 地图底座 | 菜单权限和联调验收 | 补齐 GIS 一张图菜单 SQL、`gis:map:query`、`gis:map:preference` 权限码；本步只初始化 `gisControl/home/index` 可见菜单，图层配置维护页菜单随后续前端页面补齐 | [计划 Task 4](../plans/2026-06-18-gis-phase2-map-foundation.md) | `f82d3a9fd` | `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` 通过；2026-06-21 `GisMapPolicyTest` 复测通过；前端 GIS 相关 Vitest 通过 | ✅ 已完成 |
| 检索定位 | 第 2 步设计 | 确认二期第 2 步范围为地图全要素关键词检索、分组结果、点击定位、高亮和基础摘要联动，不包含完整弹窗、高级筛选、收藏、测量和移动标注 | [设计](../specs/2026-06-18-gis-phase2-map-search-location-design.md) | `b07c5fc05` | 文档自检 | ✅ 已完成 |
| 检索定位 | 第 2 步实施计划 | 拆分后端检索服务、后端接口策略、前端检索 API 与 composable、前端搜索面板定位高亮、最终验证和复盘 | [计划](../plans/2026-06-18-gis-phase2-map-search-location.md) | `33968537d` | 计划自检 | ✅ 已完成 |
| 检索定位 | 后端地图全要素检索 | 新增 `/gis/map/search`，覆盖一期 8 类地图业务对象，按业务类型分组返回名称、编号、状态、坐标、图层编码、基础摘要和 `located` 状态 | [计划 Task 1-2](../plans/2026-06-18-gis-phase2-map-search-location.md) | `263b7a720`、`6c108200b` | `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` 通过；2026-06-21 `GisMapServiceImplTest,GisMapSearchPolicyTest` 复测通过 | ✅ 已完成 |
| 检索定位 | 前端搜索面板和定位联动 | 前端地图检索 API、搜索 composable、搜索面板、分组结果、点击定位、临时高亮和基础摘要联动已按用户要求回退，后续由人工手动实现 | [计划 Task 3-4](../plans/2026-06-18-gis-phase2-map-search-location.md) | `ca36abf6b`、`6e8437a79`、`a75abba83`、`66142c06b`，回退 `61ac229a0`、`fbc2b8459`、`fd5f9e1f3`、`713eb3cf6` | `nanda-gis-web` 文件树已回到远端基线，后端 `/gis/map/search` 保留给人工前端对接 | ⏸️ 人工处理 |
| 要素详情 | 第 3 步后端详情接口 | 新增地图要素详情后端接口，统一通过 `bizType + bizId` 获取地图详情壳、`located` 状态和原始业务 VO，不修改前端地图展示代码 | [设计](../specs/2026-06-21-gis-phase2-map-feature-detail-design.md)、[计划](../plans/2026-06-21-gis-phase2-map-feature-detail.md) / [GIS-CHANGE-0025](../GIS-DESIGN-CHANGES.md) | 设计 `871bf9d97`；实现 `0c1fe62a3` | `GisMapServiceImplTest,GisMapFeatureDetailPolicyTest` 16 个测试通过；最终回归见验收记录 | ✅ 已完成 |
| 收藏定位 | 第 4 步后端收藏接口 | 新增当前用户地图收藏后端接口，支持收藏列表、新增收藏、删除收藏，列表返回可用于前端定位的地图摘要，不修改前端地图展示代码 | [设计](../specs/2026-06-21-gis-phase2-map-favorite-design.md)、[计划](../plans/2026-06-21-gis-phase2-map-favorite.md) / [GIS-CHANGE-0026](../GIS-DESIGN-CHANGES.md) | `e85cceb21` | `GisMapServiceImplTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest` 32 个测试通过 | ✅ 已完成 |
| 关联设施 | 第 5 步后端关联设施接口 | 新增地图关联设施后端接口，支持通过 `bizType + bizId` 查询当前要素直接关联的企业、河道、排口、应急池、水利设施、管网节点、绑定设备和设备绑定目标，不修改前端地图展示代码 | [设计](../specs/2026-06-21-gis-phase2-map-relations-design.md)、[计划](../plans/2026-06-21-gis-phase2-map-relations.md) / [GIS-CHANGE-0027](../GIS-DESIGN-CHANGES.md) | 设计 `8ae69ef47`；接口骨架 `dc8fd03e1`；实现 `3b9ca7dfd` | `GisMapServiceImplTest`、`GisMapRelationPolicyTest` 目标测试通过；最终回归 6 个测试类、39 个测试通过 | ✅ 已完成 |
| 周边设施 | 第 6 步后端周边设施接口 | 新增地图周边设施后端接口，支持通过源要素或显式经纬度按半径查询附近点状设施，不修改前端地图展示代码 | [设计](../specs/2026-06-21-gis-phase2-map-nearby-design.md)、[计划](../plans/2026-06-21-gis-phase2-map-nearby.md) / [GIS-CHANGE-0028](../GIS-DESIGN-CHANGES.md) | 设计 `b0d330ed5`；实现 `131affb8c` | `GisMapServiceImplTest`、`GisMapNearbyPolicyTest` 目标测试 32 个通过；最终回归 7 个测试类、49 个测试通过 | ✅ 已完成 |
| 周边设施 | 管网双端点周边查询修复 | 管网没有中心点，作为源要素查询周边设施时改用起点和终点节点经纬度作为两个锚点，候选设施按最近端点距离返回 | [设计](../specs/2026-07-15-gis-map-nearby-pipeline-endpoints-design.md)、[计划](../plans/2026-07-15-gis-map-nearby-pipeline-endpoints.md) / [GIS-CHANGE-0071](../GIS-DESIGN-CHANGES.md) | 本轮未提交 | `GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFeatureDetailPolicyTest` 4 个测试类、54 个测试通过；`git diff --check` 通过 | ✅ 已完成 |
| 移动标注 | 第 7 步后端标注点基础接口 | 新增用户标注点主表、基础 CRUD、处理状态更新、标注枚举字典、标注点图层配置，并将标注点纳入地图图层数据、检索和详情后端接口；图片上传、处理记录和移动端页面后续单独设计 | [设计](../specs/2026-06-22-gis-phase2-marker-basic-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-basic.md) / [GIS-CHANGE-0029](../GIS-DESIGN-CHANGES.md) | 设计 `88e36aa1d`；计划 `0655ab10e`；实现 `800248fea`、`88014e76d`、`415a150ca` | `GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest` 9 个测试类、64 个测试通过 | ✅ 已完成 |
| 移动标注 | 第 8 步标注处理记录后端接口 | 新增 `gis_marker_process_record` 表、处理记录列表/新增接口，并让标注状态更新自动写入处理记录；标注图片和移动端页面后续单独设计 | [设计](../specs/2026-06-22-gis-phase2-marker-process-record-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-process-record.md) / [GIS-CHANGE-0030](../GIS-DESIGN-CHANGES.md) | 设计 `4ed66a393`；计划 `bdbb9df31`；实现 `396129672`、`f919471d4`、`f6af60529` | `GisMarkerProcessRecordPolicyTest,GisMarkerProcessRecordServiceImplTest,GisMarkerPolicyTest,GisMarkerServiceImplTest` 4 个测试类、23 个测试通过；最终回归见验收记录 | ✅ 已完成 |
| 移动标注 | 第 9 步标注图片后端接口 | 新增 `gis_marker_attachment` 表，支持标注图片列表、上传、鉴权下载和删除；复用系统 OSS 存储，前端和移动端页面后续人工处理 | [设计](../specs/2026-06-22-gis-phase2-marker-attachment-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-attachment.md) / [GIS-CHANGE-0031](../GIS-DESIGN-CHANGES.md) | 设计 `38ebd992b`；计划 `91b09183e`；实现 `c73b8042d`、`a47f42dcc`、`e615fc612` | `GisMarkerAttachmentPolicyTest,GisMarkerAttachmentServiceImplTest` 2 个测试类、12 个测试通过；最终回归见验收记录 | ✅ 已完成 |
| 通用附件 | 标注附件通用化重构 | 将 `gis_marker_attachment` 和标注专用接口重构为 `gis_attachment` 通用附件能力，使用 `bizType + String bizId + attachmentType` 关联业务编码，保留标注图片限制并提供初始化 SQL 与存量升级 SQL | [设计](../specs/2026-07-13-gis-general-attachment-refactor-design.md)、[计划](../plans/2026-07-13-gis-general-attachment-refactor.md) / [GIS-CHANGE-0059](../GIS-DESIGN-CHANGES.md) | 设计 `6a77a7f95`；计划 `993f349ba`；实现 `9d3e56e3c`、`24303e830`、`5a4c0e9aa`、`34433810d`；测试收口 `c9a38ecf0` | JDK 25 下 `GisAttachmentPolicyTest,GisAttachmentBizResolverTest,GisAttachmentServiceImplTest,GisMarkerPolicyTest,GisMarkerServiceImplTest` 5 个测试类、29 个测试通过；主代码编译、旧类型/权限静态扫描和 `git diff --check` 通过 | ✅ 已完成 |
| 通用附件 | 前端通用附件接入 | 新增通用附件 API 和可配置共享面板，标注固定使用 `MARKER_IMAGE`，企业和地图弹窗其他业务按允许范围选择附件类型，统一切换为业务编码和 `gis:attachment:*` 权限 | [设计](../specs/2026-07-13-gis-general-attachment-frontend-refactor-design.md)、[计划](../plans/2026-07-13-gis-general-attachment-frontend-refactor.md) / [GIS-CHANGE-0060](../GIS-DESIGN-CHANGES.md) | 设计 `9fcd076b3`；计划 `a0c72a1f1`；前端仓库 `132e8faba`、`06038c643`、`e454d729c`、`e6d8738d6`、`caee74f47` | 9 个聚焦测试文件、42 个测试通过；生产代码旧协议扫描、附件相关路径类型过滤、聚焦 ESLint 和前后端 `git diff --check` 均无输出；全量 typecheck 仍受既有 TS5101 和非 GIS 基线阻塞 | ✅ 已完成 |
| 移动标注 | 第 10 步标注可见范围控制 | 在标注点列表、详情、修改、状态、删除和地图标注图层/检索/详情路径统一按 `visibilityScope` 收口可见范围；图片和处理记录入口复用标注点访问校验，不修改前端地图或移动端页面 | [设计](../specs/2026-06-22-gis-phase2-marker-visibility-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-visibility.md) / [GIS-CHANGE-0032](../GIS-DESIGN-CHANGES.md) | `a7bf8c50e` | `GisMarkerServiceImplTest,GisMapServiceImplTest` 2 个测试类、41 个测试通过；最终回归见验收记录 | ✅ 已完成 |
| 高级筛选 | 第 11 步地图高级筛选后端能力 | 扩展现有 `/gis/map/search` 和 `/gis/map/layer-data` 参数，支持按通用状态、企业、河道、设备健康状态和标注处理状态筛选地图搜索结果与图层数据；不新增前端地图代码 | [设计](../specs/2026-06-22-gis-phase2-map-advanced-filter-design.md)、[计划](../plans/2026-06-22-gis-phase2-map-advanced-filter.md) / [GIS-CHANGE-0033](../GIS-DESIGN-CHANGES.md) | `91514e212`、`9d155f4be`、`02572ffbc` | `GisMapServiceImplTest,GisMapSearchPolicyTest,GisMapFeatureDetailPolicyTest,GisMapFavoritePolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMarkerServiceImplTest,GisMarkerPolicyTest` 8 个测试类、69 个测试通过 | ✅ 已完成 |
| 后台运营页面 | 第 12 步标注点后台 CRUD | 新增标注点后台管理页面，采用列表、查询表单、新增/编辑表单、详情弹窗和处理状态操作接入已完成的 `/gis/marker` 后端接口；不修改 GIS 地图页 | [设计](../specs/2026-06-22-gis-phase2-admin-pages-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-admin-page.md) / [GIS-CHANGE-0034](../GIS-DESIGN-CHANGES.md) | 前端仓库 `c4fc07aab`、`475af8281`、`f95d3eff9`、`997c593c0` | 前端 5 个测试文件、24 个测试通过；后端 4 个标注目标测试类、22 个测试通过；前后端 `git diff --check` 无输出 | ✅ 已完成 |
| 后台运营页面 | 第 13 步标注点详情子资源 | 在标注点详情弹窗内增加处理记录和图片附件页签，接入处理记录列表/新增、图片列表/上传/下载/删除接口；不新增顶层菜单，不修改 GIS 地图页 | [设计](../specs/2026-06-22-gis-phase2-admin-pages-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-detail-subresources.md) / [GIS-CHANGE-0035](../GIS-DESIGN-CHANGES.md) | 前端仓库 `bc23a60d2`、`7f581c821`、`fbdc41fab` | 前端 5 个测试文件、26 个测试通过；后端 6 个标注子资源目标测试类、36 个测试通过；前后端 `git diff --check` 无输出 | ✅ 已完成 |
| 后台运营页面 | 第 14 步标注详情地图辅助面板 | 在标注点详情弹窗内增加关联设施和周边设施只读页签，复用 `/gis/map/relations` 与 `/gis/map/nearby`，不新增顶层菜单，不修改 GIS 地图页 | [设计](../specs/2026-06-22-gis-phase2-marker-map-panels-design.md)、[计划](../plans/2026-06-22-gis-phase2-marker-map-panels.md) / [GIS-CHANGE-0036](../GIS-DESIGN-CHANGES.md) | 前端仓库 `5d818532a`、`33a904d87` | 前端 5 个测试文件、27 个测试通过；后端 5 个地图/标注目标测试类、57 个测试通过；前后端 `git diff --check` 无输出 | ✅ 已完成 |
| 后台运营页面 | 第 15 步核心业务详情地图辅助面板 | 将关联设施和周边设施只读页签扩展到企业、排口、应急池、河道、水利设施、管网、排水节点和监测设备详情弹窗；通过共享面板复用 `/gis/map/relations` 与 `/gis/map/nearby`，不新增顶层菜单，不修改 GIS 地图页 | [设计](../specs/2026-06-22-gis-phase2-business-detail-map-panels-design.md)、[计划](../plans/2026-06-22-gis-phase2-business-detail-map-panels.md) / [GIS-CHANGE-0037](../GIS-DESIGN-CHANGES.md) | 设计 `7764569bd`；计划 `c82e64466`；前端仓库 `830aade51`、`de2109b16`、`7a320ec71` | 前端 14 个测试文件、111 个测试通过；后端 5 个地图目标测试类、50 个测试通过；前后端 `git diff --check` 无输出 | ✅ 已完成 |
| 轻量拓扑 | 第 16 步轻量拓扑关系 | 新增 `gis_topology_edge` 拓扑边模型、拓扑边后台 CRUD、状态修改、只读拓扑查询接口和后台维护页面；仅支持排口、排水节点和管网，不实现复杂拓扑图编辑器，不修改 GIS 地图页或地图 API 前端目录 | [设计](../specs/2026-06-23-gis-phase2-topology-edge-design.md)、[计划](../plans/2026-06-23-gis-phase2-topology-edge.md) / [GIS-CHANGE-0038](../GIS-DESIGN-CHANGES.md) | 设计 `437238ba1`；计划 `cea68874f`；后端 `e05e6302d`、`9b2e1d9d0`、`ab96ba9e4`；前端仓库 `d1657160a`、`23086476a` | 后端 5 个目标测试类、24 个测试通过；前端 4 个测试文件、12 个测试通过；前后端 `git diff --check` 无输出 | ✅ 已完成 |
| 后台运营页面 | 后台地图弹窗模拟页 | 新增后台“地图弹窗模拟”页面，在真实地图暂未接入时通过检索和收藏模拟地图点击，右侧抽屉按实测点、排水节点、排水户、河道排口、管网、用户标注点六类展示完整地图弹窗；实测点由现有监测设备数据承接，不修改真实 GIS 地图页 | [设计](../specs/2026-06-30-gis-phase2-map-popup-simulator-design.md)、[计划](../plans/2026-06-30-gis-phase2-map-popup-simulator.md) / [GIS-CHANGE-0055](../GIS-DESIGN-CHANGES.md) | 设计 `ed85c7757`；计划 `c227cd6ec`；前端仓库 `80effe9b5`、`84639ec63`、`2cd7396ca`、`8318a8b0b`；菜单 SQL `2896606a0` | 前端模拟页和 map-helper 回归 5 个测试文件、13 个测试通过；GIS 路径过滤 typecheck 无输出；SQL 静态检查和前后端 `diff --check` 无输出；后端目标测试阻塞于 Maven 依赖 `org.eclipse.imagen:imagen-core:0.9.0`、`org.eclipse.imagen:utilities:0.9.0`、`it.geosolutions.jgridshift:jgridshift-core:1.3` 当前镜像不可解析 | ✅ 已完成 |
| 后台运营页面 | 地图弹窗管网节点扩展列 | 管网详情“管网节点”列表将经纬度合并为 GPS 坐标，并增加井深、管径；后端关系摘要同步返回对应字段，不增加在线状态列，不引入逐行详情请求 | [设计](../specs/2026-07-13-gis-map-popup-pipeline-node-extra-columns-design.md)、[计划](../plans/2026-07-13-gis-map-popup-pipeline-node-extra-columns.md) / [GIS-CHANGE-0058](../GIS-DESIGN-CHANGES.md) | 设计 `46b9e9f85`；计划 `b1871627b`；后端 `4486a035f`；前端仓库 `1cd69139e`、`2328e3398` | JDK 25 后端 `GisMapSummaryContractTest` 1 个通过；前端 `map-popup-formatters` 和 `map-popup-pipeline-node-columns` 2 个文件 12 个测试通过；相关生产文件与新增测试 ESLint 通过；前后端 `git diff --check` 无输出 | ✅ 已完成 |
| 后台运营页面 | 地图弹窗详情按业务编码查询 | 扩展 `/gis/map/feature-detail` 支持 `bizType + bizCode`，模拟弹窗首次详情加载统一改用业务编码；响应继续返回主键供收藏、关联和后台业务操作使用 | [设计](../specs/2026-07-14-gis-map-popup-detail-by-code-design.md)、[计划](../plans/2026-07-14-gis-map-popup-detail-by-code.md) / [GIS-CHANGE-0064](../GIS-DESIGN-CHANGES.md) | 后端 `e81fbc629`、`4b3eadfd9`；前端仓库 `5f47b162d`、`f6baad317` | JDK 25 后端 7 个测试类、69 个测试通过；前端模拟弹窗 3 个测试文件、11 个测试通过；目录级 ESLint 通过；相关路径零新增类型错误，全量 typecheck 仍受既有基线阻塞 | ✅ 已完成 |
| 后台运营页面 | 业务表实时推导上下游拓扑 | 管网节点、管网、排口和河道拓扑展示不再依赖 `gis_topology_edge`；管网/节点按起终点节点编号实时推导上下游，排口按企业、河道和同河道排口展示确定关联，地图弹窗拓扑页签取消占位 | [设计](../specs/2026-07-14-gis-business-derived-topology-design.md)、[计划](../plans/2026-07-14-gis-business-derived-topology.md) / [GIS-CHANGE-0065](../GIS-DESIGN-CHANGES.md) | 设计 `3e86c086e`；计划 `f08945a09`；后端 `5a362eaf8`、`abb5f9682`；前端仓库 `20edaef61`、`f0e0e1f51` | 后端 9 个目标测试类、90 个测试通过；前端 3 个测试文件、9 个测试通过；聚焦 ESLint、相关路径类型过滤和前后端 `git diff --check` 通过 | ✅ 已完成 |
| 后台运营页面 | 管网运维记录删除与现场图片反写 | 补齐管网运维记录删除接口；现场图片先上传 OSS 且不传 `refId`，新增运维记录成功后由后端反写 OSS `refId` 并落通用附件关联；OSS ext 的 `bizType/source` 统一使用 `common-core` 公共枚举 | [设计](../specs/2026-07-14-gis-pipeline-operation-record-design.md)、[计划](../plans/2026-07-14-gis-pipeline-operation-record.md) / [GIS-CHANGE-0072](../GIS-DESIGN-CHANGES.md)、[GIS-CHANGE-0073](../GIS-DESIGN-CHANGES.md) | 后端 `a1bde6e42`、`30d0f2985`；前端仓库 `8154822ae`；公共枚举归属本轮修正 | 后端 `GisAttachmentPolicyTest,GisAttachmentServiceImplTest,GisPipelineOperationRecordPolicyTest,GisPipelineOperationRecordServiceImplTest` 4 个测试类、30 个测试通过；前端模拟弹窗 1 个测试文件、9 个测试通过；前后端 `git diff --check` 通过 | ✅ 已完成 |
| 后台运营页面 | 排水户地图弹窗详情调整 | 排水户弹窗信息区和基础信息改为企业专属字段；排口和应急池使用专属卡片并支持点击名称打开详情；监测汇总、预警记录支持筛选；操作区补齐编辑、删除、导出、定位、刷新、新增排口/应急池 | [设计](../specs/2026-07-16-enterprise-map-popup-detail-design.md)、[计划](../plans/2026-07-16-enterprise-map-popup-detail.md) / [GIS-CHANGE-0075](../GIS-DESIGN-CHANGES.md) | 设计文档已迁移至后端；前端仓库 `0ac7dff14`、`99b77eb35`、`abd44218d`、`f4bd057da`、`a8526b6ed`、`dce4d48b6` | 前端 `enterprise-detail-drawer.test.ts` 8 个测试通过；`pipeline-ops-drawer.test.ts` 10 个测试通过；`pnpm typecheck` 仍失败于项目既有非本次范围类型问题 | ✅ 已完成 |
| 后台运营页面 | 排水户地图弹窗后端摘要补强 | 采用方案 A 复用现有 `/gis/map/feature-detail` 和 `/gis/map/relations`，补充企业详情数量摘要、关联排口/应急池卡片摘要、排口实时流量和在线状态推导 | [设计](../specs/2026-07-16-enterprise-map-popup-backend-summary-design.md)、[计划](../plans/2026-07-16-enterprise-map-popup-backend-summary.md) / [GIS-CHANGE-0076](../GIS-DESIGN-CHANGES.md) | 本轮后端实现 | 后端 `GisMapServiceImplTest` 45 个测试通过；`ruoyi-gis` 主代码编译通过；`git diff --check` 通过 | ✅ 已完成 |
| 后台运营页面 | 排口地图弹窗详情增强 | 排口地图模拟详情抽屉展示核心信息、基础信息、实时监测、关联信息、上下游拓扑、历史数据、预警记录、现场图片和完整操作按钮；后端新增排口弹窗聚合接口，前端复用真实监测、预警、附件和业务操作接口 | [设计](../specs/2026-07-17-outfall-map-popup-detail-design.md)、[计划](../plans/2026-07-17-outfall-map-popup-detail.md) / [GIS-CHANGE-0077](../GIS-DESIGN-CHANGES.md) | 本轮前后端实现 | 后端 `GisMapServiceImplTest,GisWarningServiceImplTest,GisMapPolicyTest` 56 个测试通过；前端地图弹窗模拟 4 个测试文件、28 个测试通过；全量前端 typecheck 仍按既有基线不作为通过结论 | ✅ 已完成 |
| 归属字段调整 | 所属园区字段收口 | 二期标注点、地图摘要、后台详情辅助面板和拓扑等路径同步将“所属区域”调整为“所属园区”，业务归属字段继续使用 `deptId/dept_id` | [设计](../specs/2026-06-23-gis-dept-park-refactor-design.md) / [GIS-CHANGE-0039](../GIS-DESIGN-CHANGES.md) | 后端 `e1240322b`、`56eedb986`；前端仓库 `b5856f3b1`、`a3ac0b9a1`、`2c3a78a08`、`1fb56c95e` | 后端 17 个目标测试类、111 个测试通过；前端 17 个测试文件、118 个测试通过；GIS 路径过滤 typecheck 无输出；旧字段静态清理和 diff 空白检查无输出 | ✅ 已完成 |

## 二期执行决策记录

| 日期 | 决策 | 原因 | 影响范围 | 后续触发条件 |
| --- | --- | --- | --- | --- |
| 2026-06-18 | 二期首轮采用“地图底座 + 底图接入 + 图层框架 + 图层数据接口”作为第 1 步 | 完整二期范围过大，先让一期核心数据在地图可见，再迭代检索、弹窗、收藏和移动标注 | 二期后端、前端、菜单和验收 | 第 1 步验收通过后进入检索定位或弹窗详情设计 |
| 2026-06-18 | 首轮不恢复统一空间要素同步服务 | 一期已明确历史空间要素服务不属于一期范围；当前目标是地图可见，直接恢复同步会扩大数据一致性问题 | 地图图层数据接口、业务保存链路 | 后续需要复杂空间分析或统一矢量服务时单独设计 |
| 2026-06-18 | 第 2 步优先做地图检索与定位 | 检索定位能补齐“从业务关键词找到地图要素”的核心闭环，且可复用第 1 步统一地图要素结构；完整弹窗和移动标注依赖更重，后续单独设计 | 二期后端地图接口、前端 GIS 一张图页面 | 第 2 步设计 review 通过后编写实施计划 |
| 2026-06-18 | 二期前端地图实现由人工手动操作，AI 后续只处理后端地图接口和文档 | 用户明确要求回退前端关于地图的修改，前端地图不要碰 | `nanda-gis-web` 地图页、地图 API、图层面板、搜索面板、定位和高亮 | 如后续需要 AI 参与前端地图，需用户重新明确授权 |
| 2026-06-21 | 第 6 步选择建设后端周边设施查询接口 | 第 5 步已完成直接关联设施查询，需求中剩余地图弹窗能力需要按半径查询附近设施；该能力可独立验收且不依赖前端地图实现 | 二期后端地图接口、文档和测试 | 第 6 步后端接口验收后，再继续移动端标注或其他后端地图能力 |
| 2026-06-22 | 第 7 步选择建设移动标注点后端基础接口 | 移动标注完整范围包含主表、图片、处理记录、移动端页面和精细权限，直接一次实现风险高；先落地标注点主表和地图后端集成，能独立验收并为图片和处理记录打基础 | 二期后端标注点接口、地图图层/检索/详情集成、菜单字典 SQL、文档和测试 | 第 7 步基础接口验收后，再继续标注图片上传或标注处理记录 |
| 2026-06-22 | 第 8 步选择建设标注处理记录后端接口 | 第 7 步已落地标注主表和状态字段，但状态变化缺少处理过程审计；处理记录可独立建表、独立验收，并能保持 `/gis/marker/status` 既有协议不变 | 二期后端标注处理记录接口、状态联动、菜单权限 SQL、文档和测试 | 第 8 步后端接口验收后，再继续标注图片上传或移动端页面 |
| 2026-06-22 | 第 9 步选择建设标注图片后端接口 | 第 7 步已落地标注主表，第 8 步已落地处理记录；标注图片需要独立表关联 OSS 并通过 GIS 接口鉴权下载，能独立验收且不依赖前端地图实现 | 二期后端标注图片接口、OSS 复用、菜单权限 SQL、文档和测试 | 第 9 步后端接口验收后，再继续移动端页面或其他后端增强 |
| 2026-06-22 | 第 10 步选择建设标注可见范围控制 | 标注主表、处理记录和图片接口已落地，剩余风险集中在后端访问边界；先按既有 `visibilityScope` 字段收口标注点和地图标注路径，避免继续扩大到移动端角色体系 | 二期后端标注点服务、地图标注图层/检索/详情、图片和处理记录访问入口、文档和测试 | 第 10 步后端可见范围验收后，再按产品确认继续移动端页面或精细授权模型 |
| 2026-06-22 | 第 11 步选择建设地图高级筛选后端能力 | 二期需求中的高级筛选可以先通过现有地图搜索和图层数据接口参数增强落地；前端地图仍由人工处理，因此本步不新增筛选 UI 或独立路由 | 二期后端地图搜索、地图图层数据、文档和测试 | 第 11 步后端筛选能力验收后，再按产品确认继续轻量拓扑或移动端页面 |
| 2026-06-22 | 第 12 步选择建设标注点后台 CRUD | 用户确认前面已完成的二期后端接口需要通过后台表格和表单方式接入，不采用地图对接；标注点已有菜单 SQL、权限码和后端 CRUD，适合先作为后台页面接入样板 | `nanda-gis-web` 标注点 API 封装、标注点列表、标注点表单、标注点详情、字典和权限按钮 | 第 12 步验收后，再继续标注处理记录和图片详情子页签，或为业务详情页增加关联设施/周边设施只读面板 |
| 2026-06-22 | 第 13 步选择建设标注点详情子资源 | 第 12 步已完成标注主数据后台 CRUD，处理记录和图片附件属于标注点子资源，更适合内嵌在详情弹窗而不是新增顶层菜单 | `nanda-gis-web` 标注详情弹窗、处理记录面板、图片附件面板和标注子资源 API | 第 13 步验收后，再继续关联设施/周边设施只读面板或其他二期后台页面 |
| 2026-06-22 | 第 14 步选择建设标注详情地图辅助面板 | 第 13 步已完成标注详情子资源，用户确认继续推荐方案；关联设施和周边设施更适合先内嵌在标注详情中只读展示，避免一次扩展到所有一期业务详情页 | `nanda-gis-web` 标注详情弹窗、关联设施面板、周边设施面板和标注 API 封装 | 第 14 步验收后，再按产品确认扩展到企业、排口、河道、管网等其他业务详情页或继续轻量拓扑 |
| 2026-06-22 | 第 15 步选择建设核心业务详情地图辅助面板 | 用户确认继续扩展到其他业务详情页；第 14 步已验证关联设施和周边设施适合以后台详情只读页签承接，本步抽出共享面板后覆盖 8 类一期核心地图业务对象 | `nanda-gis-web` GIS 共享地图辅助 API、共享面板、企业/排口/应急池/河道/水利设施/管网/排水节点/监测设备详情弹窗 | 第 15 步验收后，再按产品确认是否继续轻量拓扑或移动端页面 |
| 2026-06-23 | 第 16 步选择建设轻量拓扑关系 | 第 15 步已完成业务详情关联设施和周边设施只读能力，二期剩余“轻量拓扑关系查看入口”需要先有可维护的拓扑边数据和稳定查询接口；复杂拓扑图编辑器不纳入二期当前小步 | `gis_topology_edge`、拓扑边后端接口、拓扑查询接口、拓扑关系维护后台页面、菜单字典和目标测试 | 第 16 步已完成；后续如需地图内拓扑高亮、拓扑图编辑器或移动端拓扑展示，需要单独设计 |
| 2026-07-14 | 拓扑展示改为业务表实时推导 | 用户确认 `gis_topology_edge` 可能删除，且依赖拓扑表会带来业务变化后的双写维护成本；管网节点和排口上下游展示应从原始业务表查询 | `/gis/topology`、管网/节点/排口/河道详情拓扑页签、地图弹窗模拟页拓扑页签 | 已完成并验收；历史拓扑边维护能力可评估单独下线；如需排口到管网/节点精确连接，需新增明确业务字段或关系模型 |
| 2026-06-23 | GIS 所属园区继续使用 `deptId/dept_id` | 二期标注、地图摘要和后台详情辅助能力需要与一期业务归属字段保持一致，避免 `parkId` 与 `dept_id` 双字段分裂 | 标注点、地图摘要、地图辅助接口、拓扑边和后台页面展示 | 后续引入独立园区主数据或移动端精细园区授权时再单独设计 |

## 待确认事项

| 编号 | 事项 | 影响 | 负责人 | 当前处理建议 | 状态 |
| --- | --- | --- | --- | --- | --- |
| GIS-P2-Q001 | 天地图 token 获取和配置位置 | 影响底图是否可加载 | 产品/运维/后端 | 后端配置接口预留 token 字段，目标环境通过配置注入 | ⚠️ 待确认 |
| GIS-P2-Q002 | 默认地图中心点、缩放级别和园区范围 | 影响地图首屏定位 | 产品/业务 | 先提供系统默认值，目标环境按园区坐标调整 | ⚠️ 待确认 |
| GIS-P2-Q003 | 正射影像服务地址 | 影响影像底图入口是否可用 | 产品/运维 | 本步只支持已发布影像服务地址，不处理 TIFF 和切片 | ⚠️ 待确认 |
| GIS-P2-Q004 | 一期业务数据坐标完整性 | 影响图层展示完整度 | 业务/数据维护 | 缺坐标对象不返回地图要素，并在后续数据治理中补齐 | ⚠️ 待确认 |
| GIS-P2-Q005 | 前端地图依赖选型 | 影响实现方式和包体积 | 前端 | 已转人工处理；AI 不再修改前端地图依赖和展示代码 | ⏸️ 人工处理 |
| GIS-P2-Q006 | 移动端标注精细权限模型 | 影响企业用户跨部门、跨企业和移动端角色的可见范围 | 产品/业务/后端 | 基础后端可见范围已按 `PRIVATE`、`ENTERPRISE`、`PARK`、`PUBLIC` 落地；一人多企业、跨企业授权和移动端角色仍需单独确认 | ⚠️ 待确认 |

## 验收记录

| 日期 | 方向 | 验收项 | 命令或方式 | 结果 | 说明 |
| --- | --- | --- | --- | --- | --- |
| 2026-06-18 | 文档 | 二期第 1 步范围确认 | 设计文档和台账自检 | ✅ 已完成 | 已明确首轮只做地图底座、图层框架、图层数据接口和 GIS 一张图展示 |
| 2026-06-18 | 后端 | GIS 地图底座主代码编译 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` | ✅ 已完成 | `BUILD SUCCESS`；目标测试已于 2026-06-21 使用 JDK25 复测通过 |
| 2026-06-18 | 前端 | GIS 一张图相关单测 | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__` | ✅ 已完成 | `11 passed`、`82 passed` |
| 2026-06-18 | 前端 | GIS 相关路径类型检查过滤 | `pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \| rg "src/views/gisControl|src/api/gis|src/components/map"` | ⚠️ 待确认 | 仅剩既有 `src/components/map/map_3d/data.tsx` 基线错误，无 `src/views/gisControl` 或 `src/api/gis` 新增错误 |
| 2026-06-18 | 代码规范 | 前后端 diff 空白检查 | `git diff --check` | ✅ 已完成 | 后端 worktree 和前端仓库均无输出 |
| 2026-06-18 | 后端 | GIS 地图检索主代码编译 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` | ✅ 已完成 | `BUILD SUCCESS` |
| 2026-06-18 | 后端 | GIS 地图检索目标测试 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 2026-06-21 使用 JDK25 复测纳入 61 个后端目标测试，全部通过 |
| 2026-06-21 | 后端 | GIS 二期后端目标测试复测 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineNodeServiceImplTest,GisDeviceBindServiceImplTest,GisRelationResponseAssemblerTest,GisRelationObjectVoPolicyTest,GisOutfallServiceImplTest,GisEmergencyPoolServiceImplTest,GisHydraulicFacilityServiceImplTest,GisMapPolicyTest,GisMapLayerConfigServiceImplTest,GisMapFeatureAssemblerTest,GisMapServiceImplTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 12 个测试类、61 个测试通过，覆盖地图底座、图层数据、菜单 SQL、地图检索和一期关联响应回归 |
| 2026-06-18 | 前端 | GIS 检索定位相关单测 | `pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__` | ✅ 已完成 | `13 files / 86 tests passed` |
| 2026-06-18 | 前端 | GIS 检索定位路径类型检查过滤 | `pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 \| rg "src/views/gisControl|src/api/gis|src/components/map"` | ⚠️ 既有基线保留 | 仅输出既有 `src/components/map/map_3d/data.tsx` 错误；已修复搜索面板直接导入 `ant-design-vue` 导致的 `src/views/gisControl` 新错误 |
| 2026-06-18 | 代码规范 | GIS 检索定位前后端 diff 空白检查 | `git diff --check`、`git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check` | ✅ 已完成 | 后端 worktree 和前端仓库均无输出 |
| 2026-06-18 | 前端 | GIS 二期前端地图回退 | `git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web revert --no-edit e7ed866e4..HEAD`、`git diff --stat muniu/gis-v1.0.0..HEAD` | ✅ 已完成 | 前端生成 6 个 revert 提交，文件树与远端基线无差异；后续由人工手动操作前端地图 |
| 2026-06-21 | 后端 | GIS 地图要素详情目标测试 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapFeatureDetailPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 2 个测试类、16 个测试通过，覆盖详情接口策略、企业点要素、缺坐标降级、管网线要素、参数和查无数据异常 |
| 2026-06-21 | 后端 | GIS 地图接口最终回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 4 个测试类、22 个测试通过，覆盖地图配置/菜单策略、检索策略、详情接口策略和地图服务行为 |
| 2026-06-21 | 后端 | GIS 地图收藏目标测试 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapFavoritePolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | `GisMapServiceImplTest` 18 个测试通过，`GisMapFavoritePolicyTest` 5 个测试通过，覆盖收藏接口策略、新增收藏、重复收藏、列表定位摘要、脏收藏降级和用户级删除 |
| 2026-06-21 | 后端 | GIS 地图收藏最终回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 5 个测试类、32 个测试通过；`ruoyi-gis` Surefire 已显式加载 Mockito javaagent，避免 JDK25 下 inline mock maker 自附加失败 |
| 2026-06-21 | 后端 | GIS 地图关联设施最终回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 6 个测试类、39 个测试通过，覆盖地图服务、关联设施接口策略、收藏、详情、地图菜单策略和检索策略 |
| 2026-06-21 | 后端 | GIS 地图周边设施最终回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 7 个测试类、49 个测试通过，覆盖地图服务、周边设施接口策略、关联设施、收藏、详情、地图菜单策略和检索策略 |
| 2026-06-22 | 后端 | GIS 移动标注点后端基础最终回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 9 个测试类、64 个测试通过，覆盖标注点接口契约、基础服务、地图图层数据、检索、详情和既有地图接口回归 |
| 2026-06-22 | 后端 | GIS 标注处理记录最终回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerProcessRecordPolicyTest,GisMarkerProcessRecordServiceImplTest,GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 11 个测试类、75 个测试通过，覆盖标注处理记录契约、服务写入、状态联动、标注基础能力和既有地图接口回归 |
| 2026-06-22 | 后端 | GIS 标注图片最终回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerAttachmentPolicyTest,GisMarkerAttachmentServiceImplTest,GisMarkerProcessRecordPolicyTest,GisMarkerProcessRecordServiceImplTest,GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 13 个测试类、87 个测试通过，覆盖标注图片契约、上传列表、鉴权下载删除、标注处理记录、标注基础能力和既有地图接口回归 |
| 2026-06-22 | 后端 | GIS 标注可见范围最终回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerAttachmentPolicyTest,GisMarkerAttachmentServiceImplTest,GisMarkerProcessRecordPolicyTest,GisMarkerProcessRecordServiceImplTest,GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 13 个测试类、88 个测试通过，覆盖标注可见范围、标注图片、标注处理记录、标注基础能力和既有地图接口回归 |
| 2026-06-22 | 后端 | GIS 地图高级筛选最终回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapSearchPolicyTest,GisMapFeatureDetailPolicyTest,GisMapFavoritePolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMarkerServiceImplTest,GisMarkerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 8 个测试类、69 个测试通过，覆盖地图高级筛选、搜索和图层数据、详情、收藏、关联、周边、标注基础能力和策略回归 |
| 2026-06-22 | 前端 | GIS 标注点后台 CRUD 回归 | `NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts` | ✅ 通过 | 5 个测试文件、24 个测试通过，覆盖标注点 API、页面 schema、权限码、弹窗生命周期、GIS 字典和关联选择器 schema |
| 2026-06-22 | 后端 | GIS 标注点后台 CRUD 后端目标回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerPolicyTest,GisMarkerServiceImplTest,GisMarkerProcessRecordPolicyTest,GisMarkerAttachmentPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 4 个测试类、22 个测试通过，复核标注点基础接口、处理记录和图片入口策略 |
| 2026-06-22 | 代码规范 | GIS 标注点后台 CRUD diff 空白检查 | `git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check`、`git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check` | ✅ 通过 | 前端仓库和后端文档仓库均无输出 |
| 2026-06-22 | 前端 | GIS 标注点详情子资源回归 | `NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts` | ✅ 通过 | 5 个测试文件、26 个测试通过，覆盖标注点 API、详情页签、处理记录面板、图片附件面板、GIS 字典和关联选择器 schema |
| 2026-06-22 | 后端 | GIS 标注点详情子资源后端目标回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMarkerProcessRecordPolicyTest,GisMarkerProcessRecordServiceImplTest,GisMarkerAttachmentPolicyTest,GisMarkerAttachmentServiceImplTest,GisMarkerPolicyTest,GisMarkerServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 6 个测试类、36 个测试通过，复核处理记录、图片附件和标注基础能力 |
| 2026-06-22 | 代码规范 | GIS 标注点详情子资源 diff 空白检查 | `git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check`、`git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check` | ✅ 通过 | 前端仓库和后端文档仓库均无输出 |
| 2026-06-22 | 前端 | GIS 标注详情地图辅助面板回归 | `NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/marker/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/modal-destroy-on-close.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts` | ✅ 通过 | 5 个测试文件、27 个测试通过，覆盖标注点 API、详情页签、关联设施面板、周边设施面板、GIS 字典和关联选择器 schema |
| 2026-06-22 | 后端 | GIS 标注详情地图辅助面板后端目标回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMarkerPolicyTest,GisMarkerServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 5 个测试类、57 个测试通过，复核地图服务、关联设施、周边设施和标注基础能力 |
| 2026-06-22 | 代码规范 | GIS 标注详情地图辅助面板 diff 空白检查 | `git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check`、`git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check` | ✅ 通过 | 前端仓库和后端文档仓库均无输出 |
| 2026-06-22 | 前端 | GIS 核心业务详情地图辅助面板回归 | `NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__ apps/web-antd/src/views/gisControl/marker/__tests__` | ✅ 通过 | 14 个测试文件、111 个测试通过，覆盖共享地图辅助 API、共享面板、8 类业务详情页签、标注后台页面和既有 GIS 共享回归 |
| 2026-06-22 | 后端 | GIS 核心业务详情地图辅助面板后端目标回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 5 个测试类、50 个测试通过，复核地图服务、关联设施、周边设施、要素详情和地图策略 |
| 2026-06-22 | 代码规范 | GIS 核心业务详情地图辅助面板 diff 空白检查 | `git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check`、`git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check` | ✅ 通过 | 前端仓库和后端文档仓库均无输出 |
| 2026-06-23 | 后端 | GIS 轻量拓扑关系最终回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisTopologyEdgePolicyTest,GisTopologyEdgeServiceImplTest,GisTopologyServiceImplTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 5 个测试类、24 个测试通过，覆盖拓扑边接口策略、拓扑边服务、只读拓扑查询和既有关联/周边设施策略回归 |
| 2026-06-23 | 前端 | GIS 轻量拓扑关系页面回归 | `NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/topology-edge/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__/options.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts` | ✅ 通过 | 4 个测试文件、12 个测试通过，覆盖拓扑 API、页面 schema、GIS 字典和关联选择器 schema |
| 2026-06-23 | 代码规范 | GIS 轻量拓扑关系 diff 空白检查 | `git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis diff --check`、`git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check` | ✅ 通过 | 前端仓库和后端文档仓库均无输出 |
| 2026-06-23 | 前后端 | GIS 所属园区字段收口 | 后端目标测试、前端 GIS 回归、过滤 typecheck、旧字段静态搜索、前后端 `git diff --check` | ✅ 通过 | 后端 17 个目标测试类、111 个测试通过；前端 17 个测试文件、118 个测试通过；`src/views/gisControl`、`src/api/gis`、`src/api/system/user` 过滤 typecheck 无输出；旧字段静态搜索无输出 |
| 2026-07-13 | 后端/SQL | GIS 通用附件重构最终回归 | JDK 25 目标测试、主代码编译、旧类型与权限静态扫描、SQL 契约检查、`git diff --check` | ✅ 通过 | 5 个测试类、29 个测试通过；`gis_attachment`、四项附件权限、附件业务类型字典和存量升级 SQL 已落地，静态扫描无旧 Java 类型和旧权限残留 |
| 2026-07-14 | 前端 | 管网节点名称嵌套打开模拟详情回归 | `pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`、聚焦 ESLint、前后端 `git diff --check` / [GIS-CHANGE-0062](../GIS-DESIGN-CHANGES.md)、[GIS-CHANGE-0063](../GIS-DESIGN-CHANGES.md) | ✅ 通过 | 修复 antdv-next Table 误用 `customRender` 导致节点名称退回纯文本；节点详情改由独立 `NestedMapPopupDetailDrawer` 打开，父管网详情不被覆盖；移除会导致实际遮挡的固定 `zIndex: 1100`，由 Drawer 自主管理层级；4 个聚焦测试通过，修改文件无新增类型错误，全量 typecheck 仍受既有 TS5101 和非 GIS 基线阻塞 |
| 2026-07-14 | 前后端 | 地图弹窗详情按业务编码查询回归 | JDK 25 后端目标测试、前端模拟弹窗聚焦测试、目录级 ESLint、相关路径类型错误过滤和前后端 `git diff --check` / [GIS-CHANGE-0064](../GIS-DESIGN-CHANGES.md) | ✅ 通过 | 后端 `GisMapFeatureCodeResolverTest,GisMapServiceImplTest,GisMapFeatureDetailPolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMapFavoritePolicyTest,GisMarkerServiceImplTest` 7 个测试类、69 个测试通过；前端 3 个测试文件、11 个测试通过；相关路径零新增类型错误，全量 typecheck 仍受既有基线阻塞 |
| 2026-07-14 | 前后端 | 业务表实时推导上下游拓扑回归 | JDK 25 后端目标测试、前端拓扑面板和详情弹窗聚焦测试、聚焦 ESLint、相关路径类型错误过滤和前后端 `git diff --check` / [GIS-CHANGE-0065](../GIS-DESIGN-CHANGES.md) | ✅ 通过 | 后端 `GisTopologyServiceImplTest,GisTopologyEdgePolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisPipelineNodeServiceImplTest,GisPipelineServiceImplTest,GisOutfallServiceImplTest,GisRiverServiceImplTest,GisMapServiceImplTest` 9 个测试类、90 个测试通过；前端 3 个测试文件、9 个测试通过；相关路径零新增类型错误，全量 typecheck 仍受既有基线阻塞 |
| 2026-07-15 | 后端 | 管网周边设施双端点查询回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFeatureDetailPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 4 个测试类、54 个测试通过，覆盖管网起终点节点作为周边查询锚点、既有周边设施、关联设施和要素详情回归 |
| 2026-07-16 | 前后端 | 管网运维记录删除与现场图片反写回归 | 后端 JDK 25 聚焦测试、前端模拟弹窗聚焦测试、前后端 `git diff --check` / [GIS-CHANGE-0072](../GIS-DESIGN-CHANGES.md) | ✅ 通过 | 后端 3 个测试类、17 个测试通过，覆盖删除接口权限、逻辑删除、OSS ext 合并和新增后图片 `refId` 反写；前端 2 个测试文件、11 个测试通过，覆盖上传不传 `refId` 和抽屉根节点契约 |
| 2026-07-16 | 前后端 | OSS ext 枚举化回归 | 后端 JDK 25 聚焦测试、前端模拟弹窗聚焦测试、前后端 `git diff --check` / [GIS-CHANGE-0073](../GIS-DESIGN-CHANGES.md) | ✅ 通过 | 后端 4 个测试类、30 个测试通过，覆盖 OSS ext `bizType/source` 使用 `common-core` 公共枚举、通用附件上传和运维图片反写；前端 1 个测试文件、9 个测试通过，覆盖运维图片上传使用 TS enum |
| 2026-07-16 | 前端 | 排水户地图弹窗详情调整回归 | `pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/enterprise-detail-drawer.test.ts`、`pnpm exec vitest run --dom src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts` / [GIS-CHANGE-0075](../GIS-DESIGN-CHANGES.md) | ✅ 通过 | 排水户弹窗字段、排口/应急池详情跳转、监测汇总、预警筛选、企业操作按钮和新增关联设施预填测试 8 个通过；运维记录图片 80x80 尺寸断言测试 10 个通过 |
| 2026-07-16 | 后端 | 排水户地图弹窗后端摘要补强回归 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`、`mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`、`git diff --check` / [GIS-CHANGE-0076](../GIS-DESIGN-CHANGES.md) | ✅ 通过 | `GisMapServiceImplTest` 45 个测试通过，覆盖企业详情数量摘要、企业关联排口/应急池摘要、实时流量和在线状态推导；`ruoyi-gis` 主代码编译通过；diff 空白检查无输出 |
| 2026-07-17 | 前后端 | 排口地图弹窗详情增强回归 | 后端 JDK25 聚焦测试、前端地图弹窗模拟聚焦测试、前端路径过滤类型诊断、前后端 `git diff --check` / [GIS-CHANGE-0077](../GIS-DESIGN-CHANGES.md) | ✅ 通过 | 后端 3 个测试类、56 个测试通过；前端 4 个测试文件、28 个测试通过；排口详情接入真实聚合、监测、预警、附件和业务操作接口；全量前端 typecheck 仍受既有非 GIS 基线阻塞 |

## 新前端迁移补充记录

| 日期 | 范围 | 设计/计划 | 迁移内容 | 验证记录 | 状态 |
| --- | --- | --- | --- | --- | --- |
| 2026-06-25 | 二期后台运营页面 | [设计](../specs/2026-06-25-gis-web-new-migration-design.md) / [计划](../plans/2026-06-25-gis-web-new-migration.md) / [GIS-CHANGE-0052](../GIS-DESIGN-CHANGES.md) | 已将标注点后台 CRUD、标注详情子资源、地图辅助只读面板和轻量拓扑维护等后台页面随 `gisControl` 迁移到 `nand-gis-web-new`；列表、搜索和弹窗已按新前端 `system` 原生模式重转，删除旧 adapter 兼容层；GIS 首页/一张图地图展示仍按既定口径不迁移 | 新前端 GIS 单测 22 个文件、165 个测试通过；GIS 路径过滤 `vue-tsc` 无输出；静态检查确认无 `views/gisControl/home`、`components/map`、`@/adapter`、`@vben/`、`#/` 残留；全量 `vue-tsc` 仍失败在非 GIS 基线 | ✅ 已完成 |

## 后续维护模板

### 新增任务台账模板

```md
| 阶段 | 任务 | 任务说明 | 设计/计划 | 实现提交 | 验证记录 | 状态 |
```

### 新增二期执行决策模板

```md
| YYYY-MM-DD | 决策内容 | 决策原因 | 影响范围 | 后续触发条件 |
```

### 新增待确认事项模板

```md
| 编号 | 事项 | 影响 | 负责人 | 当前处理建议 | 状态 |
```
