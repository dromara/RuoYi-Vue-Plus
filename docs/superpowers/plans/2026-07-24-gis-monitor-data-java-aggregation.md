# 监测数据时间粒度代码聚合 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 `/gis/monitor-data/device/{deviceId}/latest` 和 `/gis/monitor-data/device/{deviceId}/history` 的小时值、日均值计算从复杂手写 SQL 改为 Java Service 代码聚合。

**Architecture:** Mapper 只负责通过 MyBatis-Plus wrapper 查询 latest 快照和历史监测数据。Service 层新增轻量聚合辅助逻辑，完成数值过滤、按小时/日期分桶、平均值计算、排序和分页；latest 接口先用最新监测表定位最近时间桶，再只读取桶内历史记录求平均。

**Tech Stack:** JDK25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito。

## Global Constraints

- GIS 相关后端代码只修改 `ruoyi-modules/ruoyi-gis`。
- 不新增表、不新增权限码、不修改接口路径和响应字段。
- 删除设备维度时间粒度聚合的复杂手写 SQL，优先使用 `GisDeptDataPermissionMapper.selectVoList/selectVoPage`。
- `type=MINUTE` 或未知值保持旧行为。
- `type=HOUR/DAY` 聚合只纳入数值型 `metricValue`。
- latest 聚合继续按设备启用指标配置补齐空值占位，最近时间桶必须由最新监测表定位。

---

## 文件结构

- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryMapper.java`
  - 删除 `selectDeviceAveragePage` 和 `selectDeviceLatestAverage` 两个复杂 SQL 方法及其不再使用的 import。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java`
  - 新增 HOUR/DAY 历史数据 Java 聚合和分页逻辑。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java`
  - HOUR/DAY latest 改为先查最新监测表定位最近时间桶，再只查桶内历史记录并补齐占位。
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`
  - 改写聚合相关测试，验证代码聚合行为。
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
  - 追加 `GIS-CHANGE-0113`。
- Modify: `docs/superpowers/gis-phase3/README.md`
  - 增加本次实时监控聚合实现调整台账和验收记录。
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
  - 追加本次“避免复杂 SQL 聚合”的复盘。

### Task 1: 聚合测试改写

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`

**Interfaces:**
- Consumes: `queryDeviceHistory(Long, String, String, LocalDateTime, LocalDateTime, PageQuery)`
- Consumes: `queryDeviceLatest(Long, String, String)`
- Produces: 失败测试证明 HOUR/DAY 不再依赖自定义聚合 Mapper，而是依赖普通历史数据列表查询。

- [x] **Step 1: Write the failing tests**

新增或改写这些测试方法：

```java
@Test
void queryDeviceHistoryHourAggregatesInServiceCode() {
    PageQuery pageQuery = new PageQuery();
    pageQuery.setPageNum(1);
    pageQuery.setPageSize(10);
    when(historyMapper.selectVoList(any())).thenReturn(List.of(
        history(3L, 10L, "PH", "8.0", LocalDateTime.of(2026, 7, 21, 9, 40)),
        history(2L, 10L, "PH", "invalid", LocalDateTime.of(2026, 7, 21, 9, 30)),
        history(1L, 10L, "PH", "6.0", LocalDateTime.of(2026, 7, 21, 9, 5))
    ));

    PageResult<GisMonitorDataHistoryVo> result = historyService.queryDeviceHistory(
        10L, "PH", "HOUR", null, null, pageQuery);

    assertThat(result.getTotal()).isEqualTo(1);
    assertThat(result.getRows()).singleElement().satisfies(item -> {
        assertThat(item.getMetricCode()).isEqualTo("PH");
        assertThat(item.getMetricValue()).isEqualTo("7");
        assertThat(item.getCollectTime()).isEqualTo(LocalDateTime.of(2026, 7, 21, 9, 0));
        assertThat(item.getRawDataId()).isNull();
    });
    verify(historyMapper).selectVoList(any());
}
```

- [x] **Step 2: Run test to verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 新增测试失败，因为当前 HOUR/DAY 仍调用自定义聚合 Mapper。

### Task 2: Service 代码聚合实现

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDataHistoryMapper.java`

**Interfaces:**
- Produces: `GisMonitorDataHistoryServiceImpl.queryDeviceHistory(...)` 在 `HOUR/DAY` 下返回 Java 聚合分页。
- Produces: `GisMonitorDataLatestServiceImpl.queryDeviceLatest(...)` 在 `HOUR/DAY` 下通过最新监测表定位最近周期，并返回 Java 聚合值。

- [x] **Step 1: Implement minimal code**

实现要点：

```java
private List<GisMonitorDataHistoryVo> queryDeviceAverageList(
    Long deviceId,
    String metricCode,
    GisMonitorDataTimeTypeEnum type,
    LocalDateTime beginTime,
    LocalDateTime endTime) {
    GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
    bo.setDeviceId(deviceId);
    bo.setMetricCode(metricCode);
    if (beginTime != null) {
        bo.getParams().put("beginTime", beginTime);
    }
    if (endTime != null) {
        bo.getParams().put("endTime", endTime);
    }
    return aggregateByTimeBucket(historyMapper.selectVoList(buildQueryWrapper(bo)), type);
}
```

- [x] **Step 2: Remove custom SQL mapper methods**

从 `GisMonitorDataHistoryMapper` 删除 `selectDeviceAveragePage`、`selectDeviceLatestAverage` 和对应 `@Select/IPage/LocalDateTime` 等不再使用的 import。

- [x] **Step 3: Optimize latest bucket lookup**

`GisMonitorDataLatestServiceImpl.queryDeviceLatest(...)` 的 `HOUR/DAY` 分支按启用指标逐个处理：

```java
private GisMonitorDataHistoryVo queryLatestMetricAverage(Long deviceId, String metricCode, GisMonitorDataTimeTypeEnum type) {
    GisMonitorDataLatestVo latest = queryLatestMetricRecord(deviceId, metricCode);
    if (latest == null || latest.getCollectTime() == null) {
        return null;
    }
    LocalDateTime beginTime = bucketBeginTime(latest.getCollectTime(), type);
    LocalDateTime endTime = bucketEndTime(beginTime, type);
    List<GisMonitorDataHistoryVo> averages = GisMonitorDataTimeAggregationSupport.aggregate(
        queryMetricBucketRecords(deviceId, metricCode, beginTime, endTime), type);
    return averages.isEmpty() ? null : averages.getFirst();
}
```

- [x] **Step 4: Run target test**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: `GisMonitorDataQueryServiceImplTest` 通过。

### Task 3: 文档复盘与最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Produces: 设计变更、阶段台账和复盘文档完整记录本次调整。

- [x] **Step 1: Update docs**

更新内容：

```md
| GIS-CHANGE-0113 | 2026-07-24 | 用户 | 三期/监测数据接口 | 实现口径调整 | 设备维度 latest/history 的 HOUR/DAY 聚合不再使用复杂手写 SQL，改为 Service 代码聚合 | `GisMonitorDataHistoryServiceImpl`、`GisMonitorDataLatestServiceImpl`、`GisMonitorDataHistoryMapper`、`GisMonitorDataQueryServiceImplTest` | 删除复杂 `@Select` 聚合方法，保留普通 wrapper 查询和部门数据权限，Java 中完成分桶、平均、排序和分页 | ✅ 已处理 |
```

- [x] **Step 2: Run final verification**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
git diff --check
```

Expected: 目标测试、主代码编译和 diff 检查通过。
