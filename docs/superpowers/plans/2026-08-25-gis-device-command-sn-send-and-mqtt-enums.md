# GIS设备指令同步执行与MQTT消息类型枚举实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 通过设备 SN 与动作编码同步执行远程控制指令（10 秒超时）；发送前强制认证通过；移除指令重试；进度查询改为执行日志（一对多）；MQTT 消息类型收口为枚举。

**Architecture:** 新增独立同步执行接口，不往指令实体增加 SN 字段；执行链路按 SN 解析设备、按设备与动作查唯一指令、立即发布并同步等待回执；回执消费者通过等待器唤醒 HTTP 线程。指令表增加设备与动作联合唯一索引，Outbox 调度器去掉重试语义，进度接口改为按指令聚合全部执行日志。

**Tech Stack:** Java 25、Spring、MyBatis-Plus、MySQL、MQTT、Vue 3、TypeScript、antdv-next、VXE、Vitest。

## Global Constraints

- GIS 表/字段、Java 类保留中文注释与 `@author Liu Hao`。
- 后端改动位于 `ruoyi-modules/ruoyi-gis`，前端改动位于相邻 `nanda-gis-web` 仓库。
- 保持 `deviceId`、`actionCode` 等既有接口字段兼容，SN 只作为执行接口入参。

### Task 1: 同步执行指令接口

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/bo/GisControlCommandExecuteBo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisControlCommandExecuteResultVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyWaiter.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandReplyConsumer.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/IGisControlCommandService.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/controller/GisControlCommandController.java`

- [x] 新增 `POST /gis/control-command/execute`，按 SN 解析设备并按设备+动作查唯一指令。
- [x] 立即发布并同步等待回执，10 秒超时回写超时状态并返回“执行指令超时”。
- [x] 回执消费者完成等待器信号，新增等待器测试。

### Task 2: 认证强校验与移除重试

**Files:**
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/service/impl/GisControlCommandServiceImpl.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandOutboxScheduler.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mqtt/command/GisMqttCommandPublisher.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java`

- [x] send/execute 发送前强制认证状态为 PASSED，调度器仅发布认证通过记录。
- [x] 发布失败直接置 FAILED，移除重试次数与下次重试时间语义。
- [x] 更新调度器/发布器测试覆盖无重试与认证拦截。

### Task 3: 执行日志查询

**Files:**
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisControlCommandExecuteLogVo.java`
- Create: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/domain/vo/GisControlCommandExecuteLogsVo.java`
- Modify: `ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis/mapper/GisControlCommandOutboxMapper.java`

- [x] 新增 `GET /{commandId}/execute-logs` 分页接口，按分页规范返回 `PageResult`，替换原进度聚合。
- [x] 更新查询测试为多日志断言。

### Task 4: 联合唯一索引

**Files:**
- Modify: `script/sql/gis.sql`
- Create: `script/sql/update/2026-08-25-gis-control-command-device-action-unique.sql`
- Modify: `ruoyi-modules/ruoyi-gis/src/test/java/org/dromara/gis/GisPhase3SqlPolicyTest.java`

- [x] `gis_control_command` 增加 `(device_id, action_code)` 联合唯一索引。
- [x] 增量 SQL 检测历史重复并幂等建索引，SQL 契约测试覆盖。

### Task 5: 前端页面与弹窗

**Files:**
- Modify: `nanda-gis-web/src/api/gis/control-command/model.d.ts`
- Modify: `nanda-gis-web/src/api/gis/control-command/index.ts`
- Modify: `nanda-gis-web/src/views/gisControl/control-command/index.vue`
- Create: `nanda-gis-web/src/views/gisControl/control-command/control-command-execute-modal.vue`
- Create: `nanda-gis-web/src/views/gisControl/control-command/control-command-execute-logs-modal.vue`
- Delete: `nanda-gis-web/src/views/gisControl/control-command/control-command-progress-modal.vue`
- Modify: `nanda-gis-web/src/views/gisControl/control-command/__tests__/control-command-progress.test.ts`
- Modify: `nanda-gis-web/src/views/gisControl/control-command/__tests__/control-command-configurable-action.test.ts`

- [x] 移除 SN 字段方案，新增“执行指令”工具栏弹窗（SN + 动作编码）。
- [x] “进度”改为“执行日志”右侧抽屉：先调详情接口展示控制指令，再分页加载日志；表格单行展开、表格内滚动、前端分页。
- [x] 更新 API/模型/契约测试，ESLint 与类型检查通过。

### Task 6: 文档与验证

**Files:**
- Modify: `docs/superpowers/GIS-DESIGN-CHANGES.md`
- Modify: `docs/superpowers/gis-phase3/README.md`
- Modify: `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`

- [x] 追加设计变更记录与三期台账、复盘。
- [x] 后端聚焦 56 个 JUnit、前端聚焦 9 个 Vitest、ESLint、相关路径 typecheck 与 `git diff --check` 全部通过。
