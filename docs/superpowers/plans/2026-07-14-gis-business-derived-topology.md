# GIS 业务表实时推导拓扑 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将管网节点、管网、排口和河道的上下游拓扑展示改为从原始业务表实时推导，不再依赖 `gis_topology_edge`。

**Architecture:** 后端保留 `/gis/topology/{bizType}/{bizId}` 入口，但 `GisTopologyServiceImpl` 改为读取 `gis_pipeline`、`gis_pipeline_node`、`gis_outfall`、`gis_river`、`gis_enterprise` 等业务表实时构造虚拟拓扑项。前端新增共享只读拓扑面板，复用现有拓扑 API，并接入管网节点、管网、排口、河道详情和后台地图弹窗模拟页。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、RuoYi-Plus、Vue 3、TypeScript、antdv-next、Vitest、Maven、pnpm。

## Global Constraints

- GIS 业务开发在 `ruoyi-modules/ruoyi-gis` 中进行。
- 默认使用中文文档、中文注释和中文提交信息。
- 不修改真实 GIS 一张图主页面、Mars3D/Cesium 代码或 `views/gisControl/home`。
- 不从坐标贴近、名称相似、排放去向文本或 GeoJSON 空间相交推断排口接入哪个节点或管网。
- `/gis/topology/{bizType}/{bizId}` 不再读取 `gis_topology_edge` 作为展示事实来源。
- 管网与节点关系只通过 `gis_pipeline.start_node_id/end_node_id` 指向 `gis_pipeline_node.node_code` 表达。
- 排口只展示 `enterprise_id`、`river_id` 能确定的企业、河道和同河道排口关系。
- JDK 使用 `/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home`。
- 前端仓库路径为 `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`。

---

## File Structure

后端：

- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineMapper.java`
  - 增加按起点、终点节点编号查询管网的默认方法。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyServiceImpl.java`
  - 移除拓扑查询对 `GisTopologyEdgeMapper` 的展示依赖。
  - 从业务表实时构造虚拟拓扑项和分组。
  - 支持 `PIPELINE_NODE`、`PIPELINE`、`OUTFALL`、`RIVER`。
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyServiceImplTest.java`
  - 改写测试为业务表实时推导，覆盖节点、管网、排口、河道和防环。
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTopologyEdgePolicyTest.java`
  - 增加策略断言，防止只读拓扑查询重新依赖拓扑边表作为展示来源。

前端：

- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/topology-edge/model.d.ts`
  - 补齐拓扑项 `sourceCode`、`targetCode` 等展示字段类型。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/_shared/topology-panel.vue`
  - 共享只读拓扑面板，负责加载 `/gis/topology` 并按分组展示。
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/_shared/__tests__/topology-panel.test.ts`
  - 共享面板源码/行为测试。
- Modify:
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue`
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/pipeline/pipeline-detail-modal.vue`
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/outfall/outfall-detail-modal.vue`
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/river/river-detail-modal.vue`
  - 接入共享拓扑页签。
- Modify:
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/map-popup-simulator/index.ts`
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/map-popup-simulator/model.d.ts`
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
  - 地图弹窗模拟页 `topology` 标签调用拓扑接口，不再显示占位提示。
- Modify:
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/.codex/skills/gis/SKILL.md`
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/GIS-DESIGN-CHANGES.md`
  - `/Users/ahao/workspace/muniu-workspace/project/nanda-gis/docs/superpowers/gis-phase2/README.md`
  - 完成后复盘和收口。

---

### Task 1: 后端测试锁定业务表实时推导

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTopologyEdgePolicyTest.java`

**Interfaces:**
- Consumes:
  - `GisTopologyServiceImpl.queryTopology(String bizType, Long bizId): GisTopologyResultVo`
  - `GisPipelineMapper.selectByStartNodeCode(String nodeCode): List<GisPipelineVo>`
  - `GisPipelineMapper.selectByEndNodeCode(String nodeCode): List<GisPipelineVo>`
  - `GisOutfallMapper.selectByRiverId(Long riverId): List<GisOutfallVo>`
  - `GisOutfallMapper.selectByEnterpriseId(Long enterpriseId): List<GisOutfallVo>`
- Produces:
  - Failing tests that require topology results to come from business mappers instead of `GisTopologyEdgeMapper`.

- [ ] **Step 1: Rewrite service test configuration**

In `GisTopologyServiceImplTest`, keep Spring mock style and remove any expectation that `topologyEdgeMapper.selectVoList(...)` supplies display data. The test config should expose the business mappers used by the derived implementation:

```java
@Configuration
static class TestConfig {

    @Bean
    GisOutfallMapper outfallMapper() {
        return mock(GisOutfallMapper.class);
    }

    @Bean
    GisEnterpriseMapper enterpriseMapper() {
        return mock(GisEnterpriseMapper.class);
    }

    @Bean
    GisRiverMapper riverMapper() {
        return mock(GisRiverMapper.class);
    }

    @Bean
    GisPipelineMapper pipelineMapper() {
        return mock(GisPipelineMapper.class);
    }

    @Bean
    GisPipelineNodeMapper pipelineNodeMapper() {
        return mock(GisPipelineNodeMapper.class);
    }

    @Bean
    GisTopologyServiceImpl gisTopologyService(GisOutfallMapper outfallMapper,
                                              GisEnterpriseMapper enterpriseMapper,
                                              GisRiverMapper riverMapper,
                                              GisPipelineMapper pipelineMapper,
                                              GisPipelineNodeMapper pipelineNodeMapper) {
        return new GisTopologyServiceImpl(outfallMapper, enterpriseMapper, riverMapper, pipelineMapper, pipelineNodeMapper);
    }
}
```

Update `@BeforeEach`:

```java
@BeforeEach
void resetMock() {
    reset(outfallMapper, enterpriseMapper, riverMapper, pipelineMapper, pipelineNodeMapper);
}
```

- [ ] **Step 2: Add node upstream/downstream failing test**

Add this test:

```java
@Test
void queryTopologyDerivesNodeInletAndOutletPipelinesFromEndpointCodes() {
    GisPipelineNodeVo node = pipelineNode(200L, "PN-001", "检查井B");
    GisPipelineVo inlet = pipeline(300L, "PL-IN", "上游管网", "PN-000", "PN-001");
    GisPipelineVo outlet = pipeline(301L, "PL-OUT", "下游管网", "PN-001", "PN-002");
    GisPipelineNodeVo upstreamNode = pipelineNode(199L, "PN-000", "上游节点");
    GisPipelineNodeVo downstreamNode = pipelineNode(201L, "PN-002", "下游节点");

    when(pipelineNodeMapper.selectVoById(200L)).thenReturn(node);
    when(pipelineNodeMapper.selectVoByNodeCode("PN-000")).thenReturn(upstreamNode);
    when(pipelineNodeMapper.selectVoByNodeCode("PN-002")).thenReturn(downstreamNode);
    when(pipelineMapper.selectByEndNodeCode("PN-001")).thenReturn(List.of(inlet));
    when(pipelineMapper.selectByStartNodeCode("PN-001")).thenReturn(List.of(outlet));
    when(pipelineMapper.selectByEndNodeCode("PN-000")).thenReturn(List.of());
    when(pipelineMapper.selectByStartNodeCode("PN-002")).thenReturn(List.of());

    GisTopologyResultVo result = service.queryTopology("PIPELINE_NODE", 200L);

    assertThat(result.getSource().getName()).isEqualTo("检查井B");
    assertThat(result.getGroups()).extracting(GisTopologyGroupVo::getEdgeType)
        .contains("PIPELINE_INLET", "PIPELINE_OUTLET");
    GisTopologyGroupVo inletGroup = group(result, "UPSTREAM", "PIPELINE_INLET");
    assertThat(inletGroup.getItems()).hasSize(1);
    assertThat(inletGroup.getItems().getFirst().getSourceName()).isEqualTo("上游管网");
    assertThat(inletGroup.getItems().getFirst().getTargetName()).isEqualTo("检查井B");
    GisTopologyGroupVo outletGroup = group(result, "DOWNSTREAM", "PIPELINE_OUTLET");
    assertThat(outletGroup.getItems()).hasSize(1);
    assertThat(outletGroup.getItems().getFirst().getSourceName()).isEqualTo("检查井B");
    assertThat(outletGroup.getItems().getFirst().getTargetName()).isEqualTo("下游管网");
}
```

- [ ] **Step 3: Add pipeline recursive chain and cycle failing test**

Add this test:

```java
@Test
void queryTopologyDerivesPipelineUpstreamAndDownstreamWithCycleGuard() {
    GisPipelineVo current = pipeline(300L, "PL-001", "当前管网", "PN-001", "PN-002");
    GisPipelineVo upstream = pipeline(299L, "PL-000", "上游管网", "PN-000", "PN-001");
    GisPipelineVo downstream = pipeline(301L, "PL-002", "下游管网", "PN-002", "PN-003");
    GisPipelineVo cycle = pipeline(302L, "PL-CYCLE", "回环管网", "PN-003", "PN-001");

    when(pipelineMapper.selectVoById(300L)).thenReturn(current);
    when(pipelineNodeMapper.selectVoByNodeCode("PN-001")).thenReturn(pipelineNode(201L, "PN-001", "起点节点"));
    when(pipelineNodeMapper.selectVoByNodeCode("PN-002")).thenReturn(pipelineNode(202L, "PN-002", "终点节点"));
    when(pipelineMapper.selectByEndNodeCode("PN-001")).thenReturn(List.of(upstream, cycle));
    when(pipelineMapper.selectByEndNodeCode("PN-000")).thenReturn(List.of());
    when(pipelineMapper.selectByStartNodeCode("PN-002")).thenReturn(List.of(downstream));
    when(pipelineMapper.selectByStartNodeCode("PN-003")).thenReturn(List.of(cycle));

    GisTopologyResultVo result = service.queryTopology("PIPELINE", 300L);

    assertThat(group(result, "RELATED", "PIPELINE_ENDPOINT").getItems()).hasSize(2);
    assertThat(group(result, "UPSTREAM", "PIPELINE_UPSTREAM").getItems())
        .extracting(GisTopologyEdgeVo::getSourceCode)
        .contains("PL-000", "PL-CYCLE");
    assertThat(group(result, "DOWNSTREAM", "PIPELINE_DOWNSTREAM").getItems())
        .extracting(GisTopologyEdgeVo::getTargetCode)
        .contains("PL-002", "PL-CYCLE");
}
```

- [ ] **Step 4: Add outfall and river failing tests**

Add these tests:

```java
@Test
void queryTopologyDerivesOutfallEnterpriseRiverAndSiblingOutfalls() {
    GisOutfallVo outfall = outfall(100L);
    outfall.setEnterpriseId(10L);
    outfall.setRiverId(20L);
    GisOutfallVo sibling = outfall(101L);
    sibling.setOutfallName("同河道排口");
    sibling.setOutfallCode("OF-002");
    sibling.setRiverId(20L);

    GisEnterpriseVo enterprise = new GisEnterpriseVo();
    enterprise.setEnterpriseId(10L);
    enterprise.setEnterpriseName("排水户A");
    enterprise.setEnterpriseCode("ENT-001");
    enterprise.setStatus("0");

    GisRiverVo river = new GisRiverVo();
    river.setRiverId(20L);
    river.setRiverName("河道A");
    river.setRiverCode("RV-001");
    river.setStatus("0");

    when(outfallMapper.selectVoById(100L)).thenReturn(outfall);
    when(enterpriseMapper.selectVoById(10L)).thenReturn(enterprise);
    when(riverMapper.selectVoById(20L)).thenReturn(river);
    when(outfallMapper.selectByRiverId(20L)).thenReturn(List.of(outfall, sibling));

    GisTopologyResultVo result = service.queryTopology("OUTFALL", 100L);

    assertThat(group(result, "UPSTREAM", "OUTFALL_ENTERPRISE").getItems().getFirst().getSourceName()).isEqualTo("排水户A");
    assertThat(group(result, "DOWNSTREAM", "OUTFALL_RIVER").getItems().getFirst().getTargetName()).isEqualTo("河道A");
    assertThat(group(result, "RELATED", "SAME_RIVER_OUTFALL").getItems())
        .extracting(GisTopologyEdgeVo::getTargetName)
        .containsExactly("同河道排口");
}

@Test
void queryTopologyDerivesRiverInletOutfalls() {
    GisRiverVo river = new GisRiverVo();
    river.setRiverId(20L);
    river.setRiverName("河道A");
    river.setRiverCode("RV-001");
    river.setStatus("0");
    when(riverMapper.selectVoById(20L)).thenReturn(river);
    when(outfallMapper.selectByRiverId(20L)).thenReturn(List.of(outfall(100L), outfall(101L)));

    GisTopologyResultVo result = service.queryTopology("RIVER", 20L);

    assertThat(group(result, "UPSTREAM", "RIVER_INLET_OUTFALL").getItems()).hasSize(2);
}
```

- [ ] **Step 5: Add policy test for no topology-edge display dependency**

In `GisTopologyEdgePolicyTest`, add a source scan assertion:

```java
@Test
void topologyQueryShouldNotReadTopologyEdgeTableAsDisplaySource() throws Exception {
    String source = Files.readString(Path.of("src/main/java/org/dromara/gis/service/impl/GisTopologyServiceImpl.java"));

    assertThat(source).doesNotContain("GisTopologyEdgeMapper");
    assertThat(source).doesNotContain("topologyEdgeMapper");
    assertThat(source).doesNotContain("selectVoList(Wrappers.lambdaQuery(GisTopologyEdge.class)");
}
```

- [ ] **Step 6: Run backend tests and verify failure**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
  -Dmaven.test.skip=false \
  -Dtest=GisTopologyServiceImplTest,GisTopologyEdgePolicyTest \
  -Dgroups=dev \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test
```

Expected: FAIL. Acceptable failures are constructor mismatch, missing mapper methods, unsupported `RIVER`, or old `GisTopologyEdgeMapper` dependency still present.

- [ ] **Step 7: Commit failing tests**

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyServiceImplTest.java \
        ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTopologyEdgePolicyTest.java
git commit -m "test(gis): 增加业务表推导拓扑测试"
```

---

### Task 2: 后端实现业务表推导拓扑服务

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyServiceImplTest.java`

**Interfaces:**
- Consumes:
  - Task 1 failing tests.
- Produces:
  - `GisPipelineMapper.selectByStartNodeCode(String nodeCode)`
  - `GisPipelineMapper.selectByEndNodeCode(String nodeCode)`
  - `GisTopologyServiceImpl.queryTopology(String bizType, Long bizId)` business-derived implementation.

- [ ] **Step 1: Add pipeline endpoint mapper methods**

In `GisPipelineMapper`, add:

```java
/**
 * 按起点节点编号查询管网。
 *
 * @param nodeCode 节点编号
 * @return 使用该节点作为起点的管网列表
 */
default List<GisPipelineVo> selectByStartNodeCode(String nodeCode) {
    if (nodeCode == null || nodeCode.isBlank()) {
        return List.of();
    }
    return selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
        .eq(GisPipeline::getStartNodeId, nodeCode)
        .eq(GisPipeline::getStatus, GisCommonStatusEnum.ENABLED.getCode()));
}

/**
 * 按终点节点编号查询管网。
 *
 * @param nodeCode 节点编号
 * @return 使用该节点作为终点的管网列表
 */
default List<GisPipelineVo> selectByEndNodeCode(String nodeCode) {
    if (nodeCode == null || nodeCode.isBlank()) {
        return List.of();
    }
    return selectVoList(Wrappers.lambdaQuery(GisPipeline.class)
        .eq(GisPipeline::getEndNodeId, nodeCode)
        .eq(GisPipeline::getStatus, GisCommonStatusEnum.ENABLED.getCode()));
}
```

Add import if missing:

```java
import org.dromara.gis.enums.GisCommonStatusEnum;
```

- [ ] **Step 2: Replace topology service constructor dependencies**

In `GisTopologyServiceImpl`, imports should include:

```java
import org.dromara.gis.domain.vo.GisEnterpriseVo;
import org.dromara.gis.domain.vo.GisRiverVo;
import org.dromara.gis.mapper.GisEnterpriseMapper;
import org.dromara.gis.mapper.GisRiverMapper;
```

Fields:

```java
private static final int MAX_DEPTH = 5;

private final GisOutfallMapper outfallMapper;

private final GisEnterpriseMapper enterpriseMapper;

private final GisRiverMapper riverMapper;

private final GisPipelineMapper pipelineMapper;

private final GisPipelineNodeMapper pipelineNodeMapper;
```

Constructor:

```java
public GisTopologyServiceImpl(GisOutfallMapper outfallMapper,
                              GisEnterpriseMapper enterpriseMapper,
                              GisRiverMapper riverMapper,
                              GisPipelineMapper pipelineMapper,
                              GisPipelineNodeMapper pipelineNodeMapper) {
    this.outfallMapper = outfallMapper;
    this.enterpriseMapper = enterpriseMapper;
    this.riverMapper = riverMapper;
    this.pipelineMapper = pipelineMapper;
    this.pipelineNodeMapper = pipelineNodeMapper;
}
```

- [ ] **Step 3: Replace `queryTopology` dispatcher**

Use this structure:

```java
@Override
public GisTopologyResultVo queryTopology(String bizType, Long bizId) {
    GisMapBizTypeEnum type = validTopologyObjectType(bizType);
    if (bizId == null) {
        throw new ServiceException("业务对象ID不能为空");
    }
    return switch (type) {
        case PIPELINE_NODE -> queryPipelineNodeTopology(bizId);
        case PIPELINE -> queryPipelineTopology(bizId);
        case OUTFALL -> queryOutfallTopology(bizId);
        case RIVER -> queryRiverTopology(bizId);
        default -> throw new ServiceException("拓扑对象类型不正确");
    };
}
```

`validTopologyObjectType` returns enum:

```java
private GisMapBizTypeEnum validTopologyObjectType(String objectType) {
    return GisMapBizTypeEnum.fromCode(objectType)
        .filter(type -> type == GisMapBizTypeEnum.OUTFALL
            || type == GisMapBizTypeEnum.PIPELINE_NODE
            || type == GisMapBizTypeEnum.PIPELINE
            || type == GisMapBizTypeEnum.RIVER)
        .orElseThrow(() -> new ServiceException("拓扑对象类型不正确"));
}
```

- [ ] **Step 4: Implement result helpers**

Add helpers:

```java
private GisTopologyResultVo result(GisMapSearchItemVo source, List<GisTopologyGroupVo> groups) {
    GisTopologyResultVo result = new GisTopologyResultVo();
    result.setSource(source);
    result.setGroups(groups);
    result.setTotal(groups.stream()
        .map(GisTopologyGroupVo::getTotal)
        .filter(Objects::nonNull)
        .reduce(0L, Long::sum));
    return result;
}

private GisTopologyGroupVo group(String direction, String directionName, String edgeType, String edgeTypeName,
                                 List<GisTopologyEdgeVo> items) {
    GisTopologyGroupVo group = new GisTopologyGroupVo();
    group.setDirection(direction);
    group.setDirectionName(directionName);
    group.setEdgeType(edgeType);
    group.setEdgeTypeName(edgeTypeName);
    group.setItems(items == null ? List.of() : items);
    group.setTotal((long) group.getItems().size());
    return group;
}

private List<GisTopologyGroupVo> nonEmptyGroups(GisTopologyGroupVo... groups) {
    return Arrays.stream(groups)
        .filter(item -> item.getItems() != null && !item.getItems().isEmpty())
        .toList();
}
```

Add imports:

```java
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
```

- [ ] **Step 5: Implement search item helpers**

Add one helper per business VO:

```java
private GisMapSearchItemVo pipelineSearchItem(GisPipelineVo pipeline) {
    GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.PIPELINE, pipeline.getPipelineId(),
        pipeline.getPipelineName(), pipeline.getPipelineCode(), pipeline.getStatus());
    item.setGeometryType(StringUtils.isBlank(pipeline.getLineJson()) ? null : "LineString");
    item.setGeometry(pipeline.getLineJson());
    item.setLocated(StringUtils.isNotBlank(pipeline.getLineJson()));
    return item;
}

private GisMapSearchItemVo pipelineNodeSearchItem(GisPipelineNodeVo node) {
    GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.PIPELINE_NODE, node.getNodeId(),
        node.getPipelineNodeName(), node.getNodeCode(), node.getStatus());
    item.setLongitude(node.getLongitude());
    item.setLatitude(node.getLatitude());
    item.setLocated(node.getLongitude() != null && node.getLatitude() != null);
    return item;
}

private GisMapSearchItemVo outfallSearchItem(GisOutfallVo outfall) {
    GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.OUTFALL, outfall.getOutfallId(),
        outfall.getOutfallName(), outfall.getOutfallCode(), outfall.getStatus());
    item.setLongitude(outfall.getLongitude());
    item.setLatitude(outfall.getLatitude());
    item.setLocated(outfall.getLongitude() != null && outfall.getLatitude() != null);
    return item;
}

private GisMapSearchItemVo riverSearchItem(GisRiverVo river) {
    GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.RIVER, river.getRiverId(),
        river.getRiverName(), river.getRiverCode(), river.getStatus());
    item.setGeometryType(StringUtils.isBlank(river.getCenterlineJson()) ? null : "LineString");
    item.setGeometry(river.getCenterlineJson());
    item.setLocated(StringUtils.isNotBlank(river.getCenterlineJson()));
    return item;
}

private GisMapSearchItemVo enterpriseSearchItem(GisEnterpriseVo enterprise) {
    GisMapSearchItemVo item = baseSearchItem(GisMapBizTypeEnum.ENTERPRISE, enterprise.getEnterpriseId(),
        enterprise.getEnterpriseName(), enterprise.getEnterpriseCode(), enterprise.getStatus());
    item.setLongitude(enterprise.getLongitude());
    item.setLatitude(enterprise.getLatitude());
    item.setLocated(enterprise.getLongitude() != null && enterprise.getLatitude() != null);
    return item;
}

private GisMapSearchItemVo baseSearchItem(GisMapBizTypeEnum type, Long bizId, String name, String code, String status) {
    GisMapSearchItemVo item = new GisMapSearchItemVo();
    item.setFeatureId(type.getCode() + ":" + bizId);
    item.setBizType(type.getCode());
    item.setBizId(bizId);
    item.setLayerCode(type.getLayerCode());
    item.setName(name);
    item.setCode(code);
    item.setStatus(status);
    return item;
}
```

- [ ] **Step 6: Implement virtual edge helpers**

Add:

```java
private GisTopologyEdgeVo edge(GisMapBizTypeEnum sourceType, Long sourceId, String sourceName, String sourceCode, Boolean sourceLocated,
                               GisMapBizTypeEnum targetType, Long targetId, String targetName, String targetCode, Boolean targetLocated,
                               String edgeType, String flowDirection) {
    GisTopologyEdgeVo edge = new GisTopologyEdgeVo();
    edge.setSourceType(sourceType.getCode());
    edge.setSourceId(sourceId);
    edge.setSourceName(sourceName);
    edge.setSourceCode(sourceCode);
    edge.setSourceLocated(Boolean.TRUE.equals(sourceLocated));
    edge.setTargetType(targetType.getCode());
    edge.setTargetId(targetId);
    edge.setTargetName(targetName);
    edge.setTargetCode(targetCode);
    edge.setTargetLocated(Boolean.TRUE.equals(targetLocated));
    edge.setEdgeType(edgeType);
    edge.setFlowDirection(flowDirection);
    edge.setStatus(GisCommonStatusEnum.ENABLED.getCode());
    return edge;
}

private GisTopologyEdgeVo edge(GisMapSearchItemVo source, GisMapSearchItemVo target, String edgeType, String flowDirection) {
    return edge(GisMapBizTypeEnum.fromCode(source.getBizType()).orElseThrow(),
        source.getBizId(), source.getName(), source.getCode(), source.getLocated(),
        GisMapBizTypeEnum.fromCode(target.getBizType()).orElseThrow(),
        target.getBizId(), target.getName(), target.getCode(), target.getLocated(),
        edgeType, flowDirection);
}
```

- [ ] **Step 7: Implement pipeline node topology**

Add:

```java
private GisTopologyResultVo queryPipelineNodeTopology(Long nodeId) {
    GisPipelineNodeVo node = pipelineNodeMapper.selectVoById(nodeId);
    ensureExists(node);
    GisMapSearchItemVo source = pipelineNodeSearchItem(node);
    List<GisTopologyEdgeVo> inlet = inletPipelines(node, new HashSet<>(), 1);
    List<GisTopologyEdgeVo> outlet = outletPipelines(node, new HashSet<>(), 1);
    return result(source, nonEmptyGroups(
        group("UPSTREAM", "上游接入", "PIPELINE_INLET", "接入管网", inlet),
        group("DOWNSTREAM", "下游接出", "PIPELINE_OUTLET", "接出管网", outlet)
    ));
}

private List<GisTopologyEdgeVo> inletPipelines(GisPipelineNodeVo node, Set<String> visitedPipelines, int depth) {
    if (node == null || StringUtils.isBlank(node.getNodeCode()) || depth > MAX_DEPTH) {
        return List.of();
    }
    List<GisTopologyEdgeVo> items = new ArrayList<>();
    for (GisPipelineVo pipeline : pipelineMapper.selectByEndNodeCode(node.getNodeCode())) {
        if (!visitedPipelines.add(pipelineKey(pipeline))) {
            continue;
        }
        GisMapSearchItemVo pipelineItem = pipelineSearchItem(pipeline);
        items.add(edge(pipelineItem, pipelineNodeSearchItem(node), "PIPELINE_INLET", "上游管网接入节点"));
        GisPipelineNodeVo upstreamNode = pipelineNodeMapper.selectVoByNodeCode(pipeline.getStartNodeId());
        items.addAll(inletPipelines(upstreamNode, visitedPipelines, depth + 1));
    }
    return items;
}

private List<GisTopologyEdgeVo> outletPipelines(GisPipelineNodeVo node, Set<String> visitedPipelines, int depth) {
    if (node == null || StringUtils.isBlank(node.getNodeCode()) || depth > MAX_DEPTH) {
        return List.of();
    }
    List<GisTopologyEdgeVo> items = new ArrayList<>();
    for (GisPipelineVo pipeline : pipelineMapper.selectByStartNodeCode(node.getNodeCode())) {
        if (!visitedPipelines.add(pipelineKey(pipeline))) {
            continue;
        }
        GisMapSearchItemVo pipelineItem = pipelineSearchItem(pipeline);
        items.add(edge(pipelineNodeSearchItem(node), pipelineItem, "PIPELINE_OUTLET", "节点接出下游管网"));
        GisPipelineNodeVo downstreamNode = pipelineNodeMapper.selectVoByNodeCode(pipeline.getEndNodeId());
        items.addAll(outletPipelines(downstreamNode, visitedPipelines, depth + 1));
    }
    return items;
}
```

- [ ] **Step 8: Implement pipeline topology**

Add:

```java
private GisTopologyResultVo queryPipelineTopology(Long pipelineId) {
    GisPipelineVo pipeline = pipelineMapper.selectVoById(pipelineId);
    ensureExists(pipeline);
    GisMapSearchItemVo source = pipelineSearchItem(pipeline);
    GisPipelineNodeVo startNode = pipelineNodeMapper.selectVoByNodeCode(pipeline.getStartNodeId());
    GisPipelineNodeVo endNode = pipelineNodeMapper.selectVoByNodeCode(pipeline.getEndNodeId());
    Set<String> upstreamVisited = new HashSet<>();
    upstreamVisited.add(pipelineKey(pipeline));
    Set<String> downstreamVisited = new HashSet<>();
    downstreamVisited.add(pipelineKey(pipeline));
    return result(source, nonEmptyGroups(
        group("RELATED", "端点节点", "PIPELINE_ENDPOINT", "起终点节点", endpointEdges(pipeline, startNode, endNode)),
        group("UPSTREAM", "上游管网", "PIPELINE_UPSTREAM", "上游管网", inletPipelines(startNode, upstreamVisited, 1)),
        group("DOWNSTREAM", "下游管网", "PIPELINE_DOWNSTREAM", "下游管网", outletPipelines(endNode, downstreamVisited, 1))
    ));
}

private List<GisTopologyEdgeVo> endpointEdges(GisPipelineVo pipeline, GisPipelineNodeVo startNode, GisPipelineNodeVo endNode) {
    List<GisTopologyEdgeVo> items = new ArrayList<>();
    GisMapSearchItemVo pipelineItem = pipelineSearchItem(pipeline);
    if (startNode != null) {
        items.add(edge(pipelineNodeSearchItem(startNode), pipelineItem, "PIPELINE_ENDPOINT", "管网起点节点"));
    }
    if (endNode != null) {
        items.add(edge(pipelineItem, pipelineNodeSearchItem(endNode), "PIPELINE_ENDPOINT", "管网终点节点"));
    }
    return items;
}
```

- [ ] **Step 9: Implement outfall and river topology**

Add:

```java
private GisTopologyResultVo queryOutfallTopology(Long outfallId) {
    GisOutfallVo outfall = outfallMapper.selectVoById(outfallId);
    ensureExists(outfall);
    GisMapSearchItemVo source = outfallSearchItem(outfall);
    return result(source, nonEmptyGroups(
        group("UPSTREAM", "关联企业", "OUTFALL_ENTERPRISE", "所属企业", outfallEnterpriseEdges(source, outfall)),
        group("DOWNSTREAM", "关联河道", "OUTFALL_RIVER", "接入河道", outfallRiverEdges(source, outfall)),
        group("RELATED", "同河道排口", "SAME_RIVER_OUTFALL", "同河道排口", sameRiverOutfallEdges(source, outfall))
    ));
}

private GisTopologyResultVo queryRiverTopology(Long riverId) {
    GisRiverVo river = riverMapper.selectVoById(riverId);
    ensureExists(river);
    GisMapSearchItemVo source = riverSearchItem(river);
    List<GisTopologyEdgeVo> inlets = outfallMapper.selectByRiverId(riverId).stream()
        .map(this::outfallSearchItem)
        .map(outfall -> edge(outfall, source, "RIVER_INLET_OUTFALL", "排口接入河道"))
        .toList();
    return result(source, nonEmptyGroups(
        group("UPSTREAM", "接入排口", "RIVER_INLET_OUTFALL", "接入排口", inlets)
    ));
}

private List<GisTopologyEdgeVo> outfallEnterpriseEdges(GisMapSearchItemVo source, GisOutfallVo outfall) {
    if (outfall.getEnterpriseId() == null) {
        return List.of();
    }
    GisEnterpriseVo enterprise = enterpriseMapper.selectVoById(outfall.getEnterpriseId());
    return enterprise == null ? List.of() : List.of(edge(enterpriseSearchItem(enterprise), source, "OUTFALL_ENTERPRISE", "企业排水接入排口"));
}

private List<GisTopologyEdgeVo> outfallRiverEdges(GisMapSearchItemVo source, GisOutfallVo outfall) {
    if (outfall.getRiverId() == null) {
        return List.of();
    }
    GisRiverVo river = riverMapper.selectVoById(outfall.getRiverId());
    return river == null ? List.of() : List.of(edge(source, riverSearchItem(river), "OUTFALL_RIVER", "排口接入河道"));
}

private List<GisTopologyEdgeVo> sameRiverOutfallEdges(GisMapSearchItemVo source, GisOutfallVo outfall) {
    if (outfall.getRiverId() == null) {
        return List.of();
    }
    return outfallMapper.selectByRiverId(outfall.getRiverId()).stream()
        .filter(item -> !Objects.equals(item.getOutfallId(), outfall.getOutfallId()))
        .map(this::outfallSearchItem)
        .map(item -> edge(source, item, "SAME_RIVER_OUTFALL", "共享接入河道"))
        .toList();
}
```

- [ ] **Step 10: Add generic helpers and compile fixes**

Add:

```java
private void ensureExists(Object object) {
    if (object == null) {
        throw new ServiceException("地图要素不存在或无权访问");
    }
}

private String pipelineKey(GisPipelineVo pipeline) {
    if (pipeline == null) {
        return "PIPELINE:null";
    }
    if (pipeline.getPipelineId() != null) {
        return "PIPELINE:" + pipeline.getPipelineId();
    }
    return "PIPELINE_CODE:" + pipeline.getPipelineCode();
}
```

Remove old `GroupedEdge`, old `TopologyObjectInfo`, old `resolveObject`, old `fillDisplayFields`, and imports for `GisTopologyEdge`, `GisTopologyEdgeMapper`, `GisTopologyEdgeTypeEnum`, `GisTopologyDirectionEnum`.

- [ ] **Step 11: Run backend tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
  -Dmaven.test.skip=false \
  -Dtest=GisTopologyServiceImplTest,GisTopologyEdgePolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisPipelineNodeServiceImplTest,GisPipelineServiceImplTest,GisOutfallServiceImplTest,GisRiverServiceImplTest \
  -Dgroups=dev \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test
```

Expected: BUILD SUCCESS. Report the number of test classes and tests from Maven output.

- [ ] **Step 12: Commit backend implementation**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineMapper.java \
        ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisTopologyServiceImpl.java \
        ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisTopologyServiceImplTest.java \
        ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisTopologyEdgePolicyTest.java
git commit -m "feat(gis): 支持业务表实时推导拓扑"
```

---

### Task 3: 前端新增共享拓扑面板

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/topology-edge/model.d.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/_shared/topology-panel.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/_shared/__tests__/topology-panel.test.ts`

**Interfaces:**
- Consumes:
  - `topologyQuery(bizType: string, bizId: ID): Promise<GisTopologyResultVO>`
- Produces:
  - `TopologyPanel` Vue component props `{ bizType?: string; bizId?: number | string }`.

- [ ] **Step 1: Extend topology model fields**

In `model.d.ts`, update `GisTopologyEdgeVO`:

```ts
export interface GisTopologyEdgeVO extends BaseEntity {
  edgeId?: number | string;
  sourceType: string;
  sourceId: number | string;
  sourceName?: string;
  sourceCode?: string;
  sourceLocated?: boolean;
  targetType: string;
  targetId: number | string;
  targetName?: string;
  targetCode?: string;
  targetLocated?: boolean;
  edgeType: string;
  flowDirection?: string;
  status?: string;
  remark?: string;
}
```

- [ ] **Step 2: Create failing shared panel test**

Create `topology-panel.test.ts`:

```ts
import { describe, expect, it } from 'vitest';

import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

const file = resolve(
  __dirname,
  '../topology-panel.vue',
);

describe('topology-panel', () => {
  it('loads topology through topologyQuery and renders groups with table', () => {
    const source = readFileSync(file, 'utf8');

    expect(source).toContain("from '@/api/gis/topology-edge'");
    expect(source).toContain('topologyQuery(props.bizType, props.bizId)');
    expect(source).toContain('暂无拓扑关系');
    expect(source).toContain('加载拓扑关系失败');
    expect(source).toContain('sourceName');
    expect(source).toContain('targetName');
    expect(source).toContain('flowDirection');
  });
});
```

- [ ] **Step 3: Run test and verify failure**

Run in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`:

```bash
pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/topology-panel.test.ts
```

Expected: FAIL because `topology-panel.vue` does not exist.

- [ ] **Step 4: Create topology panel**

Create `topology-panel.vue`:

```vue
<script setup lang="ts">
import type { GisTopologyGroupVO } from '@/api/gis/topology-edge/model';

import { computed, onMounted, ref, watch } from 'vue';

import { topologyQuery } from '@/api/gis/topology-edge';
import { Alert, Button, Empty, Space, Table, Tag } from 'antdv-next';

const props = defineProps<{ bizId?: number | string; bizType?: string }>();

const loading = ref(false);
const error = ref('');
const source = ref();
const groups = ref<GisTopologyGroupVO[]>([]);

const hasGroups = computed(() =>
  groups.value.some((group) => (group.items?.length || 0) > 0),
);

const tableScroll = { x: 900 };
const columns = [
  { dataIndex: 'sourceName', ellipsis: true, title: '来源', width: 170 },
  { dataIndex: 'sourceCode', ellipsis: true, title: '来源编号', width: 140 },
  { dataIndex: 'targetName', ellipsis: true, title: '目标', width: 170 },
  { dataIndex: 'targetCode', ellipsis: true, title: '目标编号', width: 140 },
  { dataIndex: 'flowDirection', ellipsis: true, title: '关系说明', width: 180 },
  { dataIndex: 'status', ellipsis: true, title: '状态', width: 90 },
];

async function loadTopology() {
  if (!props.bizType || !props.bizId) return;
  loading.value = true;
  error.value = '';
  try {
    const result = await topologyQuery(props.bizType, props.bizId);
    source.value = result.source;
    groups.value = result.groups || [];
  } catch {
    error.value = '加载拓扑关系失败';
  } finally {
    loading.value = false;
  }
}

watch(() => [props.bizType, props.bizId], loadTopology);
onMounted(loadTopology);
</script>

<template>
  <div class="space-y-4">
    <Alert v-if="error" :message="error" show-icon type="error">
      <template #action>
        <Button size="small" @click="loadTopology">重试</Button>
      </template>
    </Alert>

    <div v-if="source" class="rounded border border-gray-200 p-3 text-sm">
      <Space wrap>
        <span>源要素：{{ source.name || '-' }}</span>
        <span>业务类型：{{ source.bizType || '-' }}</span>
        <Tag :color="source.located ? 'green' : 'default'">
          {{ source.located ? '可定位' : '不可定位' }}
        </Tag>
      </Space>
    </div>

    <Empty v-if="!loading && !error && !hasGroups" description="暂无拓扑关系" />

    <div
      v-for="group in groups"
      v-show="group.items?.length"
      :key="`${group.direction || ''}-${group.edgeType || ''}`"
      class="space-y-2"
    >
      <div class="font-medium">
        {{ group.directionName || group.direction || '拓扑关系' }} -
        {{ group.edgeTypeName || group.edgeType || '未分组' }}
        <span class="text-gray-500">
          ({{ group.total || group.items?.length || 0 }})
        </span>
      </div>
      <Table
        :columns="columns"
        :data-source="group.items || []"
        :loading="loading"
        :pagination="false"
        :scroll="tableScroll"
        bordered
        row-key="edgeId"
        size="small"
        table-layout="fixed"
      />
    </div>
  </div>
</template>
```

- [ ] **Step 5: Run shared panel test**

```bash
pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/topology-panel.test.ts
```

Expected: PASS.

- [ ] **Step 6: Commit shared panel**

```bash
git add src/api/gis/topology-edge/model.d.ts \
        src/views/gisControl/_shared/topology-panel.vue \
        src/views/gisControl/_shared/__tests__/topology-panel.test.ts
git commit -m "feat(gis): 新增拓扑只读共享面板"
```

---

### Task 4: 前端详情页和地图弹窗模拟页接入拓扑

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/pipeline/pipeline-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/outfall/outfall-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/river/river-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/map-popup-simulator/index.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/api/gis/map-popup-simulator/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Modify: existing tests in `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/src/views/gisControl/map-popup-simulator/__tests__/`

**Interfaces:**
- Consumes:
  - `TopologyPanel` props `{ bizType?: string; bizId?: number | string }`.
- Produces:
  - Details and popup topology tabs render real topology panel.

- [ ] **Step 1: Add failing detail modal source test**

Create or extend a GIS detail modal source test under `_shared/__tests__`:

```ts
import { describe, expect, it } from 'vitest';

import { readFileSync } from 'node:fs';
import { resolve } from 'node:path';

function read(relative: string) {
  return readFileSync(resolve(__dirname, '../../', relative), 'utf8');
}

describe('business detail topology tabs', () => {
  it('connects pipeline node, pipeline, outfall and river details to topology panel', () => {
    expect(read('../pipeline-node/pipeline-node-detail-modal.vue')).toContain('TopologyPanel');
    expect(read('../pipeline/pipeline-detail-modal.vue')).toContain('TopologyPanel');
    expect(read('../outfall/outfall-detail-modal.vue')).toContain('TopologyPanel');
    expect(read('../river/river-detail-modal.vue')).toContain('TopologyPanel');
  });
});
```

Run:

```bash
pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/business-detail-topology.test.ts
```

Expected: FAIL until detail modals import and render `TopologyPanel`.

- [ ] **Step 2: Connect detail modals**

In each detail modal, add:

```ts
import TopologyPanel from '../_shared/topology-panel.vue';
```

Pipeline node tab:

```vue
<TabPane key="topology" tab="上下游拓扑">
  <TopologyPanel :biz-id="detail.nodeId" biz-type="PIPELINE_NODE" />
</TabPane>
```

Pipeline tab:

```vue
<TabPane key="topology" tab="管网拓扑">
  <TopologyPanel :biz-id="detail.pipelineId" biz-type="PIPELINE" />
</TabPane>
```

Outfall tab:

```vue
<TabPane key="topology" tab="上下游拓扑">
  <TopologyPanel :biz-id="detail.outfallId" biz-type="OUTFALL" />
</TabPane>
```

River tab:

```vue
<TabPane key="topology" tab="关联排口">
  <TopologyPanel :biz-id="detail.riverId" biz-type="RIVER" />
</TabPane>
```

Place each topology tab after the basic tab and before relations/nearby tabs.

- [ ] **Step 3: Add popup topology API**

In `map-popup-simulator/model.d.ts`, add:

```ts
export interface GisMapPopupTopologyEdge {
  edgeId?: number | string;
  sourceType?: string;
  sourceId?: number | string;
  sourceName?: string;
  sourceCode?: string;
  sourceLocated?: boolean;
  targetType?: string;
  targetId?: number | string;
  targetName?: string;
  targetCode?: string;
  targetLocated?: boolean;
  edgeType?: string;
  flowDirection?: string;
  status?: string;
}

export interface GisMapPopupTopologyGroup {
  direction?: string;
  directionName?: string;
  edgeType?: string;
  edgeTypeName?: string;
  total?: number;
  items?: GisMapPopupTopologyEdge[];
}

export interface GisMapPopupTopology {
  groups?: GisMapPopupTopologyGroup[];
  source?: GisMapPopupSummary;
  total?: number;
}
```

In `index.ts`, import the type and add API enum:

```ts
import type { GisMapPopupTopology } from './model';

enum Api {
  topology = '/gis/topology',
}

export function mapPopupTopology(bizType: GisMapPopupBizType, bizId: ID) {
  return alovaInstance.get<GisMapPopupTopology>(`${Api.topology}/${bizType}/${bizId}`);
}
```

- [ ] **Step 4: Connect popup drawer topology tab**

In `map-popup-detail-drawer.vue`, import:

```ts
import type { GisMapPopupTopology } from '@/api/gis/map-popup-simulator/model';
import { mapPopupTopology } from '@/api/gis/map-popup-simulator';
```

State:

```ts
const topology = ref<GisMapPopupTopology>();
```

Reset:

```ts
topology.value = undefined;
```

Handle tab change:

```ts
if (key === 'topology') {
  await loadTopology();
}
```

Loader:

```ts
async function loadTopology() {
  const bizType = detail.value?.bizType;
  if (
    !isMapPopupSupportedBizType(bizType) ||
    !detail.value?.bizId ||
    topology.value
  ) {
    return;
  }
  tabLoading.value = true;
  try {
    topology.value = await mapPopupTopology(bizType, detail.value.bizId);
  } finally {
    tabLoading.value = false;
  }
}
```

Replace topology placeholder branch with a card/table list:

```vue
<div v-else-if="tab.key === 'topology'" class="space-y-3">
  <div
    v-if="(topology?.groups || []).some((group) => group.items?.length)"
    class="map-popup-card-list"
  >
    <template
      v-for="group in topology?.groups || []"
      :key="`${group.direction || ''}-${group.edgeType || ''}`"
    >
      <div v-if="group.items?.length" class="map-popup-list-card">
        <div class="mb-3 text-sm font-medium break-all">
          {{ group.directionName || group.direction || '拓扑关系' }} -
          {{ group.edgeTypeName || group.edgeType || '未分组' }}
        </div>
        <div class="map-popup-card-fields">
          <div
            v-for="item in group.items"
            :key="`${item.sourceType}-${item.sourceId}-${item.targetType}-${item.targetId}-${item.edgeType}`"
            class="map-popup-card-field"
          >
            <div class="map-popup-muted text-xs">
              {{ item.flowDirection || item.edgeType || '-' }}
            </div>
            <div class="mt-1 text-sm break-all">
              {{ formatValue(item.sourceName || item.sourceCode) }}
              →
              {{ formatValue(item.targetName || item.targetCode) }}
            </div>
          </div>
        </div>
      </div>
    </template>
  </div>
  <Empty v-else description="暂无拓扑关系" />
</div>
```

Keep `history` and `warnings` placeholder:

```vue
<Alert
  v-else-if="['history', 'warnings'].includes(tab.key)"
  message="当前后台模拟页仅预留该区域，后续接入历史数据或预警接口后展示"
  show-icon
  type="info"
/>
```

- [ ] **Step 5: Update popup tests**

In `map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts`, assert:

```ts
expect(source).toContain('mapPopupTopology');
expect(source).toContain("key === 'topology'");
expect(source).toContain('暂无拓扑关系');
expect(source).not.toContain("['topology', 'history', 'warnings'].includes(tab.key)");
expect(source).not.toContain('后续接入拓扑、历史数据或预警接口后展示');
```

- [ ] **Step 6: Run frontend tests**

Run in frontend repo:

```bash
pnpm exec vitest run --dom \
  src/views/gisControl/_shared/__tests__/topology-panel.test.ts \
  src/views/gisControl/_shared/__tests__/business-detail-topology.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: PASS.

- [ ] **Step 7: Run focused ESLint**

```bash
pnpm exec eslint \
  src/api/gis/topology-edge/model.d.ts \
  src/api/gis/map-popup-simulator/index.ts \
  src/api/gis/map-popup-simulator/model.d.ts \
  src/views/gisControl/_shared/topology-panel.vue \
  src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue \
  src/views/gisControl/pipeline/pipeline-detail-modal.vue \
  src/views/gisControl/outfall/outfall-detail-modal.vue \
  src/views/gisControl/river/river-detail-modal.vue \
  src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue
```

Expected: no lint errors.

- [ ] **Step 8: Run related type error filter**

```bash
pnpm exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/gisControl/(pipeline-node|pipeline|outfall|river|_shared|map-popup-simulator)|src/api/gis/(topology-edge|map-popup-simulator)"
```

Expected: no output from the filtered paths.

- [ ] **Step 9: Commit frontend integration**

```bash
git add src/api/gis/topology-edge/model.d.ts \
        src/api/gis/map-popup-simulator/index.ts \
        src/api/gis/map-popup-simulator/model.d.ts \
        src/views/gisControl/_shared/topology-panel.vue \
        src/views/gisControl/_shared/__tests__/topology-panel.test.ts \
        src/views/gisControl/_shared/__tests__/business-detail-topology.test.ts \
        src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue \
        src/views/gisControl/pipeline/pipeline-detail-modal.vue \
        src/views/gisControl/outfall/outfall-detail-modal.vue \
        src/views/gisControl/river/river-detail-modal.vue \
        src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue \
        src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
git commit -m "feat(gis): 接入业务表推导拓扑展示"
```

---

### Task 5: 文档复盘、最终回归和收口

**Files:**
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`

**Interfaces:**
- Consumes:
  - Backend and frontend commits from Tasks 2-4.
- Produces:
  - Updated progress, pitfalls, design change status, and verification record.

- [ ] **Step 1: Run final backend regression**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home \
PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH \
mvn -pl ruoyi-modules/ruoyi-gis -am \
  -Dmaven.test.skip=false \
  -Dtest=GisTopologyServiceImplTest,GisTopologyEdgePolicyTest,GisMapRelationPolicyTest,GisMapNearbyPolicyTest,GisPipelineNodeServiceImplTest,GisPipelineServiceImplTest,GisOutfallServiceImplTest,GisRiverServiceImplTest,GisMapServiceImplTest \
  -Dgroups=dev \
  -Dsurefire.failIfNoSpecifiedTests=false \
  test
```

Expected: BUILD SUCCESS.

- [ ] **Step 2: Run final frontend regression**

Run in frontend repo:

```bash
pnpm exec vitest run --dom \
  src/views/gisControl/_shared/__tests__/topology-panel.test.ts \
  src/views/gisControl/_shared/__tests__/business-detail-topology.test.ts \
  src/views/gisControl/map-popup-simulator/__tests__/pipeline-ops-drawer.test.ts
```

Expected: PASS.

- [ ] **Step 3: Run diff checks**

Backend:

```bash
git diff --check
```

Frontend:

```bash
git -C /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web diff --check
```

Expected: no output.

- [ ] **Step 4: Update GIS design change status**

In `GIS-DESIGN-CHANGES.md`, update `GIS-CHANGE-0065` from:

```md
| ... | 🔄 处理中 |
```

to:

```md
| ... | 已完成后端业务表实时推导拓扑、前端共享拓扑面板和详情/模拟弹窗接入；后端与前端目标测试通过，`gis_topology_edge` 不再作为新拓扑展示事实来源 | ✅ 已处理 |
```

- [ ] **Step 5: Update phase2 task row**

In `gis-phase2/README.md`, update the task row:

```md
| 后台运营页面 | 业务表实时推导上下游拓扑 | ... | [设计](../specs/2026-07-14-gis-business-derived-topology-design.md) / [GIS-CHANGE-0065](../GIS-DESIGN-CHANGES.md) | 后端 `<hash>`；前端仓库 `<hash>` | JDK 25 后端目标测试通过；前端拓扑面板和模拟弹窗聚焦测试通过；ESLint、类型过滤和前后端 `git diff --check` 通过 | ✅ 已完成 |
```

Use the actual backend and frontend commit hashes from `git log --oneline -3` and `git -C ../nanda-gis-web log --oneline -3`.

- [ ] **Step 6: Update GIS skill progress**

Append to `.codex/skills/gis/SKILL.md` current progress:

```md
- 2026-07-14：GIS 业务表实时推导拓扑展示完成；`/gis/topology` 不再以 `gis_topology_edge` 为展示事实来源，管网和节点按 `gis_pipeline.start_node_id/end_node_id` 与 `gis_pipeline_node.node_code` 实时推导上下游，排口按企业、河道和同河道排口展示确定关联，前端详情页和地图弹窗模拟页接入共享拓扑面板。
```

Append known issue:

```md
- GIS 排口当前没有直接关联管网或管网节点的原始字段；拓扑展示不得通过坐标贴近、名称相似或排放去向文本臆测排口到管网/节点连接。后续若需要精确连通，应新增明确业务字段或关系模型。
```

- [ ] **Step 7: Update pitfalls**

Append to `GIS-INTEGRATION-PITFALLS.md`:

```md
## 业务表推导拓扑不得回退到拓扑表

**现象**：管网节点或排口的上下游展示如果读取 `gis_topology_edge`，业务人员修改管网起终点、节点编号、排口河道后，拓扑展示不会自动更新。

**根因**：`gis_topology_edge` 是人工维护的辅助关系表，不是管网和排口业务事实来源；依赖它会形成双写维护。

**解决方案**：`/gis/topology` 展示数据从 `gis_pipeline.start_node_id/end_node_id`、`gis_pipeline_node.node_code`、`gis_outfall.enterprise_id/river_id` 和 `gis_river.river_id` 实时推导。排口缺少管网/节点字段时只展示可确定的企业、河道和同河道排口关系。

**相关文件**：`GisTopologyServiceImpl.java`、`GisPipelineMapper.java`、`topology-panel.vue`、`map-popup-detail-drawer.vue`
```

- [ ] **Step 8: Commit documentation**

```bash
git add .codex/skills/gis/SKILL.md \
        docs/superpowers/GIS-INTEGRATION-PITFALLS.md \
        docs/superpowers/GIS-DESIGN-CHANGES.md \
        docs/superpowers/gis-phase2/README.md
git commit -m "docs(gis): 收口业务表推导拓扑记录"
```

- [ ] **Step 9: Final status report**

Report:

- Backend commit hash.
- Frontend commit hash.
- Documentation commit hash.
- Backend Maven test result with class/test count.
- Frontend Vitest result with file/test count.
- ESLint and type-filter result.
- `git status --short` for both repos.

## Plan Self-Review

Spec coverage:

- 不依赖 `gis_topology_edge`：Task 1 policy test and Task 2 implementation.
- 管网/节点由起终点字段推导：Task 1 node/pipeline tests and Task 2 mapper/service.
- 排口展示企业、河道、同河道排口：Task 1 outfall test and Task 2 outfall implementation.
- 河道展示接入排口：Task 1 river test and Task 2 river implementation.
- 前端详情页和模拟弹窗接入：Tasks 3-4.
- 不修改真实地图页：Global Constraints and Task 4 file list exclude `views/gisControl/home`.
- 复盘和台账：Task 5.

Placeholder scan:

- No `TBD`, `TODO`, or unspecified implementation placeholders remain.
- `<hash>` appears only in documentation update instructions where the executor must insert actual commit hashes after commits exist.

Type consistency:

- `TopologyPanel` consumes `bizType` and `bizId`, matching all detail modal and popup usages.
- Backend `GisTopologyEdgeVo` remains the relationship item type, matching existing `GisTopologyGroupVo.items`.
- New mapper methods are referenced consistently as `selectByStartNodeCode` and `selectByEndNodeCode`.
