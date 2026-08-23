# GIS 控制指令配置载荷与实时进度实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 取消 FBOX 协议字段自动注入，让请求字段完全由动作配置决定，并为控制指令提供可轮询的投递与设备回执实时进度。

**Architecture:** 后端继续以 `gis_control_command` 为业务主记录，以最新 `gis_control_command_outbox` 和其 `message_id` 对应的 `gis_control_command_reply` 组成只读进度聚合。前端只对当前页未终态记录和已打开的未终态进度弹窗做有限轮询，不引入新的推送基础设施。

**Tech Stack:** JDK 25、Spring Boot、MyBatis-Plus、JUnit 5、Vue 3、TypeScript、antdv-next、VXE Table、Vitest。

## Global Constraints

- 最终请求载荷字段只能来自设备控制动作配置，协议适配器不得自动新增或覆盖字段。
- `{uuid}` 必须使用写入 Outbox `message_id/correlation_id` 的同一个请求关联 ID。
- MQTT 发布成功只推进到执行中，设备回执和遥测确认继续决定最终结果。
- 新接口沿用 `gis:controlCommand:query`，不新增菜单或权限码。
- 后端使用 JDK 25；所有新增类、字段和公共方法添加中文 JavaDoc 与 `@author Liu Hao`。
- 前端保持 Vue 3 + antdv-next + 原生 VXE Grid 方向，不恢复旧 adapter 表单/表格封装。

---

### Task 1: 配置驱动的 FBOX 请求载荷

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapterTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/control/adapter/mqtt/GisMqttDeviceControlAdapterTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/adapter/FboxJsonMqttProtocolAdapter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/control/adapter/mqtt/GisMqttDeviceControlAdapter.java`
- Modify: `script/sql/update/2026-08-19-gis-fbox-mqtt-device-access.sql`
- Create: `script/sql/update/2026-08-23-gis-fbox-control-template-fields.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java`

**Interfaces:**
- Consumes: `GisDeviceControlRequest.correlationId()` 作为唯一请求关联 ID。
- Produces: `FboxJsonMqttProtocolAdapter.buildCommand(context, messageId, command)` 原样序列化配置字段；`GisMqttDeviceControlAdapter.prepare` 使用关联 ID 替换 `{uuid}`。

- [ ] **Step 1: 写适配器失败测试**

将 FBOX 测试改为断言 `Map.of("remote_ascent", 1)` 的输出不包含 `flexem_message_id` 和 `flexem_timestamp`；新增显式传入两个字段时原样保留的断言。

- [ ] **Step 2: 写模板变量失败测试**

动作模板使用：

```json
{"remote_ascent":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}
```

断言准备后的 `flexem_message_id` 等于请求关联 ID `m-1`，并且端点、元数据、载荷中的 `{timestamp}` 使用同一个数值。

- [ ] **Step 3: 运行测试确认 RED**

Run:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=FboxJsonMqttProtocolAdapterTest,GisMqttDeviceControlAdapterTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 旧适配器仍自动加入字段，且 `{uuid}` 不是关联 ID，测试失败。

- [ ] **Step 4: 最小实现配置决定载荷**

删除 `FboxJsonMqttProtocolAdapter` 的两个 `body.put(...)`。`GisMqttDeviceControlAdapter.prepare` 不再生成独立 UUID，改为用 `request.correlationId()` 替换 `{uuid}`，仅为 `{timestamp}` 生成一次毫秒值。

- [ ] **Step 5: 运行适配器测试确认 GREEN**

执行 Step 3 相同命令，Expected: PASS。

- [ ] **Step 6: 写 SQL 契约失败测试并运行**

断言 FBOX 专用初始化 SQL 和新升级 SQL 中五个动作模板都显式包含：

```json
"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}
```

先运行 `GisMqttSqlPolicyTest`，Expected: 新升级脚本不存在或模板未包含字段而失败。

- [ ] **Step 7: 更新 FBOX 配置 SQL**

修改五个 `gis_mqtt_command_mapping.payload_template` 和五个 `gis_device_control_action.request_template`。新增幂等升级 SQL，仅按已知 FBOX 动作编码、`adapter_code='FBOX_JSON'` 和旧模板更新存量配置。

- [ ] **Step 8: 运行 SQL 契约测试确认 GREEN**

Run:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMqttSqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: PASS。

### Task 2: 控制指令进度聚合接口

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisControlCommandProgressVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisControlCommandService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisControlCommandController.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandServiceFboxTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3ControllerPolicyTest.java`

**Interfaces:**
- Produces: `GisControlCommandProgressVo queryProgress(Long commandId)`。
- Produces: `GET /gis/control-command/{commandId}/progress`，返回 `R<GisControlCommandProgressVo>`。

- [ ] **Step 1: 写 Service 失败测试**

覆盖：不存在指令抛异常；选择 `outbox_id` 最大的最新 Outbox；按最新 Outbox `messageId` 返回 Reply；`SUCCESS/FAILED/TIMEOUT/CANCELED` 返回 `terminal=true`，进行中状态返回 `false`。

- [ ] **Step 2: 写 Controller 契约失败测试**

通过反射断言：

```java
@GetMapping("/{commandId}/progress")
@SaCheckPermission("gis:controlCommand:query")
```

- [ ] **Step 3: 运行测试确认 RED**

Run:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisControlCommandServiceFboxTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 进度 VO、方法和路由不存在而失败。

- [ ] **Step 4: 实现聚合 VO 与最新 Outbox 查询**

`GisControlCommandProgressVo` 包含：

```java
private GisControlCommandVo command;
private GisControlCommandOutboxVo outbox;
private GisControlCommandReplyVo reply;
private Boolean terminal;
```

Mapper 新增 `selectLatestByCommandId(Long commandId)`，按 `outboxId` 倒序、`limit 1` 返回 VO。

- [ ] **Step 5: 实现 Service 与 Controller**

Service 查询主记录、最新 Outbox、按消息 ID 查询 Reply，并按主指令/Outbox终态集合计算 `terminal`。Controller 只负责权限、路径和返回包装。

- [ ] **Step 6: 运行测试确认 GREEN**

执行 Step 3 相同命令，Expected: PASS。

### Task 3: 发布阶段同步主指令为执行中

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandPublisherTest.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandPublisher.java`

**Interfaces:**
- Consumes: Outbox `commandId`。
- Produces: MQTT 接受发布后，将仍为 `PENDING` 的主指令更新为 `EXECUTING`。

- [ ] **Step 1: 写发布器失败测试**

发布端口返回 `true` 时，断言 Outbox 进入 `SENT`，并调用控制指令 Mapper 条件更新 `PENDING -> EXECUTING`；发布失败时不更新主指令。

- [ ] **Step 2: 运行测试确认 RED**

Run:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMqttCommandPublisherTest -Dsurefire.failIfNoSpecifiedTests=false test
```

Expected: 发布器没有主指令 Mapper 依赖或状态更新，测试失败。

- [ ] **Step 3: 最小实现条件状态更新**

为生产构造器注入 `GisControlCommandMapper`。发布接受且 Outbox 更新后，以 `command_id + execute_status=PENDING` 为条件更新为 `EXECUTING`，避免回退回执并发推进后的状态。

- [ ] **Step 4: 运行测试确认 GREEN**

执行 Step 2 相同命令，Expected: PASS。

### Task 4: 前端进度契约与弹窗

**Files:**
- Modify: `../nanda-gis-web/src/api/gis/control-command/model.d.ts`
- Modify: `../nanda-gis-web/src/api/gis/control-command/index.ts`
- Create: `../nanda-gis-web/src/views/gisControl/control-command/control-command-progress-modal.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/control-command/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/control-command/__tests__/control-command-configurable-action.test.ts`
- Create: `../nanda-gis-web/src/views/gisControl/control-command/__tests__/control-command-progress.test.ts`

**Interfaces:**
- Consumes: `controlCommandProgress(commandId)`。
- Produces: `GisControlCommandProgressVO`、进度弹窗和 1 秒弹窗轮询。

- [ ] **Step 1: 写前端 API/页面失败测试**

断言类型包含 command/outbox/reply/terminal，API 路径包含 `/{commandId}/progress`，页面存在“进度”操作并连接独立进度弹窗。

- [ ] **Step 2: 写轮询生命周期失败测试**

源码契约测试约束弹窗未终态 `setInterval(..., 1000)`，终态/关闭/卸载调用清理函数，且原始请求和回执载荷均出现在展示字段中。

- [ ] **Step 3: 运行前端测试确认 RED**

Run:

```bash
pnpm test:unit -- src/views/gisControl/control-command/__tests__/control-command-configurable-action.test.ts src/views/gisControl/control-command/__tests__/control-command-progress.test.ts
```

Workdir: `../nanda-gis-web`。Expected: 进度契约和组件不存在而失败。

- [ ] **Step 4: 实现类型、API 和进度弹窗**

弹窗使用已有 `useVbenModal`，用 antdv-next `Descriptions`、`Tag`、`Alert`、`Typography` 展示三层状态和 JSON 文本。打开时立即查询，未终态每秒刷新；终态或关闭时清理计时器。

- [ ] **Step 5: 接入列表操作**

控制指令页新增独立进度 Modal 实例和“进度”操作，不改变共享 `Phase3CrudPage` 的通用接口。

- [ ] **Step 6: 运行前端测试确认 GREEN**

执行 Step 3 相同命令，Expected: PASS。

### Task 5: 当前页未终态指令轮询

**Files:**
- Modify: `../nanda-gis-web/src/views/gisControl/phase3/shared/types.ts`
- Modify: `../nanda-gis-web/src/views/gisControl/phase3/shared/phase3-crud-page.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/control-command/index.vue`
- Modify: `../nanda-gis-web/src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`

**Interfaces:**
- Produces: 可选 `polling` 配置，包含 `interval` 和 `shouldPoll(rows)`，默认不启用。

- [ ] **Step 1: 写共享轮询失败测试**

约束只有配置 polling 且当前页 `shouldPoll(rows)` 返回 true 时才创建 2 秒定时器；新查询结果全部终态、路由卸载时停止；其他 Phase3 页面默认无轮询。

- [ ] **Step 2: 运行测试确认 RED**

Run:

```bash
pnpm test:unit -- src/views/gisControl/phase3/__tests__/phase3-contract.test.ts src/views/gisControl/control-command/__tests__/control-command-progress.test.ts
```

Workdir: `../nanda-gis-web`。Expected: polling 配置不存在而失败。

- [ ] **Step 3: 实现共享可选轮询**

在列表请求成功后读取 `PageResult.rows`，基于配置启动或停止单个计时器。计时器只调用当前 `query()`，不得累积并发请求；组件卸载清理。

- [ ] **Step 4: 为控制指令配置未终态判断**

未终态集合固定为：

```ts
new Set(['PENDING', 'EXECUTING', 'REPLIED', 'WAITING_STATE'])
```

间隔固定 `2000` 毫秒。

- [ ] **Step 5: 运行测试确认 GREEN**

执行 Step 2 相同命令，Expected: PASS。

### Task 6: 文档、台账与最终验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `.codex/skills/gis/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

- [ ] **Step 1: 更新设计变更和三期台账**

记录“协议适配器不再自动注入字段”“进度聚合与轮询展示”的确认口径、相关文件和实际验证结果。

- [ ] **Step 2: 写开发复盘**

按“现象 → 根因 → 解决方案 → 相关文件”记录模板与实际报文不一致、可靠投递状态未暴露前端两个问题。

- [ ] **Step 3: 后端聚焦回归**

Run:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 25) mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=FboxJsonMqttProtocolAdapterTest,GisMqttDeviceControlAdapterTest,GisControlCommandServiceFboxTest,GisMqttCommandPublisherTest,GisMqttCommandReplyConsumerTest,GisMqttCommandOutboxSchedulerTest,GisPhase3ControllerPolicyTest,GisMqttSqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test
```

- [ ] **Step 4: 前端聚焦回归与静态检查**

Workdir: `../nanda-gis-web`。

```bash
pnpm test:unit -- src/views/gisControl/control-command/__tests__/control-command-configurable-action.test.ts src/views/gisControl/control-command/__tests__/control-command-progress.test.ts src/views/gisControl/phase3/__tests__/phase3-contract.test.ts
pnpm exec eslint src/api/gis/control-command/index.ts src/views/gisControl/control-command/index.vue src/views/gisControl/control-command/control-command-progress-modal.vue src/views/gisControl/phase3/shared/phase3-crud-page.vue src/views/gisControl/phase3/shared/types.ts
pnpm typecheck -- --ignoreDeprecations 6.0
```

全量 typecheck 如仍受既有基线阻塞，记录与本次触达路径无关的原始诊断，并额外确认本次文件无新增诊断。

- [ ] **Step 5: 最终差异检查**

两个仓库分别运行：

```bash
git diff --check
git status --short
```

核对没有未声明文件、自动生成产物或无关格式化变更。
