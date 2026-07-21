# GIS设备监控接口 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增设备监控场景接口，支持分页选择设备，并按设备获取实时指标和可按时间过滤的历史趋势数据。

**Architecture:** 在现有 `GisMonitorDeviceController` 与 `GisMonitorDataController` 上增量扩展，不新增数据库表和独立控制器。设备分页复用 `IGisMonitorDeviceService.queryPageList`；按设备实时/历史数据复用现有 latest/history 服务和 VO 补齐逻辑，新增明确的服务方法封装设备维度查询。

**Tech Stack:** Java 25、Spring Boot、Sa-Token、MyBatis-Plus、RuoYi `R/PageResult/PageQuery`、JUnit 5、Mockito、AssertJ。

## Global Constraints

- GIS 代码只在 `ruoyi-modules/ruoyi-gis` 模块内增量修改。
- 所有新增 Controller/Service/VO/BO 方法必须有简洁 JavaDoc，作者沿用现有类注释 `@author Liu Hao`。
- 不新增数据库表，不改变监测数据写入链路。
- 权限复用 `gis:monitorDevice:list`、`gis:monitorData:latest`、`gis:monitorData:history`。
- 历史接口必须分页，不能一次性返回无限历史数据。
- 现有未提交文件 `ruoyi-admin/Dockerfile`、`script/docker/docker-compose.yml` 不属于本计划，不能纳入提交。

---

## File Structure

- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDeviceController.java`
  - 新增 `GET /gis/monitor-device/monitor/list`，语义化提供实时监控设备分页入口。
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDataController.java`
  - 新增 `GET /gis/monitor-data/device/{deviceId}/latest`。
  - 新增 `GET /gis/monitor-data/device/{deviceId}/history`。
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDataLatestService.java`
  - 新增 `queryDeviceLatest(Long deviceId, String metricCode)`。
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDataHistoryService.java`
  - 新增 `queryDeviceHistory(Long deviceId, String metricCode, LocalDateTime beginTime, LocalDateTime endTime, PageQuery pageQuery)`。
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java`
  - 实现按设备最新指标查询。
- Modify `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java`
  - 实现按设备历史指标分页查询，并复用 params 时间范围口径。
- Modify `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`
  - 补新路由、权限和签名契约。
- Modify `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`
  - 补按设备最新指标和历史趋势查询过滤测试。
- Modify `docs/superpowers/GIS-DESIGN-CHANGES.md`
  - 追加设计变更记录。
- Modify `docs/superpowers/gis-phase3/README.md`
  - 追加阶段台账和验收记录。
- Modify `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
  - 追加复盘。
- Modify `.codex/skills/gis/SKILL.md`
  - 更新当前进度和已知问题。

---

### Task 1: Controller Contract Tests

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`

**Interfaces:**
- Consumes: Existing `GisMonitorDeviceController`, `GisMonitorDataController`, `GisMonitorDeviceBo`, `GisMonitorDataHistoryBo`, `GisMonitorDataLatestBo`, `PageQuery`.
- Produces: Failing contract tests for the new routes and permissions.

- [ ] **Step 1: Write the failing test**

Add imports if absent:

```java
import org.dromara.gis.controller.GisMonitorDeviceController;
import org.dromara.gis.domain.bo.GisMonitorDeviceBo;
import java.time.LocalDateTime;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
```

In `GisPhase3ControllerPolicyTest`, extend the monitor data contract test and add a device monitor route assertion:

```java
@Test
void monitorDeviceControllerExposesMonitorListRoute() throws Exception {
    assertThat(GisMonitorDeviceController.class.getAnnotation(RequestMapping.class).value()).containsExactly("/gis/monitor-device");

    Method monitorList = GisMonitorDeviceController.class.getDeclaredMethod("monitorList", GisMonitorDeviceBo.class, PageQuery.class);
    assertThat(monitorList.getAnnotation(GetMapping.class).value()).containsExactly("/monitor/list");
    assertThat(monitorList.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorDevice:list");
}
```

Append to existing `monitorDataControllerExposesExpectedRoutesAndPermissions()`:

```java
Method deviceLatest = GisMonitorDataController.class.getDeclaredMethod("deviceLatest", Long.class, String.class);
assertThat(deviceLatest.getAnnotation(GetMapping.class).value()).containsExactly("/device/{deviceId}/latest");
assertThat(deviceLatest.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorData:latest");

Method deviceHistory = GisMonitorDataController.class.getDeclaredMethod(
    "deviceHistory", Long.class, String.class, LocalDateTime.class, LocalDateTime.class, PageQuery.class);
assertThat(deviceHistory.getAnnotation(GetMapping.class).value()).containsExactly("/device/{deviceId}/history");
assertThat(deviceHistory.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:monitorData:history");
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `monitorList`, `deviceLatest`, and `deviceHistory` do not exist.

- [ ] **Step 3: Write minimal controller signatures**

In `GisMonitorDeviceController`, add:

```java
/**
 * 分页查询监控设备列表。
 *
 * @param bo 查询条件
 * @param pageQuery 分页参数
 * @return 监控设备分页列表
 */
@SaCheckPermission("gis:monitorDevice:list")
@GetMapping("/monitor/list")
public R<PageResult<GisMonitorDeviceVo>> monitorList(GisMonitorDeviceBo bo, PageQuery pageQuery) {
    return R.ok(monitorDeviceService.queryPageList(bo, pageQuery));
}
```

In `GisMonitorDataController`, add imports:

```java
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
```

Add methods:

```java
/**
 * 查询某台设备最新指标数据。
 *
 * @param deviceId 设备ID
 * @param metricCode 指标编码
 * @return 最新指标数据列表
 */
@SaCheckPermission("gis:monitorData:latest")
@GetMapping("/device/{deviceId}/latest")
public R<List<GisMonitorDataLatestVo>> deviceLatest(
    @NotNull(message = "设备ID不能为空") @PathVariable Long deviceId,
    @RequestParam(required = false) String metricCode) {
    return R.ok(latestService.queryDeviceLatest(deviceId, metricCode));
}

/**
 * 查询某台设备历史指标数据。
 *
 * @param deviceId 设备ID
 * @param metricCode 指标编码
 * @param beginTime 采集开始时间
 * @param endTime 采集结束时间
 * @param pageQuery 分页参数
 * @return 历史指标数据分页列表
 */
@SaCheckPermission("gis:monitorData:history")
@GetMapping("/device/{deviceId}/history")
public R<PageResult<GisMonitorDataHistoryVo>> deviceHistory(
    @NotNull(message = "设备ID不能为空") @PathVariable Long deviceId,
    @RequestParam(required = false) String metricCode,
    @RequestParam(required = false) LocalDateTime beginTime,
    @RequestParam(required = false) LocalDateTime endTime,
    PageQuery pageQuery) {
    return R.ok(historyService.queryDeviceHistory(deviceId, metricCode, beginTime, endTime, pageQuery));
}
```

Add temporary service interface methods in Tasks 2 and 3 before compiling the full module.

- [ ] **Step 4: Run controller contract after service signatures exist**

Run after Task 2 and Task 3 service interface signatures are added:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

---

### Task 2: Latest Data Service Method

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDataLatestService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`

**Interfaces:**
- Consumes: `GisMonitorDataLatestBo`, existing `queryList`, existing `fillDevice` and `fillEnterprise`.
- Produces: `List<GisMonitorDataLatestVo> queryDeviceLatest(Long deviceId, String metricCode)`.

- [ ] **Step 1: Write the failing test**

Add test to `GisMonitorDataQueryServiceImplTest`:

```java
@Test
void queryDeviceLatestFiltersByDeviceAndMetric() {
    when(latestMapper.selectVoList(any())).thenReturn(List.of());

    latestService.queryDeviceLatest(10L, "PH");

    ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataLatest>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
    verify(latestMapper).selectVoList(captor.capture());
    LambdaQueryWrapper<GisMonitorDataLatest> wrapper = captor.getValue();
    String sql = wrapper.getSqlSegment();

    assertThat(sql).contains("device_id");
    assertThat(sql).contains("metric_code");
    assertThat(sql).contains("ORDER BY");
    assertThat(wrapper.getParamNameValuePairs().values()).contains(10L, "PH");
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `queryDeviceLatest` does not exist.

- [ ] **Step 3: Add interface method**

In `IGisMonitorDataLatestService`:

```java
/**
 * 查询某台设备最新指标数据。
 *
 * @param deviceId 设备ID
 * @param metricCode 指标编码
 * @return 最新指标数据列表
 */
List<GisMonitorDataLatestVo> queryDeviceLatest(Long deviceId, String metricCode);
```

- [ ] **Step 4: Implement minimal service method**

In `GisMonitorDataLatestServiceImpl`:

```java
@Override
public List<GisMonitorDataLatestVo> queryDeviceLatest(Long deviceId, String metricCode) {
    GisMonitorDataLatestBo bo = new GisMonitorDataLatestBo();
    bo.setDeviceId(deviceId);
    bo.setMetricCode(metricCode);
    return queryList(bo);
}
```

This reuses existing `buildQueryWrapper`, sorting, device fill, and enterprise fill.

- [ ] **Step 5: Run test to verify it passes**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

---

### Task 3: History Data Service Method

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDataHistoryService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`

**Interfaces:**
- Consumes: Existing `GisMonitorDataHistoryBo.params` time range convention, `queryPageList`.
- Produces: `PageResult<GisMonitorDataHistoryVo> queryDeviceHistory(Long deviceId, String metricCode, LocalDateTime beginTime, LocalDateTime endTime, PageQuery pageQuery)`.

- [ ] **Step 1: Write the failing test**

Add import:

```java
import java.time.LocalDateTime;
```

Add test:

```java
@Test
void queryDeviceHistoryFiltersByDeviceMetricAndCollectTimeRange() {
    LocalDateTime beginTime = LocalDateTime.of(2026, 7, 21, 0, 0);
    LocalDateTime endTime = LocalDateTime.of(2026, 7, 21, 23, 59);
    when(historyMapper.selectVoPage(any(), any())).thenReturn(new Page<>());

    historyService.queryDeviceHistory(10L, "PH", beginTime, endTime, new PageQuery());

    ArgumentCaptor<LambdaQueryWrapper<GisMonitorDataHistory>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
    verify(historyMapper).selectVoPage(any(), captor.capture());
    LambdaQueryWrapper<GisMonitorDataHistory> wrapper = captor.getValue();
    String sql = wrapper.getSqlSegment();

    assertThat(sql).contains("device_id");
    assertThat(sql).contains("metric_code");
    assertThat(sql).contains("collect_time");
    assertThat(sql).contains("ORDER BY");
    assertThat(wrapper.getParamNameValuePairs().values()).contains(10L, "PH", beginTime, endTime);
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `queryDeviceHistory` does not exist.

- [ ] **Step 3: Add interface method**

In `IGisMonitorDataHistoryService`, add import:

```java
import java.time.LocalDateTime;
```

Add method:

```java
/**
 * 分页查询某台设备历史指标数据。
 *
 * @param deviceId 设备ID
 * @param metricCode 指标编码
 * @param beginTime 采集开始时间
 * @param endTime 采集结束时间
 * @param pageQuery 分页参数
 * @return 历史指标数据分页列表
 */
PageResult<GisMonitorDataHistoryVo> queryDeviceHistory(Long deviceId, String metricCode, LocalDateTime beginTime, LocalDateTime endTime, PageQuery pageQuery);
```

- [ ] **Step 4: Implement minimal service method**

In `GisMonitorDataHistoryServiceImpl`, add import if needed:

```java
import java.time.LocalDateTime;
```

Add:

```java
@Override
public PageResult<GisMonitorDataHistoryVo> queryDeviceHistory(
    Long deviceId,
    String metricCode,
    LocalDateTime beginTime,
    LocalDateTime endTime,
    PageQuery pageQuery) {
    GisMonitorDataHistoryBo bo = new GisMonitorDataHistoryBo();
    bo.setDeviceId(deviceId);
    bo.setMetricCode(metricCode);
    if (beginTime != null) {
        bo.getParams().put("beginTime", beginTime);
    }
    if (endTime != null) {
        bo.getParams().put("endTime", endTime);
    }
    return queryPageList(bo, pageQuery);
}
```

- [ ] **Step 5: Run test to verify it passes**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

---

### Task 4: Controller Implementation and Policy Verification

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDeviceController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDataController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`

**Interfaces:**
- Consumes: `queryDeviceLatest(...)`, `queryDeviceHistory(...)`, `queryPageList(...)`.
- Produces: Public REST routes for device monitor list, device latest data, and device history data.

- [ ] **Step 1: Finish controller code**

Make sure `GisMonitorDataController` imports exactly what is needed:

```java
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;
```

Ensure the methods from Task 1 compile and call the new service methods.

- [ ] **Step 2: Run controller policy test**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [ ] **Step 3: Confirm no SQL permission additions are required**

Because all new methods reuse existing permissions, run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS. Existing SQL already contains `gis:monitorDevice:list`, `gis:monitorData:latest`, and `gis:monitorData:history`.

---

### Task 5: GIS Documentation and Retrospective

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: Implemented routes and verification results.
- Produces: Persistent GIS design/change/phase/retrospective record.

- [ ] **Step 1: Update design changes**

Append one row to `GIS-DESIGN-CHANGES.md`:

```md
| GIS-CHANGE-0097 | 2026-07-21 | 用户 | 三期/设备监控接口 | 接口增强 | 实时监控页面需要分页选择设备，并按某台设备获取实时指标和可按时间过滤的历史趋势数据，直接拼后台列表接口语义不清晰 | `GisMonitorDeviceController`、`GisMonitorDataController`、监测数据 latest/history 服务 | 已新增监控设备分页入口 `/gis/monitor-device/monitor/list`，以及设备维度 `/gis/monitor-data/device/{deviceId}/latest`、`/gis/monitor-data/device/{deviceId}/history`；权限复用已有设备列表、最新数据和历史数据权限；历史接口继续分页并支持时间过滤 | ✅ 已处理 |
```

- [ ] **Step 2: Update phase 3 README**

Add task row under current task table:

```md
| 实时监控 | 设备监控接口 | 分页获取监控设备列表，并按设备获取实时指标和历史趋势数据 | [设计](../specs/2026-07-21-gis-device-monitor-api-design.md) / [GIS-CHANGE-0097](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端目标测试覆盖 Controller 路由权限、设备维度实时数据、历史数据指标和时间范围过滤 | ✅ 已完成 |
```

Add acceptance row:

```md
| 2026-07-21 | 设备监控接口 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest,GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`；`git diff --check` | ✅ 通过 | 覆盖设备分页监控入口、设备最新指标、设备历史趋势时间过滤和权限 SQL 契约 |
```

- [ ] **Step 3: Update integration pitfalls**

Append:

```md
## 2026-07-21 实时监控接口不应让前端拼后台列表语义

**现象**：实时监控页面需要先选择设备，再展示该设备实时指标和历史趋势；如果直接让前端拼 `/monitor-device/list`、`/monitor-data/latest/list`、`/monitor-data/history/list`，接口调用能工作但业务语义分散。

**根因**：后台列表接口按管理页面设计，缺少“设备维度监控”的稳定入口；历史数据量也不能一次性全量返回给趋势图。

**解决方案**：在既有 Controller 上新增设备监控语义接口，设备分页复用 `queryPageList`，设备最新指标复用 latest 查询能力，设备历史趋势复用 history 分页查询并注入 `beginTime/endTime` 时间范围。权限复用已有权限码，避免新增菜单 SQL。

**相关文件**：`GisMonitorDeviceController.java`、`GisMonitorDataController.java`、`GisMonitorDataLatestServiceImpl.java`、`GisMonitorDataHistoryServiceImpl.java`
```

- [ ] **Step 4: Update GIS skill memory**

Add progress bullet:

```md
- 2026-07-21：设备监控接口完成；新增 `/gis/monitor-device/monitor/list`、`/gis/monitor-data/device/{deviceId}/latest` 和 `/gis/monitor-data/device/{deviceId}/history`，支持实时监控设备分页、设备维度最新指标和历史趋势分页时间过滤，权限复用已有设备列表和监测数据权限。
```

Add known issue bullet:

```md
- GIS 三期实时监控页面需要设备维度数据时，优先使用 `/gis/monitor-data/device/{deviceId}/latest|history`；不要让前端直接拼多个后台列表接口，也不要让历史趋势接口一次性返回无限历史数据。
```

---

### Task 6: Final Verification and Commit

**Files:**
- All files touched in Tasks 1-5.

**Interfaces:**
- Consumes: Completed implementation and docs.
- Produces: Verified working tree ready for commit, excluding pre-existing Docker changes.

- [ ] **Step 1: Run focused backend tests**

Run:

```bash
mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest,GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: BUILD SUCCESS.

- [ ] **Step 2: Run diff check**

Run:

```bash
git diff --check
```

Expected: no output.

- [ ] **Step 3: Inspect status**

Run:

```bash
git status --short
```

Expected: implementation files modified plus existing unstaged `ruoyi-admin/Dockerfile` and `script/docker/docker-compose.yml`. Do not stage Docker files.

- [ ] **Step 4: Commit implementation**

Stage only implementation and docs:

```bash
git add \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDeviceController.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMonitorDataController.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDataLatestService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDataHistoryService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java \
  docs/superpowers/GIS-DESIGN-CHANGES.md \
  docs/superpowers/gis-phase3/README.md \
  docs/superpowers/GIS-INTEGRATION-PITFALLS.md \
  .codex/skills/gis/SKILL.md
git commit -m "feat(gis): 增加设备监控数据接口"
```

Expected: commit succeeds and Docker files remain unstaged.

---

## Self-Review

- Spec coverage: 设备分页、设备最新指标、设备历史趋势、时间过滤、权限复用、分页约束、测试和文档均有任务覆盖。
- Placeholder scan: 本计划无 TBD/TODO/待定占位。
- Type consistency: Controller 调用的 `queryDeviceLatest` 和 `queryDeviceHistory` 在 Task 2/3 定义，参数和返回类型一致。
