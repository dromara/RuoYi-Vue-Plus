# GIS HTTP Multi Brand Adapter Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 保留单一 `POST /data/upload`，通过 HTTP Dispatcher + Adapter 支持 SCJ-RTU01 和通用 HTTP JSON 设备接入。

**Architecture:** Controller 只接收原始请求体并调用 HTTP 上传门面服务。门面服务解析 JSON、选择 adapter；SCJ adapter 保持现有协议语义，Generic JSON adapter 通过设备编号候选字段和 `source_field` 映射写入统一监测数据链路。

**Tech Stack:** Java 25, Spring Boot, MyBatis-Plus, Jackson tools JsonMapper, JUnit 5, Mockito.

## Global Constraints

- 保留单一 HTTP 上报入口 `POST /data/upload`。
- 不新增 MQTT、WebSocket、Modbus、GB28181 接入实现。
- 不新增前端页面。
- 不新增数据库字段。
- 所有适配器最终仍调用 `IGisMonitorDataWriteService`，不直接写散表。
- 设备 ACK 与业务入库结果继续解耦，除认证或明确安全风险外不因单个品牌解析或单指标写入失败阻断响应。
- GIS Java 类和方法保持中文 JavaDoc，类注释包含 `@author Liu Hao`。

---

### Task 1: HTTP 上传门面与适配器接口

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisHttpDeviceUploadService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/http/GisHttpDeviceUploadContext.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/http/IGisHttpDeviceUploadAdapter.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisHttpDeviceUploadServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisScjRtu01DataUploadController.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisHttpDeviceUploadServiceImplTest.java`

**Interfaces:**
- Produces: `IGisHttpDeviceUploadService#handleUpload(String rawContent): Map<String, Object>`
- Produces: `IGisHttpDeviceUploadAdapter#supports(GisHttpDeviceUploadContext context): boolean`
- Produces: `IGisHttpDeviceUploadAdapter#handle(GisHttpDeviceUploadContext context): Map<String, Object>`
- Produces: `GisHttpDeviceUploadContext` with `rawContent`, `payload`, `receivedAt`, and `valueAsText(String fieldName)`

- [ ] **Step 1: Write failing service routing test**

Add `GisHttpDeviceUploadServiceImplTest` with a fake adapter that supports payload containing `DEVICECODE`, then assert `handleUpload` delegates and returns adapter ACK.

- [ ] **Step 2: Run red test**

Run:
`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisHttpDeviceUploadServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: compile failure because service/interface/context do not exist.

- [ ] **Step 3: Implement minimal interfaces and dispatcher**

Create the interface, context, adapter interface, and dispatcher implementation. Dispatcher parses JSON into upper-case keys, builds fallback ACK with `ST/TM/MARK/SERIAL`, and delegates to the first supporting adapter.

- [ ] **Step 4: Wire controller**

Change `GisScjRtu01DataUploadController` dependency from `IGisScjRtu01UploadService` to `IGisHttpDeviceUploadService`; keep class route `/data` and method route `/upload`.

- [ ] **Step 5: Run green test**

Run the same Maven command. Expected: `Tests run: 1, Failures: 0, Errors: 0`.

### Task 2: SCJ-RTU01 Adapter 化

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisScjRtu01UploadServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisScjRtu01UploadService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisScjRtu01UploadServiceImplTest.java`

**Interfaces:**
- Consumes: `GisHttpDeviceUploadContext`
- Produces: SCJ service implements `IGisHttpDeviceUploadAdapter`
- Preserves: `IGisScjRtu01UploadService#handleUpload(String rawContent)`

- [ ] **Step 1: Write failing adapter test**

Extend existing SCJ test to build `GisHttpDeviceUploadContext` from SCJ JSON and assert `supports(context)` is true; build context from generic JSON with `deviceCode` but no SCJ fields and assert false.

- [ ] **Step 2: Run red test**

Run:
`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisScjRtu01UploadServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: compile failure because SCJ service has no adapter methods.

- [ ] **Step 3: Implement adapter methods**

Make SCJ service implement `IGisHttpDeviceUploadAdapter`. `supports` returns true for payload containing `ST`, `SERIAL`, and at least one SCJ marker field such as `FUN` or `TYPE`. `handle(context)` uses context payload and raw content, preserving current ACK and write behavior.

- [ ] **Step 4: Keep legacy service method**

Keep `handleUpload(String rawContent)` by parsing into context and delegating to `handle(context)`, so existing tests and callers remain compatible during migration.

- [ ] **Step 5: Run green SCJ tests**

Run the same Maven command. Expected: existing 5 tests plus new adapter test pass.

### Task 3: Generic HTTP JSON Adapter

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisGenericHttpJsonUploadAdapter.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisGenericHttpJsonUploadAdapterTest.java`

**Interfaces:**
- Consumes: `GisHttpDeviceUploadContext`
- Consumes: `GisMonitorDeviceMapper#selectByDeviceCode(String deviceCode)`
- Consumes: `GisDeviceMetricConfigMapper#selectEnabledByDeviceType(String deviceType)`
- Consumes: `IGisMonitorDataWriteService#write(GisMonitorDataWriteBo bo)`
- Produces: generic ACK `ST/TM/MARK/SERIAL`

- [ ] **Step 1: Write failing generic adapter test**

Test JSON `{"deviceCode":"GEN-001","collectTime":"2026-07-21 12:10:00","flow":1.23,"ph":7.2,"serial":9}` with device `deviceCode=GEN-001`, `protocolType=HTTP`, metrics `sourceField=flow/ph`. Assert adapter supports it, inserts one raw, writes two metrics, and both write BOs share the raw ID.

- [ ] **Step 2: Run red test**

Run:
`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisGenericHttpJsonUploadAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: compile failure because adapter does not exist.

- [ ] **Step 3: Implement generic adapter**

Implement device code lookup using candidate fields `ST`, `DEVICECODE`, `DEVICE_CODE`, `MN`, `STATIONCODE`. Parse collect time from `TT`, `COLLECTTIME`, `COLLECT_TIME`, `TM` using `yyyy-MM-dd HH:mm:ss`; fallback to context `receivedAt`. Save one raw, map metrics by upper-case `sourceField`, write all non-blank values, mark raw `PARTIAL_SUCCESS` if any metric write fails.

- [ ] **Step 4: Run green generic test**

Run the same Maven command. Expected: generic adapter tests pass.

### Task 4: Integration regression and docs

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`

**Interfaces:**
- Consumes: `IGisHttpDeviceUploadService`
- Verifies: controller keeps `/data/upload` and `@SaIgnore`

- [ ] **Step 1: Update controller policy test**

Adjust the policy test to verify `GisScjRtu01DataUploadController#upload(String)` still exists and controller still uses `/data/upload`; no permission annotation is added.

- [ ] **Step 2: Run full target tests**

Run:
`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisHttpDeviceUploadServiceImplTest,GisGenericHttpJsonUploadAdapterTest,GisScjRtu01UploadServiceImplTest,GisPhase3ControllerPolicyTest,GisMonitorDataWriteServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: all target tests pass.

- [ ] **Step 3: Update GIS docs**

Append a four-part pitfall entry for single HTTP entry plus adapter routing. Update `.codex/skills/gis/SKILL.md` current progress and known issue sections. Add one `GIS-CHANGE` row for HTTP multi-brand compatibility.

- [ ] **Step 4: Run final checks**

Run `git diff --check`. Expected: no output.

- [ ] **Step 5: Commit**

Commit with:
`git commit -m "feat(gis): 支持HTTP多品牌设备接入适配"`
