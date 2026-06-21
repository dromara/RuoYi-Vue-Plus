# GIS Map Favorite Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 GIS 二期第 4 步地图常用点位收藏定位后端接口，让人工前端可管理当前用户收藏并获取可定位地图摘要。

**Architecture:** 在现有 `GisMapServiceImpl` 上增量扩展收藏能力。新增 `gis_map_favorite` 单表实体、BO、VO、Mapper，Controller 在 `/gis/map` 下提供收藏列表、新增和删除接口；服务层复用 `queryFeatureDetail` 获取定位摘要并保持用户级隔离。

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
- Create: `docs/superpowers/specs/2026-06-21-gis-phase2-map-favorite-design.md`
- Create: `docs/superpowers/plans/2026-06-21-gis-phase2-map-favorite.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`

**Interfaces:**
- Produces: `GIS-CHANGE-0026` 设计变更记录；二期台账新增“收藏定位”阶段行。

- [x] **Step 1: 写入设计文档**

  新增第 4 步设计文档，明确只实现后端收藏接口和数据表。

- [x] **Step 2: 写入实施计划**

  新增本计划文件，任务拆分为文档、接口策略、模型 SQL、服务行为、复盘验证。

- [x] **Step 3: 更新全局设计变更**

  在 `GIS-DESIGN-CHANGES.md` 新增 `GIS-CHANGE-0026`，状态为 `🔄 处理中`。

- [x] **Step 4: 更新二期台账**

  在 `gis-phase2/README.md` 文档索引和任务台账新增第 4 步记录，状态为 `🔄 进行中`。

- [x] **Step 5: 文档自检**

  Run: `rg -n "待补[充]|待设[计]|待实[现]|未指[定]|TB[D]|T[O]DO" docs/superpowers/specs/2026-06-21-gis-phase2-map-favorite-design.md docs/superpowers/plans/2026-06-21-gis-phase2-map-favorite.md`
  Expected: no output.

### Task 2: 收藏接口策略测试

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapFavoritePolicyTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java`

**Interfaces:**
- Produces: `IGisMapService#queryFavorites()`、`IGisMapService#addFavorite(GisMapFavoriteBo)`、`IGisMapService#deleteFavorites(Long[])`。

- [x] **Step 1: 写失败策略测试**

  测试断言 Controller 暴露：
  - `GET /favorite/list`，权限 `gis:map:query`
  - `POST /favorite`，权限 `gis:map:favorite`
  - `DELETE /favorite/{favoriteIds}`，权限 `gis:map:favorite`
  并断言 BO/VO 必需字段和 Service 方法存在。

- [x] **Step 2: 运行策略测试确认失败**

  Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapFavoritePolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  Expected: compile failure because favorite BO/VO/service/controller methods do not exist.

- [x] **Step 3: 新增接口声明和 Controller 骨架**

  新增 Controller 方法和 Service 声明，暂不实现完整服务行为。

- [x] **Step 4: 运行策略测试确认通过**

  Run: same command as Step 2.
  Expected: `BUILD SUCCESS`.

### Task 3: 收藏模型、Mapper 和 SQL

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapFavorite.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapFavoriteBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapFavoriteVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMapFavoriteMapper.java`
- Modify: `script/sql/gis.sql`

**Interfaces:**
- Produces: `GisMapFavoriteMapper#selectByUserId(Long)`、`GisMapFavoriteMapper#selectByUserIdAndBiz(Long, String, Long)`、`GisMapFavoriteMapper#deleteByUserIdAndIds(Long, Collection<Long>)`。

- [x] **Step 1: 新增模型类**

  新增 `GisMapFavorite`、`GisMapFavoriteBo`、`GisMapFavoriteVo`，字段与设计文档一致。

- [x] **Step 2: 新增 Mapper 默认方法**

  Mapper 继承 `BaseMapperPlus<GisMapFavorite, GisMapFavoriteVo>`，补齐按用户查询、按用户和业务对象查询、按用户删除 ID 集合。

- [x] **Step 3: 更新 SQL**

  在 `script/sql/gis.sql` 的地图图层表后新增 `gis_map_favorite` 建表 SQL，并在 GIS 一张图菜单下新增“地图收藏”按钮权限 `gis:map:favorite`。

### Task 4: 收藏服务行为测试和实现

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`

**Interfaces:**
- Consumes: Task 2 和 Task 3 的接口。
- Produces: 用户级收藏列表、新增收藏、删除收藏行为。

- [x] **Step 1: 写新增收藏成功测试**

  断言新增企业收藏时会查询企业详情，未传 `favoriteName` 时使用企业名称，并写入当前用户、业务类型和业务 ID。

- [x] **Step 2: 运行服务测试确认失败**

  Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  Expected: compile failure or test failure because service behavior is not implemented.

- [x] **Step 3: 实现新增收藏**

  在 `GisMapServiceImpl#addFavorite` 中校验业务类型和 ID，复用 `queryFeatureDetail`，检查重复收藏，写入 `GisMapFavorite`。

- [x] **Step 4: 补收藏列表和删除测试**

  覆盖列表定位摘要、缺失对象降级为不可定位、重复收藏拒绝和删除限定当前用户。

- [x] **Step 5: 实现收藏列表和删除**

  列表按当前用户查询并逐条组装地图摘要；删除调用 `deleteByUserIdAndIds`。

- [x] **Step 6: 运行地图服务测试确认通过**

  Run: same command as Step 2.
  Expected: `BUILD SUCCESS`.

### Task 5: 文档复盘和最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/plans/2026-06-21-gis-phase2-map-favorite.md`

**Interfaces:**
- Produces: 完成状态台账、复盘记录、验证证据。

- [x] **Step 1: 更新台账为完成**

  将 `GIS-CHANGE-0026` 和二期第 4 步任务状态更新为 `✅ 已处理/已完成`，验证记录写入目标测试结果。

- [x] **Step 2: 追加复盘**

  在 `GIS-INTEGRATION-PITFALLS.md` 按“现象 → 根因 → 解决方案 → 相关文件”记录地图收藏接口复盘。

- [x] **Step 3: 更新 GIS skill**

  在 `.codex/skills/gis/SKILL.md` 当前进度追加第 4 步完成记录，已知问题保留前端地图人工处理边界。

- [x] **Step 4: 标记本计划任务完成**

  将本计划中实际完成的任务复选框改为 `[x]`。

- [x] **Step 5: 运行最终验证**

  Run: `git diff --check`
  Expected: no output.

  Run: `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest,GisMapFavoritePolicyTest,GisMapFeatureDetailPolicyTest,GisMapPolicyTest,GisMapSearchPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`
  Expected: `BUILD SUCCESS`.
