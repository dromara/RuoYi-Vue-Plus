# GIS Map Relations Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 GIS 二期第 5 步地图关联设施查询后端接口，让人工前端可按 `bizType + bizId` 获取当前要素的直接关联设施并继续定位。

**Architecture:** 在现有 `GisMapServiceImpl` 上增量扩展关联查询能力。接口返回源要素摘要和分组关联项，关联项复用 `GisMapSearchItemVo`，避免新增重复定位 DTO；Mapper 只补短小默认查询方法，复杂编排放在地图 Service。

**Tech Stack:** Java 21 target with JDK25 runtime, Spring Boot, RuoYi-Plus, MyBatis-Plus, JUnit 5, Mockito.

## Global Constraints

- GIS 后端代码只在 `ruoyi-modules/ruoyi-gis` 中修改。
- 项目使用 JDK25 运行 Maven 验证。
- 所有新增 Java 类注释包含 `@author Liu Hao`，字段和方法保留 JavaDoc。
- 不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮或弹窗相关文件。
- 不实现半径周边查询、`gis_topology_edge` 拓扑维护、用户标注点和移动端页面。
- 不恢复 `GisSpatialFeatureService` 保存链路或统一空间要素同步。
- 设计变更同步维护 `docs/superpowers/GIS-DESIGN-CHANGES.md` 和 `docs/superpowers/gis-phase2/README.md`。

---

### Task 1: 文档和台账初始化

**Files:**
- Create: `docs/superpowers/specs/2026-06-21-gis-phase2-map-relations-design.md`
- Create: `docs/superpowers/plans/2026-06-21-gis-phase2-map-relations.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`

**Interfaces:**
- Produces: `GIS-CHANGE-0027` 设计变更记录；二期台账新增“关联设施”阶段行。

- [x] **Step 1: 写入设计文档**

  新增第 5 步设计文档，明确本步只实现直接关联设施后端查询接口。

- [x] **Step 2: 写入实施计划**

  新增本计划文件，任务拆分为文档、接口策略、Mapper 查询、服务行为、复盘验证。

- [x] **Step 3: 更新全局设计变更**

  在 `GIS-DESIGN-CHANGES.md` 新增 `GIS-CHANGE-0027`，状态为 `🔄 处理中`。

- [x] **Step 4: 更新二期台账**

  在 `gis-phase2/README.md` 文档索引和任务台账新增第 5 步记录，状态为 `🔄 进行中`。

- [x] **Step 5: 文档自检**

  Run: `rg -n "待补[充]|待设[计]|待实[现]|未指[定]|TB[D]|T[O]DO" docs/superpowers/specs/2026-06-21-gis-phase2-map-relations-design.md docs/superpowers/plans/2026-06-21-gis-phase2-map-relations.md`
  Expected: no output.

### Task 2: 关联设施接口策略测试

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapRelationPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapRelationBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapRelationGroupVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapRelationResultVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java`

**Interfaces:**
- Produces: `IGisMapService#queryRelations(GisMapRelationBo)` returning `GisMapRelationResultVo`.
- Produces: `GET /gis/map/relations` with `gis:map:query` permission.

- [x] **Step 1: 写失败策略测试**

  新增 `GisMapRelationPolicyTest`，断言 Controller 暴露 `GET /relations`，权限为 `gis:map:query`；断言 BO 包含 `bizType: String`、`bizId: Long`；断言结果 VO 包含 `source: GisMapSearchItemVo` 和 `groups: List`；断言分组 VO 包含 `relationType`、`relationName`、`total`、`items`；断言 Service 方法签名存在。

- [x] **Step 2: 运行策略测试确认失败**

  Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapRelationPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  Expected: compile failure because relation BO/VO/service/controller methods do not exist.

- [x] **Step 3: 新增接口模型和 Controller 骨架**

  新增 `GisMapRelationBo`、`GisMapRelationGroupVo`、`GisMapRelationResultVo`，在 `IGisMapService` 增加 `queryRelations(GisMapRelationBo bo)`，在 `GisMapController` 增加 `GET /relations`。

- [x] **Step 4: 运行策略测试确认通过**

  Run: same command as Step 2.
  Expected: `BUILD SUCCESS`.

### Task 3: Mapper 直接关联查询方法

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisOutfallMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisEmergencyPoolMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisHydraulicFacilityMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisPipelineNodeMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceBindMapper.java`

**Interfaces:**
- Produces: `selectByEnterpriseId(Long)`, `selectByRiverId(Long)`, `selectByPipelineId(Long)`, `selectEnabledByTarget(String, Long)`, `selectEnabledByDeviceId(Long)`.

- [x] **Step 1: 写服务测试中需要的 Mapper 调用约束**

  在 Task 4 的服务测试中使用这些 Mapper 方法名，先让编译失败暴露缺失接口。

- [x] **Step 2: 新增 Mapper 默认查询方法**

  在现有 Mapper 上补默认方法，使用 `Wrappers.lambdaQuery(...)` 和现有 `selectVoList(...)`，设备绑定只查询 `bindStatus = ENABLED`。

- [x] **Step 3: 运行策略测试和编译确认 Mapper 签名可用**

  Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapRelationPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  Expected: `BUILD SUCCESS`.

### Task 4: 关联设施服务行为测试和实现

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`

**Interfaces:**
- Consumes: Task 2 的 `queryRelations(GisMapRelationBo)`。
- Consumes: Task 3 的 Mapper 默认查询方法。
- Produces: 企业、排口、河道、管网、排水节点、监测设备的直接关联分组。

- [x] **Step 1: 写企业关联设施失败测试**

  测试企业源要素存在时返回源要素摘要，并按排口、应急池、监测设备三组返回关联项。

- [x] **Step 2: 写排口关联设施失败测试**

  测试排口源要素存在时返回所属企业、接入河道、同企业应急池和绑定设备分组。

- [x] **Step 3: 写管网和监测设备关联失败测试**

  测试管网返回排水节点分组；监测设备通过启用绑定反查业务目标对象，忽略 `MEASURE_POINT`。

- [x] **Step 4: 运行服务测试确认失败**

  Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  Expected: compile failure or test failure because relation behavior is not implemented.

- [x] **Step 5: 实现关联查询服务**

  在 `GisMapServiceImpl` 注入 `GisDeviceBindMapper`，新增 `queryRelations`，复用 `queryFeatureDetail` 校验源对象并生成 `source`，按业务类型分派关联查询，关联项复用现有搜索项字段结构。

- [x] **Step 6: 运行服务测试确认通过**

  Run: same command as Step 4.
  Expected: `BUILD SUCCESS`.

### Task 5: 文档复盘和最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/plans/2026-06-21-gis-phase2-map-relations.md`

**Interfaces:**
- Produces: 完成状态台账、复盘记录、验证证据。

- [x] **Step 1: 更新台账为完成**

  将 `GIS-CHANGE-0027` 和二期第 5 步任务状态更新为 `✅ 已处理/已完成`，验证记录写入目标测试结果。

- [x] **Step 2: 追加复盘**

  在 `GIS-INTEGRATION-PITFALLS.md` 按“现象 → 根因 → 解决方案 → 相关文件”记录地图关联设施接口复盘。

- [x] **Step 3: 更新 GIS skill**

  在 `.codex/skills/gis/SKILL.md` 当前进度追加第 5 步完成记录，已知问题保留前端地图人工处理边界。

- [x] **Step 4: 标记本计划任务完成**

  将本计划中实际完成的任务复选框改为 `[x]`。

- [x] **Step 5: 运行最终验证**

  Run: `git diff --check`
  Expected: no output.

  Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapRelationPolicyTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  Expected: `BUILD SUCCESS`.
