# GIS 控制指令回执成功直接置成功设计

## 目标

控制指令回执判定成功时，主指令、Outbox、回执记录直接置为 `SUCCESS`，不再进入“等待状态确认”（`WAITING_STATE`）阶段，移除遥测状态确认链路。

## 背景与问题

FBOX 控制指令采用双阶段确认：设备回执成功码命中后先进入 `WAITING_STATE`，等待遥测（`status`/`ascending_state`/`descending_state`）达到目标状态后才由 `GisFboxCommandStateConfirmer` 置为 `SUCCESS`。

现场出现“设备回执 success，但最终指令状态为超时”的问题。实际数据：

- 回执 `flexem_error_code=200`，命中成功码配置 `fbox-success-error-codes: [200]`，回执记录状态为 `REPLIED`、reason 为 `success`；
- 对应 Outbox/主指令最终被超时调度器覆盖为 `TIMEOUT`。

根因：回执成功只进入“等待状态确认”，`timeout_time` 未在回执后顺延，遥测状态确认未在截止时间前完成时，Outbox 调度器会把指令覆盖为 `TIMEOUT`。

## 方案

全局生效（所有协议统一按回执判定结果直接落终态）：

| 回执判定 | 落库状态 |
| --- | --- |
| `success() == true` | `SUCCESS` |
| `success() == false` | `FAILED` |
| `success() == null`（成功码未配置或无错误码） | `FAILED`（按用户确认的推荐，只有明确成功才算成功，避免假成功） |

`WAITING_STATE` / `REPLIED` 枚举保留以兼容历史数据，新回执不再进入该状态。

## 改动点

### 1. 回执消费者 `GisMqttCommandReplyConsumer`

- 删除 `stateConfirmationRequired` 分支（`boolean waitingState = ...` 整段）；
- 回执记录、Outbox、主指令三处状态统一按 `Boolean.TRUE.equals(reply.success())` 二元判定：`true` → `SUCCESS`，否则 → `FAILED`；
- 同步等待通道（`replyWaiter.complete`）行为不变。

### 2. 遥测服务 `GisMqttTelemetryServiceImpl`

- 删除对 `stateConfirmer.confirm(...)` 的调用，遥测入库不再驱动控制指令状态。

### 3. 删除 `GisFboxCommandStateConfirmer`

- 该类不再被任何生产代码引用，直接删除，避免死代码。

### 4. 测试更新

- `GisMqttCommandReplyConsumerTest.fboxUnknownCodeWaitsForTelemetryState`：改为 `fboxUnknownCodeMarkedFailed`，期望 `success()==null` 时落 `FAILED`；
- 新增断言：FBOX 命中成功码的回执直接落 `SUCCESS`（回执、Outbox、主指令三处）；
- 删除 `GisFboxCommandStateConfirmerTest`（生产类已删除）；
- 检查 `GisControlCommandServiceFboxTest`、`GisMqttCommandOutboxSchedulerTest` 等关联测试是否有 `WAITING_STATE` 断言，同步调整。

### 5. 文档与台账

- 追加 `docs/superpowers/GIS-DESIGN-CHANGES.md` 变更记录；
- 更新 `docs/superpowers/gis-phase3/README.md` 阶段台账；
- 更新 `.codex/skills/gis/SKILL.md` 中“控制回执不得直接视为最终成功”的旧约束（该约束与本次用户确认的验收口径冲突，以本次设计为准），并补录复盘记录。

## 验收

- FBOX 回执 `flexem_error_code=200`（命中成功码）时，主指令、Outbox、回执记录均直接为 `SUCCESS`，不再出现“回执 success 但指令超时”；
- 回执明确失败（`success()==false`）落 `FAILED`；
- 成功码未配置或无错误码（`success()==null`）落 `FAILED`；
- `GisFboxCommandStateConfirmer` 从代码库移除，遥测服务不再调用状态确认；
- 后端聚焦单测通过，`git diff --check` 无输出。
