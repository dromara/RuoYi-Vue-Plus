# 设备离线阈值调整为 20 分钟 Implementation Plan

**Goal:** 将 GIS 监测设备离线判定阈值从 60 秒调整为 20 分钟，保持默认 30 秒扫描频率不变。

**Architecture:** 只修改 `GisMonitorDeviceServiceImpl` 的离线阈值常量；调度组件、接口协议、数据库和前端页面不变。

**Tech Stack:** Java 25、Spring Boot Scheduling、JUnit 5、Mockito。

## Global Constraints

GIS 相关业务在 `ruoyi-gis` 模块内实现。测试使用 JDK25 Maven 命令。文档同步更新 GIS 全局设计变更、三期台账和集成复盘记录。

---

### Task 1: 离线阈值服务测试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImplTest.java`

- [x] 写失败测试：19 分钟未上报设备应刷新为 `ONLINE`。
- [x] 写失败测试：21 分钟未上报设备应刷新为 `OFFLINE`。
- [x] 运行单测并确认在 60 秒阈值下失败。

### Task 2: 服务阈值调整

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDeviceServiceImpl.java`

- [x] 将离线阈值常量调整为 `20 * 60` 秒。
- [x] 运行新增单测并确认通过。

### Task 3: 文档和验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

- [x] 更新设计变更、三期台账和复盘记录。
- [x] 运行目标测试、主代码编译和 `git diff --check`。
