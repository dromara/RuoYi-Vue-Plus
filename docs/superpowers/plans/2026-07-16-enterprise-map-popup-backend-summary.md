# Enterprise Map Popup Backend Summary Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 补强排水户地图弹窗后端详情和关联设施摘要字段，减少前端空值和本地拼装。

**Architecture:** 复用现有 `/gis/map/feature-detail` 和 `/gis/map/relations`，只在 `summary` 中补字段；预警和最新监测列表继续复用既有接口。实现集中在 `GisMapServiceImpl`，通过现有 Mapper 查询数量、绑定设备和最新监测数据。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、RuoYi-Plus GIS 模块。

## Global Constraints

- 不新增排水户弹窗聚合接口。
- 不改变现有地图接口响应结构，只补充 `summary` 字段。
- 测试先行，生产代码变更前先写失败测试。
- GIS 后端代码位于 `ruoyi-modules/ruoyi-gis`。

---

### Task 1: 企业详情数量摘要

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`

**Interfaces:**
- Consumes: `GisOutfallMapper.countByEnterpriseId(Long)`、`GisEmergencyPoolMapper.countByEnterpriseId(Long)`
- Produces: 企业地图详情 `summary.outfallCount`、`summary.emergencyPoolCount`

- [ ] **Step 1: 写失败测试**

在 `GisMapServiceImplTest` 中扩展企业详情测试，断言 `summary` 包含 `outfallCount=2L` 和 `emergencyPoolCount=1L`。

- [ ] **Step 2: 运行测试并确认失败**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest#queryFeatureDetailReturnsLocatedEnterpriseDetail -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

- [ ] **Step 3: 实现企业数量摘要**

在 `enterpriseDetail` 中把 `searchSummary(...)` 替换为包含两个数量字段的辅助方法。

- [ ] **Step 4: 运行测试并确认通过**

Run 同 Step 2。

### Task 2: 企业关联排口和应急池摘要

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMapServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMapServiceImpl.java`

**Interfaces:**
- Consumes: `GisMonitorDataLatestMapper`、`GisDeviceBindMapper.selectEnabledByTarget`、`GisMonitorDeviceMapper.selectVoById`
- Produces: 排口摘要 `outfallType`、`dischargeDestination`、`designDischarge`、`currentRealtimeFlow`、`onlineStatus`；应急池摘要 `address`、`totalCapacity`、`availableCapacity`、`availableStatus`

- [ ] **Step 1: 写失败测试**

扩展 `queryRelationsReturnsEnterpriseOutfallsPoolsAndDevices`，构造排口、应急池、绑定设备和最新监测数据，断言摘要字段存在。

- [ ] **Step 2: 运行测试并确认失败**

Run:

```bash
JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMapServiceImplTest#queryRelationsReturnsEnterpriseOutfallsPoolsAndDevices -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

- [ ] **Step 3: 实现摘要字段**

在 `outfallSearchItem` 和 `emergencyPoolSearchItem` 中扩展 `summary`；新增私有方法查询排口最新流量和在线状态。

- [ ] **Step 4: 运行测试并确认通过**

Run 同 Step 2。

