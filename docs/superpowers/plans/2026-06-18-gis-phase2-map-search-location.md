# GIS Phase2 Map Search Location Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 建成 GIS 二期第 2 步地图全要素关键词检索、分组结果、点击定位、高亮和基础摘要联动。

**Architecture:** 后端继续在 `ruoyi-modules/ruoyi-gis` 扩展 `GisMapController` 与 `IGisMapService`，新增统一检索 BO/VO，并在 `GisMapServiceImpl` 中按 8 类业务对象聚合检索结果。前端继续扩展 `nanda-gis-web/apps/web-antd/src/api/gis/map` 和 `views/gisControl/home`，新增搜索 composable 与搜索面板，复用第 1 步地图要素结构完成定位、高亮和摘要联动。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、RuoYi `BaseMapperPlus`、JUnit 5、Mockito、Vue 3、TypeScript、Vben Admin 5、Ant Design Vue、Vitest、Mars3D。

## Global Constraints

- GIS 后端业务代码必须放在 `ruoyi-modules/ruoyi-gis`。
- GIS 前端业务代码必须放在 `nanda-gis-web/apps/web-antd/src/api/gis` 与 `nanda-gis-web/apps/web-antd/src/views/gisControl`。
- 开发 GIS 相关业务时表名前缀必须为 `gis_`；本步不新增数据表。
- 所有 Java 类注释添加 `@author Liu Hao`，属性和方法使用 JavaDoc 注释。
- Git 提交信息后面的描述尽量使用中文，避免使用英文描述。
- 不实现完整业务详情弹窗标签页，只联动第 1 步已有基础摘要。
- 不实现高级筛选面板、收藏定位、测距、测面积、周边设施、拓扑关系和移动端标注。
- 不引入 Elasticsearch 或专门搜索引擎；本步使用数据库查询和后端聚合。
- 不变更一期业务保存链路，不恢复统一空间要素同步服务。
- 不修改 `ruoyi-common/ruoyi-common-bom/pom.xml`。
- 后端目标测试可能被既有 `GisAuditLogServiceTest`、`GisExcelImportServiceTest` 抽象类实例化基线阻塞；记录阻塞，不为本步扩大修复范围。
- 前端全量 typecheck 存在既有 `src/components/map/map_3d/data.tsx` 基线错误；本步用 GIS 相关 Vitest 和过滤 typecheck 验收新增路径。

---

## File Structure

### Backend

- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapSearchBo.java`
  接收 `/gis/map/search` 查询参数：`keyword`、`bizTypes`、`limit`、`includeDisabled`。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapSearchItemVo.java`
  单条地图检索结果，字段兼容 `GisMapFeatureVo` 并增加 `located`。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapSearchGroupVo.java`
  按业务类型分组的检索结果。
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapSearchResultVo.java`
  地图检索响应根对象。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java`
  新增 `GisMapSearchResultVo search(GisMapSearchBo bo)`。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
  新增关键词检索、分组、limit 裁剪、缺坐标 located 计算。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`
  新增 `GET /gis/map/search`，权限 `gis:map:query`。
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSearchPolicyTest.java`
  策略测试接口路径、权限码、VO 字段和 JavaDoc 基线。
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
  增加检索行为测试。

### Frontend

- Modify: `nanda-gis-web/apps/web-antd/src/api/gis/map/model.d.ts`
  增加地图检索请求与响应类型。
- Modify: `nanda-gis-web/apps/web-antd/src/api/gis/map/index.ts`
  增加 `getGisMapSearch(params)`。
- Create: `nanda-gis-web/apps/web-antd/src/views/gisControl/home/use-gis-map-search.ts`
  封装搜索状态、请求、清空、选择结果和错误状态。
- Create: `nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/map-search-panel.vue`
  搜索框、分组结果、空状态、缺坐标状态和定位入口。
- Modify: `nanda-gis-web/apps/web-antd/src/views/gisControl/home/index.vue`
  接入搜索面板，补充搜索结果定位、高亮 graphic 和摘要联动。
- Modify: `nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-api.test.ts`
  增加 `/gis/map/search` API 断言。
- Create: `nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-search-composable.test.ts`
  测试搜索 composable。
- Create: `nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-search-panel.test.ts`
  源码断言搜索面板关键交互。

### Documentation

- Modify: `docs/superpowers/gis-phase2/README.md`
  更新第 2 步计划、实现提交和验证结果。
- Modify: `.codex/skills/gis/SKILL.md`
  完成后追加当前进度与已知问题。
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
  完成后追加四段式复盘。

---

### Task 1: Backend Search Model and Service Behavior

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapSearchBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapSearchItemVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapSearchGroupVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapSearchResultVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`

**Interfaces:**
- Consumes: existing `GisMapBizTypeEnum#getCode()`、`getInfo()`、`getLayerCode()` and existing GIS mappers.
- Produces: `GisMapSearchResultVo search(GisMapSearchBo bo)` on `IGisMapService`.
- Produces: `GisMapSearchItemVo` with `featureId`、`bizType`、`bizId`、`layerCode`、`name`、`code`、`status`、`longitude`、`latitude`、`geometryType`、`geometry`、`located`、`summary`.

- [ ] **Step 1: Add failing service tests**

Add these tests to `GisMapServiceImplTest` before the helper methods:

```java
@Test
void searchGroupsEnabledEnterpriseResultsAndMarksLocated() {
    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseId(1L);
    enterprise.setEnterpriseCode("ENT-001");
    enterprise.setEnterpriseName("测试企业");
    enterprise.setLongitude(118.796877D);
    enterprise.setLatitude(32.060255D);
    enterprise.setStatus("0");
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(enterprise));
    when(outfallMapper.selectVoList(any())).thenReturn(List.of());
    when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
    when(riverMapper.selectVoList(any())).thenReturn(List.of());
    when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
    when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
    GisMapSearchBo bo = new GisMapSearchBo();
    bo.setKeyword("测试");

    GisMapSearchResultVo result = service.search(bo);

    assertThat(result.getKeyword()).isEqualTo("测试");
    assertThat(result.getTotal()).isEqualTo(1L);
    assertThat(result.getGroups()).hasSize(1);
    assertThat(result.getGroups().getFirst().getBizType()).isEqualTo("ENTERPRISE");
    assertThat(result.getGroups().getFirst().getItems()).hasSize(1);
    assertThat(result.getGroups().getFirst().getItems().getFirst().getFeatureId()).isEqualTo("ENTERPRISE:1");
    assertThat(result.getGroups().getFirst().getItems().getFirst().getLocated()).isTrue();
}

@Test
void searchReturnsUnlocatedResultWhenCoordinateMissing() {
    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseId(2L);
    enterprise.setEnterpriseCode("ENT-002");
    enterprise.setEnterpriseName("缺坐标企业");
    enterprise.setStatus("0");
    when(enterpriseMapper.selectVoList(any())).thenReturn(List.of(enterprise));
    when(outfallMapper.selectVoList(any())).thenReturn(List.of());
    when(emergencyPoolMapper.selectVoList(any())).thenReturn(List.of());
    when(riverMapper.selectVoList(any())).thenReturn(List.of());
    when(hydraulicFacilityMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineMapper.selectVoList(any())).thenReturn(List.of());
    when(pipelineNodeMapper.selectVoList(any())).thenReturn(List.of());
    when(monitorDeviceMapper.selectVoList(any())).thenReturn(List.of());
    GisMapSearchBo bo = new GisMapSearchBo();
    bo.setKeyword("缺坐标");

    GisMapSearchResultVo result = service.search(bo);

    assertThat(result.getTotal()).isEqualTo(1L);
    assertThat(result.getGroups().getFirst().getItems().getFirst().getLocated()).isFalse();
    assertThat(result.getGroups().getFirst().getItems().getFirst().getName()).isEqualTo("缺坐标企业");
}

@Test
void searchRejectsBlankKeyword() {
    GisMapSearchBo bo = new GisMapSearchBo();
    bo.setKeyword(" ");

    assertThatThrownBy(() -> service.search(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessageContaining("检索关键词不能为空");
}
```

Add imports if missing:

```java
import org.dromara.common.core.exception.ServiceException;
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
```

- [ ] **Step 2: Run tests and verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL at compile because `GisMapSearchBo`、`GisMapSearchResultVo` or `service.search(...)` does not exist.

- [ ] **Step 3: Create search BO**

Create `GisMapSearchBo.java`:

```java
package org.dromara.gis.domain.bo;

import lombok.Data;

import java.util.List;

/**
 * GIS地图检索查询对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapSearchBo {

    /**
     * 检索关键词。
     */
    private String keyword;

    /**
     * 业务类型列表。
     */
    private List<String> bizTypes;

    /**
     * 结果数量上限。
     */
    private Integer limit;

    /**
     * 是否包含禁用数据。
     */
    private Boolean includeDisabled;
}
```

- [ ] **Step 4: Create search VO classes**

Create `GisMapSearchItemVo.java`:

```java
package org.dromara.gis.domain.vo;

import lombok.Data;

import java.util.Map;

/**
 * GIS地图检索结果项。
 *
 * @author Liu Hao
 */
@Data
public class GisMapSearchItemVo {

    /**
     * 地图要素ID。
     */
    private String featureId;

    /**
     * 业务类型。
     */
    private String bizType;

    /**
     * 业务ID。
     */
    private Long bizId;

    /**
     * 图层编码。
     */
    private String layerCode;

    /**
     * 名称。
     */
    private String name;

    /**
     * 编码。
     */
    private String code;

    /**
     * 状态。
     */
    private String status;

    /**
     * 经度。
     */
    private Double longitude;

    /**
     * 纬度。
     */
    private Double latitude;

    /**
     * 几何类型。
     */
    private String geometryType;

    /**
     * 几何数据。
     */
    private String geometry;

    /**
     * 是否可定位。
     */
    private Boolean located;

    /**
     * 摘要信息。
     */
    private Map<String, Object> summary;
}
```

Create `GisMapSearchGroupVo.java`:

```java
package org.dromara.gis.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * GIS地图检索分组结果。
 *
 * @author Liu Hao
 */
@Data
public class GisMapSearchGroupVo {

    /**
     * 业务类型。
     */
    private String bizType;

    /**
     * 业务类型名称。
     */
    private String bizTypeName;

    /**
     * 结果数量。
     */
    private Long count;

    /**
     * 结果项列表。
     */
    private List<GisMapSearchItemVo> items;
}
```

Create `GisMapSearchResultVo.java`:

```java
package org.dromara.gis.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * GIS地图检索响应对象。
 *
 * @author Liu Hao
 */
@Data
public class GisMapSearchResultVo {

    /**
     * 检索关键词。
     */
    private String keyword;

    /**
     * 总结果数量。
     */
    private Long total;

    /**
     * 分组结果。
     */
    private List<GisMapSearchGroupVo> groups;
}
```

- [ ] **Step 5: Extend service interface**

Modify `IGisMapService.java` imports and method:

```java
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;
```

Add:

```java
/**
 * 检索地图要素。
 *
 * @param bo 检索条件
 * @return 检索结果
 */
GisMapSearchResultVo search(GisMapSearchBo bo);
```

- [ ] **Step 6: Implement minimal backend search**

Modify `GisMapServiceImpl.java`.

Add imports:

```java
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapSearchGroupVo;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;
```

Add constants:

```java
private static final int DEFAULT_SEARCH_LIMIT = 50;
private static final int MAX_SEARCH_LIMIT = 100;
```

Add public method:

```java
@Override
public GisMapSearchResultVo search(GisMapSearchBo bo) {
    GisMapSearchBo query = bo == null ? new GisMapSearchBo() : bo;
    String keyword = StringUtils.trim(query.getKeyword());
    if (StringUtils.isBlank(keyword)) {
        throw new ServiceException("检索关键词不能为空");
    }
    int limit = normalizeSearchLimit(query.getLimit());
    boolean includeDisabled = Boolean.TRUE.equals(query.getIncludeDisabled());
    Set<String> bizTypes = query.getBizTypes() == null || query.getBizTypes().isEmpty()
        ? Set.of()
        : query.getBizTypes().stream().filter(StringUtils::isNotBlank).collect(Collectors.toSet());
    List<GisMapSearchItemVo> items = new ArrayList<>();
    addIfSupported(items, GisMapBizTypeEnum.ENTERPRISE, bizTypes, () -> searchEnterprises(keyword, includeDisabled));
    addIfSupported(items, GisMapBizTypeEnum.OUTFALL, bizTypes, () -> searchOutfalls(keyword, includeDisabled));
    addIfSupported(items, GisMapBizTypeEnum.EMERGENCY_POOL, bizTypes, () -> searchEmergencyPools(keyword, includeDisabled));
    addIfSupported(items, GisMapBizTypeEnum.RIVER, bizTypes, () -> searchRivers(keyword, includeDisabled));
    addIfSupported(items, GisMapBizTypeEnum.HYDRAULIC_FACILITY, bizTypes, () -> searchHydraulicFacilities(keyword, includeDisabled));
    addIfSupported(items, GisMapBizTypeEnum.PIPELINE, bizTypes, () -> searchPipelines(keyword, includeDisabled));
    addIfSupported(items, GisMapBizTypeEnum.PIPELINE_NODE, bizTypes, () -> searchPipelineNodes(keyword, includeDisabled));
    addIfSupported(items, GisMapBizTypeEnum.MONITOR_DEVICE, bizTypes, () -> searchMonitorDevices(keyword, includeDisabled));
    List<GisMapSearchItemVo> capped = items.size() > limit ? items.subList(0, limit) : items;
    GisMapSearchResultVo result = new GisMapSearchResultVo();
    result.setKeyword(keyword);
    result.setTotal((long) capped.size());
    result.setGroups(groupSearchItems(capped));
    return result;
}
```

Add helpers:

```java
private void addIfSupported(List<GisMapSearchItemVo> target, GisMapBizTypeEnum bizType, Set<String> bizTypes, java.util.function.Supplier<List<GisMapSearchItemVo>> supplier) {
    if (!bizTypes.isEmpty() && !bizTypes.contains(bizType.getCode())) {
        return;
    }
    target.addAll(supplier.get());
}

private int normalizeSearchLimit(Integer limit) {
    if (limit == null || limit <= 0) {
        return DEFAULT_SEARCH_LIMIT;
    }
    return Math.min(limit, MAX_SEARCH_LIMIT);
}

private List<GisMapSearchGroupVo> groupSearchItems(List<GisMapSearchItemVo> items) {
    Map<String, List<GisMapSearchItemVo>> grouped = items.stream()
        .collect(Collectors.groupingBy(GisMapSearchItemVo::getBizType, LinkedHashMap::new, Collectors.toList()));
    List<GisMapSearchGroupVo> result = new ArrayList<>();
    grouped.forEach((bizType, groupItems) -> {
        GisMapSearchGroupVo group = new GisMapSearchGroupVo();
        group.setBizType(bizType);
        group.setBizTypeName(GisMapBizTypeEnum.fromCode(bizType).map(GisMapBizTypeEnum::getInfo).orElse(bizType));
        group.setCount((long) groupItems.size());
        group.setItems(groupItems);
        result.add(group);
    });
    return result;
}

private boolean matches(String keyword, String... values) {
    for (String value : values) {
        if (StringUtils.isNotBlank(value) && value.contains(keyword)) {
            return true;
        }
    }
    return false;
}

private Map<String, Object> searchSummary(Object... pairs) {
    Map<String, Object> result = new LinkedHashMap<>();
    for (int i = 0; i + 1 < pairs.length; i += 2) {
        result.put(String.valueOf(pairs[i]), pairs[i + 1]);
    }
    return result;
}

private GisMapSearchItemVo toSearchItem(GisMapFeatureVo feature, GisMapBizTypeEnum bizType, Long bizId, String layerCode, String name, String code, String status, Double longitude, Double latitude, String geometryType, String geometry, Map<String, Object> summary) {
    GisMapSearchItemVo item = new GisMapSearchItemVo();
    item.setFeatureId(feature == null ? bizType.getCode() + ":" + bizId : feature.getFeatureId());
    item.setBizType(bizType.getCode());
    item.setBizId(bizId);
    item.setLayerCode(layerCode);
    item.setName(name);
    item.setCode(code);
    item.setStatus(status);
    item.setLongitude(feature == null ? longitude : feature.getLongitude());
    item.setLatitude(feature == null ? latitude : feature.getLatitude());
    item.setGeometryType(feature == null ? geometryType : feature.getGeometryType());
    item.setGeometry(feature == null ? geometry : feature.getGeometry());
    item.setLocated(feature != null);
    item.setSummary(feature == null ? summary : feature.getSummary());
    return item;
}
```

Add imports and method to `GisMapBizTypeEnum`:

```java
import java.util.Arrays;
import java.util.Optional;

public static Optional<GisMapBizTypeEnum> fromCode(String code) {
    return Arrays.stream(values()).filter(item -> item.code.equals(code)).findFirst();
}
```

Add the 8 business search methods listed below. The enterprise method is the full template; the following seven methods use the exact field mapping table and the same `toSearchItem(...)` call shape.

```java
private List<GisMapSearchItemVo> searchEnterprises(String keyword, boolean includeDisabled) {
    return enterpriseMapper.selectVoList(Wrappers.lambdaQuery(GisEnterprise.class)
            .eq(!includeDisabled, GisEnterprise::getStatus, GisCommonStatusEnum.ENABLED.getCode()))
        .stream()
        .filter(item -> matches(keyword, item.getEnterpriseName(), item.getEnterpriseCode(), item.getAddress()))
        .map(item -> toSearchItem(
            GisMapFeatureAssembler.fromEnterpriseOrNull(item, GisMapBizTypeEnum.ENTERPRISE.getLayerCode()),
            GisMapBizTypeEnum.ENTERPRISE,
            item.getEnterpriseId(),
            GisMapBizTypeEnum.ENTERPRISE.getLayerCode(),
            item.getEnterpriseName(),
            item.getEnterpriseCode(),
            item.getStatus(),
            item.getLongitude(),
            item.getLatitude(),
            GisMapGeometryTypeEnum.POINT.getCode(),
            null,
            searchSummary("企业名称", item.getEnterpriseName(), "企业编号", item.getEnterpriseCode())
        ))
        .toList();
}
```

Create the other seven search methods with these exact names and field mappings:

```text
searchOutfalls:
  mapper: outfallMapper
  entity: GisOutfall
  id/name/code: outfallId, outfallName, outfallCode
  searchable fields: outfallName, outfallCode
  location: longitude, latitude, POINT, null geometry
  assembler: GisMapFeatureAssembler.fromOutfallOrNull(item, GisMapBizTypeEnum.OUTFALL.getLayerCode())

searchEmergencyPools:
  mapper: emergencyPoolMapper
  entity: GisEmergencyPool
  id/name/code: poolId, poolName, poolCode
  searchable fields: poolName, poolCode
  location: longitude, latitude, POINT, null geometry
  assembler: GisMapFeatureAssembler.fromEmergencyPoolOrNull(item, GisMapBizTypeEnum.EMERGENCY_POOL.getLayerCode())

searchRivers:
  mapper: riverMapper
  entity: GisRiver
  id/name/code: riverId, riverName, riverCode
  searchable fields: riverName, riverCode
  location: null longitude, null latitude, LINE, centerlineJson geometry
  assembler: GisMapFeatureAssembler.fromRiverOrNull(item, GisMapBizTypeEnum.RIVER.getLayerCode())

searchHydraulicFacilities:
  mapper: hydraulicFacilityMapper
  entity: GisHydraulicFacility
  id/name/code: facilityId, facilityName, facilityCode
  searchable fields: facilityName, facilityCode
  location: longitude, latitude, POINT, null geometry
  assembler: GisMapFeatureAssembler.fromHydraulicFacilityOrNull(item, GisMapBizTypeEnum.HYDRAULIC_FACILITY.getLayerCode())

searchPipelines:
  mapper: pipelineMapper
  entity: GisPipeline
  id/name/code: pipelineId, pipelineName, pipelineCode
  searchable fields: pipelineName, pipelineCode
  location: null longitude, null latitude, LINE, lineJson geometry
  assembler: GisMapFeatureAssembler.fromPipelineOrNull(item, GisMapBizTypeEnum.PIPELINE.getLayerCode())

searchPipelineNodes:
  mapper: pipelineNodeMapper
  entity: GisPipelineNode
  id/name/code: nodeId, nodeName, nodeCode
  searchable fields: nodeName, nodeCode
  location: longitude, latitude, POINT, null geometry
  assembler: GisMapFeatureAssembler.fromPipelineNodeOrNull(item, GisMapBizTypeEnum.PIPELINE_NODE.getLayerCode())

searchMonitorDevices:
  mapper: monitorDeviceMapper
  entity: GisMonitorDevice
  id/name/code: deviceId, deviceName, deviceCode
  searchable fields: deviceName, deviceCode
  location: longitude, latitude, POINT, null geometry
  assembler: GisMapFeatureAssembler.fromMonitorDeviceOrNull(item, GisMapBizTypeEnum.MONITOR_DEVICE.getLayerCode())
```

- [ ] **Step 7: Run service tests and verify GREEN or documented baseline block**

Run the same command as Step 2.

Expected: `GisMapServiceImplTest` passes if test compilation reaches execution. If Maven fails before running due to existing `GisAuditLogServiceTest` / `GisExcelImportServiceTest` abstract-class baseline, record the exact two compiler errors and run `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` as main verification.

- [ ] **Step 8: Commit backend service search**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapSearchBo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapSearchItemVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapSearchGroupVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapSearchResultVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMapBizTypeEnum.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java
git commit -m "feat: 实现GIS地图全要素检索服务"
```

---

### Task 2: Backend Search API and Policy Coverage

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSearchPolicyTest.java`

**Interfaces:**
- Consumes: `IGisMapService#search(GisMapSearchBo)`.
- Produces: `GET /gis/map/search` with permission `gis:map:query`.

- [ ] **Step 1: Write failing policy test**

Create `GisMapSearchPolicyTest.java`:

```java
package org.dromara.gis;

import cn.dev33.satoken.annotation.SaCheckPermission;
import org.dromara.gis.controller.GisMapController;
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapSearchItemVo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GIS地图检索接口策略测试。
 *
 * @author Liu Hao
 */
@Tag("local")
@Tag("dev")
class GisMapSearchPolicyTest {

    @Test
    void searchEndpointUsesMapQueryPermissionAndSearchPath() throws Exception {
        Method method = GisMapController.class.getDeclaredMethod("search", GisMapSearchBo.class);

        assertThat(method.getAnnotation(SaCheckPermission.class).value()).containsExactly("gis:map:query");
        assertThat(method.getAnnotation(GetMapping.class).value()).containsExactly("/search");
    }

    @Test
    void searchModelsExposeRequiredFields() throws Exception {
        assertThat(GisMapSearchBo.class.getDeclaredField("keyword").getType()).isEqualTo(String.class);
        assertThat(GisMapSearchBo.class.getDeclaredField("bizTypes").getType()).isEqualTo(java.util.List.class);
        assertThat(GisMapSearchItemVo.class.getDeclaredField("located").getType()).isEqualTo(Boolean.class);
        assertThat(GisMapSearchResultVo.class.getDeclaredField("groups").getType()).isEqualTo(java.util.List.class);
    }
}
```

- [ ] **Step 2: Run policy test and verify RED**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `GisMapController#search` does not exist.

- [ ] **Step 3: Add controller endpoint**

Modify `GisMapController.java` imports:

```java
import org.dromara.gis.domain.bo.GisMapSearchBo;
import org.dromara.gis.domain.vo.GisMapSearchResultVo;
```

Add method after `layerData`:

```java
/**
 * 检索地图要素。
 *
 * @param bo 检索条件
 */
@SaCheckPermission("gis:map:query")
@GetMapping("/search")
public R<GisMapSearchResultVo> search(GisMapSearchBo bo) {
    return R.ok(mapService.search(bo));
}
```

- [ ] **Step 4: Run policy test and verify GREEN or documented baseline block**

Run the command from Step 2 again.

Expected: policy assertions pass if Maven reaches test execution. If the existing abstract test baseline blocks test compile, record it and use compile verification.

- [ ] **Step 5: Run backend compile**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 6: Commit backend API**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapSearchPolicyTest.java
git commit -m "feat: 新增GIS地图检索接口"
```

---

### Task 3: Frontend Search API and Composable

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/map/index.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-api.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/use-gis-map-search.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-search-composable.test.ts`

**Interfaces:**
- Consumes: backend `GET /gis/map/search`.
- Produces: `getGisMapSearch(params: GisMapSearchQuery)` and `useGisMapSearch()`.

- [ ] **Step 1: Write failing API test**

Modify `map-api.test.ts` to import `getGisMapSearch` and assert:

```ts
expect(typeof getGisMapSearch).toBe('function');
expect(source).toContain('/gis/map/search');
```

- [ ] **Step 2: Write failing composable test**

Create `map-search-composable.test.ts`:

```ts
import { describe, expect, it, vi } from 'vitest';

import { useGisMapSearch } from '../use-gis-map-search';

vi.mock('#/api/gis/map', () => ({
  getGisMapSearch: vi.fn(async () => ({
    groups: [
      {
        bizType: 'ENTERPRISE',
        bizTypeName: '企业',
        count: 1,
        items: [
          {
            bizId: 1,
            bizType: 'ENTERPRISE',
            featureId: 'ENTERPRISE:1',
            layerCode: 'enterprise',
            located: true,
            name: '测试企业',
          },
        ],
      },
    ],
    keyword: '测试',
    total: 1,
  })),
}));

describe('useGisMapSearch', () => {
  it('searches keyword and stores grouped result', async () => {
    const search = useGisMapSearch();

    await search.search('测试');

    expect(search.keyword.value).toBe('测试');
    expect(search.result.value?.total).toBe(1);
    expect(search.selectedItem.value?.name).toBeUndefined();
  });

  it('selects and clears result item', async () => {
    const search = useGisMapSearch();
    await search.search('测试');
    const item = search.result.value!.groups[0]!.items[0]!;

    search.selectItem(item);
    expect(search.selectedItem.value?.featureId).toBe('ENTERPRISE:1');

    search.clearSearch();
    expect(search.keyword.value).toBe('');
    expect(search.result.value).toBeUndefined();
    expect(search.selectedItem.value).toBeUndefined();
  });
});
```

- [ ] **Step 3: Run frontend tests and verify RED**

```bash
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__/map-api.test.ts apps/web-antd/src/views/gisControl/home/__tests__/map-search-composable.test.ts
```

Expected: FAIL because `getGisMapSearch` and `use-gis-map-search.ts` do not exist.

- [ ] **Step 4: Add frontend search types**

Add to `model.d.ts`:

```ts
export interface GisMapSearchQuery {
  bizTypes?: string[];
  includeDisabled?: boolean;
  keyword: string;
  limit?: number;
}

export interface GisMapSearchItemVO extends GisMapFeatureVO {
  located: boolean;
}

export interface GisMapSearchGroupVO {
  bizType: string;
  bizTypeName: string;
  count: number;
  items: GisMapSearchItemVO[];
}

export interface GisMapSearchResultVO {
  groups: GisMapSearchGroupVO[];
  keyword: string;
  total: number;
}
```

- [ ] **Step 5: Add API function**

Modify imports and enum in `index.ts`:

```ts
import type {
  GisMapSearchQuery,
  GisMapSearchResultVO,
} from './model';
```

Add enum item:

```ts
search = '/gis/map/search',
```

Add function:

```ts
export function getGisMapSearch(params: GisMapSearchQuery) {
  return alovaInstance.get<GisMapSearchResultVO>(Api.search, { params });
}
```

- [ ] **Step 6: Add search composable**

Create `use-gis-map-search.ts`:

```ts
import type {
  GisMapSearchItemVO,
  GisMapSearchQuery,
  GisMapSearchResultVO,
} from '#/api/gis/map/model';

import { computed, ref } from 'vue';

import { getGisMapSearch } from '#/api/gis/map';

export function useGisMapSearch() {
  const keyword = ref('');
  const result = ref<GisMapSearchResultVO>();
  const selectedItem = ref<GisMapSearchItemVO>();
  const loading = ref(false);
  const error = ref('');

  const hasResult = computed(() => (result.value?.total ?? 0) > 0);

  async function search(nextKeyword: string, options: Omit<GisMapSearchQuery, 'keyword'> = {}) {
    const trimmed = nextKeyword.trim();
    keyword.value = trimmed;
    selectedItem.value = undefined;
    error.value = '';
    if (!trimmed) {
      result.value = undefined;
      return;
    }
    loading.value = true;
    try {
      result.value = await getGisMapSearch({ ...options, keyword: trimmed });
    } catch (err) {
      error.value = err instanceof Error ? err.message : '检索失败';
      result.value = undefined;
    } finally {
      loading.value = false;
    }
  }

  function selectItem(item: GisMapSearchItemVO) {
    selectedItem.value = item;
  }

  function clearSearch() {
    keyword.value = '';
    result.value = undefined;
    selectedItem.value = undefined;
    error.value = '';
  }

  return {
    clearSearch,
    error,
    hasResult,
    keyword,
    loading,
    result,
    search,
    selectedItem,
    selectItem,
  };
}
```

- [ ] **Step 7: Run frontend API/composable tests and verify GREEN**

```bash
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__/map-api.test.ts apps/web-antd/src/views/gisControl/home/__tests__/map-search-composable.test.ts
```

Expected: both test files pass.

- [ ] **Step 8: Commit frontend API/composable**

```bash
git add apps/web-antd/src/api/gis/map/model.d.ts \
  apps/web-antd/src/api/gis/map/index.ts \
  apps/web-antd/src/views/gisControl/home/use-gis-map-search.ts \
  apps/web-antd/src/views/gisControl/home/__tests__/map-api.test.ts \
  apps/web-antd/src/views/gisControl/home/__tests__/map-search-composable.test.ts
git commit -m "feat: 新增GIS地图检索前端接口"
```

---

### Task 4: Frontend Search Panel, Locate, Highlight, and Summary Link

**Files:**
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/components/map-search-panel.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/__tests__/map-search-panel.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/home/index.vue`

**Interfaces:**
- Consumes: `useGisMapSearch()` and `GisMapSearchItemVO`.
- Produces: UI event `select` with `GisMapSearchItemVO` and map helpers `locateSearchItem(item)`、`clearSearchHighlight()`.

- [ ] **Step 1: Write failing source assertion test**

Create `map-search-panel.test.ts`:

```ts
import { describe, expect, it } from 'vitest';

import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const root = process.cwd();

describe('map search panel source', () => {
  it('renders search input, grouped results, unlocated state and select event', () => {
    const source = readFileSync(
      resolve(root, 'apps/web-antd/src/views/gisControl/home/components/map-search-panel.vue'),
      'utf8',
    );

    expect(source).toContain('AInputSearch');
    expect(source).toContain('缺少坐标');
    expect(source).toContain('defineEmits');
    expect(source).toContain('select');
  });

  it('home page wires search panel to locate and highlight', () => {
    const source = readFileSync(
      resolve(root, 'apps/web-antd/src/views/gisControl/home/index.vue'),
      'utf8',
    );

    expect(source).toContain('MapSearchPanel');
    expect(source).toContain('locateSearchItem');
    expect(source).toContain('clearSearchHighlight');
  });
});
```

- [ ] **Step 2: Run test and verify RED**

```bash
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__/map-search-panel.test.ts
```

Expected: FAIL because `map-search-panel.vue` does not exist and `index.vue` is not wired.

- [ ] **Step 3: Create search panel component**

Create `map-search-panel.vue`:

```vue
<script lang="ts" setup>
import type { GisMapSearchItemVO, GisMapSearchResultVO } from '#/api/gis/map/model';

import { SearchOutlined } from '@ant-design/icons-vue';
import { Button, Empty, InputSearch as AInputSearch, Spin, Tag } from 'ant-design-vue';

defineOptions({ name: 'GisMapSearchPanel' });

defineProps<{
  error?: string;
  loading?: boolean;
  result?: GisMapSearchResultVO;
}>();

const emit = defineEmits<{
  clear: [];
  search: [keyword: string];
  select: [item: GisMapSearchItemVO];
}>();

function onSearch(value: string) {
  emit('search', value);
}
</script>

<template>
  <div class="gis-map-search-panel">
    <AInputSearch
      allow-clear
      placeholder="搜索企业、排口、河道、管网、节点、设备"
      @search="onSearch"
    >
      <template #enterButton>
        <Button type="primary">
          <SearchOutlined />
        </Button>
      </template>
    </AInputSearch>
    <Spin :spinning="loading">
      <div v-if="error" class="gis-map-search-panel__error">{{ error }}</div>
      <Empty v-else-if="result && result.total === 0" description="暂无匹配结果" />
      <div v-else class="gis-map-search-panel__groups">
        <section
          v-for="group in result?.groups || []"
          :key="group.bizType"
          class="gis-map-search-panel__group"
        >
          <header>
            <span>{{ group.bizTypeName }}</span>
            <Tag>{{ group.count }}</Tag>
          </header>
          <button
            v-for="item in group.items"
            :key="item.featureId"
            class="gis-map-search-panel__item"
            :class="{ 'is-disabled': !item.located }"
            type="button"
            @click="item.located && emit('select', item)"
          >
            <strong>{{ item.name }}</strong>
            <small>{{ item.code || item.bizId }}</small>
            <em v-if="!item.located">缺少坐标</em>
          </button>
        </section>
      </div>
    </Spin>
  </div>
</template>

<style lang="scss" scoped>
.gis-map-search-panel {
  width: 360px;
  padding: 12px;
  background: rgb(255 255 255 / 96%);
  border: 1px solid rgb(148 163 184 / 35%);
  border-radius: 8px;
  box-shadow: 0 14px 36px rgb(15 23 42 / 16%);

  &__groups {
    max-height: 360px;
    margin-top: 10px;
    overflow: auto;
  }

  &__group + &__group {
    margin-top: 10px;
  }

  header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 6px;
    font-size: 13px;
    font-weight: 600;
    color: #172033;
  }

  &__item {
    display: grid;
    width: 100%;
    padding: 8px 10px;
    margin-bottom: 6px;
    text-align: left;
    cursor: pointer;
    background: #f8fafc;
    border: 1px solid #e2e8f0;
    border-radius: 6px;

    strong {
      font-size: 13px;
      color: #172033;
    }

    small,
    em {
      font-size: 12px;
      color: #64748b;
      font-style: normal;
    }

    &.is-disabled {
      cursor: not-allowed;
      opacity: 0.62;
    }
  }

  &__error {
    margin-top: 10px;
    font-size: 12px;
    color: #dc2626;
  }
}
</style>
```

- [ ] **Step 4: Wire panel into home page**

Modify `index.vue` imports:

```ts
import type { GisMapSearchItemVO } from '#/api/gis/map/model';
import MapSearchPanel from './components/map-search-panel.vue';
import { useGisMapSearch } from './use-gis-map-search';
```

Create search state:

```ts
const mapSearch = useGisMapSearch();
let searchHighlightGraphic: any;
```

Add helpers before template:

```ts
function locateSearchItem(item: GisMapSearchItemVO) {
  mapSearch.selectItem(item);
  selectedFeature.value = item;
  const map = getMap3d();
  if (item.longitude !== undefined && item.latitude !== undefined) {
    map?.flyToPoint?.([item.longitude, item.latitude, 0], { radius: 800 });
  }
  createSearchHighlight(item);
}

function clearSearchHighlight() {
  searchHighlightGraphic?.remove?.();
  searchHighlightGraphic = undefined;
}

function createSearchHighlight(item: GisMapSearchItemVO) {
  clearSearchHighlight();
  const mars3d = getMars3d();
  const layer = getGraphicLayer(`search-${item.layerCode}`);
  if (!mars3d?.graphic?.PointPrimitive || !layer || item.longitude === undefined || item.latitude === undefined) {
    return;
  }
  searchHighlightGraphic = new mars3d.graphic.PointPrimitive({
    attr: { feature: item },
    position: [item.longitude, item.latitude, 0],
    style: {
      color: '#f97316',
      outline: true,
      outlineColor: '#ffffff',
      pixelSize: 18,
    },
  });
  layer.addGraphic?.(searchHighlightGraphic);
}
```

Update `onBeforeUnmount`:

```ts
onBeforeUnmount(() => {
  clearSearchHighlight();
  clearMapGraphics();
});
```

Add panel in template before `LayerPanel`:

```vue
<MapSearchPanel
  :error="mapSearch.error.value"
  :loading="mapSearch.loading.value"
  :result="mapSearch.result.value"
  @clear="mapSearch.clearSearch"
  @search="(keyword) => mapSearch.search(keyword)"
  @select="locateSearchItem"
/>
```

- [ ] **Step 5: Run frontend search panel tests and verify GREEN**

```bash
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__/map-search-panel.test.ts apps/web-antd/src/views/gisControl/home/__tests__/map-search-composable.test.ts
```

Expected: both test files pass.

- [ ] **Step 6: Run all GIS home tests**

```bash
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__
```

Expected: GIS-related tests pass.

- [ ] **Step 7: Commit frontend search UI**

```bash
git add apps/web-antd/src/views/gisControl/home/components/map-search-panel.vue \
  apps/web-antd/src/views/gisControl/home/index.vue \
  apps/web-antd/src/views/gisControl/home/__tests__/map-search-panel.test.ts
git commit -m "feat: 实现GIS地图检索定位交互"
```

---

### Task 5: Final Verification and Documentation Review

**Files:**
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: backend and frontend commits from Tasks 1-4.
- Produces: updated phase ledger, progress memory, and four-section retrospective.

- [ ] **Step 1: Run backend compile**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 2: Run backend target tests and record baseline if blocked**

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-21.0.5/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: either target tests pass, or Maven fails in `testCompile` with the known existing `GisAuditLogServiceTest` and `GisExcelImportServiceTest` abstract-class errors. Do not fix unrelated baseline in this task.

- [ ] **Step 3: Run frontend GIS tests**

```bash
pnpm vitest run --dom apps/web-antd/src/views/gisControl/home/__tests__ apps/web-antd/src/views/gisControl/_shared/__tests__
```

Expected: GIS-related tests pass.

- [ ] **Step 4: Run frontend filtered typecheck**

```bash
pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/gisControl|src/api/gis|src/components/map"
```

Expected: no `src/views/gisControl` or `src/api/gis` new errors. Existing `src/components/map/map_3d/data.tsx` baseline may remain.

- [ ] **Step 5: Run diff whitespace checks**

Backend:

```bash
git diff --check
```

Frontend:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
```

Expected: no output.

- [ ] **Step 6: Update phase ledger**

In `docs/superpowers/gis-phase2/README.md`, update the `检索定位` row with backend and frontend commit hashes and verification summaries. Add validation records for backend compile, backend target-test baseline, frontend Vitest, filtered typecheck, and diff checks.

- [ ] **Step 7: Update GIS skill progress**

Append to `.codex/skills/gis/SKILL.md` current progress:

```md
- 2026-06-18：GIS 二期第 2 步地图检索与定位完成，后端新增 `/gis/map/search` 全要素关键词检索接口，前端 GIS 一张图新增搜索面板、分组结果、点击定位、高亮和基础摘要联动。
```

Append known issues only if still true:

```md
- GIS 二期第 2 步后端目标测试仍可能被既有 `GisAuditLogServiceTest`、`GisExcelImportServiceTest` 抽象类实例化编译问题阻塞；验收需同时记录主代码 compile 结果。
```

- [ ] **Step 8: Append retrospective**

Append to `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`:

```md
## 二期地图检索与定位首轮开发

**现象**：地图底座已能展示图层，但用户无法通过关键词快速找到企业、排口、河道、管网、节点或设备；如果前端分别调用 8 类业务接口，会重复业务字段差异和权限边界。

**根因**：第 1 步只解决地图要素展示，没有提供搜索结果协议；一期业务对象名称、编号和空间字段各不相同，需要后端统一聚合后才能稳定复用。

**解决方案**：新增 `/gis/map/search` 后端聚合检索接口，按业务类型返回统一分组结果和 `located` 状态；前端新增搜索面板和 composable，点击结果后定位、高亮并联动基础摘要。缺坐标结果保留展示但禁用定位，作为数据治理提示。

**相关文件**：`GisMapController.java`、`GisMapServiceImpl.java`、`GisMapSearchBo.java`、`GisMapSearchResultVo.java`、`apps/web-antd/src/api/gis/map/index.ts`、`apps/web-antd/src/views/gisControl/home/components/map-search-panel.vue`、`apps/web-antd/src/views/gisControl/home/use-gis-map-search.ts`
```

- [ ] **Step 9: Commit final documentation**

```bash
git add docs/superpowers/gis-phase2/README.md .codex/skills/gis/SKILL.md .codex/skills/gis/GIS-INTEGRATION-PITFALLS.md
git commit -m "docs: 更新GIS二期地图检索验收记录"
```

- [ ] **Step 10: Request review**

Use the requesting-code-review workflow. Include:

```text
Description: GIS 二期第 2 步地图检索与定位
Backend range: b07c5fc05..HEAD in nanda-gis worktree
Frontend range: commits created by Tasks 3-4 in nanda-gis-web
Requirements: docs/superpowers/specs/2026-06-18-gis-phase2-map-search-location-design.md
Verification: backend compile, target test result or known baseline, frontend GIS Vitest, filtered typecheck, diff checks
Known limits: full detail popup, advanced filters, favorites, measurement, mobile marker excluded
```
