# GIS 设备状态确认超时判定设计

## 1. 目标

设备指令进入状态确认阶段（`WAITING_STATE`）后，**单次遥测指标值不符合目标状态时不再立即判定失败**；按动作配置的超时时间（如 10s）持续等待，**超过超时时间仍未达到目标状态才判定失败**，避免设备动作到位慢导致误判。

本设计只涉及 GIS 后端 `ruoyi-gis`，不修改协议适配器语义，不改变前端页面。

## 2. 现状与问题

遥测入库后由 `GisDeviceStateConfirmationService.confirm` 调用状态确认适配器推进终态，当前判定：

```text
CONFIRMED（达到目标状态） -> 指令 SUCCESS
REJECTED（值不符合目标）  -> 指令立即 FAILED
PENDING（指标尚未出现）   -> 继续等待下一次遥测
```

问题：

- 设备动作执行后状态变化存在延迟（如水泵启动需数秒、闸门升降到位需时间），单次遥测值不符合目标不代表动作失败。
- 现有实现把"未达到目标状态"立即判失败，会误杀慢速到位场景，且与"指标未出现时继续等待"的语义不一致。
- 用户要求：值不符合目标时继续等待，按动作配置的超时时间（如 10s）到期后仍未达到目标状态才算失败。

## 3. 现状超时机制

`gis_control_command_outbox` 已有业务截止时间 `timeout_time`：

- 发送时：`timeout_time = 发送时间 + 动作配置 timeoutSeconds`（未配置默认 30s）。
- 回执进入状态确认阶段时：`GisMqttCommandReplyConsumer` 顺延为 `回执时间 + 原执行阶段超时时长`，即 `stateConfirmationStartedTime + timeoutSeconds`，并写入 `state_confirmation_started_time`。
- `GisMqttCommandOutboxScheduler` 每秒扫描 `timeout_time <= now` 且未终结的 Outbox（含 `WAITING_STATE`），调用 `markTimedOutIfActive` 标记 `TIMEOUT`，保证即使遥测停止上报也能终结。

因此"超时后仍未达到目标状态即失败"的兜底已存在；缺口只在确认服务的 `REJECTED` 分支立即失败。

## 4. 方案

在 `GisDeviceStateConfirmationService.confirm` 增加**超时门槛**：

```text
CONFIRMED                              -> 指令 SUCCESS
PENDING                                -> 继续等待
REJECTED 且未超过超时时间               -> 视为继续等待（不更新 Outbox/指令）
REJECTED 且已超过超时时间               -> 指令 FAILED（保持现状）
```

### 4.1 超时判定基准

使用 `outbox.getTimeoutTime()`：

- 进入状态确认阶段后它已等于 `状态确认开始时间 + 动作配置超时秒数`，精确表达"按动作配置超时时间等待"。
- 与调度器 `selectExpiredForUpdate` 使用同一截止时间，语义统一，不存在两套时间口径。
- `timeoutTime` 为 null 时防御性视为未超时（正常链路进入 `WAITING_STATE` 时必非空）。

### 4.2 超时后的终态归属

- 遥测持续入库：超时后下一次 `confirm` 将 `REJECTED` 写入 `FAILED`（"未达到目标状态"）。
- 遥测停止入库：调度器在超时后将 `WAITING_STATE` 标记 `TIMEOUT`（"执行指令超时"）。
- 两者均为失败终态，由条件更新（`updateStateConfirmationIfWaiting` / `markTimedOutIfActive`）保证互不覆盖；本次不修改调度器与同步执行契约。

### 4.3 适配器语义不变

`FBOX_STATE_CONFIRM` 与 `METRIC_EXPRESSION_CONFIRM` 仍按单次指标快照返回 `CONFIRMED/REJECTED/PENDING`；是否终结由确认服务统一按超时门槛决策，避免每个适配器各自实现超时逻辑。

## 5. 改动点

| 文件 | 改动 |
|---|---|
| `GisDeviceStateConfirmationService` | `REJECTED` 未超时继续等待，已超时才写 `FAILED`；新增超时判定私有方法 |
| `GisDeviceStateConfirmationServiceTest` | 未超时 `REJECTED` 保持等待；已超时 `REJECTED` 写 `FAILED`；`waitingOutbox` 补充 `timeoutTime` |

## 6. 测试与验收

- 新增：`REJECTED` 且未超时 → 不更新 Outbox/指令，保持 `WAITING_STATE`。
- 修改：`REJECTED` 且已超时 → Outbox `FAILED`、指令 `FAILED`（覆盖原 `rejectedTerminatesOutboxAsFailed`）。
- 适配器测试（`FboxStateConfirmationAdapterTest`、`MetricExpressionStateConfirmationAdapterTest`）语义不变，仍为 `REJECTED`。
- 运行 `ruoyi-gis` 聚焦测试与全量测试（JDK 25），`git diff --check` 无输出。

## 7. 范围外

- 不修改 `GisMqttCommandOutboxScheduler` 的超时兜底与 `TIMEOUT` 语义。
- 不修改两个状态确认适配器的判定语义。
- 不新增字段、不改 SQL。
- 不改同步执行接口 `execute` 的等待与超时契约。
