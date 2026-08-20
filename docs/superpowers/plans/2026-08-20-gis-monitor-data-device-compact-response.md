# 监测指标设备信息精简响应 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 精简监测指标接口中的设备信息，并消除设备分组内外重复返回。

**Architecture:** 服务内部继续使用完整设备 VO 完成业务判断，响应边界统一转换为指标专用 `GisMonitorDeviceBriefVo`。后台通用列表保留精简 `device`，设备维度接口不填充 `device`，多设备和水利设施聚合只在外层保留一次精简设备。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、Vue 3、TypeScript、Vitest。

## Global Constraints

- 不修改通用 `GisMonitorDeviceVo` 和设备管理接口契约。
- 后台列表继续支持 `device.deviceCode/device.deviceName`。
- 单设备和聚合指标内层不返回重复 `device`。
- 所有新增 Java 类、字段和方法补充中文 JavaDoc 与 `@author Liu Hao`。

---

### Task 1: 锁定后端精简响应契约

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataQueryServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHydraulicFacilityDetailServiceTest.java`

- [ ] **Step 1: 编写失败测试**
- [ ] **Step 2: 运行聚焦测试并确认因精简 VO 尚未实现而失败**
- [ ] **Step 3: 记录失败原因后进入实现**

### Task 2: 实现后端精简设备响应

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDeviceBriefVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDataLatestVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDataHistoryVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDeviceLatestGroupVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisHydraulicFacilityDeviceVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataLatestServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataHistoryServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHydraulicFacilityDetailService.java`

- [ ] **Step 1: 新增完整设备到精简设备的转换方法**
- [ ] **Step 2: 通用 latest/history 列表批量回填精简设备**
- [ ] **Step 3: 单设备 latest/history 停止回填设备对象**
- [ ] **Step 4: 多设备和水利设施外层转换精简设备，内层指标保持无设备对象**
- [ ] **Step 5: 运行后端聚焦测试确认通过**

### Task 3: 同步前端响应类型

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/monitor-data/model.d.ts`
- Modify: `../nanda-gis-web/src/api/gis/monitor-data/index.ts`
- Modify: `../nanda-gis-web/src/api/gis/hydraulic-facility/model.d.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-data/__tests__/monitor-data-schema.test.ts`

- [ ] **Step 1: 先修改前端契约测试并确认失败**
- [ ] **Step 2: 新增精简设备 TypeScript 接口并替换监测数据设备类型**
- [ ] **Step 3: 修正单设备 latest/history API 的数组与分页返回类型**
- [ ] **Step 4: 补齐水利设施聚合设备和指标响应类型**
- [ ] **Step 5: 运行前端聚焦测试和触达路径类型检查**

### Task 4: 文档台账与最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`

- [ ] **Step 1: 记录响应契约调整和兼容边界**
- [ ] **Step 2: 运行后端主代码编译**
- [ ] **Step 3: 运行双仓库 `git diff --check` 和临时标记扫描**
- [ ] **Step 4: 汇总验证结果**
