# 控制指令回执成功直接置成功 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 控制指令回执命中成功码时，主指令、Outbox、回执记录直接置为 `SUCCESS`，移除遥测状态确认链路，杜绝“回执 success 但最终指令超时”。

**Architecture:** 回执消费者 `GisMqttCommandReplyConsumer` 不再依据 `stateConfirmationRequired` 进入 `WAITING_STATE`，改为按 `reply.success()` 二元落终态（`true`→`SUCCESS`，`false`/`null`→`FAILED`）；遥测服务删除状态确认器调用并删除 `GisFboxCommandStateConfirmer`；`WAITING_STATE/REPLIED` 枚举保留以兼容历史数据。

**Tech Stack:** Java 25、Spring Boot、MyBatis-Plus、Mockito/JUnit 5（`@Tag("dev")`）、Maven。

## Global Constraints

- 项目使用 JDK 25；Maven 测试也必须使用 JDK 25（当前环境 `java -version` 为 OpenJDK 25.0.3）。
- 所有生产类与方法必须有 JavaDoc，类注释必须带 `@author Liu Hao`。
- Git 提交信息描述必须使用中文，符合 `feat`/`refactor`/`docs` 等提交规范。
- GIS 设计变更必须记录到 `docs/superpowers/GIS-DESIGN-CHANGES.md`，阶段台账更新到 `docs/superpowers/gis-phase3/README.md`，复盘追加到 `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`。
- 状态编码只能使用枚举（`GisControlExecuteStatusEnum` / `GisControlOutboxStatusEnum`），禁止硬编码业务字符串。
- 设计依据：`docs/superpowers/specs/2026-08-25-gis-control-command-reply-direct-success-design.md`（已提交 `38f6b030f`）。

---

### Task 1: 回执成功直接置 SUCCESS

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumerTest.java:31-38`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumer.java:140-171`

**Interfaces:**
- Consumes: `GisMqttReplyMessage(String messageId, Boolean success, boolean stateConfirmationRequired, String reason, String errorCode, Long deviceTimestamp)`；`GisMqttCommandReplyConsumer(GisControlCommandMapper, GisControlCommandReplyMapper, GisControlCommandOutboxMapper, GisMqttProtocolAdapter)`。
- Produces: `consume(Long deviceId, String adapterCode, String topic, String payload)` 返回值与签名不变；回执、Outbox、主指令三处状态统一为 `SUCCESS`/`FAILED` 二元终态。

- [ ] **Step 1: 改写测试**

将 `fboxUnknownCodeWaitsForTelemetryState` 方法（第 31-38 行）替换为 `fboxUnknownCodeMarkedFailed`，并在其后新增 `fboxSuccessReplyMarksDirectSuccess`：

```java
@Test void fboxUnknownCodeMarkedFailed() {
    GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
    GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
    GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
    GisMqttProtocolAdapter adapter = mock(GisMqttProtocolAdapter.class);
    when(adapter.parseReply(anyString())).thenReturn(new GisMqttReplyMessage("m2", null, true, "已处理", "7", 1L));
    GisControlCommandOutbox outbox = new GisControlCommandOutbox();
    outbox.setCommandId(10L);
    outbox.setDeviceId(2L);
    when(outboxes.selectOne(any())).thenReturn(outbox);
    GisMqttCommandReplyConsumer consumer = new GisMqttCommandReplyConsumer(commands, replies, outboxes, adapter);
    assertThat(consumer.consume(2L, "reply", "{}")).isTrue();
    verify(commands).updateById(argThat((org.dromara.gis.domain.GisControlCommand c)
        -> GisControlExecuteStatusEnum.FAILED.getCode().equals(c.getExecuteStatus())));
    verify(outboxes).updateById(argThat((GisControlCommandOutbox o)
        -> GisControlOutboxStatusEnum.FAILED.getCode().equals(o.getExecuteStatus())));
}

@Test void fboxSuccessReplyMarksDirectSuccess() {
    GisControlCommandMapper commands = mock(GisControlCommandMapper.class);
    GisControlCommandReplyMapper replies = mock(GisControlCommandReplyMapper.class);
    GisControlCommandOutboxMapper outboxes = mock(GisControlCommandOutboxMapper.class);
    GisMqttProtocolAdapter adapter = mock(GisMqttProtocolAdapter.class);
    when(adapter.parseReply(anyString())).thenReturn(new GisMqttReplyMessage("m4", true, true, "success", "200", 1L));
    GisControlCommandOutbox outbox = new GisControlCommandOutbox();
    outbox.setCommandId(12L);
    outbox.setDeviceId(2L);
    when(outboxes.selectOne(any())).thenReturn(outbox);
    GisMqttCommandReplyConsumer consumer = new GisMqttCommandReplyConsumer(commands, replies, outboxes, adapter);
    assertThat(consumer.consume(2L, "reply", "{}")).isTrue();
    ArgumentCaptor<org.dromara.gis.domain.GisControlCommandReply> captor = ArgumentCaptor.forClass(org.dromara.gis.domain.GisControlCommandReply.class);
    verify(replies).insert(captor.capture());
    assertThat(captor.getValue().getExecuteStatus()).isEqualTo(GisControlExecuteStatusEnum.SUCCESS.getCode());
    verify(commands).updateById(argThat((org.dromara.gis.domain.GisControlCommand c)
        -> GisControlExecuteStatusEnum.SUCCESS.getCode().equals(c.getExecuteStatus())));
    verify(outboxes).updateById(argThat((GisControlCommandOutbox o)
        -> GisControlOutboxStatusEnum.SUCCESS.getCode().equals(o.getExecuteStatus())));
}
```

- [ ] **Step 2: 运行测试确认失败**

Run:
```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMqttCommandReplyConsumerTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: `fboxUnknownCodeMarkedFailed` 与 `fboxSuccessReplyMarksDirectSuccess` 失败（当前实现仍写 `WAITING_STATE`）。

- [ ] **Step 3: 实现直接成功逻辑**

在 `consume` 方法中删除 `waitingState` 及其三处三元分支，改为二元判定。替换第 140-143 行：

```java
String executeStatus = Boolean.TRUE.equals(reply.success())
    ? GisControlExecuteStatusEnum.SUCCESS.getCode()
    : GisControlExecuteStatusEnum.FAILED.getCode();
String outboxStatus = Boolean.TRUE.equals(reply.success())
    ? GisControlOutboxStatusEnum.SUCCESS.getCode()
    : GisControlOutboxStatusEnum.FAILED.getCode();
```

替换第 161-172 行中的状态赋值：

```java
command.setExecuteStatus(executeStatus);
```

```java
outbox.setExecuteStatus(outboxStatus);
```

删除 `boolean waitingState = ...`、`String executeStatus = waitingState ? ...` 中 REPLIED 分支、`command.setExecuteStatus(waitingState ? ...)` 与 `outbox.setExecuteStatus(waitingState ? ...)` 整段。若 `GisControlExecuteStatusEnum.REPLIED` 不再被本类引用，保留枚举定义本身（历史数据兼容），不删除枚举。

- [ ] **Step 4: 运行测试确认通过**

Run: 同 Step 2 命令。

Expected: `GisMqttCommandReplyConsumerTest` 4 个用例（`validReplyUpdatesCommandAndDuplicateIsIgnored`、`fboxUnknownCodeMarkedFailed`、`fboxSuccessReplyMarksDirectSuccess`、`replyWithoutDeviceIdFallsBackToOutboxDevice`）全部通过。

- [ ] **Step 5: 提交**

```bash
git add ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumer.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumerTest.java
git commit -m "feat(gis): 控制指令回执成功直接置成功"
```

---

### Task 2: 移除遥测状态确认链路

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/service/impl/GisMqttTelemetryServiceImpl.java:17,51,93-137,245-246`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/service/GisMqttTelemetryServiceImplTest.java:55-58`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisControlEnumPolicyTest.java:32-38`
- Delete: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisFboxCommandStateConfirmer.java`
- Delete: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisFboxCommandStateConfirmerTest.java`

**Interfaces:**
- Consumes: `GisMqttTelemetryServiceImpl` 现有 6 参/7 参构造器（`... monitorDataWriteService` 与 `... monitorDataWriteService, GisMqttMetrics metrics`）；Task 1 后回执消费者不再产生 `WAITING_STATE`。
- Produces: `GisMqttTelemetryServiceImpl` 只保留 6 参、7 参（含 metrics）、7 参（含 metricConfigCacheService）、8 参（@Autowired 含 accessConfigMapper）四个构造器，不再有 `GisFboxCommandStateConfirmer` 参数；`GisControlEnumPolicyTest` 的文件清单不再包含已删除类。

- [ ] **Step 1: 更新枚举策略测试（先让测试反映新结构）**

删除 `GisControlEnumPolicyTest.controlProductionCodeUsesEnumsInsteadOfBusinessCodeLiterals` 中第 38 行 `"mqtt/command/GisFboxCommandStateConfirmer.java"`：

```java
List<String> files = List.of(
    "service/impl/GisControlCommandServiceImpl.java",
    "mapper/GisControlCommandOutboxMapper.java",
    "mqtt/command/GisMqttCommandPublisher.java",
    "mqtt/command/GisMqttCommandOutboxScheduler.java",
    "mqtt/command/GisMqttCommandReplyConsumer.java");
```

- [ ] **Step 2: 更新遥测服务测试构造调用**

将 `GisMqttTelemetryServiceImplTest.java:55-58` 的构造调用去掉 `null` 状态确认器参数：

```java
service = new GisMqttTelemetryServiceImpl(
    new GisMqttAdapterRegistry(List.of(new GenericJsonMqttProtocolAdapter(JsonMapper.builder().build()))),
    monitorDeviceMapper, messageLogService, rawDataMapper, monitorDataWriteService,
    new GisMqttMetrics(), metricConfigCacheService);
```

- [ ] **Step 3: 删除状态确认器并移除遥测服务调用**

删除文件 `GisFboxCommandStateConfirmer.java` 与 `GisFboxCommandStateConfirmerTest.java`。

在 `GisMqttTelemetryServiceImpl.java` 中：
1. 删除第 17 行 import `org.dromara.gis.mqtt.command.GisFboxCommandStateConfirmer`；
2. 删除第 51 行字段 `private final GisFboxCommandStateConfirmer stateConfirmer;`；
3. 删除第 93-113 行 @Autowired 构造器中的 `GisFboxCommandStateConfirmer stateConfirmer,` 参数与第 110 行 `this.stateConfirmer = stateConfirmer;`；
4. 删除第 115-137 行“兼容旧测试”构造器中的 `GisFboxCommandStateConfirmer stateConfirmer,` 参数与其 `this(...)` 委托中的 `stateConfirmer,`；
5. 删除第 245-246 行：

```java
if (stateConfirmer != null) {
    stateConfirmer.confirm(device.getDeviceId(), telemetry.metrics(), telemetry.collectTime());
}
```

保留 `telemetry` 指标的入库写入逻辑（上方 `monitorDataWriteService.write(write)` 循环）不变。

- [ ] **Step 4: 运行聚焦测试确认通过**

Run:
```bash
mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMqttCommandReplyConsumerTest,GisControlEnumPolicyTest,GisMqttTelemetryServiceImplTest,GisMqttCommandOutboxSchedulerTest,GisControlCommandServiceFboxTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 5 个测试类（均带 `@Tag("dev")`）全部通过，不允许出现失败或编译错误。

- [ ] **Step 5: 提交**

```bash
git add -A ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/service/impl/GisMqttTelemetryServiceImpl.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/service/GisMqttTelemetryServiceImplTest.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisControlEnumPolicyTest.java
git rm ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisFboxCommandStateConfirmer.java ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisFboxCommandStateConfirmerTest.java
git commit -m "refactor(gis): 移除遥测状态确认链路"
```

---

### Task 3: 文档与台账更新

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/SKILL.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`

**Interfaces:**
- Consumes: Task 1/2 的实现结论（回执命中成功码直接 SUCCESS，`false`/`null` 直接 FAILED，删除 `GisFboxCommandStateConfirmer`）。
- Produces: 全局变更记录新增 `GIS-CHANGE-0166`；阶段台账新增 2026-08-25 验收行；SKILL.md 旧约束更新并补录当前进度；复盘文档四段式记录。

- [ ] **Step 1: 追加全局设计变更记录**

在 `GIS-DESIGN-CHANGES.md` 设计变更台账顶部（`GIS-CHANGE-0165` 行之前）追加：

```markdown
| GIS-CHANGE-0166 | 2026-08-25 | 用户确认 | 三期/设备指令与MQTT | 回执判定收口 | 现场出现“回执 success 但指令最终超时”：FBOX 双阶段确认在遥测状态未及时到位时被 Outbox 调度器覆盖为 TIMEOUT；用户确认回执命中成功码直接置 SUCCESS，移除遥测状态确认链路 | `GisMqttCommandReplyConsumer`、`GisMqttTelemetryServiceImpl`、`GisFboxCommandStateConfirmer`（删除）、回执消费者测试、`GisControlEnumPolicyTest`、`GisMqttTelemetryServiceImplTest` | 回执 `success()==true` 直接 SUCCESS，`false`/`null` 直接 FAILED；删除遥测状态确认调用与 `GisFboxCommandStateConfirmer`；`WAITING_STATE/REPLIED` 枚举保留兼容历史数据。设计见 `docs/superpowers/specs/2026-08-25-gis-control-command-reply-direct-success-design.md` | ✅ 已处理 |
```

- [ ] **Step 2: 更新阶段台账**

在 `docs/superpowers/gis-phase3/README.md` 验收记录表格顶部追加一行，测试命令按实际执行结果填写：

```markdown
| 2026-08-25 | 控制指令回执直接成功 | `mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMqttCommandReplyConsumerTest,GisControlEnumPolicyTest,GisMqttTelemetryServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test`；`git diff --check` | ✅ 通过 | 回执命中成功码直接置 SUCCESS，移除遥测状态确认链路；变更记录 [GIS-CHANGE-0166](../GIS-DESIGN-CHANGES.md) |
```

- [ ] **Step 3: 更新 SKILL.md 旧约束与当前进度**

将 `.codex/skills/gis/SKILL.md` 中 FBOX 约束段落“控制回执不得直接视为最终成功”更新为：

```markdown
- FBOX MQTT 接入已完成配置、FBOX_JSON 适配器、共享订阅和控制映射；2026-08-25 起（GIS-CHANGE-0166）回执命中成功码直接置 `SUCCESS`，不再等待遥测状态确认；`flexem_error_code` 成功值由 `fbox-success-error-codes` 配置；不得自动发送真实设备命令。
```

并在“当前进度”章节顶部补录一行：`2026-08-25：控制指令回执成功直接置成功（0166）……`（一句话概括改动与测试结论）。

- [ ] **Step 4: 追加复盘记录**

在 `docs/superpowers/GIS-INTEGRATION-PITFALLS.md` 追加四段式记录：

```markdown
## 回执 success 但指令最终超时

- **现象**：设备回执 `flexem_error_code=200`（命中成功码）、reason 为 success，回执记录为 `REPLIED`，但指令最终状态为 `TIMEOUT`。
- **根因**：FBOX 双阶段确认中，成功回执只进入 `WAITING_STATE`，`timeout_time` 未在回执后顺延；遥测状态未在截止前确认时，Outbox 调度器将指令覆盖为 `TIMEOUT`。
- **解决方案**：回执 `success()==true` 直接置 `SUCCESS`，`false`/`null` 置 `FAILED`；移除遥测状态确认调用并删除 `GisFboxCommandStateConfirmer`（见 `GIS-CHANGE-0166`）。
- **相关文件**：`GisMqttCommandReplyConsumer`、`GisMqttTelemetryServiceImpl`、`GisMqttCommandOutboxScheduler`、`docs/superpowers/specs/2026-08-25-gis-control-command-reply-direct-success-design.md`。
```

- [ ] **Step 5: 验证与提交**

Run:
```bash
git diff --check
```

Expected: 无输出。然后提交：

```bash
git add docs/superpowers/GIS-DESIGN-CHANGES.md docs/superpowers/gis-phase3/README.md .codex/skills/gis/SKILL.md docs/superpowers/GIS-INTEGRATION-PITFALLS.md
git commit -m "docs(gis): 控制指令回执直接成功变更记录与复盘"
```
