# 地图模拟排口详情弹窗增强 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 完成地图模拟弹窗中排口详情的前后端增强，展示核心信息、基础信息、实时监测、关联信息、拓扑、历史数据、预警记录、现场图片和操作按钮。

**Architecture:** 后端新增排口弹窗聚合接口，并修正预警列表过滤；前端保留统一地图弹窗抽屉，在 `OUTFALL` 分支渲染专属内容。已有真实接口继续复用，缺少明确后端能力的拍照和远程控制只做入口提示。

**Tech Stack:** RuoYi-Plus、Spring Boot、MyBatis-Plus、JDK25、Vue 3、Vite、antdv-next、Vitest。

## Global Constraints

- GIS 后端改动限制在 `ruoyi-modules/ruoyi-gis`。
- 前端改动限制在 `nanda-gis-web/src/api/gis` 和 `nanda-gis-web/src/views/gisControl/map-popup-simulator` 相关文件。
- 不修改真实 GIS 一张图地图展示目录。
- 不伪造监测、预警、图片、拓扑或远程控制数据。
- 文档和提交信息使用中文。

---

### Task 1: 后端排口聚合接口与预警过滤

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMapOutfallDashboardVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisMapController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMapService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisWarningRecordServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisWarningServiceImplTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMapPolicyTest.java`

**Steps:**
- [ ] 新增失败测试：排口聚合接口应返回最新监测、历史排放总量、超标次数和预警状态。
- [ ] 新增失败测试：预警列表查询应包含 `target_type`、`target_id` 条件。
- [ ] 新增失败测试：`GisMapController` 暴露 `/gis/map/outfall-dashboard/{outfallId}` 且权限为 `gis:map:query`。
- [ ] 实现 `GisMapOutfallDashboardVo`、Service 接口、Controller 方法和 Service 聚合逻辑。
- [ ] 修正 `GisWarningRecordServiceImpl` 查询包装器。
- [ ] 运行 JDK25 后端目标测试。

### Task 2: 前端排口详情专属面板

**Files:**
- Modify: `src/api/gis/map-popup-simulator/index.ts`
- Modify: `src/api/gis/map-popup-simulator/model.d.ts`
- Modify: `src/views/gisControl/map-popup-simulator/popup-config.ts`
- Modify: `src/views/gisControl/map-popup-simulator/map-popup-detail-drawer.vue`
- Modify: `src/views/gisControl/map-popup-simulator/index.vue`
- Test: `src/views/gisControl/map-popup-simulator/__tests__/outfall-detail-drawer.test.ts`
- Test: `src/views/gisControl/map-popup-simulator/__tests__/detail-by-code.test.ts`

**Steps:**
- [ ] 新增失败测试：排口配置包含指定核心字段、基础字段和页签。
- [ ] 新增失败测试：抽屉调用排口聚合接口，实时监测/历史/预警按真实接口查询，超标数据高亮。
- [ ] 新增失败测试：父页面接入排口编辑、删除和导出。
- [ ] 修正详情按编码查询 API，不再传空 `bizId`。
- [ ] 实现排口专属状态、加载函数、卡片字段、页签渲染和操作按钮。
- [ ] 运行前端聚焦 Vitest。

### Task 3: 文档、台账和最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase2/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`

**Steps:**
- [ ] 登记 `GIS-CHANGE-0077` 和二期台账任务。
- [ ] 记录本次接口、过滤和前端展示复盘。
- [ ] 运行前后端 `git diff --check`。
- [ ] 分别提交后端仓库和前端仓库代码。
