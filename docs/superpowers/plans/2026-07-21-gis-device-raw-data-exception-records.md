# 设备上报异常记录 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 设备 HTTP 上报的成功、失败和早期解析异常都进入 `gis_device_raw_data`，并在 GIS 前端提供只读列表查看。

**Architecture:** 后端复用 `gis_device_raw_data` 作为上报审计表，不新增异常表；`GisHttpDeviceUploadServiceImpl` 在 JSON 解析失败、无适配器、适配器异常时写失败 raw，通用 adapter 继续处理业务级失败。前端新增 `device-raw-data` 只读页面，调用 `/gis/device-raw-data` 查询 raw 记录和详情。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、Vue 3、TypeScript、antdv-next、VXE Table、Vitest。

## Global Constraints

- GIS 表名前缀必须为 `gis_`。
- GIS 业务在 `ruoyi-modules/ruoyi-gis` 中实现。
- 设备主动上报 ACK 不因未知设备、JSON 解析失败或写入异常而阻断，除认证失败或明确安全风险外返回 `MARK=1`。
- HTTP 主动上报继续统一走 `/data/upload`。
- SQL 菜单、权限和字典同步维护 `script/sql/gis.sql` 与 `script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`。
- 前端使用 `nanda-gis-web` 的 Vue 3 + antdv-next + VXE 原生 GIS 页面模式。

---

### Task 1: 后端 raw 只读查询接口

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDeviceRawDataService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceRawDataServiceImpl.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisDeviceRawDataController.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceRawDataServiceImplTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`

**Interfaces:**
- Produces: `IGisDeviceRawDataService#queryPageList(GisDeviceRawDataBo, PageQuery)` and `#queryById(Long)`
- Produces: `GET /gis/device-raw-data/list` and `GET /gis/device-raw-data/{rawDataId}`

- [ ] Add failing service and controller policy tests.
- [ ] Implement read-only service/controller with `gis:deviceRawData:list` and `gis:deviceRawData:query`.
- [ ] Verify target tests pass.

### Task 2: HTTP 早期异常 raw 落库

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHttpDeviceUploadServiceImpl.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHttpDeviceUploadServiceImplTest.java`

**Interfaces:**
- Consumes: `GisDeviceRawDataMapper#insert(GisDeviceRawData)`
- Consumes: `GisHttpDeviceAccessConfigResolver#resolveId("HTTP_GENERIC_JSON")`

- [ ] Add failing tests for invalid JSON, no adapter, and adapter runtime exception.
- [ ] Inject raw mapper and access config resolver into HTTP upload service.
- [ ] Insert one failed raw record for early failures and keep fallback ACK.
- [ ] Verify target tests pass.

### Task 3: 前端只读展示页面和 SQL 菜单

**Files:**
- Create: `../nanda-gis-web/src/api/gis/device-raw-data/index.ts`
- Create: `../nanda-gis-web/src/api/gis/device-raw-data/model.d.ts`
- Create: `../nanda-gis-web/src/views/gisControl/device-raw-data/index.vue`
- Create: `../nanda-gis-web/src/views/gisControl/device-raw-data/__tests__/device-raw-data-schema.test.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`
- Modify: `script/sql/gis.sql`
- Modify: `script/sql/update/2026-07-15-gis-phase3-monitoring-foundation.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`

**Interfaces:**
- Consumes: `deviceRawDataList(params)` and `deviceRawDataInfo(rawDataId)`
- Produces: route component `gisControl/device-raw-data/index`

- [ ] Add failing frontend schema/contract tests and SQL policy expectations.
- [ ] Implement read-only list with search fields: 监测设备、接入配置ID、协议类型、解析状态、接收时间、错误信息。
- [ ] Add menu `设备上报记录` and query button permissions.
- [ ] Verify backend and frontend target tests.

### Task 4: 文档复盘

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `docs/superpowers/gis-phase3/README.md`

- [ ] Record design change and implementation verification.
- [ ] Record pitfall: early parse failures must be persisted before ACK.
- [ ] Run `git diff --check`.
