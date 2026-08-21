# GIS设备上报记录留存开关 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 增加设备和接入配置级上报记录开关，统一控制原始上报记录与监测数据 `rawDataId`，同步前端交互和批量删除接口。

**Architecture:** 在 GIS 后端的设备/接入配置模型中增加默认开启字段，由协议入口和统一监测写入服务共享判定；关闭时跳过 `gis_device_raw_data` 写入并让监测数据 raw ID 为空。原始数据 Service 增加按设备、按接入配置逻辑删除接口，前端同步字段、提示和删除操作。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、MySQL、Vue 3、TypeScript、antdv-next、VXE Table、Vitest。

## Global Constraints

- GIS 业务代码位于 `ruoyi-modules/ruoyi-gis`，表名使用 `gis_` 前缀。
- Java Entity/BO/VO/Service/Controller 字段和方法补充中文 JavaDoc，类注释包含 `@author Liu Hao`。
- 全量 SQL 写入 `script/sql/gis.sql`，增量 SQL 写入 `script/sql/update/`。
- 设备和接入配置开关默认 `0=是，1=否`。
- 关闭上报记录只影响 raw 和 `rawDataId`，不影响历史/最新/预警/采集时间。
- 前端沿用 Vue native form、VXE Grid 和现有 Phase3CrudPage 约定。

---

### Task 1: 数据模型与 SQL

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisDeviceAccessConfig.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceAccessConfigBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceAccessConfigVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMonitorDevice.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisMonitorDeviceBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisMonitorDeviceVo.java`
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-08-21-gis-report-log-retention.sql`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`

- [x] 为两个模型增加 `reportLogEnabled`，默认值由 Service 和 SQL 共同保证为 `0`。
- [x] 在全量和增量 SQL 增加中文字段注释、幂等列创建和空值回填。
- [x] 先增加 SQL 策略测试，验证两张表字段、默认值和增量脚本存在，再运行测试确认失败。
- [x] 实现字段和 SQL 后运行该测试确认通过。

### Task 2: 统一上报记录判定与协议入口

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisGenericHttpJsonUploadAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHttpDeviceUploadServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/hj212/service/impl/GisHj212UploadServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/service/impl/GisMqttTelemetryServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisMonitorDataWriteServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHttpDeviceUploadServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/hj212/service/impl/GisHj212UploadServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/service/GisMqttTelemetryServiceImplTest.java`

- [x] 先写设备关闭、配置关闭、双开启、未匹配设备四组失败测试并确认失败。
- [x] 在统一写入服务中读取设备开关和接入配置开关，只有判定为记录时创建/复用 raw，关闭时传入 `null` raw ID。
- [x] 在 HTTP/HJ212/MQTT 入口复用判定，保留未知设备默认记录，并避免已落 raw 重复落库。
- [x] 运行协议入口和写入服务聚焦测试，确认通过。

### Task 3: 上报记录批量删除接口

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDeviceRawDataService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceRawDataServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceRawDataController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceRawDataServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`

- [x] 先写按设备、按接入配置删除的 Service/Controller 契约测试并确认失败。
- [x] 使用现有 Mapper 的逻辑删除能力新增两个 Service 方法，校验 ID 非空并保留事务、权限和日志。
- [x] 新增 `DELETE /gis/device-raw-data/device/{deviceId}` 和 `/access-config/{configId}`。
- [x] 运行原始数据 Service 和 Controller 聚焦测试。

### Task 4: 前端字段、提示与删除入口

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/device-access-config/model.d.ts`
- Modify: `../nanda-gis-web/src/api/gis/monitor-device/model.d.ts`
- Modify: `../nanda-gis-web/src/api/gis/device-raw-data/index.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/device-access-config/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-device/data.tsx`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-device/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-data/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-data/__tests__/monitor-data-schema.test.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/device-access-config/__tests__/*`
- Modify: `../nanda-gis-web/src/views/gisControl/monitor-device/__tests__/*`

- [x] 先增加前端源码测试，验证开关字段、空 raw ID 提示和删除 API 路径，确认失败。
- [x] 增加字段表单/列表/详情展示，默认值设为 `0`。
- [x] 监测数据操作列始终显示“上报记录”，无 raw ID 时调用 `$modal` 提示“未开启数据上报记录”。
- [x] 在设备和接入配置页面增加批量删除上报记录操作，使用确认框和对应权限码。
- [x] 运行相关 Vitest、typecheck 触达路径和 `git diff --check`。

### Task 5: 文档台账与全量验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

- [x] 追加设计变更、阶段任务和验收记录。
- [x] 记录“关闭 raw 但保留监测数据”的实现陷阱及解决方案。
- [x] 使用 JDK 25 运行后端聚焦测试、GIS 模块全量测试和主代码编译。
- [x] 运行前端相关 Vitest、typecheck、lint 或触达路径检查。
- [x] 复查 `git diff`、SQL 注释、权限和接口路径，确认需求逐项覆盖。
