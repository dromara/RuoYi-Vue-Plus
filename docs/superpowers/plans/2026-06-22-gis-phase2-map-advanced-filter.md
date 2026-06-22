# GIS 二期第 11 步地图高级筛选后端 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 扩展现有地图检索和地图图层数据接口，让后端支持按状态、企业、河道、设备健康状态和标注处理状态筛选地图结果。

**Architecture:** 不新增路由、不新增数据库表，直接扩展 `GisMapSearchBo` 与 `GisMapLayerDataBo`。`GisMapServiceImpl` 内新增私有筛选条件对象和辅助判断方法，搜索路径与图层数据路径复用同一筛选口径，标注点继续先走可见范围过滤。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、AssertJ。

## Global Constraints

- 不修改 `nanda-gis-web` 前端地图、图层、搜索定位、高亮、弹窗或移动端页面代码。
- GIS 后端代码只在 `ruoyi-modules/ruoyi-gis` 内修改。
- 不新增 `/gis/map/search/advanced` 独立接口。
- 不新增数据库表或字段。
- 所有新增或调整的 Java 公共 API、字段和方法保持中文 JavaDoc。
- 项目使用 JDK25，Maven 测试也使用 JDK25。
- Git 提交信息后面的描述使用中文。

---

## File Structure

- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapSearchBo.java`：新增搜索高级筛选字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerDataBo.java`：新增图层数据高级筛选字段。
- `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`：新增筛选条件构建和各业务对象筛选判断，接入搜索和图层数据路径。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSearchPolicyTest.java`：验证接口契约、BO 字段和不新增高级筛选路由。
- `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`：验证搜索和图层数据筛选行为。
- `docs/superpowers/GIS-DESIGN-CHANGES.md`：实现完成后回填 `GIS-CHANGE-0033`。
- `docs/superpowers/gis-phase2/README.md`：实现完成后回填第 11 步计划、提交和验证记录。
- `.codex/skills/gis/SKILL.md`：追加当前进度和已知问题。
- `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`：按四段式追加复盘。

---

### Task 1: 高级筛选接口契约

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSearchPolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapSearchBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerDataBo.java`

**Interfaces:**
- Consumes: Existing `GET /gis/map/search` and `GET /gis/map/layer-data` controller methods.
- Produces:
  - `GisMapSearchBo#getStatuses(): List<String>`
  - `GisMapSearchBo#getEnterpriseIds(): List<Long>`
  - `GisMapSearchBo#getRiverIds(): List<Long>`
  - `GisMapSearchBo#getDeviceHealthStatuses(): List<String>`
  - `GisMapSearchBo#getMarkerProcessStatuses(): List<String>`
  - `GisMapLayerDataBo` exposes the same getters.

- [ ] **Step 1: Write the failing policy test**

Add these imports to `GisMapSearchPolicyTest.java`:

```java
import org.dromara.gis.domain.bo.GisMapLayerDataBo;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
```

Replace `searchModelsExposeRequiredFields` with:

```java
@Test
void searchModelsExposeRequiredFields() throws Exception {
    assertThat(GisMapSearchBo.class.getDeclaredField("keyword").getType()).isEqualTo(String.class);
    assertThat(GisMapSearchBo.class.getDeclaredField("bizTypes").getType()).isEqualTo(java.util.List.class);
    assertThat(GisMapSearchBo.class.getDeclaredField("statuses").getType()).isEqualTo(java.util.List.class);
    assertThat(GisMapSearchBo.class.getDeclaredField("enterpriseIds").getType()).isEqualTo(java.util.List.class);
    assertThat(GisMapSearchBo.class.getDeclaredField("riverIds").getType()).isEqualTo(java.util.List.class);
    assertThat(GisMapSearchBo.class.getDeclaredField("deviceHealthStatuses").getType()).isEqualTo(java.util.List.class);
    assertThat(GisMapSearchBo.class.getDeclaredField("markerProcessStatuses").getType()).isEqualTo(java.util.List.class);
    assertThat(GisMapSearchItemVo.class.getDeclaredField("located").getType()).isEqualTo(Boolean.class);
    assertThat(GisMapSearchResultVo.class.getDeclaredField("groups").getType()).isEqualTo(java.util.List.class);
}

@Test
void layerDataModelExposesAdvancedFilterFields() {
    Set<String> fieldNames = Arrays.stream(GisMapLayerDataBo.class.getDeclaredFields())
        .map(Field::getName)
        .collect(Collectors.toSet());

    assertThat(fieldNames).contains(
        "statuses",
        "enterpriseIds",
        "riverIds",
        "deviceHealthStatuses",
        "markerProcessStatuses"
    );
}

@Test
void mapControllerDoesNotExposeSeparateAdvancedSearchEndpoint() {
    Set<String> paths = Arrays.stream(GisMapController.class.getDeclaredMethods())
        .filter(method -> method.isAnnotationPresent(GetMapping.class))
        .flatMap(method -> Arrays.stream(method.getAnnotation(GetMapping.class).value()))
        .collect(Collectors.toSet());

    assertThat(paths).doesNotContain("/search/advanced");
}
```

- [ ] **Step 2: Run policy test to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `statuses` and other new fields do not exist.

- [ ] **Step 3: Add search BO filter fields**

Append these fields to `GisMapSearchBo.java` after `includeDisabled`:

```java
/**
 * 通用业务状态列表。
 */
private List<String> statuses;

/**
 * 企业ID列表。
 */
private List<Long> enterpriseIds;

/**
 * 河道ID列表。
 */
private List<Long> riverIds;

/**
 * 设备健康状态列表。
 */
private List<String> deviceHealthStatuses;

/**
 * 标注处理状态列表。
 */
private List<String> markerProcessStatuses;
```

- [ ] **Step 4: Add layer data BO filter fields**

Append these fields to `GisMapLayerDataBo.java` after `zoom`:

```java
/**
 * 通用业务状态列表。
 */
private List<String> statuses;

/**
 * 企业ID列表。
 */
private List<Long> enterpriseIds;

/**
 * 河道ID列表。
 */
private List<Long> riverIds;

/**
 * 设备健康状态列表。
 */
private List<String> deviceHealthStatuses;

/**
 * 标注处理状态列表。
 */
private List<String> markerProcessStatuses;
```

- [ ] **Step 5: Run policy test to verify GREEN**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS, all `GisMapSearchPolicyTest` tests pass.

- [ ] **Step 6: Commit Task 1**

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSearchPolicyTest.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapSearchBo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapLayerDataBo.java
git commit -m "扩展GIS地图筛选接口契约"
```

---

### Task 2: 地图搜索高级筛选

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`

**Interfaces:**
- Consumes: Filter fields from Task 1.
- Produces: `GisMapServiceImpl#search(GisMapSearchBo)` applies `statuses`、`enterpriseIds`、`riverIds`、`deviceHealthStatuses`、`markerProcessStatuses`.

- [ ] **Step 1: Write failing enterprise filter search test**

Add this test after `searchGroupsEnabledEnterpriseResultsAndMarksLocated`:

```java
@Test
void searchFiltersOutfallsByEnterpriseIds() {
    GisOutfallVo matched = outfall(11L, "OF-011", "目标企业排口");
    matched.setEnterpriseId(1L);
    GisOutfallVo skipped = outfall(12L, "OF-012", "其他企业排口");
    skipped.setEnterpriseId(2L);
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());
    when(outfallMapper.selectVoList(any())).thenReturn(List.of(matched, skipped));
    when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
    when(riverMapper.selectVoList(any())).thenReturn(List.of());
    when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
    when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
    when(markerMapper.selectVoList(any())).thenReturn(List.of());
    GisMapSearchBo bo = new GisMapSearchBo();
    bo.setKeyword("排口");
    bo.setBizTypes(List.of("OUTFALL"));
    bo.setEnterpriseIds(List.of(1L));

    GisMapSearchResultVo result = service.search(bo);

    assertThat(result.getTotal()).isEqualTo(1L);
    assertThat(result.getGroups()).hasSize(1);
    assertThat(result.getGroups().getFirst().getItems()).extracting("featureId")
        .containsExactly("OUTFALL:11");
}
```

- [ ] **Step 2: Write failing device health and marker status search tests**

Add these tests after `searchGroupsMarkerResultsAndMarksLocated`:

```java
@Test
void searchFiltersMonitorDevicesByHealthStatus() {
    GisMonitorDeviceVo online = device(20L, "DEV-020", "在线设备");
    online.setHealthStatus("ONLINE");
    GisMonitorDeviceVo offline = device(21L, "DEV-021", "离线设备");
    offline.setHealthStatus("OFFLINE");
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());
    when(outfallMapper.selectVoList(any())).thenReturn(List.of());
    when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
    when(riverMapper.selectVoList(any())).thenReturn(List.of());
    when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
    when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of(online, offline));
    when(markerMapper.selectVoList(any())).thenReturn(List.of());
    GisMapSearchBo bo = new GisMapSearchBo();
    bo.setKeyword("设备");
    bo.setBizTypes(List.of("MONITOR_DEVICE"));
    bo.setDeviceHealthStatuses(List.of("ONLINE"));

    GisMapSearchResultVo result = service.search(bo);

    assertThat(result.getTotal()).isEqualTo(1L);
    assertThat(result.getGroups().getFirst().getItems()).extracting("featureId")
        .containsExactly("MONITOR_DEVICE:20");
}

@Test
void searchFiltersMarkersByProcessStatus() {
    GisMarkerVo pending = markerVo(1L, "MK-001", "待处理问题", 118.796877D, 32.060255D);
    pending.setProcessStatus("PENDING");
    GisMarkerVo closed = markerVo(2L, "MK-002", "已关闭问题", 118.796878D, 32.060256D);
    closed.setProcessStatus("CLOSED");
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of());
    when(outfallMapper.selectVoList(any())).thenReturn(List.of());
    when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
    when(riverMapper.selectVoList(any())).thenReturn(List.of());
    when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
    when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
    when(markerMapper.selectVoList(any())).thenReturn(List.of(pending, closed));
    GisMapSearchBo bo = new GisMapSearchBo();
    bo.setKeyword("问题");
    bo.setBizTypes(List.of("MARKER"));
    bo.setMarkerProcessStatuses(List.of("PENDING"));

    GisMapSearchResultVo result = service.search(bo);

    assertThat(result.getTotal()).isEqualTo(1L);
    assertThat(result.getGroups().getFirst().getItems()).extracting("featureId")
        .containsExactly("MARKER:1");
}
```

- [ ] **Step 3: Run service tests to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest#searchFiltersOutfallsByEnterpriseIds,GisMapServiceImplTest#searchFiltersMonitorDevicesByHealthStatus,GisMapServiceImplTest#searchFiltersMarkersByProcessStatus -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because search does not yet apply advanced filters.

- [ ] **Step 4: Add filter criteria helper in map service**

In `GisMapServiceImpl.java`, add this private record near constants and fields:

```java
/**
 * 地图高级筛选条件。
 */
private record GisMapFilterCriteria(
    Set<String> statuses,
    Set<Long> enterpriseIds,
    Set<Long> riverIds,
    Set<String> deviceHealthStatuses,
    Set<String> markerProcessStatuses
) {

    private boolean hasStatuses() {
        return !statuses.isEmpty();
    }

    private boolean hasEnterpriseIds() {
        return !enterpriseIds.isEmpty();
    }

    private boolean hasRiverIds() {
        return !riverIds.isEmpty();
    }

    private boolean hasDeviceHealthStatuses() {
        return !deviceHealthStatuses.isEmpty();
    }

    private boolean hasMarkerProcessStatuses() {
        return !markerProcessStatuses.isEmpty();
    }
}
```

Add these helper methods near other private helpers:

```java
/**
 * 构建搜索筛选条件。
 */
private GisMapFilterCriteria searchCriteria(GisMapSearchBo query) {
    return new GisMapFilterCriteria(
        normalizeStringSet(query.getStatuses()),
        normalizeLongSet(query.getEnterpriseIds()),
        normalizeLongSet(query.getRiverIds()),
        normalizeStringSet(query.getDeviceHealthStatuses()),
        normalizeStringSet(query.getMarkerProcessStatuses())
    );
}

/**
 * 归一化字符串集合。
 */
private Set<String> normalizeStringSet(List<String> values) {
    if (values == null || values.isEmpty()) {
        return Set.of();
    }
    return values.stream()
        .filter(StringUtils::isNotBlank)
        .map(StringUtils::trim)
        .collect(Collectors.toSet());
}

/**
 * 归一化长整型集合。
 */
private Set<Long> normalizeLongSet(List<Long> values) {
    if (values == null || values.isEmpty()) {
        return Set.of();
    }
    return values.stream()
        .filter(value -> value != null)
        .collect(Collectors.toSet());
}

/**
 * 判断通用状态是否匹配。
 */
private boolean matchesCommonStatus(String status, GisMapFilterCriteria criteria) {
    return !criteria.hasStatuses() || criteria.statuses().contains(status);
}

/**
 * 判断企业筛选是否匹配。
 */
private boolean matchesEnterpriseFilter(Long enterpriseId, GisMapFilterCriteria criteria) {
    return !criteria.hasEnterpriseIds() || (enterpriseId != null && criteria.enterpriseIds().contains(enterpriseId));
}

/**
 * 判断河道筛选是否匹配。
 */
private boolean matchesRiverFilter(Long riverId, GisMapFilterCriteria criteria) {
    return !criteria.hasRiverIds() || (riverId != null && criteria.riverIds().contains(riverId));
}

/**
 * 判断设备健康状态是否匹配。
 */
private boolean matchesDeviceHealth(String healthStatus, GisMapFilterCriteria criteria) {
    return !criteria.hasDeviceHealthStatuses() || criteria.deviceHealthStatuses().contains(healthStatus);
}

/**
 * 判断标注处理状态是否匹配。
 */
private boolean matchesMarkerProcessStatus(String processStatus, GisMapFilterCriteria criteria) {
    return !criteria.hasMarkerProcessStatuses() || criteria.markerProcessStatuses().contains(processStatus);
}
```

- [ ] **Step 5: Wire search criteria into search methods**

Update `search(GisMapSearchBo bo)`:

```java
GisMapFilterCriteria criteria = searchCriteria(query);
```

Use the criteria when adding supported searches:

```java
addIfSupported(items, GisMapBizTypeEnum.ENTERPRISE, bizTypes, () -> searchEnterprises(keyword, includeDisabled, criteria));
addIfSupported(items, GisMapBizTypeEnum.OUTFALL, bizTypes, () -> searchOutfalls(keyword, includeDisabled, criteria));
addIfSupported(items, GisMapBizTypeEnum.EMERGENCY_POOL, bizTypes, () -> searchEmergencyPools(keyword, includeDisabled, criteria));
addIfSupported(items, GisMapBizTypeEnum.RIVER, bizTypes, () -> searchRivers(keyword, includeDisabled, criteria));
addIfSupported(items, GisMapBizTypeEnum.HYDRAULIC_FACILITY, bizTypes, () -> searchHydraulicFacilities(keyword, includeDisabled, criteria));
addIfSupported(items, GisMapBizTypeEnum.PIPELINE, bizTypes, () -> searchPipelines(keyword, includeDisabled, criteria));
addIfSupported(items, GisMapBizTypeEnum.PIPELINE_NODE, bizTypes, () -> searchPipelineNodes(keyword, includeDisabled, criteria));
addIfSupported(items, GisMapBizTypeEnum.MONITOR_DEVICE, bizTypes, () -> searchMonitorDevices(keyword, includeDisabled, criteria));
addIfSupported(items, GisMapBizTypeEnum.MARKER, bizTypes, () -> searchMarkers(keyword, includeDisabled, criteria));
```

Change each private search method signature to accept `GisMapFilterCriteria criteria`.

In each search stream, add the relevant filters before `map(...)`:

```java
.filter(item -> matchesCommonStatus(item.getStatus(), criteria))
```

Add object-specific filters:

```java
// enterprise
.filter(item -> matchesEnterpriseFilter(item.getEnterpriseId(), criteria))

// outfall
.filter(item -> matchesEnterpriseFilter(item.getEnterpriseId(), criteria))
.filter(item -> matchesRiverFilter(item.getRiverId(), criteria))

// emergency pool
.filter(item -> matchesEnterpriseFilter(item.getEnterpriseId(), criteria))

// river
.filter(item -> matchesRiverFilter(item.getRiverId(), criteria))

// hydraulic facility
.filter(item -> matchesRiverFilter(item.getRiverId(), criteria))

// monitor device
.filter(item -> matchesEnterpriseFilter(item.getEnterpriseId(), criteria))
.filter(item -> matchesDeviceHealth(item.getHealthStatus(), criteria))

// marker
.filter(item -> matchesEnterpriseFilter(item.getEnterpriseId(), criteria))
.filter(item -> matchesMarkerProcessStatus(item.getProcessStatus(), criteria))
```

For pipeline and pipeline node, apply only common status in this task.

- [ ] **Step 6: Run search filter tests to verify GREEN**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest#searchFiltersOutfallsByEnterpriseIds,GisMapServiceImplTest#searchFiltersMonitorDevicesByHealthStatus,GisMapServiceImplTest#searchFiltersMarkersByProcessStatus -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS, 3 tests pass.

- [ ] **Step 7: Run full map service test**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS, all `GisMapServiceImplTest` tests pass.

- [ ] **Step 8: Commit Task 2**

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java
git commit -m "实现GIS地图搜索高级筛选"
```

---

### Task 3: 地图图层数据高级筛选

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`

**Interfaces:**
- Consumes: Filter criteria helpers from Task 2.
- Produces: `GisMapServiceImpl#queryLayerData(GisMapLayerDataBo)` applies the same advanced filters to layer features.

- [ ] **Step 1: Write failing layer data status filter test**

Add this test after `queryLayerDataReturnsEnterpriseFeaturesInsideViewport`:

```java
@Test
void queryLayerDataFiltersEnterpriseFeaturesByStatuses() {
    when(layerConfigMapper.selectEnabledLayers()).thenReturn(List.of(layer("enterprise", "1")));
    GisEnterpriseVo enabled = enterprise(1L, "ENT-001", "启用企业");
    enabled.setLongitude(118.796877D);
    enabled.setLatitude(32.060255D);
    enabled.setStatus("0");
    GisEnterpriseVo disabled = enterprise(2L, "ENT-002", "禁用企业");
    disabled.setLongitude(118.796878D);
    disabled.setLatitude(32.060256D);
    disabled.setStatus("1");
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(enabled, disabled));
    GisMapLayerDataBo bo = viewportBo("enterprise");
    bo.setStatuses(List.of("1"));

    List<GisMapLayerDataVo> data = service.queryLayerData(bo);

    assertThat(data).hasSize(1);
    assertThat(data.getFirst().getFeatures()).extracting("featureId")
        .containsExactly("ENTERPRISE:2");
}
```

- [ ] **Step 2: Write failing layer data enterprise filter test**

Add this test after the status filter test:

```java
@Test
void queryLayerDataFiltersOutfallFeaturesByEnterpriseIds() {
    when(layerConfigMapper.selectEnabledLayers()).thenReturn(List.of(layer("outfall", "1")));
    GisOutfallVo matched = outfall(11L, "OF-011", "目标企业排口");
    matched.setEnterpriseId(1L);
    matched.setLongitude(118.796877D);
    matched.setLatitude(32.060255D);
    GisOutfallVo skipped = outfall(12L, "OF-012", "其他企业排口");
    skipped.setEnterpriseId(2L);
    skipped.setLongitude(118.796878D);
    skipped.setLatitude(32.060256D);
    when(outfallMapper.selectVoList(any())).thenReturn(List.of(matched, skipped));
    GisMapLayerDataBo bo = viewportBo("outfall");
    bo.setEnterpriseIds(List.of(1L));

    List<GisMapLayerDataVo> data = service.queryLayerData(bo);

    assertThat(data).hasSize(1);
    assertThat(data.getFirst().getFeatures()).extracting("featureId")
        .containsExactly("OUTFALL:11");
}
```

Add this helper near other private helper methods:

```java
private GisMapLayerDataBo viewportBo(String layerCode) {
    GisMapLayerDataBo bo = new GisMapLayerDataBo();
    bo.setLayerCodes(List.of(layerCode));
    bo.setMinLongitude(118D);
    bo.setMinLatitude(32D);
    bo.setMaxLongitude(119D);
    bo.setMaxLatitude(33D);
    return bo;
}
```

- [ ] **Step 3: Run layer filter tests to verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest#queryLayerDataFiltersEnterpriseFeaturesByStatuses,GisMapServiceImplTest#queryLayerDataFiltersOutfallFeaturesByEnterpriseIds -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because layer data does not apply advanced filters.

- [ ] **Step 4: Add layer criteria builder**

In `GisMapServiceImpl.java`, add:

```java
/**
 * 构建图层数据筛选条件。
 */
private GisMapFilterCriteria layerDataCriteria(GisMapLayerDataBo query) {
    return new GisMapFilterCriteria(
        normalizeStringSet(query.getStatuses()),
        normalizeLongSet(query.getEnterpriseIds()),
        normalizeLongSet(query.getRiverIds()),
        normalizeStringSet(query.getDeviceHealthStatuses()),
        normalizeStringSet(query.getMarkerProcessStatuses())
    );
}
```

- [ ] **Step 5: Wire layer criteria into queryLayerFeatures**

At the top of `queryLayerFeatures(GisMapLayerConfigVo layer, GisMapLayerDataBo query)`, add:

```java
GisMapFilterCriteria criteria = layerDataCriteria(query);
```

For each branch stream, add the same filters used by search before mapping to `GisMapFeatureVo`. For example:

```java
.filter(item -> matchesCommonStatus(item.getStatus(), criteria))
.filter(item -> matchesEnterpriseFilter(item.getEnterpriseId(), criteria))
```

Use the same business mapping as Task 2:

- Enterprise: common status + enterprise filter.
- Outfall: common status + enterprise filter + river filter.
- Emergency pool: common status + enterprise filter.
- River: common status + river filter.
- Hydraulic facility: common status + river filter.
- Pipeline and pipeline node: common status.
- Monitor device: common status + enterprise filter + device health filter.
- Marker: existing `canAccessMarker` + common status + enterprise filter + marker process status.

- [ ] **Step 6: Run layer filter tests to verify GREEN**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest#queryLayerDataFiltersEnterpriseFeaturesByStatuses,GisMapServiceImplTest#queryLayerDataFiltersOutfallFeaturesByEnterpriseIds -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS, 2 tests pass.

- [ ] **Step 7: Run map service and policy tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS, both test classes pass.

- [ ] **Step 8: Commit Task 3**

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java
git commit -m "实现GIS地图图层高级筛选"
```

---

### Task 4: 文档复盘和最终回归

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: Task 1-3 commits and verification output.
- Produces: 第 11 步台账、全局变更和 skill 复盘收口。

- [ ] **Step 1: Run final regression**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapSearchPolicyTest,GisMapFeatureDetailPolicyTest,GisMapFavoritePolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisMarkerServiceImplTest,GisMarkerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS, listed GIS map and marker tests pass.

- [ ] **Step 2: Update global design change log**

In `docs/superpowers/GIS-DESIGN-CHANGES.md`, update `GIS-CHANGE-0033`:

- Replace status `🔄 处理中` with `✅ 已处理`.
- Replace result text with implementation commits and final regression result.

Use this result text pattern:

```md
已扩展 `GisMapSearchBo` 和 `GisMapLayerDataBo` 高级筛选字段，并在 `GisMapServiceImpl` 的搜索和图层数据路径统一应用通用状态、企业、河道、设备健康状态和标注处理状态筛选；保持旧接口兼容，不新增 `/gis/map/search/advanced`，不修改前端地图代码；最终回归 `<测试类列表>` 通过
```

- [ ] **Step 3: Update phase2 ledger**

In `docs/superpowers/gis-phase2/README.md`:

- Add plan index row for `docs/superpowers/plans/2026-06-22-gis-phase2-map-advanced-filter.md`.
- Update overall backend status to `✅ 当前范围已完成`.
- Update overall acceptance status to `✅ 后端当前范围已完成`.
- Update 第 11 步 row:
  - `设计/计划` includes both design and plan links.
  - `实现提交` uses actual commit hashes from Task 1-3.
  - `验证记录` uses final regression output.
  - `状态` becomes `✅ 已完成`.
- Add acceptance record row with the exact final regression command and output summary.

- [ ] **Step 4: Update GIS skill progress**

In `.codex/skills/gis/SKILL.md`, append to `## 当前进度`:

```md
- 2026-06-22：GIS 二期第 11 步地图高级筛选后端能力完成；扩展 `/gis/map/search` 和 `/gis/map/layer-data` 参数，支持按通用状态、企业、河道、设备健康状态和标注处理状态过滤搜索结果和图层数据；本步不新增独立高级筛选路由，不修改前端地图代码。
```

If implementation reveals a durable caveat, add it to `## 已知问题`; otherwise do not add noise.

- [ ] **Step 5: Append pitfalls retrospective**

Append this four-part retrospective to `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`:

```md
## 2026-06-22 地图高级筛选接口复用

**现象**：二期需求列出 `GET /gis/map/search/advanced`，但现有后端已经有 `/gis/map/search` 和 `/gis/map/layer-data`，直接新增独立高级筛选路由会造成搜索和图层数据筛选口径重复。

**根因**：地图搜索结果列表和地图图层展示都依赖同一批业务对象筛选条件；如果拆成两个不同筛选实现，后续人工前端接入时容易出现列表命中但地图图层不显示，或地图图层显示但搜索列表缺失。

**解决方案**：第 11 步选择扩展现有 BO 参数，并在 `GisMapServiceImpl` 内使用统一筛选条件辅助方法，同时作用于搜索路径和图层数据路径；不新增 `/gis/map/search/advanced`。

**相关文件**：`GisMapSearchBo.java`、`GisMapLayerDataBo.java`、`GisMapServiceImpl.java`、`GisMapServiceImplTest.java`、`GisMapSearchPolicyTest.java`
```

- [ ] **Step 6: Run documentation and diff checks**

Run:

```bash
rg -n "TBD|TODO|待定|implement later|本次提交|待提交|待实施" docs/superpowers/gis-phase2/README.md docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/specs/2026-06-22-gis-phase2-map-advanced-filter-design.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git diff --check
```

Expected:

- `rg` has no matches after task completion.
- `git diff --check` has no output.

- [ ] **Step 7: Commit Task 4**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase2/README.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "收口GIS地图高级筛选文档"
```
