## Context

现行「填了自动关闭时间却不下发」的链路（读代码确认）：

```
前端 执行指令弹窗（或大屏启动弹窗）
  → POST /gis/control-command/execute   actionCode = PUMP_START
  → GisControlCommandServiceImpl#execute
      ① 设备存在、② (device_id, PUMP_START) 指令存在且 PASSED、③ 解析动作配置
      ④ GisDeviceControlActionParameterValidator#validate
             parameterSchema 为空 → 直接 return（参数被无声放过）
      ⑤ GisMqttDeviceControlAdapter#prepare
             renderTemplate 只替换 {deviceCode}/{uuid}/{timestamp} 与 {param.*}
             模板未引用 {param.delayed_pump_stop_time} → 参数被彻底丢弃
      ⑥ FboxJsonMqttProtocolAdapter#buildCommand（remote_open=1，校验通过）
  → Outbox → MQTT：{"remote_open":1,"flexem_message_id":"…","flexem_timestamp":…}
```

关键既有约束：

| 约束 | 出处 | 对本设计的影响 |
|---|---|---|
| `{param.<名>}` 缺失渲染为 JSON `null` | `GisMqttDeviceControlAdapter#renderJsonLiteral`、`add-pump-delayed-stop-control` D1、既有测试 `rendersMissingActionParameterAsNull` | 不能直接用 `{param.*}`，否则留空会下发 `null` |
| `parameter_schema` 为空时校验器直接 return | `GisDeviceControlActionParameterValidator#validate` | 空 Schema 是「参数被静默放过」的第二个原因 |
| FBOX 的 `remote_*` 校验为条件触发 | `FboxJsonMqttProtocolAdapter#buildCommand` | `remote_open:1` + `delayed_pump_stop_time:N` 可直接通过，无需动校验 |
| `uk_gis_device_control_action_code (action_code)` 唯一 | `script/sql/gis.sql` | `update … where action_code='PUMP_START'` 命中且只命中一行 |
| 执行指令按 `(device_id, action_code)` 唯一且需 `PASSED` | `GisControlCommandServiceImpl#execute` | 复用 PUMP_START 既有指令即可，无需补数据 |

## Goals / Non-Goals

**Goals:**

- 在既有 `PUMP_START` 上，用**同一条** MQTT 报文同时启泵并写入 `delayed_pump_stop_time`。
- 留空时下发报文与扩展前逐字段一致，不引入 `null` 字段、不改变其它调用方行为。
- 参数范围由 Schema 在服务端强制：可选整数、下限 0、不设上限、拒绝未声明字段。
- 不新增动作码、不新增执行指令、不改数据库结构。

**Non-Goals:**

- 不为 `delayed_pump_stop_time` 定义上限（需求确认「不限制最长」）；
- 不定义 `0` 在设备侧的语义（留空＝不下发，`0`＝显式下发 0，语义由设备侧决定）；
- 不修改大屏泵站启动弹窗等其它前端页面；
- 不改变 `{param.<名>}` 既有语义，也不改动 `PUMP_SET_DELAYED_STOP`。

## Decisions

### D1：用增量语法 `{#param.<名>}` 表达「可选参数成员」，而非改既有 `{param.*}` 语义

**决定**：新增占位符 `{#param.<参数名>}`——参数存在时展开为 `"<参数名>":<JSON字面量>,`，
缺失或为 `null` 时展开为空串。

**为什么不是把 `{param.*}` 改成「缺失就省略」**：既有规范与测试明确固化「缺失渲染为 `null`」
（`add-pump-delayed-stop-control` 的 Scenario「缺失参数渲染为 null」、`rendersMissingActionParameterAsNull`）。
改语义会波及既有动作，且让「模板引用了不存在的参数」从可观测的 `null` 变成静默消失，排障更难。
增量语法把「我要可选」变成模板作者的显式选择。

**为什么不用「渲染后再删掉 null 字段」**：那是隐式魔法——模板里任何字面量 `null` 也会被一并删除，
且无法区分「作者写了 null」与「参数缺失」。

**实现边界**：可选成员必须排在对象内其它成员之前（占位符自带尾随逗号）。本变更的模板满足该约束；
若被放到最后一位，渲染出的 JSON 会因多余逗号在 `prepare` 的 `readValue` 处报
「MQTT控制请求模板解析失败」，属于可诊断的配置错误，而不是静默错发。

**取值转义**：沿用 `renderJsonLiteral`，与 `{param.*}` 完全同一套语义（字符串带引号并转义、
数值/布尔裸字面量、对象/数组序列化），因此注入面与既有实现一致。

### D2：直接在 `PUMP_START` 上扩展，不新增动作码

**决定**：只 `update` 既有 `PUMP_START` 一行的 `request_template` 与 `parameter_schema`。

**理由**：

- 需求方明确要求「不用新增动作，直接在 PUMP_START 基础上增加」；
- 复用既有执行指令，不需要为每台设备补 `PASSED` 行，也不会让「设备没补指令就用不了」；
- 执行日志集中在 `PUMP_START` 一个动作上，运维看到的语义就是「启动水泵」，
  不需要理解 `PUMP_SET_DELAYED_STOP` 与 `PUMP_START_WITH_DELAY` 的区别。

**代价（已接受）**：`PUMP_START` 的 Schema 从「无」变成「有一个可选属性 + `additionalProperties:false`」，
从此该动作多传任何未声明字段都会被拒。这是更严格的校验，属于期望行为。

### D3：参数可选、下限 0、不设上限、拒绝未声明字段

**决定** Schema 为：

```json
{
  "type": "object",
  "properties": {
    "delayed_pump_stop_time": {
      "type": "integer", "minimum": 0, "description": "延迟关闭时间（分钟）"
    }
  },
  "additionalProperties": false
}
```

**理由**：需求确认「最低 0，不限制最长」。不进 `required` 是为了让「不填＝不下发」成立，
也让既有调用方（大屏留空启动）零改动继续工作。

**已知风险**：不设上限意味着可以传入远超设备能力的分钟数，设备侧若用窄整型承载可能溢出/异常。
本次按需求方口径不设上限；若现场出现异常，改这一行的 `parameter_schema` 即可加 `maximum`，不需要改代码。

### D4：前端只收敛在控制指令页「执行指令」弹窗，且不改生产代码

**决定**：`control-command-execute-modal.vue` 不改；只补 `execute-param-schema.test.ts` 的契约测试。

**理由**：该弹窗自 `add-pump-delayed-stop-control` 起就是 Schema 驱动的
（选中动作行 → `applyActionSchema(action?.parameterSchema)` → `resolveParameterInput` 判别三态 →
动态渲染控件 → 提交时 `buildActionParams` 组装 `actionParams`）。
`PUMP_START` 有了 Schema 之后数字输入自然出现，`buildActionParams` 对空值跳过、对 `0` 保留，
行为已经正确。为「看起来有改动」而改生产代码只会引入无谓风险。

**范围约束**：需求方明确「前端只改远程控制指令里面的执行指令按钮的逻辑，不改其他页面」，
因此大屏 `details.tsx` / `pump-start-confirm-modal.vue` / `pump-start-params.ts` **一行未动**。
（大屏已填时间的启动链路会因为配置变更而顺带生效，这是配置的自然结果，不是代码改动。）

## Risks / Trade-offs

| 风险 | 缓解 |
|---|---|
| 可选成员被放在对象最后一位导致 JSON 尾逗号 | 占位符定义为自带**尾随**逗号并在文档/SQL 注释中写明约束；配置错误在 `prepare` 解析阶段报错，不会静默错发 |
| 无上限的分钟数在设备侧溢出 | 属需求方确认口径；`parameter_schema` 一行即可加 `maximum`，无需改代码 |
| 新增 Schema 后 `PUMP_START` 拒绝未声明参数 | 属期望的更严校验；已核对现有调用方只传 `delayed_pump_stop_time` |
| 留空启动回归 | 单测断言留空报文 `doesNotContain("delayed_pump_stop_time")` 且 `doesNotContain("null")`，与扩展前逐字段一致 |
| 真假绿（测试没牙） | 逆向核对：把可选成员缺失分支改成输出 `null`，或让 `buildActionParams` 丢弃 `0`，对应断言必须转红 |

## Migration Plan

1. 代码先上（可选成员渲染为**增量**能力，对既有模板与动作零影响）。
2. 数据后上：执行 `2026-10-08-gis-pump-start-delayed-stop.sql`（按 `action_code` 更新的幂等语句）。
3. 回滚：把 `PUMP_START` 的 `request_template` / `parameter_schema` 改回原值即可停用；
   代码侧的可选成员渲染可独立保留，不影响任何既有动作。

## Open Questions

- 设备侧 `delayed_pump_stop_time` 是否存在实际承载上限（本次按需求方口径不设限）。
- `0` 在设备侧的语义（不限制 / 立即关闭 / 取消自动关闭）。
