# GIS 历史监测数据 TDengine 通用模块收口实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让 GIS 历史监测数据完整复用 `ruoyi-common-tdengine` 的 Taos 实体、Mapper、Service 基类，删除 GIS 自有 TDengine 配置与读取开关，使线上历史查询固定走 TDengine。

**Architecture:** `GisMonitorDataHistoryTaos` 继承 `BaseTaosModel`，新增 GIS 专用 `BaseTaosMapper` 和 `BaseTaosServiceImpl` 子类。`GisTdengineMonitorDataHistoryStore` 保留查询、聚合、设备编码解析和结果映射，写入/建库/建超级表委托 Taos Service。历史查询服务、看板、地图和 latest 聚合不再判断 `readEnabled()` 或回退 MySQL。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、dynamic-datasource、TDengine REST JDBC、JUnit 5、Mockito、AssertJ、Maven。

## Global Constraints

- 严格不修改 `ruoyi-common-tdengine` 公共模块。
- GIS 生产代码和文档使用中文 JavaDoc，类注释包含 `@author Liu Hao`，字段和方法补齐 JavaDoc。
- TDengine 数据源固定使用 `spring.datasource.dynamic.datasource.tdengine`、`jdbc:TAOS-RS` 和 `RestfulDriver`。
- TDengine Service 和 Store 保持 `@DS("tdengine")` 与 `Propagation.NOT_SUPPORTED`，不假设 TDengine 与 MySQL 事务原子一致。
- 历史新数据只写 TDengine；TDengine 写入或查询失败不得静默回退 MySQL。
- 线上历史查询固定走 TDengine；MySQL history mapper 仅保留迁移、存量校验或离线用途。
- 保持 `GisMonitorDataHistoryTaosTable.childTable(deviceCode, metricCode)` 的哈希子表命名规则和外部接口的 `deviceId` 参数。
- GIS 层通过 `insertBatch(rows, 999)` 适配公共 Service 的严格大于批次判断，保证每条 SQL 最多 1000 行；不得修改公共模块。
- 每个任务先写失败测试，再写最小实现；每个任务结束运行对应聚焦测试并形成独立提交。
- 最终使用 JDK 25 执行聚焦测试、主代码编译和 `git diff --check`；真实 TDengine 部署、回填和比对仅记录为环境验收，不在本地伪造通过。

## 文件边界

**创建：**

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryTaosMapper.java`：GIS Taos 实体的 `BaseTaosMapper` 边界，不新增 XML。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryTaosService.java`：继承 `BaseTaosServiceImpl`，提供批量入口和初始化入口。

**修改：**

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/taos/GisMonitorDataHistoryTaos.java`：继承 `BaseTaosModel`，声明 tags，覆写 GIS 必需的建表和值序列化钩子。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStore.java`：删除手写写入/建表实现，委托 Taos Service；保留查询和聚合 SQL。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java`：删除读取开关和 MySQL fallback，固定 TDengine 路由。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisDashboardCacheService.java`：看板历史统计固定 TDengine，移除 history mapper 历史统计依赖。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`：地图历史固定 TDengine，移除 history mapper 历史 fallback。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java`：小时/日历史桶固定 TDengine，移除 MySQL fallback 分支。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`：改为注入收口后的 Store/Service 边界，保持设备编码校验和异常语义。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryMapper.java`：删除线上历史统计方法时同步清理未使用内容，保留仍有迁移/校验调用的方法。
- `ruoyi-admin/src/main/resources/application-dev.yml`：删除 `gis.tdengine.database/stable-name/read-enabled`，保留 dynamic datasource。
- `ruoyi-admin/src/main/resources/application-prod.yml`：删除 `gis.tdengine.database/stable-name/read-enabled`，保留 dynamic datasource。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java`：更新通用基类、配置删除和固定读取契约。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java`：改为测试委托 Service、查询 SQL 和错误边界。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`：删除 `readEnabled()` mock，覆盖固定 TDengine 路由和无效设备空结果。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDashboardServiceImplTest.java`：验证看板历史统计调用 TDengine，不调用 MySQL history mapper。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`：验证地图历史调用 TDengine，不调用 MySQL history mapper。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`：在现有 latest 查询测试中覆盖历史桶固定 TDengine。

**文档同步：**

- 实现完成后更新 `docs/superpowers/GIS-DESIGN-CHANGES.md` 中 `GIS-CHANGE-0142` 状态与验收记录。
- 实现完成后更新 `docs/superpowers/gis-phase3/README.md` 中“历史监测数据 TDengine 通用模块收口”状态。
- 实现过程中遇到的 TDengine 集成问题追加 `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`，并同步 `.codex/skills/gis/SKILL.md` 当前进度。

---

### Task 1: 建立通用模块接入与配置下线的失败契约

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`

**Interfaces:**
- Consumes: 当前 `GisMonitorDataHistoryTaos`、`GisTdengineMonitorDataHistoryStore`、查询服务行为。
- Produces: 明确要求 `GisMonitorDataHistoryTaos extends BaseTaosModel`、GIS Mapper/Service 存在、Store 不再暴露 `readEnabled()`，且配置类和读取开关不存在。

- [ ] **Step 1: 改写契约测试为目标行为**

  在 `GisTdengineSqlPolicyTest` 中删除 `GisTdengineProperties` import 和字段测试，新增以下断言：

  ```java
  assertThat(BaseTaosModel.class).isAssignableFrom(GisMonitorDataHistoryTaos.class);
  assertThat(BaseTaosMapper.class).isAssignableFrom(GisMonitorDataHistoryTaosMapper.class);
  assertThat(BaseTaosServiceImpl.class).isAssignableFrom(GisMonitorDataHistoryTaosService.class);
  assertThat(Arrays.stream(GisTdengineMonitorDataHistoryStore.class.getDeclaredMethods())
      .map(Method::getName)).doesNotContain("readEnabled", "writeChildTableBatch", "ensureStable");
  assertThat(Files.exists(repo.resolve("ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/config/GisTdengineProperties.java")))
      .isFalse();
  ```

  在 profile 文本断言中要求不包含 `read-enabled`、`stable-name`、`gis.tdengine.database`，仍包含 `jdbc:TAOS-RS://` 和 `RestfulDriver`。

- [ ] **Step 2: 先运行失败测试**

  Run:

  ```bash
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisTdengineSqlPolicyTest,GisTdengineMonitorDataHistoryStoreTest,GisMonitorDataQueryServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: FAIL，原因包括目标 Mapper/Service 尚不存在、旧 Store 仍有 `readEnabled()`、配置类仍存在。

- [ ] **Step 3: 更新 Store 单测构造边界**

  将测试构造从 `(JdbcTemplate, GisTdengineProperties)` 改为 `(JdbcTemplate, GisMonitorDataHistoryTaosService)`；写入测试改为 mock Service 的 `insertBatch(List<GisMonitorDataHistoryTaos>)`，初始化测试改为验证 Store 委托 Service 的初始化入口。

- [ ] **Step 4: 更新查询测试的失败场景**

  删除 `when(tdengineStore.readEnabled()).thenReturn(true)`；增加设备不存在/设备编码为空时历史分页、设备历史返回空结果且 `historyMapper` 不被调用的断言。

- [ ] **Step 5: 提交契约测试**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java
  git commit -m "test(gis): 收紧历史监测TD通用模块契约"
  ```

### Task 2: 将历史 Taos 实体和写入服务接入通用基类

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/taos/GisMonitorDataHistoryTaos.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryTaosMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryTaosService.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java`

**Interfaces:**
- Consumes: `BaseTaosModel`, `BaseTaosMapper`, `BaseTaosServiceImpl`。
- Produces: `GisMonitorDataHistoryTaosService.insertBatch(List<GisMonitorDataHistoryTaos>)`、`initialize()`；Store 可通过构造器注入该 Service。

- [ ] **Step 1: 写实体继承和 SQL 钩子测试**

  在 Store 测试中构造一条带 `collectTime`、数值/字符串值、空字段和含单引号备注的 Taos 实体，调用实体初始化钩子后断言：

  - `getCreateSql()` 包含 `ts timestamp`、`history_id bigint composite key`、全部历史列和 `tags (device_code varchar(64),metric_code varchar(64))`。
  - `getInsertValue`/`getInsertTag` 包含毫秒时间、`NULL` 空值和单引号转义，不出现 `'?` 或 `'null'`。
  - `@TableName` 为 `gis.gis_monitor_history`，运行时 `tableName` 仍由 `from` 写入哈希子表名。

- [ ] **Step 2: 实现实体基类接入**

  将类声明改为 `extends BaseTaosModel<GisMonitorDataHistoryTaos>`，把 `collectTime` 映射到基类 `ts`；`deviceCode`、`metricCode` 使用 `@Tags`，运行时 `tableName` 使用 `@TableField(exist = false)`。覆写 `getCreateSql()`、`getValues(BaseTaosModel<?>, boolean)` 和 `getTags(BaseTaosModel<?>, boolean)`，复用当前 Store 的时间格式、`NULL` 语义、字符串单引号转义和列顺序。保留 `from(GisMonitorDataHistory, String)` 和哈希子表命名。

- [ ] **Step 3: 创建 Mapper 边界**

  创建带 `@Mapper` 的接口：

  ```java
  public interface GisMonitorDataHistoryTaosMapper
      extends BaseTaosMapper<GisMonitorDataHistoryTaos> {
  }
  ```

- [ ] **Step 4: 创建 Taos Service**

  创建 `@Service`、`@DS("tdengine")`、`@Transactional(propagation = Propagation.NOT_SUPPORTED)` 的 `GisMonitorDataHistoryTaosService`，继承 `BaseTaosServiceImpl<GisMonitorDataHistoryTaosMapper, GisMonitorDataHistoryTaos>`。提供：

  ```java
  public int insertBatch(List<GisMonitorDataHistoryTaos> rows) {
      return super.insertBatch(rows, 999);
  }

  public void initialize() {
      GisMonitorDataHistoryTaos model = new GisMonitorDataHistoryTaos();
      model.setDatabaseName("gis");
      model.setStableName("gis_monitor_history");
      createSTable(model);
  }
  ```

  `initialize()` 只负责调用公共 `createSTable`，不在 GIS Service 中拼接 DDL；具体基类初始化所需的 `@TableName` 元数据和 GIS 实体钩子必须通过测试验证。

- [ ] **Step 5: 运行实体/Service 测试**

  ```bash
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisTdengineSqlPolicyTest,GisTdengineMonitorDataHistoryStoreTest -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: PASS；失败时只修正 GIS 实体/Service，不修改 `ruoyi-common-tdengine`。

- [ ] **Step 6: 提交通用基类接入**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/taos/GisMonitorDataHistoryTaos.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryTaosMapper.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryTaosService.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java
  git commit -m "feat(gis): 历史监测数据接入TD通用服务"
  ```

### Task 3: 收口 History Store 的写入和初始化职责

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStore.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java`

**Interfaces:**
- Consumes: `GisMonitorDataHistoryTaosService.insertBatch`、`initialize`。
- Produces: `GisMonitorDataHistoryStore` 查询方法不变；Store 保留 `insertBatch(List<GisMonitorDataHistoryTaos>)` 作为业务写入门面，但内部只委托 Service。

- [ ] **Step 1: 写委托失败测试**

  使用 Mockito 验证：

  ```java
  store.insertBatch(rows);
  verify(taosService).insertBatch(rows);
  verify(jdbcTemplate, never()).update(anyString());
  verify(jdbcTemplate, never()).execute(anyString());
  ```

  `store.run(null)` 只验证 `taosService.initialize()` 一次；重复调用不应重复初始化。

- [ ] **Step 2: 删除 Store 写入实现**

  删除 `writeChildTableBatch`、`sqlValue`（仅写入用途）、`ensureStable` 和 Store 内的写入分组/拆批逻辑；构造器改为接收 `JdbcTemplate` 与 `GisMonitorDataHistoryTaosService`。保留查询 SQL 的 `qualified`、标识符校验、RowMapper 和 `ApplicationRunner` 委托。

- [ ] **Step 3: 保持读查询 SQL 不变并补错误边界**

  继续使用固定 `gis.gis_monitor_history` 元数据；查询前校验数据库/超级表标识符。TDengine 查询异常直接向上抛出，不转换为空列表。

- [ ] **Step 4: 运行 Store 聚焦测试**

  ```bash
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisTdengineMonitorDataHistoryStoreTest,GisTdengineSqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
  ```

- [ ] **Step 5: 提交 Store 收口**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStore.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java
  git commit -m "refactor(gis): 收口历史TD存储写入职责"
  ```

### Task 4: 固定历史查询、看板、地图和 latest 走 TDengine

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisDashboardCacheService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDashboardServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImplTest.java` or the existing latest test file

**Interfaces:**
- Consumes: Store 查询接口和 MySQL 设备 Mapper 的 `deviceCode` 解析。
- Produces: 所有线上历史入口不再调用 `readEnabled()`，设备不存在/编码为空返回空结果，不调用 MySQL history mapper。

- [ ] **Step 1: 写固定 TDengine 路由测试**

  在历史查询测试中覆盖：

  - `queryPageList` 无设备条件直接调用 Store 的 `queryHistory/countHistory`。
  - 指定不存在设备时返回空页，`verifyNoInteractions(tdengineStore)` 或按实现验证不查询全表，且 `verifyNoInteractions(historyMapper)`。
  - `queryDeviceHistory` 设备编码有效时调用 Store；编码为空时返回空页/空列表，绝不调用 MySQL history mapper。
  - HOUR/DAY 聚合只调用 Store 的 `queryDeviceAverage`，不调用 `queryDeviceAverageList` 的 MySQL 实现。

  在看板和地图测试中验证 `sumMetricValue`、`countExceededToday`、`selectDrainageRank`、地图历史查询均调用 Store；在 latest 测试中验证时间桶读取调用 Store。

- [ ] **Step 2: 删除历史查询开关分支**

  `GisMonitorDataHistoryServiceImpl` 删除 `shouldReadTdengine` 和所有 `readEnabled()` 判断；固定调用 Store。设备 ID 解析为空时返回空结果，不能把空 `deviceCode` 传入无设备限制查询。删除该类对 `GisMonitorDataHistoryMapper` 的注入；`GisMonitorDataHistoryMapper` 本身保留迁移和存量校验方法。

- [ ] **Step 3: 收口看板/地图/latest**

  把 `tdengineStore != null && tdengineStore.readEnabled() ? ... : historyMapper...` 改为直接调用 Store，并将可选注入改为必需构造器依赖。删除不再使用的 history mapper import/字段；保留非历史业务 mapper。

- [ ] **Step 4: 运行查询聚焦测试**

  ```bash
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest,GisDashboardServiceImplTest,GisMapServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  `GisMonitorDataQueryServiceImplTest` 已包含 `queryDeviceLatest` 的 HOUR/DAY 历史桶测试，直接在该测试类中补充固定 TDengine 的断言。

- [ ] **Step 5: 提交固定查询路由**

  ```bash
  git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisDashboardCacheService.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java \
    ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDashboardServiceImplTest.java \
    ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java
  git commit -m "refactor(gis): 固定历史查询走TDengine"
  ```

### Task 5: 删除 GIS TDengine 配置类、配置段和遗留线上 fallback

**Files:**
- Delete: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/config/GisTdengineProperties.java`
- Modify: `ruoyi-admin/src/main/resources/application-dev.yml`
- Modify: `ruoyi-admin/src/main/resources/application-prod.yml`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java`
- Modify: all tests still importing `GisTdengineProperties` or stubbing `readEnabled()`

**Interfaces:**
- Consumes: 固定表名实体、dynamic datasource、Store 查询/写入门面。
- Produces: 全仓 GIS 生产/测试代码不再引用 `GisTdengineProperties`、`readEnabled()`、`read-enabled` 或线上 MySQL 历史 fallback。

- [ ] **Step 1: 写配置和遗留引用扫描测试**

  在 `GisTdengineSqlPolicyTest` 增加源码扫描断言，检查 GIS Java 源码和 profile：

  ```java
  assertThat(Files.readString(storePath)).doesNotContain("GisTdengineProperties", "readEnabled", "read-enabled");
  assertThat(Files.readString(devProfile)).doesNotContain("gis:\n  tdengine:", "read-enabled", "stable-name");
  ```

  同时保留 `tdengine` dynamic datasource 的 REST 驱动断言。

- [ ] **Step 2: 删除配置类和 profile 段**

  删除 `GisTdengineProperties.java`；从 dev/prod profile 删除顶层 `gis.tdengine` 的 database、stable-name、read-enabled 三项，不删除 `gis.mqtt`、`gis.hj212` 等其他配置。

- [ ] **Step 3: 清理 history mapper 线上方法**

  用 `rg` 确认 `sumMetricValue`、`countExceededToday`、`selectDrainageRank` 没有生产调用后，再从 MySQL history mapper 删除这些仅供 fallback 的 default 方法和对应 import；保留迁移/校验仍实际使用的方法。

- [ ] **Step 4: 清理写入服务注入边界**

  `GisMonitorDataWriteServiceImpl` 保留设备编号为空和 TDengine 写入失败的业务异常；仅在 Store 构造器变化时同步注入类型，不恢复 MySQL history 写入。

- [ ] **Step 5: 运行全仓引用扫描和聚焦测试**

  ```bash
  rg -n "GisTdengineProperties|readEnabled\(|read-enabled|writeToMysql|writeToTdengine|strictWrite" ruoyi-modules/ruoyi-gis ruoyi-admin/src/main/resources
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisTdengineSqlPolicyTest,GisMonitorDataWriteServiceImplTest,GisMonitorDataQueryServiceImplTest,GisDashboardServiceImplTest,GisMapServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: `rg` 无输出；聚焦测试全部通过。

- [ ] **Step 6: 提交配置和遗留清理**

  ```bash
  git add -u ruoyi-admin/src/main/resources/application-dev.yml ruoyi-admin/src/main/resources/application-prod.yml ruoyi-modules/ruoyi-gis
  git commit -m "refactor(gis): 移除历史TD读取配置"
  ```

### Task 6: 完整验证、文档收口和环境验收记录

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`（仅记录本轮实际遇到的问题）
- Modify: `.codex/skills/gis/SKILL.md`（同步当前进度与已知问题）

**Interfaces:**
- Consumes: Tasks 1-5 的实现和测试结果。
- Produces: 可复现的 JDK 25 验收记录，设计变更状态从“待实施”更新为“已处理”。

- [ ] **Step 1: 运行 GIS 聚焦回归**

  ```bash
  JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
  PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
    -Dtest=GisTdengineMonitorDataHistoryStoreTest,GisTdengineSqlPolicyTest,\
GisMonitorDataWriteServiceImplTest,GisMonitorDataQueryServiceImplTest,\
GisMonitorDeviceServiceImplTest,GisDashboardServiceImplTest,GisMapServiceImplTest,\
GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
  ```

  Expected: 所有指定测试通过；历史 Service 行为由 `GisMonitorDataQueryServiceImplTest` 覆盖，最终测试列表不新增独立历史 Service 测试类。

- [ ] **Step 2: 编译 GIS 及依赖模块**

  ```bash
  JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
  PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
  mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
  ```

- [ ] **Step 3: 做静态和差异检查**

  ```bash
  rg -n "GisTdengineProperties|readEnabled\(|read-enabled|writeToMysql|writeToTdengine|strictWrite" ruoyi-modules/ruoyi-gis ruoyi-admin/src/main/resources
  git diff --check
  git status --short
  ```

  Expected：第一条 `rg` 无输出，`git diff --check` 无输出，工作区只包含本次实现和文档变更。

- [ ] **Step 4: 更新设计变更和阶段台账**

  将 `GIS-CHANGE-0142` 的状态改为 `✅ 已处理`，补充实际提交号、测试数量、编译结果和“未连接真实 TDengine；部署、回填、比对待环境验收”；将三期 README 对应任务改为 `✅ 已完成` 并链接实施提交。

- [ ] **Step 5: 记录实际集成问题**

  只有在本轮确实遇到公共基类字段反射、批次数量、TDengine SQL 或 dynamic datasource 运行问题时，才按“现象 → 根因 → 解决方案 → 相关文件”追加 `GIS-INTEGRATION-PITFALLS.md`，并在 `SKILL.md` 当前进度/已知问题中同步；不得凭空新增问题记录。

- [ ] **Step 6: 提交最终验证和文档**

  ```bash
  git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md \
    .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
  git commit -m "docs(gis): 收口历史监测TD通用模块验收记录"
  ```

## Self-Review Checklist

- [x] 覆盖设计文档中的范围、通用基类接入、SQL 兼容钩子、配置删除、固定 TDengine 查询、错误边界和测试验收。
- [x] 明确公共 Service 批次严格大于问题的 GIS 层 `999` 适配，没有要求修改公共模块。
- [x] 明确 `GisMonitorDataHistoryTaosService.insertBatch(List<GisMonitorDataHistoryTaos>)` 和 `initialize()` 接口，Store 和测试使用同一签名。
- [x] 明确无效设备编码返回空结果，TDengine 查询异常抛出，不与“空查询”混淆。
- [x] 已扫描计划中的 `TBD`、`TODO`、`待定`、`适当处理`、条件性文件替换等占位表达，未保留未定义实现步骤。
- [x] 每个任务包含文件、接口、失败测试、实现、验证和提交步骤；任务之间按实体/Store/查询/配置/验收顺序依赖。
