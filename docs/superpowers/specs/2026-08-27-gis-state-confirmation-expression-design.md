# GIS 设备状态确认指标表达式配置设计

## 1. 目标

把设备动作的**状态确认规则**从代码硬编码开放为页面可配置：在设备控制动作配置中，通过页面填写"指标表达式"，例如 `PUMP_STATUS 等于 1`；后台在遥测入库后执行设备最新标准指标，表达式满足即代表动作成功。

本设计覆盖 GIS 后端 `ruoyi-gis` 与配套前端 `nanda-gis-web`，不自动向真实设备发送测试指令。

## 2. 现状与问题

`gis_device_control_action` 已支持通过 `stateConfirmationAdapterCode` 选择状态确认适配器，遥测入库后由 `GisDeviceStateConfirmationService` 用最新标准指标调用适配器推进终态。当前唯一的 `FBOX_STATE_CONFIRM` 适配器把动作编码到目标指标的映射硬编码在 Java 中：

```text
PUMP_START   -> PUMP_STATUS == "1"
PUMP_STOP    -> PUMP_STATUS == "0"
GATE_ASCENT  -> GATE_ASCENDING_STATE == "1"
GATE_STOP    -> GATE_ASCENDING_STATE == "0" && GATE_DESCENDING_STATE == "0"
GATE_DESCENT -> GATE_DESCENDING_STATE == "1"
```

问题：新增设备类型或指标时必须改代码发版，无法由实施人员通过页面自助配置。

## 3. 领域模型

### 3.1 动作配置

在 `gis_device_control_action` 增加：

```text
state_confirmation_rule text null comment '状态确认规则表达式JSON'
```

字段语义：

- 仅在 `stateConfirmationRequired = '0'`（需要状态确认）且 `stateConfirmationAdapterCode = 'METRIC_EXPRESSION_CONFIRM'` 时必填。
- 其他适配器（如 `FBOX_STATE_CONFIRM`）不受影响，规则允许为空。
- 规则为 JSON 文本，保存时做结构与操作符校验。

### 3.2 Outbox 快照

在 `gis_control_command_outbox` 增加：

```text
state_confirmation_rule text null comment '状态确认规则表达式快照'
```

发送/执行指令时从动作配置复制快照，后续配置修改不影响在途指令，与现有 `replyRule`、`stateConfirmationAdapterCode` 等快照语义一致。

### 3.3 表达式规则格式

```json
{
  "combine": "AND",
  "conditions": [
    { "metric": "PUMP_STATUS", "operator": "EQ", "value": "1" }
  ]
}
```

- `combine`：`AND` | `OR`，默认 `AND`；多条件组合语义。
- `conditions`：非空数组，每个条件包含：
  - `metric`：标准指标编码（对应 `gis_device_metric_config.metric_code` 与最新指标快照的 key）。
  - `operator`：`EQ`（等于）、`NE`（不等于）、`GT`（大于）、`LT`（小于）、`GTE`（大于等于）、`LTE`（小于等于）、`IN`（包含于，value 逗号分隔或数组）、`REGEX`（正则匹配）。
  - `value`：目标值字符串；`IN` 支持 `"1,2,3"` 或 `["1","2","3"]`。

### 3.4 判定语义

- 任一条件指标在最新指标快照中**缺失或值为空**：返回 `PENDING`，继续等待下一次遥测。
- `AND`：全部条件满足 → `CONFIRMED`；任一条件不满足 → `REJECTED`。
- `OR`：任一条件满足 → `CONFIRMED`；全部不满足 → `REJECTED`。
- 规则为空、JSON 非法或结构不完整 → `REJECTED`（明确失败，避免误判成功）。
- 数值操作符（GT/LT/GTE/LTE）优先按数值比较，无法解析为数值时按字符串比较；EQ/NE/IN 按稳定文本比较。

## 4. 后端链路

### 4.1 规则执行器

新增 `GisStateConfirmationRuleEvaluator`（静态工具，风格对齐 `GisControlReplyRuleEvaluator`）：

- 解析规则 JSON，校验 `combine` 与 `conditions` 结构。
- 对每个条件从指标快照取值，逐条件返回满足/不满足/待定三种状态。
- 提供 `validate(rule)` 供动作配置保存校验复用。

### 4.2 表达式状态确认适配器

新增 `MetricExpressionStateConfirmationAdapter`：

- `code() = "METRIC_EXPRESSION_CONFIRM"`，`name() = "指标表达式状态确认适配器"`。
- `confirm(context)` 读取 `context.confirmationRule()`（Outbox 快照），调用执行器判定。
- 指标缺失 → `PENDING`；满足 → `CONFIRMED`；不满足/规则异常 → `REJECTED`。
- 注册为 Spring Bean，由 `GisDeviceStateConfirmationAdapterRegistry` 自动收集，配置页面选择器可直接选择。

### 4.3 上下文与快照传递

- `GisStateConfirmationContext` 新增 `confirmationRule` 字段。
- `GisControlCommandServiceImpl.send/execute` 把 `action.getStateConfirmationRule()` 快照到 Outbox。
- `GisDeviceStateConfirmationService.evaluate` 把 `outbox.getStateConfirmationRule()` 传入上下文。

### 4.4 动作配置保存校验

`GisDeviceControlActionServiceImpl.validEntityBeforeSave` 增加：

- `stateConfirmationRequired = '0'` 且适配器编码为 `METRIC_EXPRESSION_CONFIRM` 时，`stateConfirmationRule` 必填且 `GisStateConfirmationRuleEvaluator.validate` 通过。
- 其他适配器不强制规则。

## 5. 前端

- API 模型 `device-control-action/model.d.ts` 增加 `stateConfirmationRule?: string`。
- 动作配置表单在"状态确认适配器"选择 `METRIC_EXPRESSION_CONFIRM` 且状态确认为"需要"时，显示"状态确认规则(JSON)"文本域，带示例 placeholder：

```json
{"combine":"AND","conditions":[{"metric":"PUMP_STATUS","operator":"EQ","value":"1"}]}
```

- 列表与详情增加规则字段展示（详情按 JSON 预览渲染）。
- 第一版采用 JSON 文本编辑（与回执规则交互一致），可视化条件编辑器列为后续增强。

## 6. SQL 与兼容

- 全量 `script/sql/gis.sql` 与增量 `script/sql/update/2026-08-27-gis-state-confirmation-expression.sql` 同步增加动作配置与 Outbox 两个字段。
- 增量脚本幂等：使用 `information_schema.columns` 判断后执行 `alter table ... add column`。
- `FBOX_STATE_CONFIRM` 与存量动作配置不受影响；未配置规则的表达式适配器动作保存时被拒绝。

## 7. 测试与验收

后端：

- `GisStateConfirmationRuleEvaluatorTest`：操作符矩阵、AND/OR、指标缺失 PENDING、非法规则 REJECTED。
- `MetricExpressionStateConfirmationAdapterTest`：构造上下文验证 CONFIRMED/REJECTED/PENDING。
- `GisDeviceControlActionServiceTest`：表达式适配器缺规则/非法规则被拒绝，合法规则可保存。
- `GisDeviceStateConfirmationServiceTest`、`FboxStateConfirmationAdapterTest`：适配上下文新字段。
- `GisMqttSqlPolicyTest`：全量与增量 SQL 契约断言新字段与中文注释。

前端：

- `device-control-action-schema.test.ts`：新增字段断言、表达式规则字段联动显示。
- 运行 GIS 聚焦 Vitest、typecheck。

## 8. 范围外

- 不引入通用脚本/SpEL 表达式引擎。
- 不做可视化条件编辑器（后续增强）。
- 不改变 `FBOX_STATE_CONFIRM` 行为。
- 不新增独立规则表（方案 A：规则直接存动作配置字段）。
