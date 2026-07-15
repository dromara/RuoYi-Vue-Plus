# 管网周边设施双端点查询 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修复管网作为源要素查询周边设施时不能取中心点的问题，改为使用关联起点和终点节点经纬度。

**Architecture:** 继续复用 `/gis/map/nearby` 现有接口协议和点设施候选查询。服务内部把单中心点抽象为一个或多个有效锚点，普通点要素使用一个锚点，管网源要素使用起点/终点节点两个锚点；候选设施按最近锚点距离过滤、排序、去重。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、AssertJ。

## Global Constraints

- GIS 后端变更位于 `ruoyi-modules/ruoyi-gis`。
- 管网不是点要素，不为管网推导中心点；管网周边查询仅使用关联起点节点和终点节点坐标。
- 显式传入 `longitude/latitude` 时优先使用显式中心点。
- 经纬度必须合法：经度 `[-180, 180]`，纬度 `[-90, 90]`。
- 每个行为变更先写失败测试，再改实现。

---

### Task 1: 管网双端点周边查询

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`

**Interfaces:**
- Consumes: `GisMapServiceImpl.queryNearby(GisMapNearbyBo bo)`
- Produces: 管网源要素未传显式中心点时，使用 `GisPipelineVo.startNode/endNode` 或 `startNodeId/endNodeId` 查询到的节点坐标作为距离锚点。

- [ ] **Step 1: Write the failing test**

在 `GisMapServiceImplTest` 新增 `queryNearbyUsesPipelineEndpointCoordinates`：构造一条管网，起点节点坐标靠近排口，终点节点坐标靠近设备；调用 `nearbyBo("PIPELINE", 5L)`，断言返回排口和设备，且不再报中心点为空。

- [ ] **Step 2: Run test to verify it fails**

Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest#queryNearbyUsesPipelineEndpointCoordinates -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: FAIL，失败原因为 `周边查询中心点不能为空`。

- [ ] **Step 3: Write minimal implementation**

在 `GisMapServiceImpl` 中新增内部锚点对象和解析方法：显式中心点返回单锚点；管网源要素返回起终点节点有效坐标；其他源要素返回详情坐标。距离计算改为候选点到所有锚点的最小值。

- [ ] **Step 4: Run test to verify it passes**

Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest#queryNearbyUsesPipelineEndpointCoordinates -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: PASS。

- [ ] **Step 5: Run focused regression**

Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapNearbyPolicyTest,GisMapRelationPolicyTest,GisMapFeatureDetailPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: 所有目标测试通过。

- [ ] **Step 6: Documentation and diff checks**

更新 `GIS-DESIGN-CHANGES.md` 和二期 README，记录管网周边查询口径调整；运行 `git diff --check`，预期无输出。
