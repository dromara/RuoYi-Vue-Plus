# GIS控制指令枚举治理实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 统一 GIS 控制指令与 MQTT 控制闭环中的枚举编码，消除业务状态、设备类型和指令类型的直接字符串判断。

**Architecture:** 控制主表状态继续使用 `GisControlExecuteStatusEnum`；新增 `GisControlOutboxStatusEnum` 表示 Outbox 投递/状态确认状态。控制服务、FBOX 工厂、Outbox Mapper、发布器、回执消费者和状态确认器统一引用枚举编码，数据库字段和 API 编码保持不变。

**Tech Stack:** Java 21/项目 JDK 25、Spring、MyBatis-Plus、JUnit 5、AssertJ、Mockito、MySQL SQL 初始化脚本。

## Global Constraints

- GIS 业务表和增量脚本使用 `gis_` 前缀。
- 枚举类以 `Enum` 结尾，枚举编码与现有数据库字典值保持一致。
- 不改变控制接口字段和 MQTT Topic/payload 协议。
- 全量 `script/sql/gis.sql` 与对应增量 SQL 必须同步更新字典。
- 使用 JDK 25 运行聚焦测试，并执行 `git diff --check`。

### Task 1: 枚举与失败测试

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisControlOutboxStatusEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/enums/GisControlExecuteStatusEnum.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3EnumPolicyTest.java`
- Create or modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisControlEnumPolicyTest.java`

- [x] 添加 Outbox 状态枚举，编码覆盖 `PENDING/SENT/WAITING_STATE/SUCCESS/FAILED/TIMEOUT/CANCELED`。
- [x] 为 `GisControlExecuteStatusEnum` 保留主指令状态，并覆盖 `REPLIED/WAITING_STATE`。
- [x] 增加策略测试扫描控制服务和 MQTT 控制类，禁止新增状态/设备类型/指令类型硬编码。
- [x] 先运行测试确认当前生产代码因硬编码扫描失败。

### Task 2: 控制服务与 FBOX 工厂

**Files:**
- Modify: `GisControlCommandServiceImpl.java`
- Modify: `GisFboxMqttCommandFactory.java`
- Modify: `GisDeviceHealthStatusEnum.java` only if helper access is needed
- Test: `GisControlCommandServiceFboxTest.java`, `GisFboxMqttCommandFactoryTest.java`

- [x] 用 `GisCommonStatusEnum.ENABLED` 替换设备启用状态字面量，用 `GisDeviceHealthStatusEnum` 替换在线/离线/故障判断。
- [x] 用 `GisDeviceTypeEnum`、`GisControlCommandTypeEnum` 构建 FBOX 映射。
- [x] 保持水泵 `START -> remote_open`、`STOP -> remote_stop`，闸门 `OPEN/STOP/CLOSE` 映射不变。
- [x] 运行两个聚焦测试。

### Task 3: Outbox、发布、回执和状态确认链路

**Files:**
- Modify: `GisControlCommandOutboxMapper.java`
- Modify: `GisMqttCommandPublisher.java`
- Modify: `GisMqttCommandOutboxScheduler.java`
- Modify: `GisMqttCommandReplyConsumer.java`
- Modify: `GisFboxCommandStateConfirmer.java`
- Test: 对应 `GisMqttCommand*Test.java` 和 `GisFboxCommandStateConfirmerTest.java`

- [x] 所有 Outbox 状态读写使用 `GisControlOutboxStatusEnum`。
- [x] 所有控制主表/回执状态读写使用 `GisControlExecuteStatusEnum`。
- [x] 保持发布成功、回执等待状态、状态确认成功和超时行为不变。
- [x] 运行 MQTT 控制聚焦测试。

### Task 4: SQL 字典与策略验收

**Files:**
- Modify: `script/sql/gis.sql`
- Modify: `script/sql/update/2026-08-18-gis-mqtt-device-access.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisMqttSqlPolicyTest.java`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`
- Modify: `.codex/skills/gis/SKILL.md`

- [x] 补齐 `REPLIED`、`WAITING_STATE` 的控制执行状态字典，增量脚本与全量脚本保持一致。
- [x] 增加 SQL 契约测试断言字典值和重复初始化边界。
- [x] 追加“状态枚举与 Outbox 字典分离”的复盘记录。
- [x] 运行全部指令/MQTT 聚焦测试、`git diff --check`，确认无生产字符串回退。
