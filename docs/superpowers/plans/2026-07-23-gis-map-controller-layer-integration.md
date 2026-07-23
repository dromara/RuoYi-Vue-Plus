# GIS旧图层配置下线与地图查询收口 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 下线旧 `gis_map_layer_config` 图层配置业务，`/gis/map` 只保留要素检索和地图模拟弹窗依赖的查询接口；保留用户图层偏好并联动 `gis_layer`，删除 `gis_map_favorite` 相关全链路。

**Architecture:** 删除旧地图图层配置 CRUD，保留 `GisMapController`、`IGisMapService` 和 `GisMapServiceImpl` 的检索、详情、关联和周边接口。地图底座配置、图层列表、图层数据、map 偏好和 map 收藏入口全部删除。`GisLayerServiceImpl` 负责图层发布列表和用户偏好；收藏相关 Controller、Service、Mapper、BO/VO/Entity、SQL 和权限一并删除。

**Tech Stack:** Java 25、Spring Boot、Sa-Token、MyBatis-Plus、RuoYi-Vue-Plus、JUnit 5、Mockito。

## Global Constraints

- GIS 相关开发在 `ruoyi-modules/ruoyi-gis` 中进行。
- 类注释保留 `@author Liu Hao`。
- GIS SQL 写入 `script/sql/gis.sql`，不写入 `ry_vue.sql`。
- 修改控制器权限后同步 SQL 和策略测试。
- 不修改前端地图目录。

---

### Task 1: 写失败测试约束新边界

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapPolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisLayerPreferencePolicyTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisLayerServiceImplTest.java`

**Interfaces:**
- Consumes: current `GisLayerController`, `IGisLayerService`, `GisLayerServiceImpl`
- Produces: failing tests for `/gis/layer/published`, `/gis/layer/preference` and removed favorite entrypoints

- [x] **Step 1: Write failing policy tests**

Add tests that assert `gis_map_layer_config`、`gis_map_favorite`、`gis:map:preference`、`gis:map:favorite` and `gis:layer:favorite` are absent, while `gis:map:query`, `gis_user_layer_preference`, and `gis:layer:preference` are present.

- [x] **Step 2: Write failing service tests**

Add service tests for saving layer preference, querying published layers with preference state, and deleting layer cleanup.

- [x] **Step 3: Run failing tests**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapPolicyTest,GisLayerPreferencePolicyTest,GisLayerServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: FAIL because production code and SQL still use the old map layer config and favorite model.

### Task 2: 删除收藏模型并保留图层偏好

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisLayerVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisUserLayerPreferenceMapper.java`
- Delete: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMapFavorite.java`
- Delete: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMapFavoriteBo.java`
- Delete: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapFavoriteVo.java`
- Delete: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMapFavoriteMapper.java`

**Interfaces:**
- Produces: `GisLayerVo.preferenceVisible` and no favorite DTO/model surface

- [x] **Step 1: Delete favorite model files**

Delete favorite entity, BO, VO, mapper and remove `favorited/favoriteId` from layer VO.

- [x] **Step 2: Add cleanup mapper helpers**

Add mapper helper to delete preferences by `layerCode`.

### Task 3: 接入 GisLayerController 和偏好 Service

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisLayerController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisLayerService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisLayerServiceImpl.java`

**Interfaces:**
- Produces: `queryPublishedLayers()`, `saveLayerPreference(GisMapLayerPreferenceBo)`

- [x] **Step 1: Add controller routes**

Add `GET /published` and `POST /preference`; ensure no `/favorite` route remains.

- [x] **Step 2: Implement service logic**

Use `LoginHelper.getUserId()` for user isolation. Validate layer existence through `GisLayerMapper`. Upsert preferences by `userId + layerCode`.

- [x] **Step 3: Clean related data on layer delete**

Before deleting `gis_layer`, read affected layer codes, then delete matching preferences.

### Task 4: 保留地图查询并删除旧图层配置业务

**Files:**
- Modify: `GisMapController`, `IGisMapService`, `GisMapServiceImpl`
- Delete: `GisMapLayerConfigController`, `IGisMapLayerConfigService`, `GisMapLayerConfigServiceImpl`, `GisMapLayerConfigMapper`, `GisMapLayerConfig`, `GisMapLayerConfigBo`, `GisMapLayerConfigVo`
- Delete map config, map layers, map layer-data, map favorite and old map preference routes from `GisMapController` and service interface.

**Interfaces:**
- Keeps: `/gis/map/search`, `/gis/map/feature-detail`, `/gis/map/relations`, `/gis/map/nearby`

- [x] **Step 1: Restore map query files and remove old config dependencies**

Keep map controller/service files and remove old config/layers/layer-data dependencies, then run `rg "GisMapLayerConfig|gis_map_layer_config"`.

- [x] **Step 2: Remove old map favorite/preference entrypoints**

Remove `/gis/map/favorite/list`, `/gis/map/favorite` and `/gis/map/favorite/{favoriteIds}`; keep `/gis/map/layer-preference` removed.

### Task 5: Update SQL and docs

**Files:**
- Modify: `script/sql/gis.sql`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Produces: SQL matching controller permissions and table model.

- [x] **Step 1: Update SQL**

Remove `gis_map_layer_config`, `gis_map_favorite`, `gis:map:preference`, `gis:map:favorite` and `gis:layer:favorite`; keep `gis:map:query`, `gis_user_layer_preference` and `gis:layer:preference`.

- [x] **Step 2: Update docs**

Record GIS design change and implementation pitfall.

### Task 6: Verify

**Files:**
- All touched files.

- [x] **Step 1: Run target tests**

Run the Maven command from Task 1 and targeted existing topology tests.

- [x] **Step 2: Compile ruoyi-gis**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile
```

- [x] **Step 3: Static scans**

Run:

```bash
rg "GisMapLayerConfig|gis_map_layer_config|gis:map:preference" ruoyi-modules/ruoyi-gis/src/main/java script/sql/gis.sql
rg "GisMapController|/gis/map|gis:map:query" ruoyi-modules/ruoyi-gis/src/main/java script/sql/gis.sql
git diff --check
```
