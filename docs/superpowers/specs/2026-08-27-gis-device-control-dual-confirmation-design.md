# GIS 设备指令回执与状态双阶段确认设计

## 1. 目标

设备控制动作配置中的 `replyRule`、`stateConfirmationRequired` 和状态确认适配器编码真正参与设备指令执行：

- 回执结果按照动作配置的回执规则判定，不再依赖协议适配器或全局成功码硬编码。
- 动作配置要求状态确认时，成功回执只能表示设备已受理，不能直接作为最终成功依据。
- 状态确认适配器由动作配置选择，遥测到达后执行对应确认逻辑。
- 已发出的指令保存配置快照，后续动作配置修改不影响在途指令。
- 回执进入等待状态后顺延超时时间，并用条件更新避免确认、超时和重复回执互相覆盖。

本设计覆盖 GIS 后端 `ruoyi-gis` 和配套前端 `nanda-gis-web`，不向真实设备自动发送测试指令。

## 2. 现状与问题

当前 `gis_device_control_action` 已有 `reply_rule` 和 `state_confirmation_required` 字段，但：

- `reply_rule` 只在保存时校验 JSON 格式，运行时没有执行。
- MQTT 协议适配器使用 FBOX 全局成功码配置解析回执。
- 回执消费者直接依据 `reply.success()` 更新最终状态。
- 状态确认适配器编码没有数据模型、注册表和前端选择入口。
- 历史 FBOX 状态确认器曾因回执后的超时未顺延导致成功指令被覆盖为超时，后续被移除。

## 3. 领域模型

### 3.1 动作配置

在 `gis_device_control_action` 增加：

```text
state_confirmation_adapter_code varchar(64) null comment '状态确认规则适配器编码'
```

字段语义：

- `state_confirmation_required = '0'`：需要状态确认；此时适配器编码必填并且必须已注册。
- `state_confirmation_required = '1'`：不需要状态确认；适配器编码允许为空。
- `timeout_seconds` 表示当前执行阶段的超时秒数。进入状态确认阶段后，截止时间重置为“回执时间 + timeout_seconds”。

### 3.2 Outbox 快照

在 `gis_control_command_outbox` 增加：

```text
action_config_id                  bigint       null comment '动作配置ID快照'
action_code                       varchar(128) null comment '动作编码快照'
reply_rule                        text         null comment '回执规则快照'
state_confirmation_required      char(1)      null comment '是否需要状态确认快照'
state_confirmation_adapter_code   varchar(64)  null comment '状态确认适配器编码快照'
state_confirmation_started_time  datetime     null comment '状态确认开始时间'
state_confirmation_time          datetime     null comment '状态确认完成时间'
state_confirmation_result        varchar(500) null comment '状态确认结果说明'
```

发送时从动作配置复制快照。回执、遥测和超时流程只读取快照，不重新解析当前动作配置。

### 3.3 回执规则

第一版使用 JSON Pointer 和有限操作符，不引入 SpEL 或脚本执行。规则格式：

```json
{
  "success": {
    "pointer": "/flexem_error_code",
    "operator": "IN",
    "values": ["200"]
  },
  "responseCodePointer": "/flexem_error_code",
  "reasonPointer": "/flexem_message"
}
```

支持的 `operator` 为 `EQ`、`IN`、`EXISTS`、`TRUE`、`FALSE`。规则执行结果为：

```java
public record GisControlReplyDecision(Boolean success, String responseCode, String reason) {}
```

`success == null` 表示规则无法明确判定，运行时按失败处理，避免未知回执被误判为成功。

协议适配器仍负责提取 `messageId` 和协议基础字段；动作规则负责在原始载荷中判断业务成功，并提取响应码和原因。

### 3.4 状态确认适配器

新增 `IGisDeviceStateConfirmationAdapter`：

```java
public interface IGisDeviceStateConfirmationAdapter {
    String code();
    String name();
    String remark();
    GisStateConfirmationResult confirm(GisStateConfirmationContext context);
}
```

上下文至少包含设备、动作编码、动作参数、请求载荷、回执信息、最新标准指标、采集时间和确认开始时间。结果包含 `CONFIRMED`、`REJECTED`、`PENDING` 三种决定及说明。

第一期提供 `FBOX_STATE_CONFIRM`：水泵启动/停止、闸门上升/停止/下降分别匹配标准指标 `PUMP_STATUS`、`GATE_ASCENDING_STATE`、`GATE_DESCENDING_STATE`，不直接依赖原始字段名。

## 4. 状态机

```text
PENDING -> SENT/EXECUTING
       -> 回执失败或无法判定 -> FAILED
       -> 回执成功且无需确认 -> SUCCESS
       -> 回执成功且需要确认 -> REPLIED(回执记录)
                              WAITING_STATE(主指令/Outbox)
                              -> SUCCESS / FAILED / TIMEOUT
```

约束：

- 回执成功且开启状态确认时，回执记录为 `REPLIED`，主指令和 Outbox 为 `WAITING_STATE`。
- 明确失败回执立即 `FAILED`。
- 状态确认 `CONFIRMED` 才能写最终 `SUCCESS`。
- 同一设备同一时刻最多存在一条活动的 `WAITING_STATE` 指令；不具备关联 ID 的遥测无法安全区分并发动作。
- 每次状态推进使用旧状态条件更新；影响行数为零时视为已被其他流程终结。

## 5. 后端链路

### 5.1 动作配置保存

`GisDeviceControlActionServiceImpl` 校验回执规则结构、状态确认开关和适配器编码。注册表新增 `list()` 和 `getRequired()`，供保存校验和前端选择器使用。

### 5.2 发送

`GisControlCommandServiceImpl.send/execute` 解析动作后，将动作配置和确认配置写入 Outbox 快照。发送前检查同设备是否存在活动的状态确认指令。`execute` 同步接口分两阶段等待：先通过回执通道等待设备回执，进入 `WAITING_STATE` 后再通过最终状态通道等待确认结果。两个 Redis 队列使用不同键后缀，队列过期时间必须覆盖动作超时时间，不能沿用当前固定 10 秒过期时间。

### 5.3 回执

`GisMqttCommandReplyConsumer` 按 `messageId` 找到 Outbox 后调用 `GisControlReplyRuleEvaluator`。规则判断成功且需要确认时设置 `WAITING_STATE`，并将 `timeout_time` 更新为回执时间加动作超时；其他结果直接写 `SUCCESS` 或 `FAILED`。

### 5.4 遥测确认

新增 `GisDeviceStateConfirmationService`。遥测入库成功后查询设备的 `WAITING_STATE` Outbox，按快照适配器调用确认逻辑。确认成功/失败分别条件更新为终态，继续等待则保留状态。确认信息写入 Outbox，主指令的执行结果同步更新。

### 5.5 超时

Outbox 调度器继续扫描 `PENDING`、`SENT`、`WAITING_STATE`，但超时更新必须带旧状态条件。回执进入 `WAITING_STATE` 后顺延的 `timeout_time` 是状态确认阶段截止时间。

## 6. 前端

- 动作配置模型增加 `stateConfirmationAdapterCode`。
- `GisAdapterSelector` 增加 `stateConfirmation` 数据源，调用 `/gis/state-confirmation-adapter/list`。
- 状态确认选择“需要”时显示确认适配器选择器并必填；切换为“不需要”时清空编码。
- 列表、详情和编辑回显展示确认适配器。
- 回执规则字段保留 JSON 文本编辑，并补充规则格式提示。

## 7. SQL 与兼容

- 全量 `script/sql/gis.sql` 和增量 `script/sql/update/2026-08-27-gis-device-control-dual-confirmation.sql` 同步增加字段。
- FBOX 动作补充 `reply_rule` 和 `FBOX_STATE_CONFIRM`。
- 全局 `fbox-success-error-codes` 作为存量兼容配置保留，但新动作执行以动作快照规则为准；迁移完成后不再新增依赖该配置的动作。
- 存量未终结且没有快照的 Outbox 统一按升级脚本标记为 `TIMEOUT`，不使用当前动作配置反向解释历史指令。

## 8. 测试与验收

后端覆盖规则解析、配置校验、快照、回执三分支、状态确认三分支、超时顺延、条件更新、并发限制和同步两阶段等待；前端覆盖字段联动、选择器数据源、回显和详情。

使用 JDK 25 运行 `ruoyi-gis` 聚焦测试，使用前端 Vitest、GIS 路径类型检查和 `git diff --check` 验证。不得发送真实设备命令。

## 9. 范围外

- 不引入通用脚本表达式引擎。
- 不改变 MQTT Topic 路由模型。
- 不恢复旧的 FBOX 专用状态确认器实现。
- 不新增独立 Outbox/Reply CRUD 菜单。
