# GIS MQTT Device Access And Control Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 为约 200 台、多厂商 MQTT 设备实现基于独立 EMQX 的可靠接入、监测数据标准化和远程控制闭环。

**Architecture:** EMQX 负责 MQTT/TLS、认证、ACL、LWT 和传输；GIS MQTT 接入层使用共享订阅接收消息，通过 Topic 规则和厂商适配器转换为统一模型。监测数据调用现有 `IGisMonitorDataWriteService`，控制请求写入 `GisControlCommand` 和 Outbox，经 MQTT QoS 1 发布并依据设备回执更新状态。

**Tech Stack:** Spring Boot、MyBatis-Plus、MySQL、Redis、EMQX 5.x、现有 `ruoyi-common-mqtt`/mica MQTT 客户端、JUnit 5、Mockito、Testcontainers（仅在可用时用于联调）。

## Global Constraints

- EMQX 独立部署，禁止在 `ruoyi-admin` 内嵌 Broker。
- 首期约 200 台设备，GIS MQTT 接入服务部署两个实例并使用共享订阅。
- 不引入 Kafka；Outbox 首期使用 MySQL 表和定时扫描。
- 厂商 Topic、字段和控制报文差异必须隔离在配置或 `GisMqttProtocolAdapter` 实现中。
- 上报适配器不得直接写多张监测业务表，必须调用 `IGisMonitorDataWriteService.write()`。
- MQTT 发布成功不得直接标记设备执行成功，成功状态必须来自合法设备回执。
- 每条消息和控制命令使用唯一 `messageId` 并实现幂等。
- 认证配置、密钥和完整 payload 按现有权限和脱敏规则处理。

---

### Task 1: 接入模块依赖与运行配置

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/pom.xml`
- Modify: `ruoyi-admin/src/main/resources/application.yml`
- Modify: `ruoyi-common/ruoyi-common-mqtt/src/main/java/org/dromara/common/mqtt/config/MqttAutoConfiguration.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/config/GisMqttProperties.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/config/GisMqttClient.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/config/GisMqttConfiguration.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/config/GisMqttPropertiesTest.java`

**Interfaces:**
- Consumes: existing mica MQTT client starter and `mqtt.client.*` configuration.
- Produces: `GisMqttProperties` with `enabled`, `brokerUrl`, `clientIdPrefix`, `sharedSubscriptionGroup`, `qos`, `receiveTopicFilters`, `commandTimeoutSeconds`, `maxRetryCount` and `tls` fields; a conditional `GisMqttClient` bean only when `gis.mqtt.enabled=true`.

- [x] **Step 1: Write the failing properties test**

```java
@Test
void bindsSharedSubscriptionAndCommandTimeout() {
    GisMqttProperties p = bind(Map.of(
        "gis.mqtt.enabled", "true",
        "gis.mqtt.shared-subscription-group", "gis-access",
        "gis.mqtt.command-timeout-seconds", "30"));
    assertThat(p.isEnabled()).isTrue();
    assertThat(p.getSharedSubscriptionGroup()).isEqualTo("gis-access");
    assertThat(p.getCommandTimeoutSeconds()).isEqualTo(30);
}
```

- [x] **Step 2: Run the focused test and verify it fails**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttPropertiesTest test`

Expected: FAIL because the properties class and binding do not exist.

- [x] **Step 3: Add dependency, properties, and conditional configuration**

Add `ruoyi-common-mqtt` to the GIS module, keep `mqtt.client.enabled=false` by default, and bind `gis.mqtt.*` with validation for positive timeout/retry values. Do not enable a second independent MQTT connection for every device; the service uses one platform connection to EMQX.

- [x] **Step 4: Run the focused test and configuration policy checks**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttPropertiesTest,GisPhase3ControllerPolicyTest test`

Expected: PASS, with MQTT disabled unless explicitly enabled.

- [x] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/pom.xml ruoyi-admin/src/main/resources/application.yml ruoyi-common/ruoyi-common-mqtt/src/main/java/org/dromara/common/mqtt/config/MqttAutoConfiguration.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/config ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/config
git commit -m "feat(gis): 增加 MQTT 接入运行配置"
```

### Task 2: MQTT 规则、消息和 Outbox 领域模型

**Files:**
- Create: `script/sql/update/2026-08-18-gis-mqtt-device-access.sql`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMqttTopicRule.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMqttMetricMapping.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMqttCommandMapping.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisMqttMessageLog.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisControlCommandOutbox.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisControlCommandReply.java`
- Create: matching `mapper`, `bo`, `vo` files under existing GIS package conventions.
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java`

**Interfaces:**
- Consumes: `gis_device_access_config`, `gis_monitor_device`, `gis_control_command` IDs and existing `BaseEntity` conventions.
- Produces: unique keys for `(device_id, message_id)`, rule priority, enabled/status flags, raw payload status, Outbox retry fields, and reply correlation fields.

- [x] **Step 1: Write SQL policy tests**

Assert that the migration contains all six tables, `device_id`, `message_id`, `del_flag`, indexes for `topic`, `device_id`, `execute_status`, and a unique idempotency key for inbound messages.

- [x] **Step 2: Run the SQL policy test and verify it fails**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttSqlPolicyTest test`

Expected: FAIL because the migration and model files are absent.

- [x] **Step 3: Add migration and model/mapper classes**

Use existing GIS ID, audit, logical-delete, and data-permission conventions. Store raw payload as text/base64-safe content with payload length limits; store sensitive credential material only in the existing encrypted configuration field, never in message logs. Add mapper methods for highest-priority enabled rule, pending Outbox rows with row locking, and reply lookup by `message_id`.

- [x] **Step 4: Run policy and compile tests**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttSqlPolicyTest,GisPhase3SqlPolicyTest test`

Expected: PASS.

- [x] **Step 5: Commit**

```bash
git add script/sql/update/2026-08-18-gis-mqtt-device-access.sql ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java
git commit -m "feat(gis): 增加 MQTT 规则与控制投递模型"
```

### Task 3: Topic 路由与厂商协议适配器

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/GisMqttProtocolAdapter.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/GisMqttAdapterRegistry.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/router/GisMqttTopicMatcher.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/model/GisMqttDeviceContext.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/model/GisMqttTelemetryMessage.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/model/GisMqttCommandMessage.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/model/GisMqttReplyMessage.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/GenericJsonMqttProtocolAdapter.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/router/GisMqttTopicMatcherTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/adapter/GenericJsonMqttProtocolAdapterTest.java`

**Interfaces:**
- Consumes: enabled topic rules, metric mappings, command mappings and `GisMonitorDeviceVo`.
- Produces: `GisMqttProtocolAdapter.parseTelemetry(...)`, `buildCommand(...)`, `parseReply(...)`; matcher returns device code, message type and selected rule.

- [x] **Step 1: Write failing matcher and adapter tests**

Cover `factoryA/{deviceCode}/telemetry`, wildcard matching, device extraction, unknown topic rejection, JSON path metric mapping, invalid JSON, and command reply correlation by `messageId`.

- [x] **Step 2: Run focused tests and verify they fail**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttTopicMatcherTest,GenericJsonMqttProtocolAdapterTest test`

Expected: FAIL because matcher, models and adapter are absent.

- [x] **Step 3: Implement matcher, registry and generic JSON adapter**

Compile Topic templates into segment matchers rather than ad hoc substring checks. Resolve the device identity before payload parsing. Reject payloads larger than configured maximum, missing required fields, unsupported message types and unknown adapters with typed errors. The registry maps an adapter code to a Spring bean and fails closed when no adapter is registered.

- [x] **Step 4: Run focused tests and add a second-vendor fixture**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttTopicMatcherTest,GenericJsonMqttProtocolAdapterTest test`

Expected: PASS for two incompatible Topic/payload fixtures without changing business models.

- [ ] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt
git commit -m "feat(gis): 增加 MQTT Topic 路由与协议适配器"
```

### Task 4: 上报消费、原始消息和统一监测写入

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/consumer/GisMqttTelemetryConsumer.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/service/IGisMqttMessageLogService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/service/impl/GisMqttTelemetryServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisMonitorDataWriteService.java` only if a missing standardized input type is required.
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/service/GisMqttTelemetryServiceImplTest.java`

**Interfaces:**
- Consumes: MQTT topic/payload callback, `GisMqttTopicMatcher`, `GisMqttProtocolAdapter`, `IGisMonitorDataWriteService`.
- Produces: one raw message log for every received message and one standardized monitor write for every successfully parsed telemetry message.

- [x] **Step 1: Write failing service tests**

Assert success writes raw status `SUCCESS` and invokes `IGisMonitorDataWriteService.write()` once; invalid JSON, unknown device, unknown adapter, and metric mapping errors write raw status `FAILED` with a reason and do not invoke the monitor writer.

- [x] **Step 2: Run focused tests and verify they fail**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttTelemetryServiceImplTest test`

Expected: FAIL because the consumer service does not exist.

- [x] **Step 3: Implement consume, raw logging and idempotency**

Use inbound `messageId` when present; otherwise derive a bounded hash from device, topic, payload and broker timestamp. Insert the raw log under the unique key before business writing, treat duplicate-key as an already processed message, and call `IGisMonitorDataWriteService.write()` exactly once for a new valid message. Never log credentials or unrestricted payloads at INFO level.

- [x] **Step 4: Run focused tests and existing monitor writer tests**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttTelemetryServiceImplTest,GisMonitorDataWriteServiceImplTest test`

Expected: PASS.

Actual: `GisMqttTelemetryServiceImplTest` 6 个测试、`GisMonitorDataWriteServiceImplTest` 9 个测试，共 15 个测试通过；`git diff --check` 通过。入站消息优先使用设备 `messageId`，解析前无法取得消息 ID 时使用设备、Topic、payload 和接收时间生成 SHA-256 有界幂等键；失败消息保留 `FAILED` 原始消息日志，重复键直接跳过，成功指标通过 `rawDataId` 关联统一监测写入链路。

- [x] **Step 5: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/consumer ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/service ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/service
git commit -m "feat(gis): 接入 MQTT 监测数据写入链路"
```

### Task 5: EMQX 认证、ACL 和设备在线状态

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/auth/GisMqttAuthController.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/auth/GisMqttAclService.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/status/GisMqttDeviceStatusConsumer.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisDeviceStatusService.java` only for an existing status update operation that is not exposed.
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/auth/GisMqttAclServiceTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/status/GisMqttDeviceStatusConsumerTest.java`
- Create: `docs/superpowers/gis-phase3/mqtt-emqx-deployment.md`

**Interfaces:**
- Consumes: EMQX HTTP authentication/authorization callback parameters and LWT/connect events.
- Produces: allow/deny response with device-scoped ACL; online/offline updates through the existing device status service.

- [x] **Step 1: Write failing ACL and LWT tests**

Cover valid device credentials, invalid secret, mismatched `clientId`, publish-only telemetry permission, subscribe-only command permission, cross-device denial, online event and offline LWT event.

- [x] **Step 2: Run focused tests and verify they fail**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttAclServiceTest,GisMqttDeviceStatusConsumerTest test`

Expected: FAIL because authentication and status consumers are absent.

- [x] **Step 3: Implement authentication and ACL**

Validate device status, enabled access config, credential hash and client identity. Generate ACL paths only from the validated device ID; never accept a client-supplied wildcard as an ACL path. Return EMQX-compatible JSON responses and avoid exposing secrets in errors.

- [x] **Step 4: Implement LWT/connect status updates and deployment documentation**

Map connect to online and LWT/disconnect to offline with event time and source `MQTT`. Document EMQX listener, TLS, HTTP auth URL, ACL URL, LWT convention, shared subscription and the 200-device baseline.

- [x] **Step 5: Run focused tests and commit**

实际：JDK 25 聚焦运行 `GisMqttAclServiceTest,GisMqttDeviceStatusConsumerTest`，3 个测试通过；认证校验启用设备、MQTT 接入配置、SHA-256 密码摘要和固定客户端 ID，ACL 限制设备自身遥测发布与控制订阅；连接/LWT 状态事件写入 `ONLINE/OFFLINE`，来源为 `MQTT` 并保留事件时间。部署约定见 `docs/superpowers/gis-phase3/mqtt-emqx-deployment.md`。

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttAclServiceTest,GisMqttDeviceStatusConsumerTest test`

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/auth ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/status ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt docs/superpowers/gis-phase3/mqtt-emqx-deployment.md
git commit -m "feat(gis): 增加 MQTT 认证 ACL 与设备状态"
```

### Task 6: 控制 Outbox、MQTT 发布与设备回执

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandPublisher.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumer.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandOutboxScheduler.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisControlCommandService.java` if an internal enqueue method is needed.
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandPublisherTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumerTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandOutboxSchedulerTest.java`

**Interfaces:**
- Consumes: `GisControlCommandServiceImpl.send()`, command mapping, device access config and MQTT publish API.
- Produces: persisted Outbox row, QoS 1 command publication, reply correlation by `messageId`, execute status transitions, bounded retry and timeout.

- [x] **Step 1: Write failing command lifecycle tests**

Cover enqueue in the same transaction as command creation, publish success only changing Outbox to `SENT`, valid reply changing command to `SUCCESS`, device failure changing it to `FAILED`, duplicate reply being ignored, retry exhaustion becoming `TIMEOUT`, and cancel preventing a pending publish.

- [x] **Step 2: Run focused tests and verify they fail**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttCommandPublisherTest,GisMqttCommandReplyConsumerTest,GisMqttCommandOutboxSchedulerTest test`

Expected: FAIL because Outbox and command MQTT services are absent.

- [x] **Step 3: Extend `send()` transaction and implement Outbox publisher**

Generate a UUID `messageId`, persist the command and Outbox atomically, resolve the configured command Topic and adapter, publish QoS 1, and update only transport state on publish. Claim pending rows with a lease/lock so two service instances cannot publish the same row concurrently.

- [x] **Step 4: Implement reply consumer, idempotency and timeout scheduler**

Match reply Topic and `messageId`, persist raw reply once, validate the adapter result, update command status only from allowed transitions, retry transport failures up to `maxRetryCount`, and mark commands `TIMEOUT` after `commandTimeoutSeconds`. Do not retry a command after a valid device execution failure.

- [x] **Step 5: Run focused and existing control tests**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dtest=GisMqttCommandPublisherTest,GisMqttCommandReplyConsumerTest,GisMqttCommandOutboxSchedulerTest,GisVideoControlServiceImplTest,GisPhase3ControllerPolicyTest test`

Expected: PASS, with existing HTTP control routes retaining their permission contract.

- [x] **Step 6: Commit**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisControlCommandService.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command
git commit -m "feat(gis): 增加 MQTT 控制指令回执闭环"
```

**本轮实现边界（2026-08-19）：** 已完成控制指令与 Outbox 的事务入队、QoS 1 发布状态、设备回执按 `messageId` 幂等关联、失败重试、超时收口和取消阻断；聚焦测试 3 个通过，连同既有控制回归共 14 个通过，主代码编译通过。当前发布 Topic 和载荷仍使用通用默认值，尚未接入 `gis_mqtt_command_mapping` 的厂商 Topic/报文模板和设备接入配置驱动的适配器解析，后续需单独收口。

### Task 7: 200 台设备联调、可观测性和全量验收

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/simulator/GisMqttDeviceSimulator.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/GisMqttLoopbackTest.java`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md` with MQTT-specific operational pitfalls.
- Modify: `ruoyi-admin/src/main/resources/application.yml` with production-safe disabled defaults and comments.

**Interfaces:**
- Consumes: all previous MQTT services, test adapter fixtures and EMQX test endpoint.
- Produces: repeatable 200-device simulation, metrics/log assertions, deployment checklist and final verification evidence.

- [x] **Step 1: Write loopback acceptance tests**

Simulate at least two incompatible vendors, 200 logical devices, duplicate telemetry, malformed payloads, connect/disconnect LWT, successful control reply, device failure reply and no-reply timeout.

- [x] **Step 2: Run the loopback test and verify the missing integration**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMqttLoopbackTest test`

Result: 首次运行按预期因模拟器缺失失败；补齐模拟器后 1 个回环测试通过。测试使用内存回环，不冒充真实 EMQX 联调。

- [x] **Step 3: Add simulator, metrics and operational documentation**

Expose counters for received, parsed, rejected, duplicate, published, replied, retried and timed-out messages. Keep payload content out of normal logs. Document EMQX health checks, shared subscription membership, credential rotation, raw-log retention and recovery from a stopped consumer.

- [x] **Step 4: Run module and reactor verification**

Run: `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false test`

Then run: `mvn -Dmaven.test.skip=true package`

Result: GIS 模块 512 个测试通过；全 reactor package 通过。根 POM 默认跳过测试，验收命令显式覆盖 `maven.test.skip`。

- [x] **Step 5: Commit final integration evidence**

```bash
git add ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt ruoyi-admin/src/main/resources/application.yml docs/superpowers/gis-phase3/README.md docs/superpowers/GIS-INTEGRATION-PITFALLS.md
git commit -m "test(gis): 完成 MQTT 设备接入联调验收"
```

提交前已完成聚焦 MQTT 回归、GIS 模块全量测试和全 reactor 构建；提交后以提交号作为本轮自动化验收证据。

本轮边界：自动化回环和全量构建已完成；真实 EMQX、双实例共享订阅、现场设备凭据和 200 台现场并发仍需按 `mqtt-emqx-deployment.md` 在部署环境执行，不能由本地测试代替。

## Self-Review Checklist

- Spec coverage: EMQX 独立部署、200 台规模、共享订阅、多厂家 Topic/报文、原始消息、统一监测写入、LWT、TLS/ACL、控制 Outbox、QoS 1、回执、幂等、重试、超时和测试均有对应任务。
- Placeholder scan: no unfinished marker or unspecified implementation step is required; all tasks name concrete files, interfaces, tests, and commands.
- Type consistency: `GisMqttProtocolAdapter` models are introduced before consumers; Outbox/reply models are introduced before command publisher; existing monitor and control services remain the business boundaries.
- Scope: EMQX deployment and GIS integration are one release plan; Kafka, embedded Broker, and unrelated GIS refactors are explicitly excluded.
