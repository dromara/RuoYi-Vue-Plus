# 排口拓扑分析结果固化实施计划

- 日期：2026-09-09
- 关联设计：`../specs/2026-09-09-gis-outfall-topology-result-cache-design.md`
- 关联变更：GIS-CHANGE-0190

## 执行清单

### 后端（nanda-gis）

- [x] Task 1：SQL 脚本
  - [x] `script/sql/gis.sql`：`gis_outfall_topology_result` 建表、按钮权限 `1762500000000000218`（`gis:topology:recompute`，挂排口管理 1762500000000000210）、`gis_topology_analyze_status` 字典
  - [x] `script/sql/update/2026-09-09-gis-outfall-topology-result.sql` 幂等增量脚本
- [x] Task 2：领域模型
  - [x] `GisTopologyAnalyzeStatusEnum`（ANALYZING/COMPLETED/FAILED）
  - [x] `GisOutfallTopologyResult` 实体 + `GisOutfallTopologyResultMapper`
  - [x] `GisOutfallDrainageUserAnalysisVo` 增加 `analyzeTime`
- [x] Task 3：固化服务
  - [x] `GisOutfallTopologyAnalysisService`：analyze（缓存/拦截/兜底回填）、triggerRecomputeAll、triggerRecomputeOne、recomputeAll、recomputeSingle、后台单线程 executor、Redis 标记键
  - [x] `GisOutfallServiceImpl.analyzeDrainageUsers` 改薄委托，BFS 与排口解析辅助方法迁入新服务
- [x] Task 4：接口
  - [x] `POST /gis/outfall/topology/recompute`（全量）
  - [x] `POST /gis/outfall/topology/recompute/{outfallId}`（单排口）
- [x] Task 5：后端测试
  - [x] `GisOutfallTopologyAnalysisServiceTest`（12 个用例）
  - [x] 既有 `GisOutfallDrainageUserTopologyServiceTest`/`GisOutfallServiceImplTest`/`GisOutfallByDrainageUserServiceTest` 上下文适配回归
  - [x] `GisOutfallTopologyControllerPolicyTest` 补契约（全量/单排口重算）
  - [x] `GisOutfallTopologyResultSqlPolicyTest` SQL 契约测试
  - [x] JDK25 `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false test`：聚焦 51 个通过；全量 857 个仅 7+1 既有基线失败（关系导出/管网导入/控制器 send/MqttComment/DeptParkField/ReplyRuleEvaluator）

### 前端（nanda-gis-web）

- [x] Task 6：前端改造
  - [x] `src/api/gis/outfall/index.ts` 新增 `outfallTopologyRecomputeAll`/`outfallTopologyRecomputeOne`
  - [x] 排口管理页：工具栏"重算拓扑分析"（全量确认框）+ 操作列"更多→重算拓扑"单排口入口
  - [x] 大屏 `topology.tsx` 补 `.catch` 兜底（分析中提示由全局错误消息展示）
  - [x] 聚焦 Vitest `outfall-schema.test.ts` 7 个通过；改动路径 ESLint 无新增诊断（4 个 error 均为既有基线）

### 收口

- [x] Task 7：验证与文档
  - [x] `git diff --check`（双仓库）通过
  - [x] `GIS-DESIGN-CHANGES.md` 记录 GIS-CHANGE-0190
  - [x] SKILL.md「当前进度」更新
  - [x] 本计划清单全部勾选

### 补充：结果列表与进度查看（2026-09-09 追加，GIS-CHANGE-0191）

- [x] 后端：`GET /gis/outfall/topology/result/list` 分页接口（排口左连结果表，未分析状态为空；outfallId/keyword/analyzeStatus 含 NONE 筛选；权限 `gis:topology:query`）
- [x] 后端测试：`GisOutfallTopologyAnalysisServiceTest` 补 4 个列表/筛选用例、控制器契约补 1 条，聚焦 50 个通过
- [x] 前端：`topology-result-drawer.vue` 结果抽屉（搜索/分页/状态字典/失败原因/行内重算）；排口页工具栏"拓扑分析结果"+ 行"更多→拓扑分析进度"单排口定位打开
- [x] 前端测试：`outfall-schema.test.ts` 补抽屉契约，8 个通过；改动路径 ESLint 无诊断（顺手修复 outfall api 既有 import 排序 error）
- [x] 收口：双仓库 `git diff --check` 通过；GIS-DESIGN-CHANGES 记录 0191；SKILL.md 进度更新
