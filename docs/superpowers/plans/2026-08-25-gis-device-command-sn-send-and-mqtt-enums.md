# GIS设备指令SN发送与MQTT消息类型枚举实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 远程控制指令支持按设备 SN 发送指定动作编码；修复 MQTT 回执插入 `device_id` 为空报错；MQTT 消息类型收口为枚举并在前端提供枚举下拉。

**Architecture:** 后端在控制指令 BO 增加 SN 解析入参，Service 统一设备解析与状态校验；回执消费者按 Outbox 设备 ID 兜底；MQTT 消息类型用枚举常量收口并在 Topic 规则保存时校验。前端沿用 GIS 原生表单，控制指令表单增加设备 SN 输入，Topic 规则页消息类型改为 Select。

**Tech Stack:** Java 25、Spring、MyBatis-Plus、MySQL、MQTT、Vue 3、TypeScript、antdv-next、VXE、Vitest。

## Global Constraints

- GIS 表/字段、Java 类保留中文注释与 `@author Liu Hao`。
- 后端改动位于 `ruoyi-modules/ruoyi-gis`，前端改动位于相邻 `nanda-gis-web` 仓库。
- 保持 `deviceId`、`actionCode` 等既有接口字段兼容，`deviceCode` 只作发送解析入参。

### Task 1: 后端回执 device_id 修复

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumer.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumerTest.java`

- [x] 回执插入时设备 ID 为空则回退 Outbox 设备 ID。
- [x] 补充 `consume(null, ...)` 场景测试，验证落库回执设备 ID 与 Outbox 一致。

### Task 2: MQTT 消息类型枚举收口

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisMqttMessageTypeEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/consumer/GisFboxMqttInboundListener.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/consumer/GisMqttTelemetryConsumer.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisMqttTopicRuleServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3EnumPolicyTest.java`

- [x] 新增消息类型枚举并提供合法性与遥测/回执判断。
- [x] 入站分派和 Topic 规则保存校验改用枚举。
- [x] 补充枚举合法性断言并运行聚焦测试。

### Task 3: 控制指令按设备 SN 发送

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisControlCommandBo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/service/impl/GisControlCommandServiceFboxTest.java`

- [x] BO 增加 `deviceCode`，新增/预检/发送统一按 SN 解析并回填设备 ID。
- [x] 补充仅传 SN 的发送测试与 SN/设备 ID 都缺失的预检测试。

### Task 4: 前端页面调整

**Files:**
- Modify: `nanda-gis-web/src/api/gis/control-command/model.d.ts`
- Modify: `nanda-gis-web/src/views/gisControl/control-command/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/_shared/options.ts`
- Modify: `nanda-gis-web/src/views/gisControl/mqtt-topic-rule/index.vue`
- Modify: `nanda-gis-web/src/views/gisControl/control-command/__tests__/control-command-configurable-action.test.ts`
- Modify: `nanda-gis-web/src/views/gisControl/mqtt-topic-rule/__tests__/mqtt-topic-rule-schema.test.ts`

- [x] 控制指令表单增加“设备SN”输入，模型增加 `deviceCode`。
- [x] Topic 规则消息类型改为枚举下拉并增加共享 options。
- [x] 补充前端聚焦测试并通过 ESLint 与相关路径类型检查。

### Task 5: 文档与验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`

- [x] 追加设计变更记录与三期台账任务行。
- [x] 后端聚焦 JUnit、前端聚焦 Vitest、ESLint、相关路径 typecheck 和 `git diff --check` 全部通过。
