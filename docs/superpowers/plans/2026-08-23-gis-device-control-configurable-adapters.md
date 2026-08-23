# GIS设备反控配置化与多协议适配实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task with review checkpoints.

**Goal:** 将远程控制从 MQTT/FBOX 硬编码改为动作配置驱动、协议适配器路由，并保证未认证指令不会发送。

**Architecture:** 控制服务只负责设备、动作配置、参数和生命周期；`IGisDeviceControlAdapter` 负责协议请求构建和投递。第一阶段迁移 MQTT/FBOX 到通用适配器接口，HTTP/HJ212 注册为可扩展协议边界并在未实现真实传输时明确失败，不保留默认 MQTT 兜底。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、JUnit 5、Mockito、现有 GIS SQL/Mapper 约定、mica MQTT。

## Global Constraints

- 不保留 `OPEN/CLOSE/START/STOP` 等平台标准动作，动作编码全部来自设备或接入配置。
- `GisControlCommandTypeEnum` 不再参与控制发送校验；保留状态枚举用于生命周期状态。
- GIS 数据库表使用 `gis_` 前缀，SQL 字段和表注释使用中文。
- 控制服务不得直接依赖 MQTT Client；协议实现只能通过适配器端口接入。
- 未配置动作、适配器或未通过认证时必须拒绝发送，不能生成默认 Topic/payload。
- JDK 25；聚焦测试显式使用 `-Dmaven.test.skip=false`。
- 每个任务先写失败测试并观察失败，再写生产代码。

## 当前执行状态

- ✅ Task 1-5 的模型、适配器、MQTT/FBOX迁移、认证闸门、协议边界、参数校验和文档已在当前工作区完成。
- ✅ 聚焦回归 39 个测试通过，GIS 主代码编译通过。
- ⏸️ 按用户要求暂不拆分提交；HTTP/HJ212真实发送适配器作为后续独立协议实现，不在本轮伪造成功。

---

### Task 1: 建立配置化动作模型和查询边界

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisDeviceControlAction.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceControlActionBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceControlActionVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisDeviceControlActionMapper.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/GisDeviceControlActionResolver.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/GisDeviceControlActionResolverTest.java`
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-08-23-gis-device-control-action.sql`

**Interfaces:**
- Consumes: `GisMonitorDeviceVo`, `GisDeviceAccessConfig`, `actionCode`.
- Produces: `resolve(device, actionCode)` returning the highest-priority enabled action or throwing `ServiceException`.

- [x] **Step 1: Write failing resolver tests**

Cover device-specific precedence over access config, access config over brand/model, disabled action rejection, and unknown action rejection.

- [x] **Step 2: Run the focused test and confirm expected failure**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceControlActionResolverTest -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: compilation/test failure because the action model and resolver do not exist.

- [x] **Step 3: Add entity, BO/VO, mapper and resolver**

The resolver must query enabled rows by `deviceId`, `accessConfigId`, `deviceBrand/deviceModel`, and `deviceType`, then apply deterministic priority. `actionCode` is an opaque nonblank string; no Java enum validation is allowed.

- [x] **Step 4: Add full and incremental SQL**

Create `gis_device_control_action` with action code/name, scope fields, adapter code, parameter schema, endpoint/template/meta, reply rule, timeout/retry/state-confirmation fields, enabled/status and normal audit columns. Add indexes for each scope and `(adapter_code, action_code, status)`.

- [x] **Step 5: Run resolver and SQL policy tests**

Run the focused resolver test plus the existing GIS SQL policy test. Expected: all pass.

- [x] **Step 6: Commit**

Commit: `feat(gis): 增加设备控制动作配置模型`

### Task 2: Introduce protocol-neutral control adapter SPI

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/adapter/IGisDeviceControlAdapter.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/adapter/GisDeviceControlRequest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/adapter/GisDeviceControlResult.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/adapter/GisDeviceControlAdapterRegistry.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/adapter/GisDeviceControlAdapterRegistryTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttPublishPort.java`

**Interfaces:**
- Consumes: resolved action configuration and device context.
- Produces: registry lookup by opaque `adapterCode`; adapter request with correlation ID, protocol, endpoint/meta, payload and timeout.

- [x] **Step 1: Write failing registry tests**

Assert duplicate adapter codes fail fast, unknown adapter codes fail closed, and a test adapter receives the configured action code and parameters unchanged.

- [x] **Step 2: Run the test and confirm failure**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceControlAdapterRegistryTest -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: compilation failure for missing SPI and registry.

- [x] **Step 3: Implement immutable request/result records and registry**

The SPI must expose `code()`, `prepare(...)`, `send(...)`, and `parseReply(...)` boundaries. HTTP/HJ212 adapters are not allowed to pretend success; unsupported registered adapters return a typed failure result.

- [x] **Step 4: Run the registry test**

Expected: pass with no network calls.

- [x] **Step 5: Commit**

Commit: `refactor(gis): 建立设备控制协议适配器接口`

### Task 3: Migrate MQTT/FBOX to configuration-driven adapter

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/adapter/mqtt/GisMqttDeviceControlAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisFboxMqttCommandFactory.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisControlCommandBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisControlCommand.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisControlCommandVo.java`
- Modify: `script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandServiceFboxTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/adapter/mqtt/GisMqttDeviceControlAdapterTest.java`

**Interfaces:**
- Consumes: `GisDeviceControlActionResolver`, `GisDeviceControlAdapterRegistry`, `actionCode`, `actionParams`.
- Produces: MQTT Outbox-compatible request carrying configured topic/payload/meta and adapter code; no Java action map.

- [x] **Step 1: Write failing tests**

Cover configured FBOX action `PUMP_START` producing `remote_open`, unknown action rejection, and a second arbitrary action code being accepted when configured. Add a source-level assertion that `GisFboxMqttCommandFactory` no longer contains fixed `START/STOP/OPEN/CLOSE` mappings.

- [x] **Step 2: Run the tests and confirm failure**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisControlCommandServiceFboxTest,GisMqttDeviceControlAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: old factory mapping and old `commandType` validation cause failure.

- [x] **Step 3: Replace command input with opaque action code and structured params**

Keep a temporary JSON compatibility read for existing `commandPayload`, but store the resolved request payload and expose `actionCode`; remove enum validation from `validEntityBeforeSave`.

- [x] **Step 4: Make FBOX MQTT request construction consume action configuration**

Use configured Topic/payload templates and adapter metadata. Inject `flexem_message_id` and `flexem_timestamp` only in the FBOX adapter; do not infer the action from device type or Java constants.

- [x] **Step 5: Migrate FBOX SQL mappings**

Keep existing FBOX action codes (`PUMP_START`, `PUMP_STOP`, `GATE_ASCENT`, `GATE_STOP`, `GATE_DESCENT`) as configuration data. Link them to device/access/model scope rather than relying on `gis_mqtt_topic_rule.rule_id` as a universal action identity.

- [x] **Step 6: Run MQTT/FBOX focused tests**

Run the two new/updated tests plus existing MQTT command adapter/reply tests. Expected: pass.

- [x] **Step 7: Commit**

Commit: `refactor(gis): 将FBOX控制动作改为配置驱动`

### Task 4: Make lifecycle and authentication protocol-neutral

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandOutboxScheduler.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisControlCommandOutbox.java`
- Modify: `script/sql/gis.sql`
- Modify: `script/sql/update/2026-08-18-gis-mqtt-device-access.sql`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandAuthenticationTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandOutboxSchedulerTest.java`

**Interfaces:**
- Consumes: control record auth status and adapter-neutral Outbox fields.
- Produces: no unauthenticated dispatch; transport failures and protocol-specific metadata recorded without MQTT-only assumptions.

- [x] **Step 1: Write failing authentication tests**

Assert `PENDING` auth cannot be selected for dispatch, `PASSED` and `NOT_REQUIRED` can, and cancellation prevents dispatch.

- [x] **Step 2: Run tests and confirm failure**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisControlCommandAuthenticationTest,GisMqttCommandOutboxSchedulerTest -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: current mapper selects every Outbox `PENDING` row regardless of control auth status.

- [x] **Step 3: Add protocol/auth fields and dispatch predicate**

Add `protocolType`, `adapterCode`, `accessConfigId`, `correlationId`, `endpoint`, `requestMeta`, and `requestPayload` while retaining read compatibility for existing MQTT rows. Select pending rows by joining or explicit command auth status; do not publish rows whose auth is `PENDING` or `FAILED`.

- [x] **Step 4: Update timeout and reply status handling**

Use protocol-neutral error text and keep MQTT-specific reply consumers as one adapter implementation. Ensure final command status and transport status cannot be marked successful from publish acceptance alone.

- [x] **Step 5: Run lifecycle tests**

Run the authentication, scheduler, publisher, reply consumer and FBOX state confirmer tests. Expected: all pass.

- [x] **Step 6: Commit**

Commit: `fix(gis): 阻断未认证设备控制指令发送`

### Task 5: Add protocol boundary tests and documentation alignment

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/adapter/GisUnsupportedProtocolAdapterTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`

- [x] **Step 1: Write failing boundary tests**

Assert HTTP/HJ212 adapter codes are not routed to MQTT and unsupported real transports return explicit failure without network calls. Assert obsolete standard-action dictionary and Java validation are not used by the sending path.

- [x] **Step 2: Run tests and confirm failure**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisUnsupportedProtocolAdapterTest,GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`

Expected: current implementation creates MQTT Outbox for every protocol and still validates fixed action enum.

- [x] **Step 3: Implement boundary behavior and documentation**

Document that HTTP/HJ212 real sending remains a subsequent adapter task, while the common control core now rejects accidental MQTT fallback.

- [x] **Step 4: Run final verification**

Run focused control/MQTT tests, `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`, `git diff --check`, and static scans for direct MQTT dependency in `GisControlCommandServiceImpl` and fixed standard actions in the sending path.

- [x] **Step 5: Commit**

Commit: `docs(gis): 完成设备反控配置化复盘`
