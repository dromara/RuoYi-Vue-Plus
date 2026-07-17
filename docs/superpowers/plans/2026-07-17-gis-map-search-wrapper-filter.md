# GIS 地图检索 Wrapper 过滤优化 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 优化 `GET /gis/map/search`，将可下推的检索条件放入 MyBatis-Plus wrapper，减少服务端集合过滤。

**Architecture:** 不改变接口协议和返回结构，只调整 `GisMapServiceImpl` 的搜索私有方法。关键词、状态和单表字段筛选进入 `LambdaQueryWrapper`；标注可见范围继续走现有内存权限判断，设备企业过滤通过绑定表预查询设备 ID 后再追加 `IN` 条件。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、AssertJ。

## Global Constraints

- 只优化 `GET /gis/map/search`，不修改 `/gis/map/layer-data`。
- 不修改前端地图、图层、搜索定位、高亮或弹窗代码。
- 不新增路由、数据库表、索引、BO/VO 字段或 mapper XML。
- GIS 后端代码只在 `ruoyi-modules/ruoyi-gis` 内修改。
- 项目使用 JDK25，Maven 测试也使用 JDK25。

---

## File Structure

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`：新增搜索 wrapper 构建辅助方法，并替换搜索路径中的集合过滤。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`：新增 wrapper 捕获测试，校验条件下推。
- `docs/superpowers/specs/2026-07-17-gis-map-search-wrapper-filter-design.md`：记录设计口径。
- `docs/superpowers/plans/2026-07-17-gis-map-search-wrapper-filter.md`：记录执行计划。

---

### Task 1: Wrapper 下推测试与实现

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`

**Interfaces:**
- Consumes: `GisMapSearchBo` existing getters.
- Produces: Existing `GisMapServiceImpl.search(GisMapSearchBo)` behavior with equivalent results and narrower mapper wrappers.

- [ ] **Step 1: Write failing wrapper tests**

Add tests that call `service.search(...)`, capture mapper wrapper arguments, trigger `getSqlSegment()`, and assert SQL contains expected columns such as `outfall_name`, `outfall_code`, `enterprise_id`, `river_id`, `status`, `health_status` and `process_status`.

- [ ] **Step 2: Run tests and verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: new wrapper tests fail because current search methods only apply several conditions after mapper results are loaded.

- [ ] **Step 3: Implement search wrapper helpers**

Add private helper methods in `GisMapServiceImpl` to apply:
- default or explicit status conditions;
- keyword `LIKE` groups;
- `IN` conditions for enterprise, river, health and process statuses;
- device ID prefilter for device enterprise filtering.

- [ ] **Step 4: Replace search methods**

Update only `searchEnterprises`, `searchOutfalls`, `searchEmergencyPools`, `searchRivers`, `searchHydraulicFacilities`, `searchPipelines`, `searchPipelineNodes`, `searchMonitorDevices` and `searchMarkers` so mapper queries receive filtered wrappers.

- [ ] **Step 5: Run target tests and diff check**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
git diff --check
```

Expected: tests pass and `git diff --check` has no output.
