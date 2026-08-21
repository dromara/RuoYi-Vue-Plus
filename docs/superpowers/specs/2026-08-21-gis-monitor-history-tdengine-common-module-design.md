# GIS 历史监测数据接入 TDengine 通用模块设计

## 1. 目标与范围

本次只优化 GIS 历史监测数据 `gis_monitor_data_history` 的 TDengine 使用过程，复用刚提交的 `ruoyi-common-tdengine` 通用能力。严格不修改 `ruoyi-common-tdengine` 本身，不扩展其他 TDengine 业务模块。

本次改造覆盖：

- 历史数据 Taos 实体、Mapper、Service 的通用基类接入。
- 历史数据批量写入、数据库和超级表初始化职责收口到通用 Taos Service。
- `GisTdengineMonitorDataHistoryStore` 收口为 TDengine 查询适配器和通用 Taos Service 写入门面。
- 删除 `GisTdengineProperties` 和 `gis.tdengine.read-enabled`。
- 线上历史查询固定使用 TDengine，不再回退 MySQL 历史表。

本次不改通用模块、不迁移 latest/raw/预警/设备主数据，不新增设备编码查询接口，不改变已有外部接口的 `deviceId` 参数。

## 2. 已确认决策

1. `GisMonitorDataHistoryTaos` 继承 `BaseTaosModel<GisMonitorDataHistoryTaos>`。
2. 新增 GIS 专用 `BaseTaosMapper` 和 `BaseTaosServiceImpl` 子类，通用模块负责批量写入编排及基础 DDL 能力。
3. GIS Taos 实体覆写必要的 SQL 生成钩子，保持现有字段顺序、标签、空值、时间和字符串转义语义；不把通用模块的默认实现直接暴露给历史数据。
4. 数据库名和超级表名固定为 `gis.gis_monitor_history`，由 Taos 实体 `@TableName` 元数据定义，不再通过 GIS 配置对象传递。
5. 删除 `GisTdengineProperties` 及 `gis.tdengine.read-enabled`；TDengine 成为线上历史查询唯一来源。
6. `GisMonitorDataHistoryMapper` 仅保留存量迁移、校验或非线上用途，不再参与线上历史查询 fallback。
7. TDengine 连接仍由 `spring.datasource.dynamic.datasource.tdengine` 管理，GIS Store/Service 继续使用 `@DS("tdengine")` 和 `Propagation.NOT_SUPPORTED`。

## 3. 目标架构

```text
设备上报/手工写入
        │
        ▼
GisMonitorDataWriteService
        │
        ▼
GisTdengineMonitorDataHistoryStore
        │  转换边界与业务校验
        ▼
GisMonitorDataHistoryTaosService
        │  BaseTaosServiceImpl
        ▼
GisMonitorDataHistoryTaosMapper
        │  BaseTaosMapper
        ▼
TDengine（按 deviceCode + metricCode 分子表）

历史查询接口(deviceId)
        │
        ├── MySQL 设备表解析 deviceCode
        └── GisTdengineMonitorDataHistoryStore 查询 TDengine
```

职责划分：

- Taos 实体：描述超级表字段、标签、子表名和历史对象到 Taos 对象的转换。
- Taos Mapper/Service：复用通用模块的建库、建超级表、分组批量写入和批次拆分能力。
- History Store：负责写入委托、设备编码校验、查询 SQL、聚合 SQL、结果映射和 TDengine 标识符安全校验；不再手写历史数据写入 SQL。
- 历史查询 Service、看板、地图和 latest 聚合调用方：固定通过 History Store 获取 TDengine 历史数据，调用方不再判断读取开关。

## 4. 实体和 SQL 兼容策略

通用模块的反射实现只读取业务实体声明字段，且默认类型、空值和字符串处理不能完全覆盖 GIS 当前契约。因此 GIS Taos 实体必须在不修改公共模块的前提下覆写必要钩子：

- 将 `collectTime` 映射为基类 `ts`，生成现有 `collect_time` 列和值序列。
- 保留 `history_id` 复合主键及现有超级表列顺序。
- 将 `deviceCode`、`metricCode` 标记为 TDengine tags；`tableName` 等运行时字段不进入列定义。
- 空值生成 TDengine `NULL`，空字符串仍按现有历史数据语义处理。
- 字符串统一转义单引号；时间使用毫秒精度；数值指标写入 `metric_value_num`，原始值写入 `metric_value_raw`。
- 子表继续使用 `deviceCode + metricCode` 的 SHA-256 前 24 位哈希命名，避免生成新表集合。

初始化时由 Taos Service 调用通用 `createSTable`，实体生成的超级表定义必须与现有 `gis.gis_monitor_history` 结构完全一致。应用启动仍要求 `tdengine` dynamic datasource 可访问；连接失败直接暴露启动或业务异常。

## 5. 读写流程

### 5.1 写入

1. 统一监测写入服务校验设备并解析 `deviceCode`。
2. 将 MySQL 历史对象转换为 `GisMonitorDataHistoryTaos`。
3. History Store 调用 Taos Service 的 `insertBatch`。
4. 通用 Service 按子表分组并拆分批次。由于公共实现的 `count` 判断使用严格大于，GIS Service 覆写无参批量入口并调用继承的 `insertBatch(rows, 999)`，从而保持每条 SQL 最多 1000 行；该适配仅存在于 GIS 层，不修改公共模块。
5. TDengine 写入失败、设备编号为空或标识符不合法时直接抛出业务异常，不写回 MySQL 历史表。

### 5.2 查询

所有线上历史入口固定访问 TDengine：

- 历史分页和列表：无设备条件查超级表，有设备条件按 `deviceCode` 过滤。
- 设备分钟历史：按子表/标签和时间范围查询原始记录。
- 小时、日均：使用 TDengine 聚合，不把完整历史时间段加载到 Java。
- 看板流量汇总、今日超标次数、企业排行：统一调用 TDengine Store。
- 地图历史和 latest 的历史桶查询：统一调用 TDengine Store。

设备 ID 仍由 MySQL 设备表解析为 `deviceCode`，但解析失败时不回退 MySQL 历史表：为保持现有查询接口的空数据语义，历史分页、列表和设备历史返回空结果；无设备条件的查询仍可直接查询 TDengine 超级表。TDengine 本身查询失败则抛出明确服务异常。

## 6. 配置和模块收口

删除：

- `GisTdengineProperties` 类及其测试引用。
- `gis.tdengine.database`、`gis.tdengine.stable-name`、`gis.tdengine.read-enabled` 配置段。
- 所有 `readEnabled()` 判断和 MySQL 历史查询 fallback。
- History Store 中自行拼接写入 SQL、启动建表 SQL 的重复实现。

保留：

- `spring.datasource.dynamic.datasource.tdengine` 的 URL、账号、密码、驱动和 lazy 配置。
- MySQL 历史 Mapper 的迁移、存量校验或离线工具能力（若仍有调用）。
- 现有历史接口、设备权限校验、设备编码解析和 TDengine 查询结果补全逻辑。

## 7. 错误处理和一致性

- TDengine 不参与 MySQL 事务；类级 `@DS("tdengine")` 与 `NOT_SUPPORTED` 保持不变。
- TDengine 写入失败阻断本次监测数据写入，避免产生新的 MySQL/TDengine 分叉。
- TDengine 查询失败直接抛出明确服务异常，不转换为空结果，也不静默回退 MySQL。
- 设备编码为空、数据库/超级表/子表标识符不合法时，在拼接 SQL 前拒绝请求。
- 历史重复上报继续保留，不新增服务层去重和唯一约束。

## 8. 测试和验收

新增或调整测试覆盖：

- Taos 实体继承关系、`@TableName`、字段/标签和超级表 SQL 契约。
- GIS Mapper/Service 继承通用基类，`@DS` 和事务传播边界。
- 批量按子表分组、1000 行拆批、空值、时间、单引号转义和非法标识符拒绝。
- 写入服务只调用通用 Taos Service，不调用 MySQL history mapper。
- 历史分页、设备历史、小时/日聚合、看板和地图固定走 TDengine。
- 无效设备编码不回退 MySQL；删除配置类、读取开关和 fallback 方法。
- dynamic datasource 配置仍使用 TDengine REST 驱动。

验收命令使用 JDK 25：

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisTdengineMonitorDataHistoryStoreTest,GisTdengineSqlPolicyTest,\
GisMonitorDataWriteServiceImplTest,GisMonitorDataQueryServiceImplTest,\
GisMonitorDataHistoryServiceImplTest,GisDashboardServiceImplTest,GisMapServiceImplTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
git diff --check
```

真实 TDengine 连接、历史回填和 MySQL/TDengine 数据比对仍需在部署环境验收，不在本地单元测试中伪造通过。
