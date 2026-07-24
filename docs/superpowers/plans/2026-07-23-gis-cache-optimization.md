# GIS缓存优化 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为 GIS 后端读多写少和高频读取链路增加可失效、权限安全的 Spring Cache / Redis 缓存。

**Architecture:** 先新增 GIS 模块本地缓存常量和专用缓存服务，所有 `@Cacheable` 放在被其他 Bean 调用的 public 方法上，避免 self-invocation 失效。配置、指标、预警规则和图层基础列表走 Spring Cache；看板和地图周边候选池使用短 TTL，并把用户/数据权限范围纳入缓存 key 或保留实时查询。所有写操作在事务提交后通过 `@CacheEvict` 或 `CacheUtils.clear(...)` 失效。

**Tech Stack:** JDK 25、Spring Boot Cache、Redisson Spring Cache、Caffeine 本地一级缓存、MyBatis-Plus、JUnit 5、Mockito。

## Global Constraints

- GIS 后端变更只在 `ruoyi-modules/ruoyi-gis` 中完成，除非必须新增公共常量。
- 不新增数据库表，不修改现有 `gis_` 表结构。
- 不修改 GIS 前端、真实地图、Mars3D/Cesium 或地图展示文件。
- 不恢复已下线的 `gis_map_layer_config`、`/gis/map/layers`、`/gis/map/layer-data`、地图收藏或图层收藏入口。
- Java 类注释添加 `@author Liu Hao`，新增字段和方法保持 JavaDoc。
- 不给普通 CRUD 分页、日志列表、数据权限敏感的全局详情查询直接加全局缓存。
- 涉及 `GisDeptDataPermissionMapper` 的结果缓存，key 必须包含当前用户/权限范围，或只缓存不含权限语义的基础字典/配置数据。
- Maven 验证使用 JDK 25。

---

## File Structure

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/constant/GisCacheNames.java`：集中维护 GIS 缓存名称、TTL 和容量策略。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisDeviceAccessConfigCacheService.java`：缓存 HTTP 接入配置编号到配置 ID。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisDeviceMetricConfigCacheService.java`：缓存设备品牌型号的启用指标配置。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisWarningRuleCacheService.java`：缓存启用指标预警规则和设备状态预警规则。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisLayerCacheService.java`：缓存已发布基础图层，不缓存用户偏好合并结果。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisMapNearbyCandidateCacheService.java`：缓存地图周边候选池，key 必须包含用户 ID 和请求类型集合。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHttpDeviceAccessConfigResolver.java`：改为读取接入配置缓存服务。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisGenericHttpJsonUploadAdapter.java`：改为读取设备和指标缓存服务。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`：改为读取指标缓存服务。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java`：改为读取预警规则缓存服务。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceStatusWarningEvaluateServiceImpl.java`：改为读取设备状态预警规则缓存服务。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceAccessConfigServiceImpl.java`：接入配置增删改后清理接入配置缓存。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceMetricConfigServiceImpl.java`：指标配置增删改后清理指标缓存。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRuleServiceImpl.java`：预警规则增删改和状态变更后清理规则缓存。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisLayerServiceImpl.java`：图层配置增删改、可见状态、发布状态、发布导入后清理图层基础缓存；已发布图层读取缓存后再合并当前用户偏好。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDashboardServiceImpl.java`：看板查询加短 TTL 缓存或拆出缓存门面，key 包含查询条件。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`：`nearby` 候选池读取短 TTL 缓存，详情、关联、检索保持实时查询。
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisCachePolicyTest.java`：缓存常量、TTL 策略、禁止缓存敏感方法的静态契约。
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/cache/GisDeviceAccessConfigCacheServiceTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/cache/GisDeviceMetricConfigCacheServiceTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/cache/GisWarningRuleCacheServiceTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisLayerServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDashboardServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify docs after implementation: `docs/superpowers/GIS-DESIGN-CHANGES.md`、`docs/superpowers/gis-phase3/README.md`、`.codex/skills/gis/SKILL.md`、`docs/superpowers/GIS-INTEGRATION-PITFALLS.md`。

### Task 1: 缓存命名与静态策略

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/constant/GisCacheNames.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisCachePolicyTest.java`

**Interfaces:**
- Produces: `GisCacheNames.GIS_DEVICE_ACCESS_CONFIG`、`GIS_DEVICE_METRIC_CONFIG`、`GIS_WARNING_RULE`、`GIS_LAYER_BASE`、`GIS_DASHBOARD_SHORT`、`GIS_MAP_NEARBY_CANDIDATE`。

- [ ] **Step 1: Write failing cache policy test**

Add `GisCachePolicyTest` assertions:

```java
assertThat(GisCacheNames.GIS_DEVICE_ACCESS_CONFIG).isEqualTo("gis:device_access_config#30m#10m#200");
assertThat(GisCacheNames.GIS_DEVICE_METRIC_CONFIG).isEqualTo("gis:device_metric_config_v2#30m#10m#1000");
assertThat(GisCacheNames.GIS_WARNING_RULE).isEqualTo("gis:warning_rule_v2#10m#5m#1000");
assertThat(GisCacheNames.GIS_LAYER_BASE).isEqualTo("gis:layer_base_v2#10m#5m#100");
assertThat(GisCacheNames.GIS_DASHBOARD_SHORT).isEqualTo("gis:dashboard_short_v2#30s#0#500#0");
assertThat(GisCacheNames.GIS_MAP_NEARBY_CANDIDATE).isEqualTo("gis:map_nearby_candidate_v2#2m#0#500#0");
```

- [ ] **Step 2: Run test to verify failure**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisCachePolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `GisCacheNames` does not exist.

- [ ] **Step 3: Implement cache constants**

Create `GisCacheNames` as a final utility class with public `static final String` constants. Keep the class in `org.dromara.gis.constant` to avoid changing `ruoyi-common`.

- [ ] **Step 4: Run test to verify pass**

Run the same Maven command. Expected: PASS.

### Task 2: 接入配置与指标配置缓存

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisDeviceAccessConfigCacheService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisDeviceMetricConfigCacheService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHttpDeviceAccessConfigResolver.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisGenericHttpJsonUploadAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceAccessConfigServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceMetricConfigServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/cache/GisDeviceAccessConfigCacheServiceTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/cache/GisDeviceMetricConfigCacheServiceTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisGenericHttpJsonUploadAdapterTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java`

**Interfaces:**
- Produces: `Long resolveEnabledHttpConfigId(String configCode)` with `@Cacheable(cacheNames = GisCacheNames.GIS_DEVICE_ACCESS_CONFIG, key = "#configCode", condition = "T(org.dromara.common.core.utils.StringUtils).isNotBlank(#configCode)")`。
- Produces: `List<GisDeviceMetricConfigVo> selectEnabledByDeviceBrandModel(GisMonitorDeviceVo device)` with cache key `deviceBrand + ':' + deviceModel`。
- Produces: `GisDeviceMetricConfigVo selectEnabledByBrandModelAndMetricCode(String brand, String model, String metricCode)` with cache key `brand + ':' + model + ':' + metricCode`。
- Produces: `void clearAll()` methods using `CacheUtils.clear(...)` for write-service invalidation.

- [ ] **Step 1: Write failing cache service tests**

Access config test:

```java
when(accessConfigMapper.selectEnabledByConfigCode("HTTP_GENERIC_JSON")).thenReturn(configVo(100L));
assertThat(cacheService.resolveEnabledHttpConfigId("HTTP_GENERIC_JSON")).isEqualTo(100L);
verify(accessConfigMapper).selectEnabledByConfigCode("HTTP_GENERIC_JSON");
```

Metric config test:

```java
when(metricConfigMapper.selectEnabledByDeviceBrandModel(device("SCJ", "RTU01"))).thenReturn(List.of(metric("FLOW")));
assertThat(cacheService.selectEnabledByDeviceBrandModel(device("SCJ", "RTU01"))).hasSize(1);
verify(metricConfigMapper).selectEnabledByDeviceBrandModel(any());
```

- [ ] **Step 2: Run tests to verify failure**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisDeviceAccessConfigCacheServiceTest,GisDeviceMetricConfigCacheServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because cache services do not exist.

- [ ] **Step 3: Implement cache services and wire consumers**

Move mapper reads behind the two cache services. Update:

- `GisHttpDeviceAccessConfigResolver.resolveId(...)` to call `accessConfigCacheService.resolveEnabledHttpConfigId(configCode)`.
- `GisGenericHttpJsonUploadAdapter.writeConfiguredMetrics(...)` to call `metricConfigCacheService.selectEnabledByDeviceBrandModel(device)`.
- `GisMonitorDataWriteServiceImpl.requireMetric(...)` to call `metricConfigCacheService.selectEnabledByBrandModelAndMetricCode(...)` when `metricConfigId == null`; keep direct `selectVoById(metricConfigId)` for explicit ID path.

- [ ] **Step 4: Add invalidation on writes**

After successful `insertByBo`、`updateByBo`、`deleteWithValidByIds` in `GisDeviceAccessConfigServiceImpl`, call `accessConfigCacheService.clearAll()`.

After successful `insertByBo`、`updateByBo`、`deleteWithValidByIds` in `GisDeviceMetricConfigServiceImpl`, call `metricConfigCacheService.clearAll()`.

- [ ] **Step 5: Run affected tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisDeviceAccessConfigCacheServiceTest,GisDeviceMetricConfigCacheServiceTest,GisGenericHttpJsonUploadAdapterTest,GisMonitorDataWriteServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

### Task 3: 预警规则缓存

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisWarningRuleCacheService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningEvaluateServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceStatusWarningEvaluateServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRuleServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/cache/GisWarningRuleCacheServiceTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusWarningEvaluateServiceImplTest.java`

**Interfaces:**
- Produces: `List<GisWarningRuleVo> selectEnabledMetricRules(String metricCode)` with key `"'metric:' + #metricCode"`。
- Produces: `List<GisWarningRuleVo> selectEnabledDeviceStatusRules(String conditionType)` with key `"'deviceStatus:' + #conditionType"`。
- Produces: `void clearAll()` for rule write invalidation.

- [ ] **Step 1: Write failing warning rule cache tests**

Assert cache service delegates to mapper and normalizes `null` mapper results to `List.of()`:

```java
when(ruleMapper.selectEnabledMetricRules("FLOW")).thenReturn(List.of(rule("FLOW")));
assertThat(cacheService.selectEnabledMetricRules("FLOW")).hasSize(1);
when(ruleMapper.selectEnabledDeviceStatusRules("OFFLINE")).thenReturn(null);
assertThat(cacheService.selectEnabledDeviceStatusRules("OFFLINE")).isEmpty();
```

- [ ] **Step 2: Run test to verify failure**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisWarningRuleCacheServiceTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because cache service does not exist.

- [ ] **Step 3: Implement service and wire evaluators**

Replace direct `ruleMapper.selectEnabledMetricRules(...)` in `GisWarningEvaluateServiceImpl` and direct `ruleMapper.selectEnabledDeviceStatusRules(...)` in `GisDeviceStatusWarningEvaluateServiceImpl` with `GisWarningRuleCacheService`.

- [ ] **Step 4: Add invalidation on rule writes**

In `GisWarningRuleServiceImpl`, clear warning rule cache after successful `insertByBo`、`updateByBo`、`updateStatus`、`deleteWithValidByIds`.

- [ ] **Step 5: Run affected tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisWarningRuleCacheServiceTest,GisWarningServiceImplTest,GisDeviceStatusWarningEvaluateServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

### Task 4: 已发布图层基础缓存

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisLayerCacheService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisLayerServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisLayerServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisLayerPreferencePolicyTest.java`

**Interfaces:**
- Produces: `List<GisLayerVo> selectPublishedBaseLayers()` with `@Cacheable(cacheNames = GisCacheNames.GIS_LAYER_BASE, key = "'published'")`。
- Keeps: `GisLayerServiceImpl.queryPublishedLayers()` returns base cached layers plus current user preference overlay.

- [ ] **Step 1: Write failing layer tests**

Add a test where `layerCacheService.selectPublishedBaseLayers()` returns one layer and `preferenceMapper.selectByUserIdAndLayerCode(...)` returns `visible=false`; assert `queryPublishedLayers()` returns the layer with current user preference applied.

- [ ] **Step 2: Run tests to verify failure**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisLayerServiceImplTest,GisLayerPreferencePolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL until service constructor and test wiring are updated.

- [ ] **Step 3: Implement base layer cache**

Create `GisLayerCacheService` around `layerMapper.selectPublishedLayers()`. In `queryPublishedLayers()`, clone or map returned VO objects before applying user preference so cached objects are not mutated by user-specific state.

- [ ] **Step 4: Add invalidation**

Clear `GIS_LAYER_BASE` after successful `insertByBo`、`updateByBo`、`updateVisible`、`updatePublished`、`deleteWithValidByIds` and after publish/import methods that write `gis_layer`.

- [ ] **Step 5: Run affected tests**

Run the same Maven command. Expected: PASS.

### Task 5: 看板短 TTL 缓存

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDashboardServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDashboardServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisCachePolicyTest.java`

**Interfaces:**
- Produces cache keys built from `deptId`、`deviceType` and dashboard method name.
- Keeps TTL at `30s` and local cache disabled via `GIS_DASHBOARD_SHORT = "gis:dashboard_short_v2#30s#0#500#0"`；列表型缓存值必须通过 `GisCacheListValue<T>` 包装，不能直接把 `List` 作为 Redis value 根节点。

- [ ] **Step 1: Add policy test for short TTL**

Add assertions that dashboard cache uses `#30s` and `#0` local-cache flag. Add source scan assertion that no `@Cacheable` is added directly to ordinary CRUD `queryPageList` methods.

- [ ] **Step 2: Decide implementation shape**

Use a dedicated public cached helper only if self-invocation would otherwise bypass Spring Cache. If keeping everything in `GisDashboardServiceImpl`, split a `GisDashboardCacheService` rather than annotating private methods.

- [ ] **Step 3: Implement cached methods**

Cache stable chart methods: `summary`、`warningLevel`、`warningTrend`、`deviceStatus`、`drainageRank`、`mapStatus` with keys including normalized query fields. Keep `realtimeEvents` uncached unless product accepts a 15-30 second delay; if cached, use same short TTL and include query fields.

- [ ] **Step 4: Run dashboard tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisDashboardServiceImplTest,GisCachePolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

### Task 6: 地图周边候选池短 TTL 缓存

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/cache/GisMapNearbyCandidateCacheService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapNearbyPolicyTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisCachePolicyTest.java`

**Interfaces:**
- Produces: `List<GisMapSearchItemVo> queryCandidates(List<String> bizTypes, boolean includeDisabled, Long userId)`。
- Key must include `userId`、normalized `bizTypes`、`includeDisabled`。
- Keeps: `queryNearby(...)` distance calculation and explicit center priority unchanged.

- [ ] **Step 1: Write failing nearby cache tests**

Add a test that calls `queryNearby` twice with the same `bizTypes/includeDisabled/userId` and verifies candidate service is called twice only if no caching proxy exists in the unit test; for unit isolation, assert `GisMapServiceImpl` delegates candidate loading to `GisMapNearbyCandidateCacheService` once per `queryNearby` call.

- [ ] **Step 2: Add policy test for permission-safe key**

Source-scan `GisMapNearbyCandidateCacheService` and assert the cache key contains `userId`. Source-scan `GisMapServiceImpl` to ensure `/feature-detail`、`relations` and `search` are not annotated with `@Cacheable`.

- [ ] **Step 3: Implement candidate cache service**

Move the existing candidate-loading logic from `GisMapServiceImpl.queryNearbyCandidates(...)` into the cache service. Keep all coordinate validation and distance calculation in `GisMapServiceImpl`.

- [ ] **Step 4: Wire user ID into nearby candidate lookup**

In `GisMapServiceImpl.queryNearby(...)`, resolve current user ID with `LoginHelper.getUserId()` when login context exists. For test contexts without login, pass `0L` and document that production requests are authenticated by `@SaCheckPermission("gis:map:query")`.

- [ ] **Step 5: Run map tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapNearbyPolicyTest,GisCachePolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

### Task 7: 文档收口与最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: completed cache implementation and passing verification.
- Produces: design change record, phase台账 record, and pitfall note for permission-safe caching.

- [ ] **Step 1: Update design change log**

Add a 2026-07-23 entry: GIS 后端新增接入配置、指标配置、预警规则、图层基础列表缓存，并为看板/周边候选池使用短 TTL 权限安全缓存。

- [ ] **Step 2: Update phase README and skill progress**

Mark cache optimization as completed only after target tests pass. Add known issue: 不得给数据权限敏感的 `queryById/queryPageList` 做全局 ID/page 缓存。

- [ ] **Step 3: Add pitfall entry**

Append to `GIS-INTEGRATION-PITFALLS.md` with format: 现象 → 根因 → 解决方案 → 相关文件。Pitfall topic: Spring Cache self-invocation and GIS data permission key leakage.

- [ ] **Step 4: Run final verification**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisCachePolicyTest,GisDeviceAccessConfigCacheServiceTest,GisDeviceMetricConfigCacheServiceTest,GisWarningRuleCacheServiceTest,GisGenericHttpJsonUploadAdapterTest,GisMonitorDataWriteServiceImplTest,GisWarningServiceImplTest,GisDeviceStatusWarningEvaluateServiceImplTest,GisLayerServiceImplTest,GisDashboardServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisLayerPreferencePolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
git diff --check
```

Expected: all target tests PASS, compile SUCCESS, `git diff --check` has no output.
