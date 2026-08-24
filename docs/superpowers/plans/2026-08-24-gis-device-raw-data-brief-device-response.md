# 设备上报记录精简设备响应 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将设备上报记录的完整设备对象收窄为与监测数据一致的精简设备对象。

**Architecture:** 复用现有 `GisMonitorDeviceBriefVo/GisMonitorDeviceBriefVO`。后端保持批量查询完整设备信息，在响应组装阶段统一转换；前端只调整 API 类型，页面展示字段不变。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Vue 3、TypeScript、Vitest。

## Global Constraints

- 精简设备字段固定为 `deviceId/deviceCode/deviceName/deviceType/healthStatus/lastCollectTime`。
- 保留上报记录顶层 `deviceId`。
- 不修改设备管理接口、数据库结构和查询过滤逻辑。
- 未识别设备时 `device` 保持为空。

---

### Task 1: 响应契约测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceRawDataServiceImplTest.java`
- Modify: `../nanda-gis-web/src/views/gisControl/device-raw-data/__tests__/device-raw-data-schema.test.ts`

- [x] **Step 1: 更新后端测试**

构造包含部门和经纬度等完整字段的 `GisMonitorDeviceVo`，断言上报记录返回 `GisMonitorDeviceBriefVo`，六个精简字段正确且响应对象不是完整设备对象。

- [x] **Step 2: 更新前端契约测试**

断言 raw data 模型导入并使用 `GisMonitorDeviceBriefVO`，不再使用 `GisMonitorDeviceVO`。

- [x] **Step 3: 运行测试确认失败**

后端失败于返回对象仍是 `GisMonitorDeviceVo`；前端失败于模型仍导入完整设备类型。

### Task 2: 后端响应裁剪

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceRawDataVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceRawDataServiceImpl.java`

- [x] **Step 1: 修改响应类型**

将 `GisDeviceRawDataVo.device` 改为 `GisMonitorDeviceBriefVo`。

- [x] **Step 2: 转换批量查询结果**

在 `fillDevice` 中调用 `GisMonitorDeviceBriefVo.from(...)`，构造设备 ID 到精简对象的映射后回填响应。

- [x] **Step 3: 运行后端聚焦测试**

使用 JDK 25 运行 `GisDeviceRawDataServiceImplTest`，确认 5 个测试通过。

### Task 3: 前端类型适配

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/device-raw-data/model.d.ts`

- [x] **Step 1: 替换设备类型**

从监测数据模型导入 `GisMonitorDeviceBriefVO`，将 `device` 字段改为该类型。

- [x] **Step 2: 验证页面契约**

运行设备上报记录 schema 测试和修改路径 ESLint，页面继续读取 `device.deviceCode/device.deviceName`。

### Task 4: 文档与最终验证

**Files:**
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`

- [x] **Step 1: 更新设计变更和复盘**

记录关联展示接口复用完整设备 VO 导致响应冗余的问题与精简边界。

- [x] **Step 2: 执行最终验证**

运行后端全量测试、Reactor 编译、前端聚焦测试、ESLint 和双仓库 `git diff --check`。

- [x] **Step 3: 分仓库提交**

后端和前端按逻辑范围分别创建中文 Conventional Commit。
