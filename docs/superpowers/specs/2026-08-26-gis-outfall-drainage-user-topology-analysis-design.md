# 排口上游排水户拓扑分析设计

## 1. 需求概述

排口管理增加“上游排水户拓扑分析”能力。调用方传入排口 ID 或排口编号，系统取得排口节点编号，沿启用管网的“终点节点 → 起点节点”方向持续向上游追溯，收集全部可达节点编号；随后按这些节点编号筛选启用排口，提取所属对象类型为 `COMPANY`、`PUBLIC`、`RESIDENTIAL` 的所属对象 ID，批量查询排水户并返回精简的 `GisEnterpriseBriefVo` 排水户清单（仅含基础信息与空间定位字段）。同时返回拓扑路径涉及的管网线段（起终点经纬度、长度、材质、埋深），供前端在地图上渲染流向线。

本次只设计后端查询能力，不新增数据表、不维护独立拓扑边、不从坐标或管线几何进行推断。

## 2. 已确认业务口径

- `outfallId` 与 `outfallCode` 至少传入一个。
- 两者同时传入时优先使用 `outfallId`，不校验编号是否与 ID 一致。
- 只沿启用管网（`status=0`）向上游追溯。
- 只筛选启用排口（`status=0`）。
- 排水户所属对象类型包含 `COMPANY`、`PUBLIC`、`RESIDENTIAL` 三类。
- 返回精简 `GisEnterpriseBriefVo`（`enterpriseId`、`enterpriseCode`、`enterpriseName`、`enterpriseType`、`deptId`、`deptName`、`coordinateSystem`、`boundaryJson`、`latitude`、`longitude`），按 `enterpriseId` 去重。
- 起始排口的节点编号也属于分析节点集合，因此同节点的启用排口可以被筛选；若起始排口本身属于排水户，其所属排水户允许出现在结果中。
- 不限制固定递归深度，以没有新的上游节点为终止条件；使用已访问节点集合防止环路。
- 排口、管网或所属排水户存在脏关联时，不阻断整体分析；无法查到的所属排水户不进入返回清单。
- 流向线仅包含启用管网线段，线段按管网起点、终点节点编号批量取坐标；起点或终点节点缺失/坐标为空时跳过该线段，不阻断整体分析。

## 3. 接口设计

### 3.1 路径与权限

```http
GET /gis/outfall/topology/drainage-users
```

权限复用现有 `gis:topology:query`，不新增菜单按钮和 SQL 权限，保持拓扑查询的授权边界一致。

### 3.2 请求参数

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `outfallId` | `Long` | 否 | 排口主键；存在时优先使用 |
| `outfallCode` | `String` | 否 | 排口编号；仅在未传 ID 时使用 |

两项都为空时返回“排口 ID 或排口编号至少传入一个”。按 ID 查询不到记录时直接返回排口不存在，不回退按编号查询；未传 ID 且按编号查询不到记录时同样返回排口不存在。

### 3.3 响应对象

新增 `GisOutfallDrainageUserAnalysisVo`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `outfall` | `GisOutfallVo` | 实际作为分析起点的排口 |
| `nodeCodes` | `List<String>` | 按拓扑可达的全部节点编号，包含起始节点，按首次发现顺序返回 |
| `drainageUsers` | `List<GisEnterpriseBriefVo>` | 去重后的精简排水户对象清单（`enterpriseId`、`enterpriseCode`、`enterpriseName`、`enterpriseType`、`deptId`、`deptName`、`coordinateSystem`、`boundaryJson`、`latitude`、`longitude`） |
| `flowLines` | `List<GisPipelineFlowLineVo>` | 拓扑路径涉及的启用管网线段（`pipelineId`、`pipelineCode`、`totalLength`、`pipeMaterial`、`startBurialDepth`、`endBurialDepth`、`startLongitude`、`startLatitude`、`endLongitude`、`endLatitude`），用于地图渲染流向线 |
| `total` | `Long` | 排水户清单数量 |

空结果仍返回排口信息、节点编号和空数组，不返回 `null` 数组。

## 4. 数据流与算法

### 4.1 排口解析

Service 先按以下优先级解析起始排口：

1. `outfallId != null`：调用 `GisOutfallMapper.selectVoById`。
2. `outfallId == null && outfallCode` 非空：调用按排口编号查询 VO 的 Mapper 方法。
3. 两者均无：抛出参数异常。

排口存在但 `outfallNodeCode` 为空时，返回业务异常“排口未配置节点编号”，避免产生无依据的全量结果。

### 4.2 上游节点遍历

采用应用层广度优先遍历，使用 `LinkedHashSet<String>` 保持稳定顺序并去重：

```text
visited = {起始节点编号}
frontier = [起始节点编号]
while frontier 非空:
    pipelines = 查询 end_node_id IN frontier 的启用管网
    next = []
    for pipeline in pipelines:
        startNode = pipeline.start_node_id
        if startNode 非空且首次加入 visited:
            next.add(startNode)
    frontier = next
```

Mapper 采用按节点集合批量查询的方法，避免每个节点逐条查询；查询结果按管网编号、管网 ID 稳定排序。环路（例如 A 的上游最终再次回到 A）因 `visited` 已存在而停止扩展。

### 4.3 排口与排水户筛选

遍历结束后，调用排口 Mapper 一次性查询：

```text
outfall_node_code IN nodeCodes
AND status = ENABLED
AND target_type IN (COMPANY, PUBLIC, RESIDENTIAL)
```

从结果提取非空 `targetId`，使用 `LinkedHashSet<Long>` 去重后批量查询排水户并转换为精简 `GisEnterpriseBriefVo`。排口所属对象类型与排水户类型保持原有业务映射，不额外改写类型；返回对象的 `enterpriseType` 由排水户主表实际值决定。批量结果按排水户编号、排水户名称、排水户 ID 稳定排序。

### 4.4 流向线组装

BFS 遍历过程中收集全部启用管网（含环路闭合边），遍历结束后汇总所有管网的起点、终点节点编号，调用 `GisPipelineNodeMapper.selectVoMapByNodeCodes` 一次性批量取节点坐标；每条管网生成一个 `GisPipelineFlowLineVo`，包含管网 ID、编号、总长度、管材、起点/终点埋深和起点/终点经纬度。起点或终点节点缺失、经纬度任一为空时跳过该线段，其余线段正常返回。

## 5. 分层改造边界

### 5.1 Controller

在 `GisOutfallController` 增加查询方法，负责接收两个可选 query 参数、权限校验和返回 `R<GisOutfallDrainageUserAnalysisVo>`；不在 Controller 编排拓扑算法。

### 5.2 Service

在 `IGisOutfallService` 增加分析方法，在 `GisOutfallServiceImpl` 实现排口解析、节点遍历、排口筛选、排水户批量回填和流向线组装。现有 `IGisTopologyService` 和 `/gis/topology/{bizType}/{bizId}` 保持兼容，不改变其现有分组响应。

### 5.3 Mapper

- `GisPipelineMapper`：新增按终点节点编号集合查询启用管网的方法。
- `GisOutfallMapper`：新增按节点编号集合、启用状态和排水户类型查询排口的方法。
- `GisEnterpriseMapper`：新增按排水户 ID 集合批量查询 VO 的方法，避免循环单查，Service 侧转换为精简 VO。
- `GisPipelineNodeMapper`：复用现有 `selectVoMapByNodeCodes` 按节点编号批量查询节点坐标，不新增方法。

优先使用 `BaseMapperPlus` 和 Lambda Wrapper；不新增 XML，除非现有 Mapper 扩展无法清晰表达批量条件。

### 5.4 数据库与权限

不新增表和字段，不修改 `gis.sql` 字典；接口复用 `gis:topology:query`，不新增菜单权限 SQL。

## 6. 异常与边界处理

- 参数均为空：返回参数校验异常。
- ID 优先且 ID 不存在：返回排口不存在，不尝试编号。
- 仅编号且编号不存在：返回排口不存在。
- 起始排口无节点编号：返回“排口未配置节点编号”。
- 上游管网为空：节点集合仅包含起始节点，继续执行排口筛选。
- 管网起点为空：忽略该条管网的扩展。
- 管网存在环路：由访问集合去重并终止重复扩展。
- 关联排口的 `targetId` 为空或排水户已不存在：忽略该条关联，不返回空对象。
- 流向线起点或终点节点缺失/坐标为空：跳过该线段，其余线段正常返回。
- 数据权限：沿用三个 GIS 业务 Mapper 的现有数据权限边界，不绕过部门隔离。

## 7. 测试设计

新增服务测试和 Mapper/Controller 契约测试，至少覆盖：

1. 仅按 ID 查询成功，且同时传入编号时仍按 ID 返回。
2. 未传 ID 时按编号查询成功。
3. 两个参数均为空、ID 不存在、编号不存在、排口节点为空时返回明确异常。
4. 单链路多级上游节点全部追溯。
5. 分叉上游节点全部追溯。
6. 管网环路不会死循环，节点编号不重复。
7. 仅启用管网参与追溯，禁用管网不扩展节点。
8. 仅启用排口参与筛选，禁用排口不贡献排水户。
9. `COMPANY`、`PUBLIC`、`RESIDENTIAL` 三类均被纳入，其他类型被排除。
10. 多个排口关联同一排水户时只返回一个精简 `GisEnterpriseBriefVo`。
11. 脏关联排水户不存在时不阻断其他有效排水户返回。
12. 无上游时返回起始节点和空/仅起始节点关联结果。
13. 流向线包含遍历到的全部启用管网线段，长度、材质、起终点埋深和节点坐标正确。
14. 流向线起点或终点节点缺失/坐标为空时跳过该线段，不阻断其他线段。

验收命令使用 JDK25，并显式关闭 Maven 测试跳过：

```bash
./mvnw -pl ruoyi-modules/ruoyi-gis -am \
  -Dmaven.test.skip=false -DskipTests=false \
  -Dtest=GisOutfallDrainageUserTopologyServiceTest,GisOutfallTopologyControllerPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

同时执行 `git diff --check` 和 `ruoyi-gis` 主代码编译。

## 8. 非目标与后续扩展

- 本次不返回按排水户拆分的上游管网路径明细，仅返回节点编号、排水户清单和用于地图渲染的管网线段；后续如需展示“排水户来自哪个排口、哪条管网、距离起点多少层级”，应新增专用路径明细 VO，不向当前清单对象塞入临时字段。
- 本次不新增前端页面或弹窗；前端如需接入，可消费该专用接口。
- 本次不删除或改造现有 `gis_topology_edge` 维护模块。
