# 排口拓扑分析结果固化设计文档

- 日期：2026-09-09
- 作者：Liu Hao
- 关联变更：GIS-CHANGE-0190
- 关联历史设计：`2026-08-26-gis-outfall-drainage-user-topology-analysis-design.md`（0168/0169/0170 原始拓扑分析功能）

## 1. 背景与问题

排口上游排水户拓扑分析（`GET /gis/outfall/topology/drainage-users`）当前每次点击都从排口节点出发，沿启用管网按"终点节点→起点节点"BFS 逐层实时计算，每层一次数据库查询。管网与节点数据量大时，BFS 层数和节点规模都会放大查询次数与耗时，前端点击拓扑分析明显变慢。

## 2. 需求口径（已与用户确认）

1. **结果固化**：将拓扑分析结果固化到结果表，点击拓扑分析时直接查询固化结果，不再实时计算。
2. **兜底实时计算**：从未分析过的排口（无固化结果）被点击时，当场走实时计算并回填结果表，保证体验与现状一致、渐进固化。
3. **手动触发重算**：管网或节点发生变化后，由后台手动触发对排口重新分析，支持**全量重算**与**单排口重算**两种粒度，后台异步执行。
4. **分析中提示**：某排口正在重新分析期间，点击该排口拓扑分析一律提示"正在分析中"，不暴露上一次旧结果。
5. 分析失败记录失败原因，再次点击该排口时按无固化结果处理（兜底实时计算并覆盖回填）。

## 3. 总体方案

新增结果固化表 `gis_outfall_topology_result`，一行一个排口，分析结果以 JSON 整体存储（`GisOutfallDrainageUserAnalysisVo` 序列化）。新增 `GisOutfallTopologyAnalysisService` 统一承接"读缓存 → 分析中拦截 → 兜底实时计算回填 → 后台重算"全部逻辑；原 `GisOutfallServiceImpl.analyzeDrainageUsers` 改为薄委托。

### 3.1 数据模型

```sql
create table if not exists gis_outfall_topology_result (
    topology_id    bigint        not null comment '主键ID',
    outfall_id     bigint        not null comment '排口ID',
    outfall_code   varchar(64)   null comment '排口编号（冗余，便于排查）',
    analyze_status varchar(32)   not null comment '分析状态：ANALYZING分析中、COMPLETED已完成、FAILED失败',
    result_json    mediumtext    null comment '分析结果JSON（GisOutfallDrainageUserAnalysisVo序列化）',
    error_msg      varchar(1000) null comment '失败原因',
    analyze_time   datetime      null comment '分析完成时间',
    -- BaseEntity 标准审计字段：create_dept/create_by/create_time/update_by/update_time
    primary key (topology_id),
    unique key uk_gis_outfall_topology_result_outfall (outfall_id)
) comment = 'GIS排口拓扑分析结果固化表';
```

- 结果按排口整体读、整体写，无按节点/管网细粒度检索诉求，选择 JSON 整体存储而非明细表。
- 结果表无 `dept_id`，不接入部门数据权限（排口自身的可见性由点击链路的排口查询控制）。
- 无 `del_flag`：结果是可覆盖的缓存型数据，排口删除后可自然残留（下次同 ID 不会复用），不做逻辑删除。

### 3.2 状态机与枚举

`GisTopologyAnalyzeStatusEnum`：

| 编码 | 名称 |
|---|---|
| ANALYZING | 分析中 |
| COMPLETED | 已完成 |
| FAILED | 失败 |

状态流转：

- 触发重算 → `ANALYZING` → 计算成功 → `COMPLETED`（写 result_json、analyze_time、清空 error_msg）；
- 计算异常 → `FAILED`（写 error_msg）；
- 点击查询：`ANALYZING` → 提示"正在分析中"；`COMPLETED` → 返回固化结果；`FAILED` 或无记录 → 兜底实时计算并覆盖回填。

### 3.3 服务设计

`GisOutfallTopologyAnalysisService`（@Service 类，非接口+实现——与 `GisRelationResponseAssembler` 同风格，仅模块内部使用）：

- **analyze(outfallId, outfallCode)**：点击查询入口。
  1. 解析起点排口（ID 优先、编号兜底，逻辑自 `GisOutfallServiceImpl` 迁入）；
  2. 按排口 ID 查结果表；
  3. `ANALYZING` → 抛 `ServiceException("该排口拓扑分析正在重新计算中，请稍后再试")`；
  4. `COMPLETED` → 反序列化 JSON 返回（VO 增加 `analyzeTime` 一并返回）；反序列化异常时记录日志并按无结果处理；
  5. 无记录 / `FAILED` → 实时 BFS 计算（原逻辑迁入），upsert 结果行后返回。
- **triggerRecomputeAll()**：全量重算入口（controller 调用）。
  - Redis 标记键 `gis:outfall:topology:recompute:lock`（`setObjectIfAbsent`，TTL 2 小时兜底）防重复触发；已存在则抛"全量重算正在进行中"；
  - 提交后台单线程 executor 异步执行 `recomputeAll`，接口立即返回；
  - `recomputeAll`：先把遗留 `ANALYZING` 记录重置为 `FAILED`（防服务重启后永久卡"分析中"），再遍历全部启用排口（不带数据权限的 `selectList`，与设备健康刷新后台任务同模式）逐个重算，单个失败只记 `FAILED` 不中断整体，finally 释放 Redis 标记键。
- **triggerRecomputeOne(outfallId)**：单排口重算入口。
  - 校验排口存在；该排口结果行已是 `ANALYZING` → 抛"该排口正在分析中"；全量标记键存在 → 抛"全量重算正在进行中"；
  - 同样提交后台单线程 executor，天然与全量重算串行，避免行级写冲突。
- 后台 executor：服务内 `Executors.newSingleThreadExecutor`（命名线程），`@PreDestroy` 关闭。

### 3.4 接口设计

`GisOutfallController` 新增（权限码 `gis:topology:recompute`）：

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/gis/outfall/topology/recompute` | 全量重算，异步执行，立即返回 |
| POST | `/gis/outfall/topology/recompute/{outfallId}` | 单排口重算，异步执行，立即返回 |

- 原 `GET /gis/outfall/topology/drainage-users` 路径、入参、权限码（`gis:topology:query`）不变，仅行为改为读固化结果。
- `GisOutfallDrainageUserAnalysisVo` 新增 `analyzeTime`（分析完成时间），命中缓存时返回；兜底实时计算时为本次计算时间。

### 3.5 并发与一致性

- 全量并发防护：Redis 标记键 + TTL，JVM 崩溃后最长 2 小时自动可再触发；下次全量触发时重置遗留 `ANALYZING`。
- 全量与单排口重算共用单线程 executor，串行执行，无行级并发写。
- 兜底实时计算（点击触发）与后台重算理论上可并发写同一行：两者结果都基于当时的管网数据计算，后写覆盖先写，最终状态一致，不做额外行锁。
- 结果表不参与管网/排口业务事务：回填失败仅记录日志，不影响点击查询返回。

## 4. SQL 变更

1. `script/sql/gis.sql`：新增 `gis_outfall_topology_result` 建表语句、按钮权限（`menu_id 1762500000000000218`，挂排口管理菜单 `1762500000000000210` 下，权限码 `gis:topology:recompute`）、`gis_topology_analyze_status` 字典初始化。
2. `script/sql/update/2026-09-09-gis-outfall-topology-result.sql`：幂等增量脚本（`create table if not exists`、`insert ignore` / `where not exists`）。

## 5. 前端变更（nanda-gis-web）

1. `src/api/gis/outfall/index.ts`：新增全量/单排口重算 API。
2. 排口管理页（`src/views/gisControl/outfall/index.vue`）：工具栏"重算拓扑分析"按钮（全量，确认框提示后台异步执行、期间相关排口查询会提示分析中）；操作列"更多"菜单增加"重算拓扑"单排口入口。
3. 大屏拓扑表（`largeScreen/content/main/tables/topology.tsx`）：接口失败提示"正在分析中"口径（复用全局错误提示，必要时补充 catch）。

## 6. 不做的事（YAGNI）

- 不做管网/节点变更自动触发重算（用户明确要求手动触发）。
- 不做结果表按节点/管网的明细拆表与增量更新。
- 不做全量重算进度百分比接口（后续有需要再单独设计）。
- 不迁移、不清理排口删除后的残留结果行（无查询入口，不影响正确性）。

## 7. 测试策略

- 新增 `GisOutfallTopologyAnalysisServiceTest`：命中缓存返回/analyzeTime、分析中拦截、无记录兜底回填、FAILED 兜底覆盖、全量重算状态流转与遗留 ANALYZING 重置、单排口重算防重、Redis 标记防重复。
- 既有 `GisOutfallDrainageUserTopologyServiceTest`：BFS 行为不变，测试上下文补挂新依赖后回归。
- `GisOutfallTopologyControllerPolicyTest`：补新接口权限契约。
- SQL 契约测试：全量 gis.sql 与增量 SQL 均包含新表、权限、字典。
- 前端：排口页 schema/交互聚焦 Vitest；大屏 topology.tsx 若可测则补聚焦用例。

## 8. 补充：结果列表查询与进度查看（2026-09-09 追加，GIS-CHANGE-0191）

首轮交付后用户追加需求：**拓扑分析进度需要有查看入口**——全量分析列表 + 单排口进度查看。

- **接口**：`GET /gis/outfall/topology/result/list`（分页，权限复用 `gis:topology:query`）。以排口为主体左连固化结果，未分析排口 `analyzeStatus` 为空；查询条件：`outfallId`（单排口定位）、`keyword`（编号/名称模糊）、`analyzeStatus`（具体状态或 `NONE`=未分析）。返回 `outfallId/outfallCode/outfallName/analyzeStatus/analyzeTime/errorMsg`。
- **实现口径**：排口走 `selectVoPage`（保留部门数据权限），按当页排口 ID 批量查结果表合并；`NONE` 用结果表 outfall_id 集合 `notIn` 排口表，具体状态用 `in`，无匹配状态时用 `-1` 占位保证空页。
- **前端**：排口管理页工具栏"拓扑分析结果"按钮 → 结果抽屉（`topology-result-drawer.vue`：关键词/状态搜索含"未分析"、VXE 分页、状态字典 `gis_topology_analyze_status` Tag、失败原因列、行内"重算"复用单排口重算确认流程）；操作列"更多→拓扑分析进度"按单排口打开同一抽屉并预设过滤。
- **测试**：`GisOutfallTopologyAnalysisServiceTest` 补 4 个列表/筛选用例，`GisOutfallTopologyControllerPolicyTest` 补列表契约，前端 `outfall-schema.test.ts` 补抽屉契约。
- 不做：独立菜单页、自动轮询、导出。
