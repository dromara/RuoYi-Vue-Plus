# GIS 二期地图周边设施查询 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 `GET /gis/map/nearby` 后端接口，按源要素或显式经纬度查询半径内点状周边设施。

**Architecture:** Controller 只负责接参、权限和返回包装；`IGisMapService#queryNearby(GisMapNearbyBo)` 承载接口契约；`GisMapServiceImpl` 复用现有详情、地图摘要和业务 Mapper 查询候选集，在服务层计算球面距离、排序、截断和分组。新增 BO/VO 保持地图模块已有 JavaDoc 和 Lombok 风格。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、RuoYi-Plus `R<T>`、JUnit 5、Mockito、AssertJ。

## Global Constraints

- 默认中文文档、中文提交信息。
- GIS 后端只改 `ruoyi-modules/ruoyi-gis`。
- 不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮、弹窗等前端地图代码。
- 新增 Java 类必须包含 `@author Liu Hao`，字段和方法必须有 JavaDoc。
- 遵守 TDD：先写失败测试并确认失败，再补生产代码。
- 默认半径 500 米，最大 3000 米；默认总结果上限 100，最大 500。
- 周边结果只包含具备经纬度的点要素：企业、排口、应急池、水利设施、排水节点、监测设备。

---

## Files

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapNearbyBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapNearbyItemVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapNearbyGroupVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapNearbyResultVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapNearbyPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

### Task 1: 接口契约策略测试

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapNearbyPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapNearbyBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapNearbyItemVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapNearbyGroupVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapNearbyResultVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java`

**Interfaces:**
- Produces: `R<GisMapNearbyResultVo> GisMapController.nearby(GisMapNearbyBo bo)`
- Produces: `GisMapNearbyResultVo IGisMapService.queryNearby(GisMapNearbyBo bo)`
- Produces: BO fields `bizType`, `bizId`, `longitude`, `latitude`, `radiusMeters`, `bizTypes`, `includeDisabled`, `limit`
- Produces: VO fields `source`, `centerLongitude`, `centerLatitude`, `radiusMeters`, `total`, `groups`, `distanceMeters`

- [ ] **Step 1: Write the failing test**

```java
@Test
void nearbyEndpointUsesMapQueryPermissionAndNearbyPath() throws Exception {
    Method method = GisMapController.class.getDeclaredMethod("nearby", GisMapNearbyBo.class);

    assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:map:query");
    assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly("/nearby");
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
-Dmaven.test.skip=false \
-Dtest=GisMapNearbyPolicyTest \
-Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: compile failure because `GisMapNearbyBo` and `nearby` contract do not exist yet.

- [ ] **Step 3: Write minimal implementation**

Add BO/VO classes with JavaDoc, add `nearby(GisMapNearbyBo)` to `GisMapController`, add `queryNearby(GisMapNearbyBo)` to `IGisMapService`, and add a temporary service method throwing `ServiceException("周边查询中心点不能为空")`.

- [ ] **Step 4: Run test to verify it passes**

Run the same `GisMapNearbyPolicyTest` command. Expected: policy tests pass.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapNearbyPolicyTest.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapNearbyBo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapNearbyItemVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapNearbyGroupVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapNearbyResultVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java
git commit -m "新增GIS地图周边设施接口骨架"
```

### Task 2: 周边查询服务行为

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`

**Interfaces:**
- Consumes: `GisMapNearbyBo`
- Consumes: `GisMapNearbyResultVo`
- Produces: `GisMapServiceImpl#queryNearby(GisMapNearbyBo)`

- [ ] **Step 1: Write failing tests**

Add service tests for:

```java
queryNearbyReturnsEnterpriseNearbyPointFeaturesAndExcludesSource()
queryNearbyUsesExplicitCoordinateSortsByDistanceAndFiltersBizTypes()
queryNearbyFiltersDisabledCandidatesByDefault()
queryNearbyRejectsMissingCenter()
queryNearbyRejectsUnlocatedSource()
queryNearbyRejectsUnsupportedSourceBizType()
```

- [ ] **Step 2: Run tests to verify they fail**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
-Dmaven.test.skip=false \
-Dtest=GisMapServiceImplTest \
-Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: newly added周边查询 tests fail because service still does not calculate candidates and distances.

- [ ] **Step 3: Write minimal implementation**

Implement in `GisMapServiceImpl`:

```java
private static final int DEFAULT_NEARBY_RADIUS_METERS = 500;
private static final int MAX_NEARBY_RADIUS_METERS = 3000;
private static final int DEFAULT_NEARBY_LIMIT = 100;
private static final int MAX_NEARBY_LIMIT = 500;
```

Use `queryFeatureDetail` to resolve source, validate coordinates, query supported point candidates through existing Mapper `selectVoList(Wrappers.lambdaQuery(...))`, calculate Haversine distance in meters, exclude source, sort by `distanceMeters`, cap globally, then group by `bizType`.

- [ ] **Step 4: Run tests to verify they pass**

Run `GisMapServiceImplTest` command. Expected: service tests pass.

- [ ] **Step 5: Run map endpoint regression**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
-Dmaven.test.skip=false \
-Dtest=GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest \
-Dgroups=dev \
-Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: all specified tests pass.

- [ ] **Step 6: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java
git commit -m "实现GIS地图周边设施查询"
```

### Task 3: 文档复盘和收口验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: final test result count and commit hash.
- Produces: completed phase ledger entry and GIS skill handoff notes.

- [ ] **Step 1: Run diff whitespace check**

```bash
git diff --check
```

Expected: no output.

- [ ] **Step 2: Update docs**

Set `GIS-CHANGE-0028` and二期第 6 步台账 to `✅ 已完成`, record verification command and result, append pitfalls with “现象 → 根因 → 解决方案 → 相关文件”, and update GIS skill current progress/known issues.

- [ ] **Step 3: Run final regression**

Use the Task 2 regression Maven command. Expected: all specified tests pass.

- [ ] **Step 4: Commit**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md \
  docs/superpowers/gis-phase2/README.md \
  docs/superpowers/plans/2026-06-21-gis-phase2-map-nearby.md \
  docs/superpowers/specs/2026-06-21-gis-phase2-map-nearby-design.md \
  .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md \
  .codex/skills/gis/SKILL.md
git commit -m "收口GIS地图周边设施查询文档"
```
