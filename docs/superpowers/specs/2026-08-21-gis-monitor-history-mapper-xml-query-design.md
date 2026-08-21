# GIS 历史监测数据 Mapper XML 查询重构设计

## 1. 背景与目标

当前 `GisTdengineMonitorDataHistoryStore` 已将历史监测数据写入和超级表初始化委托给通用 Taos Service，但历史读取仍直接依赖 `JdbcTemplate`，在 Java 代码中拼接分页、计数、聚合、看板和目标查询 SQL。用户确认将 Store 中全部历史读取 SQL 迁移到 MyBatis Mapper 与 XML，统一查询维护方式。

本次目标：

- 将 TDengine 历史读取 SQL 全部下沉到 `GisMonitorDataHistoryTaosMapper.xml`。
- 扩展现有 `GisMonitorDataHistoryTaosMapper` 查询方法，不新增重复查询 Mapper。
- `GisTdengineMonitorDataHistoryStore` 只保留业务边界、空参数短路、当天时间范围计算、初始化和 Mapper 调用。
- 删除 Store 的 `JdbcTemplate` 依赖、结果集映射和 SQL 字符串拼装。
- 保持现有接口、排序、分页、时间边界、聚合口径和空结果行为不变。

本次不修改 TDengine 表结构、写入链路、公共 `ruoyi-common-tdengine` 模块、Controller 接口或前端代码。

## 2. 已确认范围

以下读取能力全部迁移：

1. 后台历史分页和总数查询。
2. 设备分钟历史分页和总数查询。
3. latest 小时/日均最近时间桶明细查询。
4. 设备小时值、日均值聚合查询。
5. 看板指标数值合计。
6. 当日超标数据计数。
7. 企业排水量排行。
8. 按业务目标查询历史数据。

写入和初始化继续复用 `GisMonitorDataHistoryTaosService`，不改现有职责。

## 3. 方案选择

采用“扩展现有 Taos Mapper + 新增 XML”的方案：

- Java Mapper：`GisMonitorDataHistoryTaosMapper`
- XML：`ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryTaosMapper.xml`
- 调用门面：`GisTdengineMonitorDataHistoryStore`

不新增独立只读 Mapper，避免同一超级表形成两套 Mapper 边界；查询也不经 `GisMonitorDataHistoryTaosService` 转发，因为 Store 已是业务查询门面，再增加一层 Service 只会产生无业务价值的委托。

## 4. Mapper 与 XML 设计

### 4.1 Mapper 方法

Mapper 方法按现有 Store 能力一一对应，使用明确参数名和 `@Param`：

- `selectHistory`
- `countHistory`
- `selectDeviceHistory`
- `countDeviceHistory`
- `selectBucket`
- `selectDeviceAverage`
- `sumMetricValue`
- `countExceeded`
- `selectDrainageRank`
- `selectTargetHistory`

分页参数保持 `offset/limit` 语义。没有分页上限的后台列表查询允许 `limit` 为空，由 XML 决定是否追加分页子句。

### 4.2 XML 公共结构

XML 定义以下公共片段：

- 历史 VO 的 `resultMap`。
- 历史记录公共列清单。
- 后台历史查询公共过滤条件。
- 看板公共过滤条件。

所有查询固定访问 `gis.gis_monitor_history`。数据库和超级表名称不作为运行参数传入，不使用动态表名。

### 4.3 动态条件与安全

- 普通条件统一使用 `<if>` 和 `#{}` 参数绑定。
- 字符串条件同时校验非空和非空白，Store 继续负责明显无效的设备编号提前返回。
- 小时和日均聚合的 TDengine interval 不能通过 `${type}` 拼接；XML 使用 `<choose>`，只生成固定 `interval(1h)` 或 `interval(1d)`。
- 排序字段、分组字段、列名和表名全部固定写在 XML 中，不接受调用方动态输入。
- 结束时间边界保持原行为：普通历史与聚合查询使用 `collect_time <= endTime`，时间桶查询使用 `collect_time < endTime`。

### 4.4 结果映射

历史明细和聚合结果统一映射为 `GisMonitorDataHistoryVo`：

- `metric_value_raw` 映射到 `metricValue`。
- 聚合查询将 `avg(metric_value_num)` 转为字符串形式的 `metricValue`。
- 可空主键和关联字段保持包装类型 `Long`，避免 JDBC 原始类型将空值转为 `0`。
- 企业排行继续映射为 `GisDashboardChartItemVo`，保持 `code/name/value/unit` 现有口径。

## 5. Store 职责调整

重构后的 `GisTdengineMonitorDataHistoryStore`：

- 注入 `GisMonitorDataHistoryTaosMapper` 和 `GisMonitorDataHistoryTaosService`。
- 写入继续调用 Taos Service。
- 查询全部委托 Mapper。
- 保留空设备编号、空指标编码等提前返回行为。
- 保留 `count` 空值转 `0` 的防御处理。
- 保留“今日开始到次日开始”的超标统计时间范围计算。
- 保留应用启动时只初始化一次超级表的逻辑。
- 保留 `childTable` 公共方法，用于子表名称契约测试和调用。

删除以下实现：

- `JdbcTemplate` 字段和构造参数。
- Java 中的查询 SQL 字符串及参数列表拼装。
- `ResultSet`、`RowMapper` 和 `nullableLong` 映射代码。
- 已无用途的数据库/超级表标识符拼接与校验辅助方法。

## 6. 行为兼容要求

- 历史分页仍按 `collect_time desc, history_id desc` 排序。
- 设备历史、时间桶和目标历史排序不变。
- 设备小时/日均仍按指标编码分区，分别使用 `1h/1d` 聚合。
- 后台历史过滤条件保持 `deptId`、`enterpriseId`、`targetType`、`targetId`、`metricCode`、`dataStatus`、`sourceType`、`beginTime/endTime`。
- 看板过滤条件保持部门、企业和时间范围。
- 排水排行仍限定 `FLOW`，按企业汇总并取前 10 条。
- 空设备编号查询继续返回空列表或 `0`，不访问 TDengine。
- TDengine 查询异常继续向上抛出，不回退 MySQL。

## 7. 测试策略

按 TDD 顺序实施：

1. 先调整 Store 测试，要求查询委托 Mapper、构造器不再接收 `JdbcTemplate`，并验证空参数短路和当天时间范围。
2. 运行测试确认因 Mapper 查询能力尚未实现而失败。
3. 增加 XML 契约测试，验证 XML 文件存在、namespace 正确、所有查询方法齐全、公共字段/条件存在、固定表名、`<choose>` interval 和无 `${}` 动态 SQL。
4. 实现 Mapper 接口、XML 和 Store 委托，使测试通过。
5. 运行历史查询、latest、看板、地图相关聚焦回归，确认调用行为没有变化。

重点测试类：

- `GisTdengineMonitorDataHistoryStoreTest`
- `GisTdengineSqlPolicyTest`
- `GisMonitorDataQueryServiceImplTest`
- `GisDashboardServiceImplTest`
- `GisMapServiceImplTest`

最终使用 JDK 25 执行聚焦测试、模块编译和 `git diff --check`。本次不连接真实 TDengine；真实 XML 查询兼容性仍需要部署环境复验。

## 8. 验收标准

- `GisTdengineMonitorDataHistoryStore` 不再导入或注入 `JdbcTemplate`。
- Store 中不再出现 `select`、`where`、`order by` 等历史查询 SQL 拼装。
- 全部读取能力由 `GisMonitorDataHistoryTaosMapper` 和 XML 承载。
- XML 不使用 `${}`，动态 interval 仅允许固定小时或日期分支。
- 现有查询服务、latest 聚合、看板和地图测试通过。
- `ruoyi-common-tdengine` 无源码修改。
- 设计变更、阶段台账和开发复盘文档同步更新。
