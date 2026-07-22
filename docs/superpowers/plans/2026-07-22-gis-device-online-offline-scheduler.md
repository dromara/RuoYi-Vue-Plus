# 设备在线离线 Spring 定时刷新 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 用 Spring 定时任务按 1 分钟无监测数据的规则自动刷新设备在线/离线状态。

**Architecture:** `ruoyi-gis` 内新增独立 scheduling 配置和调度组件，调度组件调用 `IGisMonitorDeviceService.refreshAllHealthStatus()`。设备服务复用现有状态日志表，只在状态变化时更新 `healthStatus` 并写日志。

**Tech Stack:** Java 25、Spring Boot Scheduling、MyBatis-Plus、JUnit 5、Mockito。

## Global Constraints

GIS 相关业务在 `ruoyi-gis` 模块内实现。所有类和方法保留 JavaDoc，类注释使用 `@author Liu Hao`。提交信息描述使用中文。测试使用 JDK25 Maven 命令。

---

### Task 1: 设备状态服务规则和批量刷新

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDeviceService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisMonitorDeviceMapper.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceStatusServiceImplTest.java`

**Interfaces:**
- Produces: `int refreshAllHealthStatus()`
- Produces: `List<GisMonitorDevice> selectAllForHealthStatusRefresh()`
- Produces: `int updateHealthStatusByIdWithoutDataPermission(Long deviceId, String healthStatus)`

- [x] 写失败测试：61 秒未采集应刷新为 `OFFLINE`。
- [x] 写失败测试：批量刷新只更新状态变化的设备并写日志。
- [x] 实现固定 60 秒阈值、批量刷新和状态未变跳过日志。
- [x] 运行 `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceStatusServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`。

### Task 2: Spring 定时组件

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/config/GisSchedulingConfig.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/scheduler/GisDeviceHealthStatusScheduler.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisDeviceHealthSchedulerPolicyTest.java`

**Interfaces:**
- Consumes: `IGisMonitorDeviceService.refreshAllHealthStatus()`

- [x] 写失败测试：调度类存在 `@Scheduled`，配置类存在 `@EnableScheduling`。
- [x] 新增配置类和调度组件，默认 `fixedDelay=30000`、`initialDelay=30000`，可通过 `gis.device-health-scheduler.enabled=false` 关闭。
- [x] 运行 `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceStatusServiceImplTest,GisDeviceHealthSchedulerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`。

### Task 3: 文档和最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`

- [x] 更新 GIS 全局设计变更和三期台账。
- [x] 更新 GIS skill 当前进度和已知问题。
- [x] 运行目标测试、`mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` 和 `git diff --check`。
