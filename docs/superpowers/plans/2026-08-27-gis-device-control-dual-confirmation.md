# GIS 设备指令回执与状态双阶段确认实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让设备控制动作按配置执行回执判定，并在开启状态确认时等待指定确认适配器给出最终结果。

**Architecture:** 发送时把动作规则和状态确认配置复制到 Outbox；回执消费者使用 `GisControlReplyRuleEvaluator` 判定回执，成功且需要确认时进入 `WAITING_STATE`；遥测服务交给 `GisDeviceStateConfirmationService` 调用 `IGisDeviceStateConfirmationAdapter` 推进最终状态。所有终态推进使用条件更新并顺延状态确认超时。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、Jackson `JsonMapper`、JUnit 5/Mockito、Vue 3、TypeScript、antdv-next、VXE Table、Vitest、MySQL。

## Global Constraints

- 项目使用 JDK 25；后端 Maven 测试必须使用 JDK 25。
- 所有新增 Java 类带 `@author Liu Hao`，公共字段和方法补 JavaDoc。
- GIS 设计变更记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md`，阶段台账维护在 `docs/superpowers/gis-phase3/README.md`。
- 新增 SQL 写入 `script/sql/gis.sql` 和 `script/sql/update/2026-08-27-gis-device-control-dual-confirmation.sql`，不修改 `ry_vue.sql`。
- 状态编码使用 `GisControlExecuteStatusEnum`、`GisControlOutboxStatusEnum`，不得新增业务字符串散落在生产代码中。
- 前端继续使用原生 `GisNativeForm`、antdv-next Form 和 VXE Grid，不使用已移除的 adapter/search 抽象。
- 不自动向真实设备发送控制指令；测试只使用 mock、适配器单元测试和数据库契约静态检查。

## 文件结构

| 文件 | 职责 |
|---|---|
| `script/sql/gis.sql` | 全量动作配置、Outbox 字段和 FBOX 示例配置 |
| `script/sql/update/2026-08-27-gis-device-control-dual-confirmation.sql` | 幂等增量迁移与存量收口 |
| `GisDeviceControlAction*` | 动作配置字段和保存校验 |
| `GisControlCommandOutbox*` | 发送时的动作/规则快照和状态确认审计 |
| `GisControlReplyRuleEvaluator` | JSON Pointer 回执规则执行 |
| `IGisDeviceStateConfirmationAdapter`、注册表及 FBOX 实现 | 可插拔状态确认规则 |
| `GisMqttCommandReplyConsumer` | 回执分流、状态推进和同步回执通知 |
| `GisDeviceStateConfirmationService`、`GisMqttTelemetryServiceImpl` | 遥测触发确认 |
| `GisControlCommandServiceImpl` | 快照写入、并发限制和同步两阶段等待 |
| `GisAdapterSelector`、动作配置页面和 API | 确认适配器选择和联动校验 |

---

### Task 1: 先建立 SQL 与领域契约

**Files:**
- Create: `script/sql/update/2026-08-27-gis-device-control-dual-confirmation.sql`
- Modify: `script/sql/gis.sql:425-456,879-914`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisDeviceControlAction.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceControlActionBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceControlActionVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisControlCommandOutbox.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceProtocolConfigServiceTest.java`

**Interfaces:**
- Produces action field `stateConfirmationAdapterCode` and Outbox fields `actionConfigId`, `actionCode`, `replyRule`, `stateConfirmationRequired`, `stateConfirmationAdapterCode`, `stateConfirmationStartedTime`, `stateConfirmationTime`, `stateConfirmationResult`.
- Consumers in Tasks 2-5 use the exact Java property names above and database snake_case mapping.

- [ ] **Step 1: Write failing contract assertions**

在 SQL 契约测试中断言全量和增量 SQL 均包含新增字段、中文注释、FBOX 适配器编码；在配置服务测试中断言 BO/Entity 默认状态仍为 `1`，需要确认时缺少适配器会失败。

- [ ] **Step 2: Run focused tests to verify the contract fails**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMqttSqlPolicyTest,GisDeviceProtocolConfigServiceTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 新字段和迁移脚本断言失败。

- [ ] **Step 3: Add fields and idempotent migration**

在两个 Java 动作对象和 Outbox 对象加入字段及 JavaDoc。增量 SQL 用 `information_schema.columns` 检查后执行 `alter table ... add column`；新增 FBOX 动作规则为：

```sql
reply_rule = '{"success":{"pointer":"/flexem_error_code","operator":"IN","values":["200"]},"responseCodePointer":"/flexem_error_code","reasonPointer":"/flexem_message"}'
state_confirmation_required = '0'
state_confirmation_adapter_code = 'FBOX_STATE_CONFIRM'
```

没有快照的存量活动 Outbox 更新为 `TIMEOUT`，并写入 `last_error = '升级前未保存配置快照'`。

- [ ] **Step 4: Run tests and inspect SQL**

重新运行 Step 2 命令，并运行 `git diff --check`；预期测试通过、无空白错误。

- [ ] **Step 5: Commit**

```bash
git add script/sql/gis.sql script/sql/update/2026-08-27-gis-device-control-dual-confirmation.sql \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisDeviceControlAction.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisDeviceControlActionBo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisDeviceControlActionVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisControlCommandOutbox.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceProtocolConfigServiceTest.java
git commit -m "feat(gis): 增加设备指令双阶段确认数据契约"
```

### Task 2: 实现回执规则执行器与动作配置校验

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/reply/GisControlReplyDecision.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/reply/GisControlReplyRuleEvaluator.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceControlActionServiceImpl.java:130-152`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/reply/GisControlReplyRuleEvaluatorTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceControlActionServiceTest.java`

**Interfaces:**
- `GisControlReplyRuleEvaluator.evaluate(String rule, String payload)` returns `GisControlReplyDecision`.
- `GisControlReplyDecision(Boolean success, String responseCode, String reason)` is immutable.

- [ ] **Step 1: Write failing evaluator tests**

覆盖以下 JSON：`IN` 命中/未命中、`EQ`、`TRUE`、`FALSE`、`EXISTS`、响应码和原因 Pointer、非法 JSON、缺少 success、数组值和空值。断言未明确判定返回 `success == null`，而不是抛出异常。

- [ ] **Step 2: Run evaluator tests and verify failure**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisControlReplyRuleEvaluatorTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 类不存在或测试失败。

- [ ] **Step 3: Implement minimal JSON Pointer evaluator**

用项目 `JsonMapper` 读取规则和载荷；只允许 `EQ/IN/EXISTS/TRUE/FALSE`；数值、布尔和字符串统一转稳定文本比较；规则异常返回 `success=null` 并写入 reason，禁止把异常当成功。

- [ ] **Step 4: Add evaluator-only validation hook**

在 `validEntityBeforeSave` 中调用 `GisControlReplyRuleEvaluator.validate(rule)`；非法规则报“回执规则格式不合法”。状态确认编码的必填和注册校验放到 Task 3，避免动作配置服务在状态确认注册表完成前引入未定义依赖。

- [ ] **Step 5: Run tests and commit**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisControlReplyRuleEvaluatorTest,GisDeviceControlActionServiceTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
git diff --check
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/reply \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisDeviceControlActionServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/reply \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisDeviceControlActionServiceTest.java
git commit -m "feat(gis): 增加配置化设备回执规则执行器"
```

### Task 3: 建立状态确认适配器和 FBOX 实现

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/state/IGisDeviceStateConfirmationAdapter.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/state/GisStateConfirmationContext.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/state/GisStateConfirmationResult.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/state/GisDeviceStateConfirmationAdapterRegistry.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/state/FboxStateConfirmationAdapter.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisStateConfirmationAdapterVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisStateConfirmationAdapterController.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/state/FboxStateConfirmationAdapterTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/state/GisDeviceStateConfirmationAdapterRegistryTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/controller/GisStateConfirmationAdapterControllerPolicyTest.java`

**Interfaces:**
- `confirm(GisStateConfirmationContext)` returns `GisStateConfirmationResult` with `CONFIRMED`, `REJECTED`, or `PENDING`.
- Registry exposes `getRequired(String code)` and `list(String name, String code)`.
- Controller exposes read-only `GET /gis/state-confirmation-adapter/list` using `gis:deviceControlAction:list`.

- [ ] **Step 1: Write failing adapter tests**

测试 FBOX 五个动作目标状态、缺指标保持 `PENDING`、明确异常返回 `REJECTED`、重复编码注册失败；Controller 策略测试断言只读 GET 和既有权限。

- [ ] **Step 2: Run tests to verify failure**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=FboxStateConfirmationAdapterTest,GisDeviceStateConfirmationAdapterRegistryTest,GisStateConfirmationAdapterControllerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

- [ ] **Step 3: Implement context/result/registry/controller**

沿用 `GisDeviceControlAdapterRegistry` 的注册顺序、编码重复校验和元数据列表风格；Controller 只接收名称和编码筛选，不写业务逻辑。

- [ ] **Step 4: Implement FBOX matching**

从请求载荷识别 `remote_open/remote_stop/remote_ascent/remote_descent`，使用标准指标编码判断目标状态；无法识别动作或指标值非法返回 `REJECTED`，指标尚未出现返回 `PENDING`。

- [ ] **Step 5: Run tests and commit**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=FboxStateConfirmationAdapterTest,GisDeviceStateConfirmationAdapterRegistryTest,GisStateConfirmationAdapterControllerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
git diff --check
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/state \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisStateConfirmationAdapterVo.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisStateConfirmationAdapterController.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/state \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/controller/GisStateConfirmationAdapterControllerPolicyTest.java
git commit -m "feat(gis): 增加设备状态确认适配器"
```

- [ ] **Step 6: Connect action configuration validation to the registry**

将 `GisDeviceControlActionServiceImpl` 注入 `GisDeviceStateConfirmationAdapterRegistry`；当 `stateConfirmationRequired == '0'` 时要求 `stateConfirmationAdapterCode` 非空并调用 `getRequired`，当值为 `1` 时允许为空。为该分支补充 `GisDeviceControlActionServiceTest` 后重新运行 Task 3 的聚焦测试。

### Task 4: 接入回执消费者、遥测确认和超时条件更新

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumer.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/state/GisDeviceStateConfirmationService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/service/impl/GisMqttTelemetryServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandOutboxScheduler.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisControlCommandReply.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisControlCommandReplyVo.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumerTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/state/GisDeviceStateConfirmationServiceTest.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandOutboxSchedulerTest.java`

**Interfaces:**
- Reply consumer consumes `GisControlReplyRuleEvaluator` and state-confirmation registry; `GisMqttReplyMessage` no longer controls business state confirmation.
- `GisDeviceStateConfirmationService.confirm(Long deviceId, Map<String,String> metrics, LocalDateTime collectTime)` returns number of terminally confirmed Outbox records.

- [ ] **Step 1: Add failing reply/state tests**

新增断言：不需确认成功直接 `SUCCESS`；需确认成功写 `REPLIED` + `WAITING_STATE`；失败和无法判断为 `FAILED`；成功回执顺延 `timeoutTime`；状态确认 `CONFIRMED/REJECTED/PENDING` 三分支；超时不会覆盖已经成功的记录。

- [ ] **Step 2: Run focused tests and verify current failure**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMqttCommandReplyConsumerTest,GisDeviceStateConfirmationServiceTest,GisMqttCommandOutboxSchedulerTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

- [ ] **Step 3: Integrate evaluator into reply consumer**

按 Outbox 快照规则判定；成功且需要确认时写回执 `REPLIED`、主指令/Outbox `WAITING_STATE`，设置确认开始时间和新的超时；其他结果写 `SUCCESS` 或 `FAILED`。重复回执和终态更新保持幂等。

- [ ] **Step 4: Trigger state service after telemetry write**

在 `GisMqttTelemetryServiceImpl` 完成指标写入后调用确认服务；解析或指标写入失败不得改变控制状态。确认服务使用条件更新：`WAITING_STATE -> SUCCESS/FAILED`。

- [ ] **Step 5: Protect scheduler timeout**

Outbox Mapper 的超时更新仅匹配 `PENDING/SENT/WAITING_STATE` 当前状态；调度器更新后再按影响行数决定是否更新主指令，防止覆盖已终结记录。

- [ ] **Step 6: Run tests and commit**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMqttCommandReplyConsumerTest,GisDeviceStateConfirmationServiceTest,GisMqttCommandOutboxSchedulerTest,GisMqttTelemetryServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
git diff --check
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumer.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/state/GisDeviceStateConfirmationService.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/service/impl/GisMqttTelemetryServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandOutboxScheduler.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/GisControlCommandReply.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisControlCommandReplyVo.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumerTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/state/GisDeviceStateConfirmationServiceTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandOutboxSchedulerTest.java
git commit -m "feat(gis): 接入设备指令回执与状态确认链路"
```

### Task 5: 发送快照、并发限制和同步执行两阶段等待

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java:446-635`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java`
- Modify: `ruoyi-common/ruoyi-common-mqtt/src/main/java/org/dromara/common/mqtt/core/MqttChan.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyWaiter.java`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandServiceFboxTest.java`
- Create: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandServiceExecuteTest.java`

**Interfaces:**
- `send` and `execute` write all Task 1 snapshot fields.
- Add `selectActiveStateConfirmationByDeviceId(Long deviceId)` returning the oldest `WAITING_STATE` Outbox or `null`.
- `GisMqttCommandReplyWaiter` exposes `completeReply/awaitReply` and `completeFinal/awaitFinal`，分别使用 `<messageId>:reply` 与 `<messageId>:final` 队列键；写入时传入过期秒数，底层队列 TTL 必须覆盖动作超时。

- [ ] **Step 1: Write failing service tests**

断言发送保存 `actionConfigId/replyRule/stateConfirmationAdapterCode`；已有等待确认时拒绝新执行；不需要确认时同步接口一次回执返回；需要确认时回执后继续等待最终确认，确认成功才返回 `success=true`，超时返回明确异常。

- [ ] **Step 2: Run service tests and verify failure**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisControlCommandServiceFboxTest,GisControlCommandServiceExecuteTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

- [ ] **Step 3: Save action snapshot and enforce device guard**

发送前查询活动 `WAITING_STATE`；创建 Outbox 时复制动作配置字段。状态确认开启而编码为空时在服务层再次阻断，保护绕过配置页面的调用方。

- [ ] **Step 4: Implement two-phase waiter flow**

在 `MqttChan` 增加可指定 TTL 的 `put(CommonTopicResponse response, long ttlSeconds)` 重载，保留旧方法兼容其他调用方。`GisMqttCommandReplyWaiter` 使用 `<messageId>:reply` 和 `<messageId>:final` 两个键；同步执行第一阶段收到 `WAITING_STATE` 后调用 `awaitFinal`。状态确认服务在写入终态后调用 `completeFinal`。等待超时调用 `markExecuteTimeout`，该方法只在 Outbox 仍为非终态时写入 `TIMEOUT`。

- [ ] **Step 5: Run tests and commit**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisControlCommandServiceFboxTest,GisControlCommandServiceExecuteTest,GisMqttCommandReplyWaiterTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
git diff --check
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java \
  ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyWaiter.java \
  ruoyi-common/ruoyi-common-mqtt/src/main/java/org/dromara/common/mqtt/core/MqttChan.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandServiceFboxTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandServiceExecuteTest.java \
  ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyWaiterTest.java
git commit -m "feat(gis): 支持设备指令配置快照与两阶段执行"
```

### Task 6: 完成前端确认适配器配置联动

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/device-control-action/model.d.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/adapter-selector.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/_shared/__tests__/adapter-selector.test.ts`
- Create: `../nanda-gis-web/src/api/gis/state-confirmation-adapter/index.ts`
- Create: `../nanda-gis-web/src/api/gis/state-confirmation-adapter/model.d.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/device-control-action/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts`

**Interfaces:**
- API function `stateConfirmationAdapterList(params?)` calls `GET /gis/state-confirmation-adapter/list`.
- `GisAdapterSelector` source type becomes `'control' | 'mqtt' | 'stateConfirmation'`.

- [ ] **Step 1: Write failing Vitest contract tests**

断言 model 和 schema 包含 `stateConfirmationAdapterCode`；状态确认值为 `0` 时渲染 `GisAdapterSelector` 且 `rules: 'required'`，值为 `1` 时隐藏或清空；selector 调用状态确认 API；详情字段展示编码。

- [ ] **Step 2: Run focused tests to verify failure**

```bash
cd ../nanda-gis-web
pnpm test:unit -- src/views/gisControl/_shared/__tests__/adapter-selector.test.ts src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts
```

- [ ] **Step 3: Implement API and selector data source**

新增 API/model，扩展 selector 的 computed API 选择逻辑；保留已有 control/mqtt 行为和编辑回显、行内清除行为。

- [ ] **Step 4: Implement form dependency and detail field**

在动作配置 schema 中加入依赖 `stateConfirmationRequired` 的确认适配器字段；切换“不需要”时通过表单 API 清空编码；回执规则旁显示示例格式提示。

- [ ] **Step 5: Run frontend tests and checks**

```bash
pnpm test:unit -- src/views/gisControl/_shared/__tests__/adapter-selector.test.ts src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts
pnpm exec eslint src/api/gis/device-control-action src/api/gis/state-confirmation-adapter src/views/gisControl/_shared/adapter-selector.vue src/views/gisControl/device-control-action/index.vue
pnpm typecheck 2>&1 | rg 'src/(api/gis|views/gisControl)' || true
```

预期聚焦测试和 ESLint 通过；类型检查过滤输出不得出现本次修改路径的新错误。

- [ ] **Step 6: Commit in frontend repository**

```bash
git add src/api/gis/device-control-action src/api/gis/state-confirmation-adapter \
  src/views/gisControl/_shared/adapter-selector.vue \
  src/views/gisControl/_shared/__tests__/adapter-selector.test.ts \
  src/views/gisControl/device-control-action/index.vue \
  src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts
git commit -m "feat(gis): 增加状态确认适配器配置联动"
```

### Task 7: 文档、阶段台账和全量验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Test: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java`

**Interfaces:**
- Documents record the final behavior: action rule snapshot, two-phase state flow, timeout extension and adapter selector.

- [ ] **Step 1: Add final design-change and phase records**

在全局变更台账新增 `GIS-CHANGE-0176`（设备指令双阶段确认配置化），阶段 README 链接本设计和本计划，并在实现完成后回填后端/前端提交哈希。

- [ ] **Step 2: Append four-part retrospective**

在 `GIS-INTEGRATION-PITFALLS.md` 记录“回执成功但未完成状态确认时直接成功”“回执后超时未顺延”“规则读取当前配置导致在途指令语义漂移”三个问题，每条采用现象→根因→解决方案→相关文件格式。

- [ ] **Step 3: Run backend focused and reactor validation**

```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dgroups=dev \
  -Dtest=GisControlReplyRuleEvaluatorTest,FboxStateConfirmationAdapterTest,GisDeviceStateConfirmationServiceTest,\
GisMqttCommandReplyConsumerTest,GisMqttCommandOutboxSchedulerTest,GisControlCommandServiceFboxTest,\
GisControlCommandServiceExecuteTest,GisMqttTelemetryServiceImplTest,GisMqttSqlPolicyTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests package
```

- [ ] **Step 4: Run frontend validation**

```bash
cd ../nanda-gis-web
pnpm test:unit -- src/views/gisControl/_shared/__tests__/adapter-selector.test.ts src/views/gisControl/device-control-action/__tests__/device-control-action-schema.test.ts
pnpm exec eslint src/api/gis/device-control-action src/api/gis/state-confirmation-adapter src/views/gisControl/_shared/adapter-selector.vue src/views/gisControl/device-control-action/index.vue
pnpm typecheck 2>&1 | rg 'src/(api/gis|views/gisControl)' || true
```

- [ ] **Step 5: Verify both worktrees and commit docs**

在两个仓库分别运行 `git diff --check`，确认没有真实设备发送配置和敏感现场地址新增；提交文档：

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md \
  .codex/skills/gis/SKILL.md docs/superpowers/GIS-INTEGRATION-PITFALLS.md
git commit -m "docs(gis): 记录设备指令双阶段确认设计与复盘"
```

## 计划自检

- 设计中的动作字段、Outbox 快照、回执规则、确认适配器、超时顺延、并发保护、同步执行和前端联动均有对应任务。
- 所有任务均给出具体文件、接口名、测试命令和提交边界，没有使用 TBD、TODO 或“后续补充”等占位语句。
- Task 2 产生的 `GisControlReplyDecision`、Task 3 产生的状态确认接口和注册表名称，与 Task 4-6 的调用保持一致。
- 旧 `GisFboxCommandStateConfirmer` 不恢复；其业务能力由 Task 3/4 的通用适配器和确认服务承接。
