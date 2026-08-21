# GIS 历史监测数据 Mapper XML 查询重构实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task with verification checkpoints.

**Goal:** 将 TDengine 历史监测数据的全部读取 SQL 从 `GisTdengineMonitorDataHistoryStore` 迁移到 `GisMonitorDataHistoryTaosMapper` 与 XML，同时保持现有接口、过滤、排序、分页和聚合行为不变。

**Architecture:** 复用现有 `GisMonitorDataHistoryTaosMapper`，新增 `mapper/gis/GisMonitorDataHistoryTaosMapper.xml` 承载固定表名、公共列、动态条件和聚合 SQL。Store 只负责业务参数边界、空值短路、当天时间范围计算、初始化和 Mapper 委托；写入仍由 `GisMonitorDataHistoryTaosService` 负责。

**Tech Stack:** JDK 25、Spring Boot、MyBatis/MyBatis-Plus、TDengine REST datasource、JUnit 5、Mockito、AssertJ、Maven。

## Global Constraints

- GIS 代码只修改 `ruoyi-modules/ruoyi-gis`，不修改 `ruoyi-common-tdengine`。
- 所有生产类和测试辅助类保持 `@author Liu Hao` 与中文 JavaDoc 约定。
- 查询固定使用 `gis.gis_monitor_history`，不接收动态表名或动态列名。
- 普通参数必须使用 `#{}`；XML 禁止 `${}`；小时/日 interval 只能由固定 `<choose>` 分支生成。
- 结束时间边界保持现状：普通历史/聚合使用 `<=`，时间桶使用 `<`。
- 设备编码为空时 Store 继续直接返回空列表或 `0`，不访问 TDengine。
- 使用 JDK 25 执行测试和编译；完成前必须执行 `git diff --check`。

## 文件地图

- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java` — Store 构造、Mapper 委托、空参数短路和时间范围行为测试。
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java` — Mapper/XML 结构与 SQL 安全契约测试。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryTaosMapper.java` — 增加 10 个历史读取方法及 JavaDoc。
- Create: `ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryTaosMapper.xml` — 公共结果映射、字段片段、过滤片段、分页/统计/聚合查询。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStore.java` — 删除 `JdbcTemplate`/ResultSet/SQL 拼装，改为 Mapper 委托。
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md` — 将 GIS-CHANGE-0143 标为已处理并补验证结果。
- Modify: `docs/superpowers/gis-phase3/README.md` — 补实施提交与验收记录。
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md` — 追加“历史查询 SQL 统一 Mapper XML”复盘条目。
- Modify: `.codex/skills/gis/SKILL.md` — 更新当前进度和已知约束摘要。

### Task 1: 先建立 Mapper 委托和 XML 安全的失败测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java`

**Interfaces:**
- Consumes: 当前 Store 的查询方法签名和 `GisMonitorDataHistoryTaosMapper` 现有空接口。
- Produces: 后续实现必须满足的 Mapper 方法名、参数名、XML namespace、固定表名和无 `${}` 契约。

- [x] **Step 1: 将 Store 测试依赖改为 Mapper mock，并新增一个委托失败测试**

在 `GisTdengineMonitorDataHistoryStoreTest` 中把 `JdbcTemplate jdbcTemplate` 替换为 `GisMonitorDataHistoryTaosMapper mapper`，构造 Store 时传入 `mapper, taosService`。新增测试：

```java
@Test
void queryHistoryDelegatesToTaosMapper() {
    GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
    List<GisMonitorDataHistoryVo> expected = List.of(historyVo());
    when(mapper.selectHistory(bo, "DEV-001", 20, 10)).thenReturn(expected);
    when(mapper.countHistory(bo, "DEV-001")).thenReturn(1L);

    assertThat(store.queryHistory(bo, "DEV-001", 20, 10)).isSameAs(expected);
    assertThat(store.countHistory(bo, "DEV-001")).isEqualTo(1L);
    verify(mapper).selectHistory(bo, "DEV-001", 20, 10);
    verify(mapper).countHistory(bo, "DEV-001");
}
```

同时保留并改写初始化、写入测试，断言不再验证 `JdbcTemplate` 调用。

- [x] **Step 2: 增加 XML/Mapper 契约失败测试**

在 `GisTdengineSqlPolicyTest` 增加以下断言：

```java
Path xml = REPO_ROOT.resolve(
    "ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryTaosMapper.xml");
assertThat(Files.exists(xml)).isTrue();
String content = Files.readString(xml);
assertThat(content)
    .contains("namespace=\"org.dromara.gis.mapper.GisMonitorDataHistoryTaosMapper\"")
    .contains("gis.gis_monitor_history")
    .contains("selectHistory", "countHistory", "selectDeviceHistory", "countDeviceHistory")
    .contains("selectBucket", "selectDeviceAverage", "sumMetricValue", "countExceeded")
    .contains("selectDrainageRank", "selectTargetHistory")
    .contains("<choose>", "interval(1h)", "interval(1d)")
    .doesNotContain("${");
```

通过反射确认 Mapper 声明 10 个方法，方法名与 XML id 一一对应。

- [x] **Step 3: 运行 RED 测试**

Run:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisTdengineMonitorDataHistoryStoreTest,GisTdengineSqlPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL，原因应是 Store 构造器仍接收 `JdbcTemplate`、Mapper 方法尚未声明或 XML 尚未创建；若出现编译错误以外的无关失败，先修正测试本身再继续。

### Task 2: 扩展 Taos Mapper 接口并实现 XML 查询

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryTaosMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryTaosMapper.xml`

**Interfaces:**
- Consumes: Task 1 中锁定的 10 个方法名和现有 `GisMonitorDataHistoryBo`、`GisDashboardQueryBo`、VO 类型。
- Produces: Store 可直接调用的 Mapper 查询 API；MyBatis XML 在 `mapperLocations: classpath*:mapper/**/*Mapper.xml` 下可加载。

- [x] **Step 1: 在 Mapper 中声明查询方法**

补充以下精确方法签名（全部添加 `@Param`）：

```java
List<GisMonitorDataHistoryVo> selectHistory(
    @Param("query") GisMonitorDataHistoryBo query,
    @Param("deviceCode") String deviceCode,
    @Param("offset") int offset,
    @Param("limit") Integer limit);

long countHistory(@Param("query") GisMonitorDataHistoryBo query, @Param("deviceCode") String deviceCode);

List<GisMonitorDataHistoryVo> selectDeviceHistory(
    @Param("deviceCode") String deviceCode, @Param("metricCode") String metricCode,
    @Param("beginTime") LocalDateTime beginTime, @Param("endTime") LocalDateTime endTime,
    @Param("offset") int offset, @Param("limit") int limit);

long countDeviceHistory(@Param("deviceCode") String deviceCode, @Param("metricCode") String metricCode,
                        @Param("beginTime") LocalDateTime beginTime, @Param("endTime") LocalDateTime endTime);

List<GisMonitorDataHistoryVo> selectBucket(
    @Param("deviceCode") String deviceCode, @Param("metricCode") String metricCode,
    @Param("beginTime") LocalDateTime beginTime, @Param("endTime") LocalDateTime endTime);

List<GisMonitorDataHistoryVo> selectDeviceAverage(
    @Param("deviceCode") String deviceCode, @Param("metricCode") String metricCode,
    @Param("type") String type, @Param("beginTime") LocalDateTime beginTime, @Param("endTime") LocalDateTime endTime);

Double sumMetricValue(@Param("metricCode") String metricCode, @Param("query") GisDashboardQueryBo query);

Long countExceeded(@Param("beginTime") LocalDateTime beginTime, @Param("endTime") LocalDateTime endTime,
                   @Param("query") GisDashboardQueryBo query);

List<GisDashboardChartItemVo> selectDrainageRank(@Param("query") GisDashboardQueryBo query);

List<GisMonitorDataHistoryVo> selectTargetHistory(@Param("targetType") String targetType, @Param("targetId") Long targetId);
```

保留现有 `BaseTaosMapper` 继承和 `@Mapper` 注解。

- [x] **Step 2: 编写 XML 公共 resultMap、字段和条件片段**

XML 顶层使用标准 MyBatis DTD，namespace 精确匹配 Mapper 全限定名。创建：

```xml
<sql id="historyColumns">
    collect_time, history_id, device_id, metric_value_raw, metric_name, metric_unit,
    data_status, source_type, raw_data_id, target_type, target_id, enterprise_id, dept_id, metric_code
</sql>
```

`historyResultMap` 映射上述字段到 `GisMonitorDataHistoryVo`；聚合结果单独映射 `collect_time`、`metric_value_num` 别名和其余 `last(...)` 字段。后台条件片段覆盖 `deviceCode`、`deptId`、`enterpriseId`、`targetType`、`targetId`、`metricCode`、`dataStatus`、`sourceType` 以及 `query.params.beginTime/endTime`；看板条件片段覆盖 `deptId`、`enterpriseId`、`beginTime`、`endTime`。

- [x] **Step 3: 实现 10 个 XML 查询**

按当前 Store SQL 原样迁移并只做参数化：

1. `selectHistory`：固定列、后台条件、`order by collect_time desc, history_id desc`，`limit #{limit} offset #{offset}` 仅在 `limit != null` 时追加。
2. `countHistory`：同一后台条件返回 `count(*)`。
3. `selectDeviceHistory`：`device_code`、可选指标和时间范围，结束时间使用 `<=`，分页和排序保持原样。
4. `countDeviceHistory`：与设备历史使用完全相同的过滤条件。
5. `selectBucket`：设备、指标、`collect_time >= beginTime and collect_time < endTime`，按采集时间和历史 ID 倒序。
6. `selectDeviceAverage`：数值字段非空，按指标分区，`<choose>` 仅生成 `interval(1h)` 或 `interval(1d)`，排序 `_wstart desc, metric_code`；`avg(metric_value_num)` 别名为 `metric_value_num`。
7. `sumMetricValue`：指定指标且数值非空，追加看板条件。
8. `countExceeded`：固定 `data_status = 'EXCEEDED'`，使用传入的当天起止时间，追加看板条件。
9. `selectDrainageRank`：固定 `metric_code = 'FLOW'`，按企业分组、总量倒序、`limit 10`，映射 `code/name/value/unit`；企业为空时 code/name 通过 SQL `coalesce` 或结果映射保持“未知企业”。
10. `selectTargetHistory`：固定目标类型和目标 ID，按采集时间、历史 ID 倒序。

XML 中不得出现 `${}`；表名、列名、排序和 interval 只能是字面量。

- [x] **Step 4: 运行 XML 契约测试确认 GREEN**

Run:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisTdengineSqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: XML 文件、namespace、查询 id、固定表名、interval 分支和无 `${}` 契约通过；此时 Store 委托测试仍可能因 Store 未重构而失败。

### Task 3: 重构 Store 为 Mapper 委托并保持业务边界

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStore.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java`

**Interfaces:**
- Consumes: Task 2 的 `GisMonitorDataHistoryTaosMapper` 查询 API。
- Produces: 既有 `GisMonitorDataHistoryStore` 全部方法的行为兼容实现。

- [x] **Step 1: 替换构造器依赖并删除 JDBC 查询代码**

Store 字段和构造器改为：

```java
private final GisMonitorDataHistoryTaosMapper historyMapper;
private final GisMonitorDataHistoryTaosService taosService;

public GisTdengineMonitorDataHistoryStore(
    GisMonitorDataHistoryTaosMapper historyMapper,
    GisMonitorDataHistoryTaosService taosService) {
    this.historyMapper = historyMapper;
    this.taosService = taosService;
}
```

删除 `JdbcTemplate`、`ResultSet`、`SQLException`、`ArrayList`、`Pattern`、`DATABASE_NAME`、`STABLE_NAME`、`qualified`、`validIdentifier`、`mapRow`、`nullableLong` 及所有 `append*Where` 方法。保留 `@DS("tdengine")`、`@Transactional(propagation = NOT_SUPPORTED)`、`ApplicationRunner`、`stableReady`、`insertBatch`、`run`、`initializeTaosService` 和 `childTable`。

- [x] **Step 2: 将 Store 查询方法改成最小委托**

替换为以下行为：

```java
public List<GisMonitorDataHistoryVo> queryHistory(
    GisMonitorDataHistoryBo bo, String deviceCode, int offset, Integer limit) {
    return historyMapper.selectHistory(bo, deviceCode, offset, limit);
}

public long countHistory(GisMonitorDataHistoryBo bo, String deviceCode) {
    return historyMapper.countHistory(bo, deviceCode);
}

public List<GisMonitorDataHistoryVo> queryDeviceHistory(...){
    if (deviceCode == null || deviceCode.isBlank()) return List.of();
    return historyMapper.selectDeviceHistory(deviceCode, metricCode, beginTime, endTime, offset, limit);
}
```

其余 `queryBucket`、`queryDeviceAverage`、`countDeviceHistory`、`sumMetricValue`、`selectDrainageRank`、`queryTarget` 同样直接委托；`countDeviceHistory` 空设备编码返回 `0L`，`queryBucket/queryDeviceAverage/queryDeviceHistory` 空设备或必要指标为空返回 `List.of()`。

`countExceededToday` 保留：

```java
LocalDateTime today = LocalDateTime.now().toLocalDate().atStartOfDay();
return historyMapper.countExceeded(today, today.plusDays(1), query);
```

该方法的“今日”计算留在 Java，具体 SQL 留在 XML。

- [x] **Step 3: 更新 Store 单测并验证委托参数**

为设备历史、bucket、average、count、sum、exceeded、rank、target 各增加至少一个 Mockito `verify`，并为以下边界增加断言：

```java
assertThat(store.queryDeviceHistory(" ", "FLOW", "MINUTE", null, null, 0, 10)).isEmpty();
assertThat(store.queryBucket(null, "FLOW", begin, end)).isEmpty();
assertThat(store.countDeviceHistory("", "FLOW", begin, end)).isZero();
```

保留写入委托、启动初始化只调用一次和 Taos 实体 SQL 契约测试。

- [x] **Step 4: 运行 Store 测试确认 GREEN**

Run:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisTdengineMonitorDataHistoryStoreTest,GisTdengineSqlPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 两个目标测试类通过，且 Store 源码不再包含 `JdbcTemplate`、`ResultSet` 或历史查询 SQL。

### Task 4: 聚焦回归、静态检查、复盘和阶段台账

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: Task 3 已通过的 Store/Mapper/XML 实现。
- Produces: 可审计的验证记录、复盘记录和阶段状态。

- [x] **Step 1: 运行历史查询相关聚焦回归**

Run:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" \
  mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false \
  -Dtest=GisTdengineMonitorDataHistoryStoreTest,GisTdengineSqlPolicyTest,\
GisMonitorDataQueryServiceImplTest,GisMonitorDataWriteServiceImplTest,\
GisDashboardServiceImplTest,GisMapServiceImplTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

- [x] **Step 2: 编译 GIS 模块及依赖**

Run:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) PATH="$JAVA_HOME/bin:$PATH" \
  mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: `ruoyi-gis` 及依赖模块主代码编译通过。

- [x] **Step 3: 执行静态边界检查**

Run:

```bash
rg -n "JdbcTemplate|ResultSet|StringBuilder.*select|select .* from|\$\{" \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStore.java \
  ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryTaosMapper.xml
git diff --check
```

Expected：Store 无 JDBC/SQL 拼装命中；XML 无 `${}`；`git diff --check` 无输出。

- [x] **Step 4: 更新 GIS 复盘和台账**

在 `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md` 追加四段式记录：

```md
## 2026-08-21 历史监测查询统一 Mapper XML

**现象**：TDengine 历史查询 SQL 分散在 Store Java 代码中，分页、统计和聚合条件难以统一维护。

**根因**：历史接入首轮先完成 TDengine 读写路由，查询仍沿用 `JdbcTemplate` 适配器，未复用项目 Mapper/XML 约定。

**解决方案**：现有 Taos Mapper 增加全部历史读取方法，XML 固定表名、字段和排序，动态条件使用 `#{}`，小时/日 interval 使用固定 `<choose>`；Store 只保留业务边界与 Mapper 委托。

**相关文件**：`GisMonitorDataHistoryTaosMapper.java`、`GisMonitorDataHistoryTaosMapper.xml`、`GisTdengineMonitorDataHistoryStore.java`、相关测试。
```

同步把 GIS-CHANGE-0143 从“🔄 处理中”改为“✅ 已处理”，在三期台账补充实现提交、测试、编译和静态检查结果，并在 `.codex/skills/gis/SKILL.md` 当前进度追加本次收口摘要。

- [ ] **Step 5: 提交实现**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryTaosMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/resources/mapper/gis/GisMonitorDataHistoryTaosMapper.xml \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStore.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTdengineMonitorDataHistoryStoreTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTdengineSqlPolicyTest.java \
  docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md \
  .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
git commit -m "refactor(gis): 将历史查询下沉到Mapper XML"
```

## 完成定义

- 10 个历史读取方法均由 Taos Mapper/XML 实现，Store 不再持有 `JdbcTemplate`。
- 所有既有聚焦测试通过，GIS 模块及依赖编译通过，`git diff --check` 通过。
- XML 无 `${}`，动态 interval 仅允许固定小时/日分支。
- `ruoyi-common-tdengine` 无源码变更。
- 设计变更、三期台账和 GIS 复盘文档已同步。

## 真实 TDengine 联调修正

- [x] 真实查询发现 `collect_time TIMESTAMP -> LocalDateTime` 默认映射会触发驱动不支持的 `ResultSet.getObject(column, LocalDateTime.class)`。
- [x] 新增 GIS 局部 `GisTdengineLocalDateTimeTypeHandler`，结果读取固定使用 `getTimestamp` 后转换。
- [x] `historyResultMap` 与 `averageResultMap` 显式绑定该处理器，VO/API 时间类型保持 `LocalDateTime`。
- [x] 单元测试约束处理器不调用带目标类型的 `getObject`，并通过 MyBatis XML 实际解析确认两个 ResultMap 的处理器实例。
- [ ] 在真实 TDengine 环境重新验证历史明细、设备趋势及小时/日聚合查询。
