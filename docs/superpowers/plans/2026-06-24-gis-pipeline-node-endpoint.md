# GIS Pipeline Node Endpoint Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将“排水节点”产品口径调整为“节点/管网节点”，新增“管网端点”节点类型，并让管网起点、终点通过节点选择器维护且由后端校验。

**Architecture:** 后端继续沿用 `gis_pipeline_node`、`GisPipelineNode` 和 `/gis/pipelineNode`，只调整业务文案、节点类型、管网起终点校验和响应补全，避免破坏现有接口路径。前端复用已有 `GisRelationSelector` 的 `pipelineNode` 资源，把管网表单的 `startNodeId`、`endNodeId` 从手工 ID 输入改为弹窗选择；节点管理页面同步文案和端点类型交互。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MapStruct Plus、JUnit 5、Mockito、Vue 3、Vben Admin 5、TypeScript、Vitest、antdv-next。

## Global Constraints

- GIS 后端开发在 `ruoyi-modules/ruoyi-gis` 中进行，GIS 表前缀保持 `gis_`。
- 项目使用 JDK25，Maven 测试需要使用 `/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home`。
- 所有新增或修改 Java 类注释保留 `@author Liu Hao`，新增字段和方法必须有 JavaDoc。
- GIS 小数字段不使用 `decimal`，本次不新增小数字段。
- 所有枚举性质字段必须维护对应 `*Enum`，字典 SQL 与枚举值保持一致。
- GIS 设计变更已记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md` 的 `GIS-CHANGE-0040`。
- 前端地图展示文件仍由人工处理，不修改 `nanda-gis-web/apps/web-antd/src/api/gis/map`、`nanda-gis-web/apps/web-antd/src/views/gisControl/home` 或地图展示、图层、搜索定位、高亮相关文件。
- 前端全量 typecheck 存在既有基线问题，GIS 验收使用目标 Vitest 和 GIS 路径过滤 typecheck。

---

## File Structure

后端仓库根目录：`/Users/ahao/workspace/muniu-workspace/project/nanda-gis`

- Modify: `script/sql/gis.sql`
  - 将节点菜单和字典文案从“排水节点”调整为“节点/管网节点”。
  - `gis_pipeline_node_type` 追加 `PIPELINE_ENDPOINT` / “管网端点”。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineNodeTypeEnum.java`
  - 新增 `PIPELINE_ENDPOINT` 枚举。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java`
  - 将用户可见异常文案调整为“节点”。
  - 保持端点节点经纬度校验使用现有坐标校验链路。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`
  - 新增起点和终点节点引用校验。
  - 查询管网列表/详情后补齐起点、终点节点对象。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineNodeMapper.java`
  - 新增 `selectEndpointById(Long nodeId)` 默认方法，用于管网保存校验。
  - 可选新增 `selectVoMapByIds(Collection<Long> ids)`，用于管网响应补全。
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineVo.java`
  - 新增 `startNode`、`endNode` 嵌套对象，使用 `@ExcelIgnore`。
  - 新增 `startNodeName`、`endNodeName` 导出字段。
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java`
  - 覆盖管网起终点保存校验和响应补全。
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java`
  - 覆盖 `PIPELINE_ENDPOINT` 可保存。
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisRelationObjectVoPolicyTest.java`
  - 约束 `GisPipelineVo.startNode`、`GisPipelineVo.endNode` 存在并标注 `@ExcelIgnore`。

前端仓库根目录：`/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web`

- Modify: `apps/web-antd/src/api/gis/pipeline/model.d.ts`
  - `GisPipelineVO` 新增 `startNode`、`endNode`、`startNodeName`、`endNodeName`。
- Modify: `apps/web-antd/src/views/gisControl/pipeline/data.tsx`
  - `startNodeId`、`endNodeId` 改为 `GisRelationSelector`。
  - 管网列表可展示起点、终点节点名称。
- Modify: `apps/web-antd/src/views/gisControl/pipeline/pipeline-detail-modal.vue`
  - 起点、终点展示名称，缺对象时回退 ID。
- Modify: `apps/web-antd/src/views/gisControl/pipeline-node/data.tsx`
  - 保持组件路径不变，节点类型和字段文案按“节点管理”口径调整。
- Modify: `apps/web-antd/src/views/gisControl/pipeline-node/index.vue`
  - 页面标题、导入导出文件名、删除确认、导入弹窗标题改为“节点/管网节点”。
- Modify: `apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-modal.vue`
  - 标题改为“新增节点/编辑节点”。
- Modify: `apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue`
  - 标题改为“节点详情”。
- Modify: `apps/web-antd/src/views/gisControl/_shared/relation-resources.ts`
  - `pipelineNode.title` 改为“选择节点”。
- Modify tests under `apps/web-antd/src/views/gisControl/_shared/__tests__`
  - 覆盖管网起终点选择器、节点选择器文案、节点页面文案。

文档：

- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
  - 实施完成后把 `GIS-CHANGE-0040` 状态改为 `✅ 已处理` 并补充提交和验证。
- Modify: `docs/superpowers/gis-phase1/README.md`
  - 管网节点调整任务状态、提交和验证结果收口。
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
  - 如果实现中遇到问题，按“现象 → 根因 → 解决方案 → 相关文件”追加复盘。
- Modify: `.codex/skills/gis/SKILL.md`
  - 更新当前进度和已知问题。

---

### Task 1: 后端节点类型和节点口径

**Files:**
- Modify: `script/sql/gis.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineNodeTypeEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineNodeController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisEnumTypePolicyTest.java`

**Interfaces:**
- Consumes: Existing `GisPipelineNodeTypeEnum.isValid(String code)`.
- Produces: Enum value `GisPipelineNodeTypeEnum.PIPELINE_ENDPOINT`, code `"PIPELINE_ENDPOINT"`, text `"管网端点"`.

- [ ] **Step 1: Write failing backend test for endpoint node type**

Add this test to `GisPipelineNodeServiceImplTest`:

```java
@Test
void insertByBoAcceptsPipelineEndpointNodeType() {
    GisPipelineNodeBo bo = buildBo();
    bo.setNodeType("PIPELINE_ENDPOINT");
    bo.setNodeName("一号管网起点");
    bo.setWellDepth(null);
    bo.setPipeDiameter(null);
    bo.setInletCount(null);
    bo.setOutletCount(null);
    when(pipelineNodeMapper.existsByNodeCode("PN-001", null)).thenReturn(false);
    when(pipelineNodeMapper.insert(any(GisPipelineNode.class))).thenAnswer(invocation -> {
        GisPipelineNode node = invocation.getArgument(0);
        node.setNodeId(15L);
        return 1;
    });

    Boolean result = service.insertByBo(bo);

    assertThat(result).isTrue();
    assertThat(bo.getNodeId()).isEqualTo(15L);
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineNodeServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL with message containing `排水节点类型不合法` because `PIPELINE_ENDPOINT` is not yet in `GisPipelineNodeTypeEnum`.

- [ ] **Step 3: Add enum value**

Modify `GisPipelineNodeTypeEnum` so the constants include:

```java
/**
 * 管网端点。
 */
PIPELINE_ENDPOINT("PIPELINE_ENDPOINT", "管网端点"),
```

Keep the existing constructor, getters, and `isValid` implementation unchanged.

- [ ] **Step 4: Update SQL dictionary and menu copy**

In `script/sql/gis.sql`:

```sql
insert into sys_dict_type values(1762510000000000009, 'GIS节点类型', 'gis_pipeline_node_type', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS节点类型');
insert into sys_dict_data values(1762520000000000085, 5, '管网端点', 'PIPELINE_ENDPOINT', 'gis_pipeline_node_type', '', 'default', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '管网端点');
```

Also replace only backend management menu/button labels under `gis:pipelineNode:*`:

```sql
'排水节点管理' -> '节点管理'
'排水节点查询' -> '节点查询'
'排水节点新增' -> '节点新增'
'排水节点修改' -> '节点修改'
'排水节点状态' -> '节点状态'
'排水节点删除' -> '节点删除'
'排水节点导入' -> '节点导入'
'排水节点导出' -> '节点导出'
'GIS排水节点管理菜单' -> 'GIS节点管理菜单'
```

Do not change `gis_map_layer_config` layer name or `gis_device_bind_target_type` / `gis_topology_object_type` dictionary values in this task.

- [ ] **Step 5: Adjust user-facing backend copy for node CRUD**

In `GisPipelineNodeServiceImpl` and `GisPipelineNodeController`, change only user-facing messages and logs from “排水节点” to “节点” where they belong to the management page:

```java
throw new ServiceException("节点编号不能为空");
throw new ServiceException("节点名称不能为空");
throw new ServiceException("节点编号已存在");
throw new ServiceException("节点类型不合法");
```

For controller export/import:

```java
ExcelBuilder.of(list, GisPipelineNodeVo.class).sheetName("节点").toResponse(response);
auditLogService.recordExport("pipelineNode", bo, list.size(), GisExportResultStatusEnum.SUCCESS.getCode(), "导出节点");
ExcelBuilder.of(new ArrayList<>(), GisPipelineNodeBo.class).sheetName("节点").toResponse(response);
```

- [ ] **Step 6: Update affected test assertions**

In `GisPipelineNodeServiceImplTest`, update existing expected messages:

```java
.hasMessage("节点编号已存在");
.hasMessage("节点类型不合法");
```

- [ ] **Step 7: Run backend target tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineNodeServiceImplTest,GisEnumTypePolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS, including the new endpoint-node test.

- [ ] **Step 8: Commit backend node type work**

```bash
git add script/sql/gis.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisPipelineNodeTypeEnum.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisPipelineNodeController.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineNodeServiceImplTest.java
git commit -m "feat: 新增管网端点节点类型"
```

---

### Task 2: 后端管网起终点保存校验

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineNodeMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java`

**Interfaces:**
- Consumes: `GisPipelineNodeMapper.selectVoById(Long id)` from MyBatis-Plus mapper inheritance.
- Produces: Private service method `validEndpointNodes(GisPipeline entity)` invoked by `validEntityBeforeSave`.

- [ ] **Step 1: Add failing tests for endpoint validation**

In `GisPipelineServiceImplTest`, add imports:

```java
import org.dromara.gis.domain.GisPipeline;
import org.dromara.gis.domain.bo.GisPipelineBo;
import org.dromara.gis.domain.bo.GisPipelineBoToGisPipelineMapper;
import org.dromara.gis.domain.bo.GisPipelineBoToGisPipelineMapperImpl;
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import org.dromara.gis.GisTestConverterFactory;
import org.dromara.common.core.utils.SpringUtils;
import org.springframework.context.ApplicationContext;
```

Add helper methods:

```java
private GisPipelineBo buildBo() {
    GisPipelineBo bo = new GisPipelineBo();
    bo.setPipelineId(3L);
    bo.setDeptId(10L);
    bo.setPipelineCode("GW-001");
    bo.setPipelineName("一号管网");
    bo.setPipelineType("RAIN");
    bo.setStartNodeId(101L);
    bo.setEndNodeId(102L);
    bo.setStatus("0");
    return bo;
}

private GisPipelineNodeVo endpoint(Long nodeId, Long deptId, Long pipelineId) {
    GisPipelineNodeVo vo = new GisPipelineNodeVo();
    vo.setNodeId(nodeId);
    vo.setDeptId(deptId);
    vo.setPipelineId(pipelineId);
    vo.setNodeCode("NODE-" + nodeId);
    vo.setNodeName("节点" + nodeId);
    return vo;
}
```

Add tests:

```java
@Test
void insertByBoRejectsMissingStartNode() {
    GisPipelineBo bo = buildBo();
    bo.setStartNodeId(null);

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("起点节点不能为空");

    verify(pipelineMapper, never()).insert(any(GisPipeline.class));
}

@Test
void insertByBoRejectsMissingEndNode() {
    GisPipelineBo bo = buildBo();
    bo.setEndNodeId(null);

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("终点节点不能为空");

    verify(pipelineMapper, never()).insert(any(GisPipeline.class));
}

@Test
void insertByBoRejectsSameEndpointNode() {
    GisPipelineBo bo = buildBo();
    bo.setEndNodeId(101L);

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("起点节点和终点节点不能相同");

    verify(pipelineMapper, never()).insert(any(GisPipeline.class));
}

@Test
void insertByBoRejectsMissingEndpointRecord() {
    GisPipelineBo bo = buildBo();
    when(pipelineMapper.existsByPipelineCode("GW-001", 3L)).thenReturn(false);
    when(pipelineNodeMapper.selectVoById(101L)).thenReturn(null);

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("起点节点不存在");

    verify(pipelineMapper, never()).insert(any(GisPipeline.class));
}

@Test
void insertByBoRejectsEndpointFromOtherPark() {
    GisPipelineBo bo = buildBo();
    when(pipelineMapper.existsByPipelineCode("GW-001", 3L)).thenReturn(false);
    when(pipelineNodeMapper.selectVoById(101L)).thenReturn(endpoint(101L, 11L, null));

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("起点节点所属园区与管网不一致");

    verify(pipelineMapper, never()).insert(any(GisPipeline.class));
}

@Test
void insertByBoRejectsEndpointBoundToOtherPipeline() {
    GisPipelineBo bo = buildBo();
    when(pipelineMapper.existsByPipelineCode("GW-001", 3L)).thenReturn(false);
    when(pipelineNodeMapper.selectVoById(101L)).thenReturn(endpoint(101L, 10L, 99L));

    assertThatThrownBy(() -> service.insertByBo(bo))
        .isInstanceOf(ServiceException.class)
        .hasMessage("起点节点已绑定其他管网");

    verify(pipelineMapper, never()).insert(any(GisPipeline.class));
}

@Test
void insertByBoAcceptsValidEndpointNodes() {
    GisPipelineBo bo = buildBo();
    when(pipelineMapper.existsByPipelineCode("GW-001", 3L)).thenReturn(false);
    when(pipelineNodeMapper.selectVoById(101L)).thenReturn(endpoint(101L, 10L, 3L));
    when(pipelineNodeMapper.selectVoById(102L)).thenReturn(endpoint(102L, 10L, null));
    when(pipelineMapper.insert(any(GisPipeline.class))).thenAnswer(invocation -> {
        GisPipeline pipeline = invocation.getArgument(0);
        pipeline.setPipelineId(3L);
        return 1;
    });

    Boolean result = service.insertByBo(bo);

    assertThat(result).isTrue();
    verify(pipelineMapper).insert(any(GisPipeline.class));
}
```

In `TestConfig`, register MapStruct Plus converter:

```java
@Bean
GisPipelineBoToGisPipelineMapper gisPipelineBoToGisPipelineMapper() {
    return new GisPipelineBoToGisPipelineMapperImpl();
}

@Bean
static SpringUtils springUtils() {
    return new SpringUtils();
}

@Bean
io.github.linpeilie.Converter converter(ApplicationContext applicationContext) {
    return new io.github.linpeilie.Converter(new GisTestConverterFactory());
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because `GisPipelineServiceImpl` does not validate endpoint nodes.

- [ ] **Step 3: Implement endpoint validation**

Add imports to `GisPipelineServiceImpl`:

```java
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import java.util.Objects;
```

Call validation inside `validEntityBeforeSave` after enum/status/non-negative checks:

```java
validEndpointNodes(entity);
```

Add methods:

```java
/**
 * 校验管网起点和终点节点。
 *
 * @param entity 管网基础信息
 */
private void validEndpointNodes(GisPipeline entity) {
    if (entity.getStartNodeId() == null) {
        throw new ServiceException("起点节点不能为空");
    }
    if (entity.getEndNodeId() == null) {
        throw new ServiceException("终点节点不能为空");
    }
    if (Objects.equals(entity.getStartNodeId(), entity.getEndNodeId())) {
        throw new ServiceException("起点节点和终点节点不能相同");
    }
    validEndpointNode(entity, entity.getStartNodeId(), "起点节点");
    validEndpointNode(entity, entity.getEndNodeId(), "终点节点");
}

/**
 * 校验单个管网端点节点。
 *
 * @param pipeline 管网基础信息
 * @param nodeId   节点ID
 * @param label    节点标签
 */
private void validEndpointNode(GisPipeline pipeline, Long nodeId, String label) {
    GisPipelineNodeVo node = pipelineNodeMapper.selectVoById(nodeId);
    if (node == null) {
        throw new ServiceException(label + "不存在");
    }
    if (pipeline.getDeptId() != null && node.getDeptId() != null && !Objects.equals(pipeline.getDeptId(), node.getDeptId())) {
        throw new ServiceException(label + "所属园区与管网不一致");
    }
    if (node.getPipelineId() != null && !Objects.equals(node.getPipelineId(), pipeline.getPipelineId())) {
        throw new ServiceException(label + "已绑定其他管网");
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [ ] **Step 5: Commit backend validation**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java
git commit -m "feat: 校验管网起终点节点"
```

---

### Task 3: 后端管网起终点响应补全和导出字段

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineNodeMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisRelationObjectVoPolicyTest.java`

**Interfaces:**
- Produces: `GisPipelineVo#getStartNode()`, `getEndNode()`, `getStartNodeName()`, `getEndNodeName()`.
- Produces: `GisPipelineNodeMapper.selectVoMapByIds(Collection<Long> ids): Map<Long, GisPipelineNodeVo>`.

- [ ] **Step 1: Write policy test for VO relation fields**

In `GisRelationObjectVoPolicyTest`, add assertions:

```java
assertRelationField(GisPipelineVo.class, "startNode", GisPipelineNodeVo.class);
assertRelationField(GisPipelineVo.class, "endNode", GisPipelineNodeVo.class);
assertExcelIgnore(GisPipelineVo.class, "startNode");
assertExcelIgnore(GisPipelineVo.class, "endNode");
```

If `assertExcelIgnore` does not exist, add this helper:

```java
private void assertExcelIgnore(Class<?> owner, String fieldName) throws NoSuchFieldException {
    Field field = owner.getDeclaredField(fieldName);
    assertThat(field.getAnnotation(ExcelIgnore.class))
        .as(owner.getSimpleName() + "." + fieldName + " should be ignored by Excel")
        .isNotNull();
}
```

and import:

```java
import org.apache.fesod.excel.annotation.ExcelIgnore;
import java.lang.reflect.Field;
```

- [ ] **Step 2: Add service tests for enrichment**

In `GisPipelineServiceImplTest`, add:

```java
@Test
void queryListEnrichesStartAndEndNodes() {
    GisPipelineVo pipeline = new GisPipelineVo();
    pipeline.setPipelineId(3L);
    pipeline.setStartNodeId(101L);
    pipeline.setEndNodeId(102L);
    when(pipelineMapper.selectVoList(any())).thenReturn(List.of(pipeline));
    when(pipelineNodeMapper.selectVoMapByIds(List.of(101L, 102L))).thenReturn(Map.of(
        101L, endpoint(101L, 10L, 3L),
        102L, endpoint(102L, 10L, 3L)
    ));

    List<GisPipelineVo> result = service.queryList(new GisPipelineBo());

    assertThat(result.getFirst().getStartNode().getNodeName()).isEqualTo("节点101");
    assertThat(result.getFirst().getEndNode().getNodeName()).isEqualTo("节点102");
    assertThat(result.getFirst().getStartNodeName()).isEqualTo("节点101");
    assertThat(result.getFirst().getEndNodeName()).isEqualTo("节点102");
}

@Test
void queryByIdEnrichesStartAndEndNodes() {
    GisPipelineVo pipeline = new GisPipelineVo();
    pipeline.setPipelineId(3L);
    pipeline.setStartNodeId(101L);
    pipeline.setEndNodeId(102L);
    when(pipelineMapper.selectVoById(3L)).thenReturn(pipeline);
    when(pipelineNodeMapper.selectVoMapByIds(List.of(101L, 102L))).thenReturn(Map.of(
        101L, endpoint(101L, 10L, 3L),
        102L, endpoint(102L, 10L, 3L)
    ));

    GisPipelineVo result = service.queryById(3L);

    assertThat(result.getStartNodeName()).isEqualTo("节点101");
    assertThat(result.getEndNodeName()).isEqualTo("节点102");
}
```

Add import:

```java
import java.util.Map;
```

- [ ] **Step 3: Run tests to verify failure**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineServiceImplTest,GisRelationObjectVoPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because VO fields and mapper method do not exist.

- [ ] **Step 4: Add VO fields**

In `GisPipelineVo`, add imports:

```java
import org.apache.fesod.excel.annotation.ExcelIgnore;
```

Add fields after `endNodeId`:

```java
/**
 * 起点节点。
 */
@ExcelIgnore
private GisPipelineNodeVo startNode;

/**
 * 终点节点。
 */
@ExcelIgnore
private GisPipelineNodeVo endNode;

/**
 * 起点节点名称。
 */
@ExcelProperty(value = "起点节点名称")
private String startNodeName;

/**
 * 终点节点名称。
 */
@ExcelProperty(value = "终点节点名称")
private String endNodeName;
```

- [ ] **Step 5: Add mapper batch helper**

In `GisPipelineNodeMapper`, add imports:

```java
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
```

Add default method:

```java
/**
 * 按节点ID批量查询节点映射。
 *
 * @param nodeIds 节点ID集合
 * @return 节点ID到节点视图对象的映射
 */
default Map<Long, GisPipelineNodeVo> selectVoMapByIds(Collection<Long> nodeIds) {
    if (nodeIds == null || nodeIds.isEmpty()) {
        return Map.of();
    }
    List<Long> cleanIds = nodeIds.stream()
        .filter(Objects::nonNull)
        .distinct()
        .toList();
    if (cleanIds.isEmpty()) {
        return Map.of();
    }
    return selectVoByIds(cleanIds).stream()
        .collect(Collectors.toMap(GisPipelineNodeVo::getNodeId, item -> item, (left, right) -> left));
}
```

- [ ] **Step 6: Implement enrichment in service**

In `GisPipelineServiceImpl`, add imports:

```java
import org.dromara.gis.domain.vo.GisPipelineNodeVo;
import java.util.ArrayList;
import java.util.Map;
```

Update query methods:

```java
public GisPipelineVo queryById(Long pipelineId) {
    GisPipelineVo vo = pipelineMapper.selectVoById(pipelineId);
    enrichEndpointNodes(vo == null ? List.of() : List.of(vo));
    return vo;
}

public PageResult<GisPipelineVo> queryPageList(GisPipelineBo bo, PageQuery pageQuery) {
    Page<GisPipelineVo> result = pipelineMapper.selectVoPage(pageQuery.build(), buildQueryWrapper(bo));
    enrichEndpointNodes(result.getRecords());
    return PageResult.build(result.getRecords(), result.getTotal());
}

public List<GisPipelineVo> queryList(GisPipelineBo bo) {
    List<GisPipelineVo> records = pipelineMapper.selectVoList(buildQueryWrapper(bo));
    enrichEndpointNodes(records);
    return records;
}
```

Add methods:

```java
/**
 * 补全管网起点和终点节点。
 *
 * @param records 管网响应列表
 */
private void enrichEndpointNodes(List<GisPipelineVo> records) {
    if (records == null || records.isEmpty()) {
        return;
    }
    List<Long> nodeIds = new ArrayList<>();
    records.forEach(item -> {
        nodeIds.add(item.getStartNodeId());
        nodeIds.add(item.getEndNodeId());
    });
    Map<Long, GisPipelineNodeVo> nodeMap = pipelineNodeMapper.selectVoMapByIds(nodeIds);
    records.forEach(item -> {
        fillEndpointNode(item, nodeMap);
    });
}

/**
 * 填充单条管网的起点和终点节点。
 *
 * @param pipeline 管网响应
 * @param nodeMap  节点映射
 */
private static void fillEndpointNode(GisPipelineVo pipeline, Map<Long, GisPipelineNodeVo> nodeMap) {
    GisPipelineNodeVo startNode = nodeMap.get(pipeline.getStartNodeId());
    pipeline.setStartNode(startNode);
    pipeline.setStartNodeName(startNode == null ? null : startNode.getNodeName());
    GisPipelineNodeVo endNode = nodeMap.get(pipeline.getEndNodeId());
    pipeline.setEndNode(endNode);
    pipeline.setEndNodeName(endNode == null ? null : endNode.getNodeName());
}
```

- [ ] **Step 7: Run backend tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineServiceImplTest,GisRelationObjectVoPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [ ] **Step 8: Commit backend response work**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisPipelineVo.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineNodeMapper.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisPipelineServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisPipelineServiceImplTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisRelationObjectVoPolicyTest.java
git commit -m "feat: 返回管网起终点节点"
```

---

### Task 4: 前端管网起终点节点选择器

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/api/gis/pipeline/model.d.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/data.tsx`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/pipeline-detail-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts`

**Interfaces:**
- Consumes: `GisRelationSelector` registered form component, target `"pipelineNode"`.
- Consumes: `GisPipelineVO.startNode?: GisPipelineNodeVO | null`, `endNode?: GisPipelineNodeVO | null`.
- Produces: Pipeline modal fields `startNodeId` and `endNodeId` as selector-based required fields.

- [ ] **Step 1: Write failing schema test**

Create `apps/web-antd/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts`:

```ts
import { describe, expect, it, vi } from 'vitest';

vi.mock('#/utils/dict', () => ({
  getDictOptions: (dictName: string) => [
    { dictLabel: dictName, dictValue: dictName, label: dictName, value: dictName },
  ],
}));

vi.mock('@vben/utils', () => ({
  getPopupContainer: () => document.body,
}));

vi.mock('../../_shared/park-dept', () => ({
  parkDeptTreeSelectSchema: (fieldName = 'deptId') => ({
    component: 'GisParkDeptSelect',
    fieldName,
    label: '所属园区',
  }),
  renderDeptName: (record: Record<string, any>) => record.deptName ?? record.deptId ?? '',
}));

vi.mock('../../_shared/render', () => ({
  formatGisOption: () => undefined,
  formatGisRelationName: (target: any, fallback: any, nameField: string) =>
    target?.[nameField] ?? fallback ?? '',
}));

import { columns, modalSchema } from '../data';

function field(name: string) {
  return modalSchema().find((item) => item.fieldName === name);
}

describe('GIS pipeline schema', () => {
  it('uses relation selectors for start and end nodes', () => {
    expect(field('startNodeId')?.component).toBe('GisRelationSelector');
    expect(field('startNodeId')?.componentProps).toMatchObject({
      target: 'pipelineNode',
    });
    expect(field('startNodeId')?.rules).toBe('selectRequired');

    expect(field('endNodeId')?.component).toBe('GisRelationSelector');
    expect(field('endNodeId')?.componentProps).toMatchObject({
      target: 'pipelineNode',
    });
    expect(field('endNodeId')?.rules).toBe('selectRequired');
  });

  it('shows endpoint node names in pipeline list columns', () => {
    expect(columns?.some((item: any) => item.field === 'startNodeId' && item.title === '起点节点')).toBe(true);
    expect(columns?.some((item: any) => item.field === 'endNodeId' && item.title === '终点节点')).toBe(true);
  });
});
```

- [ ] **Step 2: Run test to verify it fails**

Run from frontend root:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts
```

Expected: FAIL because `startNodeId` and `endNodeId` are still `InputNumber`.

- [ ] **Step 3: Update frontend types**

In `apps/web-antd/src/api/gis/pipeline/model.d.ts`, add import:

```ts
import type { GisPipelineNodeVO } from '#/api/gis/pipeline-node/model';
```

Add fields to `GisPipelineVO`:

```ts
  startNode?: GisPipelineNodeVO | null;
  endNode?: GisPipelineNodeVO | null;
  startNodeName?: string;
  endNodeName?: string;
```

- [ ] **Step 4: Update pipeline schema**

In `pipeline/data.tsx`, import `formatGisRelationName`:

```ts
import { formatGisOption, formatGisRelationName } from '../_shared/render';
```

Add columns after `deptName`:

```ts
  {
    field: 'startNodeId',
    formatter: ({ row }) =>
      row.startNodeName ?? formatGisRelationName(row.startNode, row.startNodeId, 'nodeName'),
    minWidth: 140,
    title: '起点节点',
  },
  {
    field: 'endNodeId',
    formatter: ({ row }) =>
      row.endNodeName ?? formatGisRelationName(row.endNode, row.endNodeId, 'nodeName'),
    minWidth: 140,
    title: '终点节点',
  },
```

Replace modal fields:

```ts
  {
    component: 'GisRelationSelector',
    componentProps: { target: 'pipelineNode' },
    fieldName: 'startNodeId',
    label: '起点节点',
    rules: 'selectRequired',
  },
  {
    component: 'GisRelationSelector',
    componentProps: { target: 'pipelineNode' },
    fieldName: 'endNodeId',
    label: '终点节点',
    rules: 'selectRequired',
  },
```

- [ ] **Step 5: Update detail modal display**

In `pipeline/pipeline-detail-modal.vue`, replace endpoint fields:

```ts
  {
    field: 'startNodeId',
    label: '起点节点',
    render: (value, record) => record.startNodeName ?? record.startNode?.nodeName ?? value ?? '-',
  },
  {
    field: 'endNodeId',
    label: '终点节点',
    render: (value, record) => record.endNodeName ?? record.endNode?.nodeName ?? value ?? '-',
  },
```

If the local detail helper does not support `(value, record)`, use the existing render function signature in that file and preserve the same fallback order.

- [ ] **Step 6: Run frontend tests**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

Expected: PASS.

- [ ] **Step 7: Commit frontend pipeline selector work**

Run from frontend root:

```bash
git add apps/web-antd/src/api/gis/pipeline/model.d.ts apps/web-antd/src/views/gisControl/pipeline/data.tsx apps/web-antd/src/views/gisControl/pipeline/pipeline-detail-modal.vue apps/web-antd/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts
git commit -m "feat: 管网起终点改为节点选择"
```

---

### Task 5: 前端节点管理文案和选择器资源口径

**Files:**
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/relation-resources.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/index.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-modal.vue`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue`
- Create: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/pipeline-node/__tests__/pipeline-node-copy.test.ts`
- Modify: `/Users/ahao/workspace/muniu-workspace/project/nanda-gis-web/apps/web-antd/src/views/gisControl/README.md`

**Interfaces:**
- Produces: `getGisRelationResource('pipelineNode').title === '选择节点'`.
- Produces: visible copy “节点列表”、“节点导入”、“新增节点”、“编辑节点”、“节点详情”.

- [ ] **Step 1: Update relation selector test expectation**

In `relation-selector.test.ts`, change expected pipeline node resource tuple:

```ts
['pipelineNode', 'nodeId', 'nodeCode', 'nodeName', '选择节点'],
```

- [ ] **Step 2: Add copy test**

Create `pipeline-node/__tests__/pipeline-node-copy.test.ts`:

```ts
import { describe, expect, it } from 'vitest';
import { readFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const testDir = dirname(fileURLToPath(import.meta.url));
const pageDir = resolve(testDir, '..');

function source(fileName: string) {
  return readFileSync(resolve(pageDir, fileName), 'utf8');
}

describe('GIS pipeline node copy', () => {
  it('uses node management copy instead of drainage node copy', () => {
    expect(source('index.vue')).toContain('节点列表');
    expect(source('index.vue')).toContain("buildExportFileName('节点信息')");
    expect(source('index.vue')).toContain("templateFileName: '节点导入模板.xlsx'");
    expect(source('index.vue')).toContain("title: '节点导入'");
    expect(source('index.vue')).not.toContain('排水节点');

    expect(source('pipeline-node-modal.vue')).toContain("'编辑节点' : '新增节点'");
    expect(source('pipeline-node-detail-modal.vue')).toContain('title="节点详情"');
  });
});
```

- [ ] **Step 3: Run tests to verify failure**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts apps/web-antd/src/views/gisControl/pipeline-node/__tests__/pipeline-node-copy.test.ts
```

Expected: FAIL because copy still contains “排水节点” and resource title is “选择排水节点”.

- [ ] **Step 4: Update relation resource title**

In `relation-resources.ts`, update:

```ts
title: '选择节点',
```

- [ ] **Step 5: Update pipeline-node visible copy**

In `pipeline-node/index.vue`, replace visible copy:

```ts
content: `确认删除选中的${ids.length}条节点记录吗？`,
fileName: buildExportFileName('节点信息'),
templateFileName: '节点导入模板.xlsx',
title: '节点导入',
```

Template:

```vue
<BasicTable table-title="节点列表">
```

In `pipeline-node-modal.vue`:

```ts
const title = computed(() => (mode.value === 'edit' ? '编辑节点' : '新增节点'));
```

In `pipeline-node-detail-modal.vue`:

```vue
<BasicModal class="w-[900px]" title="节点详情">
```

In `views/gisControl/README.md`, update the row:

```md
| 节点管理 | `gisControl/pipeline-node/index` |
```

and change “管网查看排水节点” to “管网查看节点”.

- [ ] **Step 6: Run frontend tests**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts apps/web-antd/src/views/gisControl/pipeline-node/__tests__/pipeline-node-copy.test.ts
```

Expected: PASS.

- [ ] **Step 7: Commit frontend copy work**

Run from frontend root:

```bash
git add apps/web-antd/src/views/gisControl/_shared/relation-resources.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts apps/web-antd/src/views/gisControl/pipeline-node/index.vue apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-modal.vue apps/web-antd/src/views/gisControl/pipeline-node/pipeline-node-detail-modal.vue apps/web-antd/src/views/gisControl/pipeline-node/__tests__/pipeline-node-copy.test.ts apps/web-antd/src/views/gisControl/README.md
git commit -m "feat: 节点管理文案收口"
```

---

### Task 6: 后端和前端回归验证

**Files:**
- No source file changes expected.
- Verification commands produce console output only.

**Interfaces:**
- Consumes: All commits from Tasks 1-5.
- Produces: Verification evidence for documentation closeout.

- [ ] **Step 1: Run backend target tests**

Run from backend root:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPipelineServiceImplTest,GisPipelineNodeServiceImplTest,GisRelationObjectVoPolicyTest,GisEnumTypePolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS.

- [ ] **Step 2: Run backend compile**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests=true compile
```

Expected: `BUILD SUCCESS`.

- [ ] **Step 3: Run frontend GIS target tests**

Run from frontend root:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
NODE_PATH=node_modules node_modules/.bin/vitest run --dom apps/web-antd/src/views/gisControl/pipeline/__tests__/pipeline-schema.test.ts apps/web-antd/src/views/gisControl/pipeline-node/__tests__/pipeline-node-copy.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector.test.ts apps/web-antd/src/views/gisControl/_shared/__tests__/relation-selector-schema.test.ts
```

Expected: PASS.

- [ ] **Step 4: Run frontend GIS filtered typecheck**

Run from frontend root:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
pnpm -F @vben/web-antd exec vue-tsc --noEmit --skipLibCheck --ignoreDeprecations 6.0 2>&1 | rg "src/views/gisControl|src/api/gis|src/adapter/component"
```

Expected: no output. If command exits `1` because `rg` found no matches, record that as acceptable.

- [ ] **Step 5: Run diff whitespace checks**

Run:

```bash
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis
git diff --check
cd /Users/ahao/workspace/muniu-workspace/project/nanda-gis-web
git diff --check
```

Expected: no output from both commands.

---

### Task 7: Documentation, stage ledger, and GIS review notes

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase1/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

**Interfaces:**
- Consumes: Backend and frontend commit hashes and verification outputs from Tasks 1-6.
- Produces: Updated `GIS-CHANGE-0040`, phase ledger, and skill progress.

- [ ] **Step 1: Update global design change**

In `docs/superpowers/GIS-DESIGN-CHANGES.md`, update `GIS-CHANGE-0040` processing result with the concrete backend and frontend commit hashes created during Tasks 1-5:

```md
已完成管网节点与起终点选择调整：后端写入 Tasks 1、2、3、7 产生的提交号，前端仓库写入 Tasks 4、5 产生的提交号；`gis_pipeline_node` 保持底层表和接口路径不变，页面文案调整为节点管理；新增 `PIPELINE_ENDPOINT` / “管网端点”；管网新增/编辑起点和终点改为 `GisRelationSelector` 弹窗选择；后端拒绝空起终点、相同节点、节点不存在、跨园区节点和绑定其他管网节点；目标测试和 GIS 路径 typecheck 通过
```

Set status to:

```md
✅ 已处理
```

- [ ] **Step 2: Update phase ledger**

In `docs/superpowers/gis-phase1/README.md`, update the “管网节点调整” row:

```md
| 管网节点调整 | 管网节点口径与起终点选择 | 将“排水节点管理”产品口径调整为“节点管理/管网节点管理”，新增“管网端点”节点类型，管网起点和终点改为弹窗选择并补齐后端校验 | [设计](../specs/2026-06-24-gis-pipeline-node-endpoint-design.md) / [计划](../plans/2026-06-24-gis-pipeline-node-endpoint.md) / [GIS-CHANGE-0040](../GIS-DESIGN-CHANGES.md) | 后端写入 Tasks 1、2、3、7 产生的提交号；前端仓库写入 Tasks 4、5 产生的提交号 | 后端目标测试、后端编译、前端目标 Vitest、GIS 路径过滤 typecheck、前后端 diff 空白检查通过 | ✅ 已完成 |
```

Append verification records with the exact commands and results from Task 6.

- [ ] **Step 3: Add GIS integration pitfall only if implementation discovered a pitfall**

If implementation had a real issue, append this shape to `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`:

```md
## 管网起终点节点选择与节点管理口径

**现象**：管网起点和终点历史上以手工 ID 输入，且“排水节点”文案误导为检查井业务。

**根因**：一期建模预留了 `start_node_id`、`end_node_id`，但前端没有接入关联选择器，后端也未校验节点引用。

**解决方案**：管网页面起终点改用 `GisRelationSelector` 选择 `pipelineNode`，后端保存时校验节点存在、不同、同园区和未绑定其他管网；节点管理新增“管网端点”类型。

**相关文件**：`GisPipelineServiceImpl.java`、`GisPipelineVo.java`、`GisPipelineNodeTypeEnum.java`、`pipeline/data.tsx`、`pipeline-node/index.vue`
```

If there was no new pitfall beyond the planned implementation, do not add noise.

- [ ] **Step 4: Update GIS skill progress**

In `.codex/skills/gis/SKILL.md`, append current progress:

```md
- 2026-06-24：GIS 管网节点与起终点选择调整完成；“排水节点管理”产品口径收口为“节点管理/管网节点管理”，新增“管网端点”节点类型，管网起点和终点改为关联选择器弹窗选择，后端补齐起终点节点存在性、同园区、不同节点和管网归属校验。
```

If implementation reveals a new durable constraint, add it to “已知问题”；otherwise do not add new known issue.

- [ ] **Step 5: Run document checks**

Run from backend root:

```bash
rg -n "后续补充|未收口标记|提交号稍后填写" docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase1/README.md docs/superpowers/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
git diff --check
```

Expected: no placeholder output related to this task; `git diff --check` has no output.

- [ ] **Step 6: Commit documentation closeout**

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase1/README.md docs/superpowers/GIS-INTEGRATION-PITFALLS.md .codex/skills/gis/SKILL.md
git commit -m "docs: 收口管网节点起终点调整"
```

---

## Plan Self-Review

- Spec coverage: The plan covers node management wording, `PIPELINE_ENDPOINT`, backend endpoint validation, pipeline response enrichment, frontend relation selectors, frontend copy, verification, and GIS documentation closeout.
- Scope boundary: The plan does not modify GIS map display files and keeps `gis_pipeline_node` table, `/gis/pipelineNode` route, and existing `PIPELINE_NODE` biz type stable.
- Type consistency: `startNodeId` and `endNodeId` remain ID fields; `startNode` and `endNode` are `GisPipelineNodeVo` / `GisPipelineNodeVO`; selector target remains `pipelineNode`.
- Placeholder scan: No task uses deferred implementation language; each code-changing step includes exact snippets and commands.
