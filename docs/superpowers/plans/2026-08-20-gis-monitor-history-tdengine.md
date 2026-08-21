# GIS 历史监测数据 TDengine Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在不改变现有 `deviceId` 查询接口的前提下，将新 `gis_monitor_data_history` 写入切换为 TDengine，并增加读取切换、时序聚合和设备编码不可变校验。

**Architecture:** 参考 `uav-cloud` 的 dynamic-datasource、`@DS("tdengine")` 和 `insertOsd(cacheList)` 批量写入模式。业务历史对象先转换为携带 `tableName/deviceCode/metricCode` 的 Taos 实体，历史存储适配器使用应用统一的 `tdengine` 数据源，由 `insertBatch(entityList)` 按子表分组、每1000行生成 `INSERT ... USING ... TAGS ... VALUES`；新历史数据只写 TDengine，TDengine 连接不可用、设备编码为空或写入失败时直接报错；查询由统一 Query Service 按配置从 MySQL 或 TDengine 返回，`deviceId` 先经 MySQL 解析成 `deviceCode`。TDengine Store 始终注册，连接信息直接配置在 `spring.datasource.dynamic.datasource.tdengine`，由 `gis.tdengine.read-enabled` 控制历史读取源。

**Tech Stack:** JDK 25、Spring Boot 4、Spring JDBC `JdbcTemplate`、TDengine JDBC 3.2.8、MySQL、MyBatis-Plus、JUnit 5。

## Global Constraints

- GIS 表和脚本使用 `gis_` 前缀，并补充中文表/字段注释。
- 所有 GIS 设计变更同步写入 `docs/superpowers/GIS-DESIGN-CHANGES.md`，阶段状态同步写入 `docs/superpowers/gis-phase3/README.md`。
- 设备编码修改必须由后端拒绝，不能只依赖前端禁用输入框。
- TDengine Store 始终注册；dynamic datasource 使用 `lazy=true` 延迟连接池初始化，但应用启动建库/建超级表仍要求部署环境提供可用 TDengine。
- 历史重复上报必须保留，TDengine使用 `collect_time + history_id` 复合主键语义。
- 不修改现有 `deviceId` 对外查询接口。

## File Map

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/config/GisTdengineProperties.java`：数据库、超级表和历史读取路由配置；TDengine连接信息直接归 dynamic-datasource 的 `tdengine` 数据源管理。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/taos/GisMonitorDataHistoryTaos.java`：与 stable 字段对应的 Taos 实体，携带子表名称和标签身份。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisMonitorDataHistoryStore.java`：历史查询和聚合统一接口，不承载历史写入。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStore.java`：TDengine建表、写入、查询和聚合。
- Keep: 现有 MySQL Mapper/Service 查询实现作为默认和回退路径，不额外包装 MySQL Store。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`：将历史对象转换为 Taos 实体并直接调用 TDengine `insertBatch`，传递设备编码。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java`：按读取模式查询，保持 `deviceId` 接口。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java`：HOUR/DAY历史桶查询走统一存储接口。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisDashboardCacheService.java`：看板统计走统一存储接口。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`：排口历史统计走统一存储接口。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`：拒绝修改设备编码。
- Modify: `ruoyi-modules/ruoyi-gis/pom.xml`、`pom.xml`：增加 TDengine JDBC 依赖及版本管理。
- Modify: `ruoyi-admin/src/main/resources/application-dev.yml`、`application-prod.yml`：在 dynamic-datasource 的 `tdengine` 节点直接配置连接信息。
- Create: `script/sql/update/2026-08-20-gis-monitor-history-tdengine.sql`：部署说明和回填前置 SQL 约定，不在 MySQL 中创建 TDengine表。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java`：TDengine DDL/配置/复合键契约测试。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java`：TDengine SQL和映射行为测试。
- Modify/Create: `GisMonitorDataWriteServiceImplTest`、`GisMonitorDataHistoryServiceImplTest`、`GisMonitorDeviceServiceImplTest`：写入路由、读取切换和编码不可变测试。

## Task 1: Add TDengine dependency and configuration

**Files:** dependency POMs, `GisTdengineProperties`, application profiles.

- [x] Add `com.taosdata.jdbc:taos-jdbcdriver:3.2.8` to root dependency management and `ruoyi-gis`.
- [x] Bind database, stable name and read flag with safe defaults; URL、账号、密码和驱动直接配置在 `spring.datasource.dynamic.datasource.tdengine`。
- [x] Reuse dynamic-datasource's `tdengine` data source with `jdbc:TAOS-RS` and `RestfulDriver`; keep it lazy and do not create a GIS-specific Hikari/JdbcTemplate bean.
- [x] Register `GisTdengineMonitorDataHistoryStore` as the fixed history writer; `lazy=true` only delays connection-pool initialization。
- [x] Add SQL policy tests for stable schema, `COMPOSITE KEY`, device/metric tags, removal of `enabled` and direct dynamic-datasource connection configuration.
- [x] Run `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`.

## Task 2: Implement the history store boundary

**Files:** `GisMonitorDataHistoryStore`, existing MySQL Mapper/Service path, TDengine adapter and store tests.

- [x] Define methods for `write(history, deviceCode)`, device history page, device bucket query, target list query, sum, exceeded count, and drainage rank.
- [x] Retain existing MySQL Mapper/Service behavior as the default and rollback path.
- [x] Implement TDengine stable/child table initialization and deterministic hash table naming from `deviceCode + metricCode`.
- [x] Convert history objects into Taos entities carrying `tableName/deviceCode/metricCode`, then group `insertBatch(entityList)` by child table as `insertOsd(cacheList)` does.
- [x] Remove legacy `write/writeBatch` methods, `write-mode` configuration and MySQL history write dependency; retain MySQL history only for存量查询、迁移校验和回退读取。
- [x] Generate one native `INSERT ... USING ... TAGS ... VALUES` SQL per batch, escape string values, write null as `NULL`, and validate database/table identifiers before concatenation.
- [x] Map numeric strings to `metric_value_num`, preserve original value in `metric_value_raw`, and leave nonnumeric values non-aggregatable.
- [x] Implement `MINUTE` raw query and `HOUR/DAY` `INTERVAL` aggregation partitioned by metric code, with `history_id` as raw-query tie-breaker.
- [x] Add focused tests covering blank device code, startup database/stable DDL, grouped batch SQL, 1000-row boundary, deterministic table naming, aggregation SQL and invalid identifiers.

## Task 3: Route writes and reads

**Files:** write service, history service, latest service, dashboard cache, map service.

- [x] In the write service, resolve `deviceCode` from the already loaded device and write history only to TDengine; retain the old mode field only for configuration compatibility.
- [x] Keep raw/latest/warning behavior unchanged; history rows are written only to TDengine, and TDengine failure is not replaced by a MySQL history fallback.
- [x] In history service, resolve `deviceId` to device and route query to TDengine when `read-enabled=true` and `deviceCode` is available.
- [x] Replace latest HOUR/DAY history bucket access with the TDengine store when reading is enabled.
- [x] Route dashboard and map history-dependent queries to TDengine when reading is enabled, retaining the existing MySQL fallback.
- [x] Preserve existing relation enrichment by retaining `deviceId`, `enterpriseId`, target fields and response VO shape.
- [x] Run focused regression tests for default MySQL behavior, query services, dashboard and map integration; real TDengine query execution remains a deployment verification item.

## Task 4: Enforce device code immutability

**Files:** `GisMonitorDeviceServiceImpl` and focused test.

- [x] Load the existing device when an update request carries the device-code field.
- [x] If the update explicitly changes nonblank `deviceCode`, throw `ServiceException("设备编号创建后不允许修改")`.
- [x] Preserve the existing code when the update request omits it or submits a blank compatibility value, so unrelated device edits remain compatible.
- [x] Add focused tests for changed code, blank code preservation and existing update compatibility.

## Task 5: Migration SQL, operational notes and phase records

**Files:** TDengine deployment SQL/notes, global change log and phase README.

- [x] Add TDengine DDL and batch backfill examples to the update script without executing TDengine SQL through MySQL.
- [x] Document `TDENGINE -> read-enabled` rollout; disabling reads only affects存量查询，新历史写入仍要求TDengine。
- [x] Record the confirmed deviceCode/deviceId boundary and accepted nullable/reuse risks in `GIS-DESIGN-CHANGES.md`.
- [x] Add a phase3 ledger row with validation commands and current implementation status.
- [x] Run `git diff --check`, JDK 25 focused tests and reactor compile.

## Verification Commands

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
-Dtest=GisTdengineSqlPolicyTest,GisTdengineMonitorDataHistoryStoreTest,\
GisMonitorDataWriteServiceImplTest,GisMonitorDataQueryServiceImplTest,\
GisMonitorDeviceServiceImplTest,GisDashboardServiceImplTest,\
GisMapServiceImplTest,GisPhase3ControllerPolicyTest \
-Dsurefire.failIfNoSpecifiedTests=false test

JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile

git diff --check
```
