# GIS 历史监测数据 TDengine 迁移设计方案

## 1. 背景

`gis_monitor_data_history` 是 GIS 三期监测数据中的持续增长表。数据由设备上报、手工录入、模拟数据或协议适配器追加写入，业务上不提供修改和删除历史记录的接口，主要查询场景是设备指标时间范围、小时/日聚合、看板统计和地图历史统计。

当前历史数据使用 MySQL 存储，服务层存在将时间范围内原始数据全部读取到 Java 后再聚合的逻辑。随着设备和采集频率增长，历史表扫描、排序和网络传输成本会持续上升。

本方案只迁移 `gis_monitor_data_history`，不迁移最新数据、设备原始上报、预警和设备主数据。

## 2. 已确认决策

1. TDengine 只承载历史监测数据，不承载设备权限、设备主数据或最新数据快照。
2. 现有外部接口继续使用 `deviceId`，不新增或替换为设备编码查询接口。
3. 服务层通过 MySQL 查询设备，将 `deviceId` 解析为 `deviceCode` 后查询 TDengine。
4. TDengine 的设备时序身份使用 `deviceCode + metricCode`。
5. 设备创建后禁止修改 `deviceCode`；设备编号暂不强制数据库非空，删除后的编码复用暂不在本次范围内处理。
6. TDengine Store 始终注册；连接信息由 `spring.datasource.dynamic.datasource.tdengine` 管理，新历史数据只写 TDengine，再通过 `gis.tdengine.read-enabled` 切换历史查询读取源。
7. 设备权限只在 MySQL 设备域校验，TDengine 不接入部门数据权限注解。

## 3. 总体架构

```text
设备上报/手工写入
        │
        ▼
GisMonitorDataWriteService
        ├── MySQL：raw、latest、设备状态、预警
        └── TDengine：历史时序表（新历史数据唯一写入目标）

历史查询接口(deviceId)
        │
        ├── MySQL 查询设备，得到 deviceCode
        └── TDengine 按 deviceCode + metricCode + 时间范围查询
```

TDengine 按 `uav-cloud` 的既有方案接入：在 Spring dynamic-datasource 中注册名为 `tdengine` 的数据源，使用 `jdbc:TAOS-RS` 和 `com.taosdata.jdbc.rs.RestfulDriver`；GIS 存储服务通过 `@DS("tdengine")` 切换到该数据源，并以 `NOT_SUPPORTED` 挂起 MySQL 事务。GIS 不再自行创建独立 Hikari 数据源，避免同一应用维护两套数据源生命周期和连接配置。TDengine JDBC 不提供与 MySQL 等价的事务语义，历史写入不能假设两套数据库可以原子回滚。

历史写入参考 `uav-cloud` 的 `osdDockTaosService.insertOsd(cacheList)`：业务历史对象先转换为 `GisMonitorDataHistoryTaos`，实体携带 `tableName`、`deviceCode` 和 `metricCode`；Store 的 `insertBatch(entityList)` 再按 `tableName` 分组，每个子表最多 1000 行，构造一条 `INSERT INTO ... USING ... TAGS ... VALUES (...), (...)` 原生批量 SQL。单条写入也转换为单元素实体列表并复用同一批量路径，后续协议缓存批量接入时不需要改变存储边界。

该实现只在 GIS 模块内复刻 `uav-cloud` 的 Taos 实体和批量服务边界，不引入其整套 `uav-common-tdengine`。字符串和时间字段在生成原生 SQL 时统一转义和格式化，空值写为 `NULL`，数据库、超级表和子表标识符在拼接前统一校验。

## 4. TDengine 数据模型

采用“一个设备指标对应一条时序子表”的窄表模型。指标是动态配置的，不能按固定列展开；同一上报报文中的多个指标分别写入各自子表。

```sql
CREATE STABLE gis_monitor_history (
    collect_time TIMESTAMP,
    history_id BIGINT COMPOSITE KEY,
    device_id BIGINT,
    metric_value_num DOUBLE,
    metric_value_raw VARCHAR(128),
    metric_name VARCHAR(128),
    metric_unit VARCHAR(32),
    data_status VARCHAR(32),
    source_type VARCHAR(32),
    raw_data_id BIGINT,
    target_type VARCHAR(32),
    target_id BIGINT,
    enterprise_id BIGINT,
    dept_id BIGINT,
    remark VARCHAR(500)
) TAGS (
    device_code VARCHAR(64),
    metric_code VARCHAR(64)
);
```

### 4.1 主键和重复数据

`collect_time` 是 TDengine 的时间主键，`history_id` 使用复合主键列。这样同一设备、同一指标、同一采集时间的不同历史事件可以同时保留，符合项目“历史数据不判断重复、重复上报事实必须保留”的既有口径。

TDengine 子表名称不直接拼接原始设备编码和指标编码，而使用 `deviceCode + metricCode` 的 SHA-256 前 24 位生成，例如 `gis_mh_<24位哈希>`，避免设备编码中的特殊字符、长度和大小写问题。真实的 `deviceCode`、`metricCode` 保存在 tags 中。

### 4.2 数值字段

MySQL 当前 `metric_value` 是字符串。TDengine 同时保存：

- `metric_value_raw`：原始字符串，保证响应和审计可回溯。
- `metric_value_num`：可解析时写入 `DOUBLE`，用于 `AVG`、`SUM` 等聚合；非数值指标写 `NULL`。

## 5. 读写策略

### 5.1 写入模式

历史数据只写 TDengine，不再写入 MySQL `gis_monitor_data_history`。不保留 MySQL/TDengine 双写或写入模式兼容层；TDengine Store 的写入边界只有 `insertBatch(List<GisMonitorDataHistoryTaos>)`，历史存储统一接口仅保留查询和聚合能力。TDengine 连接不可用、设备编码为空或 TDengine 写入失败时直接报错，避免历史数据静默落回 MySQL。

### 5.2 查询模式

通过 `gis.tdengine.read-enabled` 控制历史查询源：

- `false`：从 MySQL 查询，兼容默认环境。
- `true`：从 TDengine 查询，按 `deviceId` 先解析 `deviceCode`。

TDengine 查询失败时不静默回退，记录明确错误并返回服务异常，避免用户误以为历史数据为空。切换前应先完成全量回填和抽样比对。

### 5.3 受影响的查询

以下查询统一通过历史数据查询服务路由，避免一部分读 TDengine、另一部分仍扫描 MySQL：

- 历史分页列表和设备历史趋势。
- 最新接口的小时/日聚合桶查询。
- 看板的流量汇总、今日超标次数和企业排行。
- 地图排口历史统计。

MINUTE 查询按时间范围返回原始历史记录；HOUR/DAY 使用 TDengine `INTERVAL` 和 `AVG(metric_value_num)` 在数据库侧聚合，不再把整段历史加载到 Java。

## 6. 设备编码约束

设备主表当前 `device_code` 有唯一索引，但修改接口允许更新。新增后端校验：修改设备时读取数据库旧记录，若新旧编码不一致则抛出业务异常。前端是否禁用输入框不作为安全边界。

本次不修改 `device_code` 的数据库非空约束，也不处理删除后编码复用。设备编码为空的历史记录无法路由到 TDengine，写入时直接报错，不能伪造编码或回退写入 MySQL。

## 7. 配置和部署

应用配置分为 dynamic-datasource 连接信息和 GIS 历史表路由信息：

```yaml
spring:
  datasource:
    dynamic:
      datasource:
        tdengine:
          lazy: true
          driverClassName: com.taosdata.jdbc.rs.RestfulDriver
          url: jdbc:TAOS-RS://127.0.0.1:6041/gis
          username: root
          password: taosdata
gis:
  tdengine:
    database: gis
    stable-name: gis_monitor_history
    read-enabled: false
```

TDengine Store 始终注册，连接使用 dynamic-datasource 的 `tdengine` 数据源；`lazy=true` 只延迟连接池建立，不再提供 GIS TDengine 业务开关。应用启动会创建 database/stable，因此部署环境必须提供可用 TDengine 服务。

## 8. 数据迁移和回退

1. 创建 TDengine 数据库、超级表和子表。
2. 从 MySQL 按 `history_id` 游标批量回填，使用设备表解析 `deviceCode`。
3. 对比 MySQL 和 TDengine 的总量、设备指标数量、时间范围、重复时间记录和聚合结果。
4. 打开 `read-enabled=true`，验证历史列表、趋势、看板和地图查询。
5. 出现异常时关闭 `read-enabled` 可暂时从 MySQL读取存量历史；新写入仍要求 TDengine 可用。
6. MySQL历史表仅作为存量回退和迁移校验来源，不再接收新历史数据。

## 9. 非目标和风险

- 本次不迁移 `gis_monitor_data_latest`、`gis_device_raw_data`、预警和设备主数据。
- 不新增设备编码查询接口，保持现有前端协议。
- TDengine 不参与 MySQL 事务；TDengine 写入失败直接阻断本次监测数据写入，避免 MySQL 与 TDengine 产生新的历史分叉。
- TDengine 不支持按 MySQL 逻辑删除语义修改单条历史记录；历史纠错需另行设计，不在本次范围。
- 如果后续复用已删除设备的 `deviceCode`，旧设备和新设备的 TDengine历史会按同一设备编码查询，属于本次明确接受的边界。

## 10. 验收标准

- `read-enabled=false` 时，历史查询继续从 MySQL 读取；新历史写入仍要求 TDengine 可用。
- 启用 TDengine 后，一次监测写入只产生 TDengine 历史记录，不再插入 MySQL 历史表。
- 相同设备、指标、采集时间的重复上报在 TDengine 中不丢失。
- 乱序旧数据写入不覆盖最新数据表，历史查询仍按采集时间返回。
- HOUR/DAY 查询由 TDengine 聚合，不再将完整时间范围历史数据加载到 Java。
- 修改设备编码被后端拒绝。
- `deviceId` 接口能稳定解析 `deviceCode` 并查询 TDengine。
