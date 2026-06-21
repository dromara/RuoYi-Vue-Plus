# GIS Map Feature Detail Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 GIS 二期第 3 步后端地图要素详情接口，让人工前端可通过 `bizType + bizId` 获取统一详情结构和原始业务 VO。

**Architecture:** 在 `ruoyi-gis` 现有地图聚合服务上增量扩展。Controller 暴露 `GET /gis/map/feature-detail`，Service 按 `GisMapBizTypeEnum` 分派到 8 类业务 Mapper 的 `selectVoById`，再复用 `GisMapFeatureAssembler` 生成地图字段并包装为 `GisMapFeatureDetailVo`。

**Tech Stack:** Java 21 target with JDK25 runtime, Spring Boot, RuoYi-Plus, MyBatis-Plus, JUnit 5, Mockito.

## Global Constraints

- GIS 后端代码只在 `ruoyi-modules/ruoyi-gis` 中修改。
- 项目使用 JDK25 运行 Maven 验证。
- 所有新增 Java 类注释包含 `@author Liu Hao`，字段和方法保留 JavaDoc。
- 不修改 `nanda-gis-web` 地图展示、图层、搜索定位、高亮相关文件。
- 不恢复 `GisSpatialFeatureService` 保存链路或统一空间要素同步。
- 设计变更同步维护 `docs/superpowers/GIS-DESIGN-CHANGES.md` 和 `docs/superpowers/gis-phase2/README.md`。

---

### Task 1: 文档和台账初始化

**Files:**
- Create: `docs/superpowers/specs/2026-06-21-gis-phase2-map-feature-detail-design.md`
- Create: `docs/superpowers/plans/2026-06-21-gis-phase2-map-feature-detail.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`

**Interfaces:**
- Produces: `GIS-CHANGE-0025` 设计变更记录；二期台账新增“要素详情”阶段行。

- [x] **Step 1: 写入设计文档**

  新增第 3 步设计文档，明确接口为 `GET /gis/map/feature-detail`，范围只包含后端统一详情接口。

- [x] **Step 2: 写入实施计划**

  新增本计划文件，任务拆分为文档、模型接口、服务实现、验证复盘。

- [x] **Step 3: 更新全局设计变更**

  在 `GIS-DESIGN-CHANGES.md` 新增 `GIS-CHANGE-0025`，状态为 `🔄 处理中`。

- [x] **Step 4: 更新二期台账**

  在 `gis-phase2/README.md` 文档索引和任务台账新增第 3 步记录，状态为 `🔄 进行中`。

- [x] **Step 5: 文档自检**

  Run: `rg -n "待补[充]|待设[计]|待实[现]|未指[定]" docs/superpowers/specs/2026-06-21-gis-phase2-map-feature-detail-design.md docs/superpowers/plans/2026-06-21-gis-phase2-map-feature-detail.md`
  Expected: no output.

### Task 2: 新增 BO/VO 和接口策略测试

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapFeatureDetailBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapFeatureDetailVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapFeatureDetailPolicyTest.java`

**Interfaces:**
- Produces: `GisMapFeatureDetailBo#getBizType()`, `GisMapFeatureDetailBo#getBizId()`, `GisMapFeatureDetailVo`, `IGisMapService#queryFeatureDetail(GisMapFeatureDetailBo)`.

- [ ] **Step 1: 写失败策略测试**

  在 `GisMapFeatureDetailPolicyTest` 中断言 `GisMapController#featureDetail(GisMapFeatureDetailBo)` 使用 `@GetMapping("/feature-detail")` 和 `@SaCheckPermission("gis:map:query")`，并断言 BO/VO 必需字段存在。

- [ ] **Step 2: 运行策略测试确认失败**

  Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapFeatureDetailPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  Expected: compile failure because BO/VO/controller method does not exist.

- [ ] **Step 3: 新增 BO/VO 与接口声明**

  新增 `GisMapFeatureDetailBo` 和 `GisMapFeatureDetailVo`；在 `IGisMapService` 声明 `queryFeatureDetail`；在 `GisMapController` 新增 `featureDetail` 方法。

- [ ] **Step 4: 运行策略测试确认通过**

  Run: same command as Step 2.
  Expected: `Tests run: 2, Failures: 0, Errors: 0`.

### Task 3: 服务实现和行为测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`

**Interfaces:**
- Consumes: `IGisMapService#queryFeatureDetail(GisMapFeatureDetailBo)`.
- Produces: 8 类业务对象详情分派、统一地图详情包装、错误处理。

- [ ] **Step 1: 写企业详情成功测试**

  在 `GisMapServiceImplTest` 新增测试：企业 VO 有坐标时，返回 `featureId=ENTERPRISE:1`、`located=true`、`detail` 为原企业 VO。

- [ ] **Step 2: 运行测试确认失败**

  Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  Expected: test fails because `queryFeatureDetail` has no implementation or returns null.

- [ ] **Step 3: 实现企业详情最小闭环**

  在 `GisMapServiceImpl` 中按 `ENTERPRISE` 查询 `enterpriseMapper.selectVoById`，使用 `GisMapFeatureAssembler.fromEnterpriseOrNull` 包装详情。

- [ ] **Step 4: 补齐错误和缺坐标测试**

  新增测试覆盖空 `bizId`、不支持 `bizType`、查无数据、缺坐标企业 `located=false`。

- [ ] **Step 5: 补齐 8 类业务分派**

  按枚举补齐排口、应急池、河道、水利设施、管网、排水节点、监测设备分派，复用对应 `GisMapFeatureAssembler` 方法。

- [ ] **Step 6: 运行服务测试确认通过**

  Run: same command as Step 2.
  Expected: `BUILD SUCCESS`.

### Task 4: 文档复盘和最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/plans/2026-06-21-gis-phase2-map-feature-detail.md`

**Interfaces:**
- Produces: 完成状态台账、复盘记录、验证证据。

- [ ] **Step 1: 更新台账为完成**

  将 `GIS-CHANGE-0025` 和二期第 3 步任务状态更新为 `✅ 已处理/已完成`，验证记录写入目标测试结果。

- [ ] **Step 2: 追加复盘**

  在 `GIS-INTEGRATION-PITFALLS.md` 按“现象 → 根因 → 解决方案 → 相关文件”记录地图详情接口复盘。

- [ ] **Step 3: 更新 GIS skill**

  在 `.codex/skills/gis/SKILL.md` 当前进度追加第 3 步完成记录，已知问题保留前端地图人工处理边界。

- [ ] **Step 4: 标记本计划任务完成**

  将本计划中实际完成的任务复选框改为 `[x]`。

- [ ] **Step 5: 运行最终验证**

  Run: `git diff --check`
  Expected: no output.

  Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  Expected: `BUILD SUCCESS`.
