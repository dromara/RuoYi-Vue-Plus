## Context

设备控制链路（现行实现，均为配置驱动）：

```
前端 control-command：deviceSN + actionCode + actionParams
  → POST /gis/control-command/execute
  → GisControlCommandServiceImpl#execute
      ① monitorDeviceMapper.selectByDeviceCode(deviceSN)         设备必须存在
      ② controlCommandMapper 按 (deviceId, actionCode) 查唯一指令  必须存在且不重复
      ③ 指令 authStatus 必须为 PASSED                             未认证直接拒绝
      ④ GisDeviceControlActionResolver#resolve(actionCode)        按作用域匹配动作，未配置即失败
      ⑤ GisDeviceControlActionParameterValidator#validate          校验 actionParams
      ⑥ GisDeviceControlAdapterRegistry#prepare
           → GisMqttDeviceControlAdapter#prepare                   渲染模板占位符
               → FboxJsonMqttProtocolAdapter#buildCommand          校验 remote_* 并序列化
      ⑦ 插入 Outbox → MQTT 发布 → 同步等待回执（10 秒）
```

关键既有约束（读代码确认，非推测）：

| 约束 | 出处 | 对本设计的影响 |
|---|---|---|
| `execute` 要求 `gis_control_command` 存在 `(device_id, action_code)` 唯一且 `PASSED` 的指令 | `GisControlCommandServiceImpl#execute`、`uk_gis_control_command_device_action` | 新动作必须同时补动作配置**和**执行指令，否则接口到不了适配器 |
| `actionParams` 只被校验，不参与模板渲染 | `GisDeviceControlActionParameterValidator`、`GisMqttDeviceControlAdapter#replaceVariables` | 必须新增参数插值，否则配置数据无法表达「把分钟数写进报文」 |
| `parameter_schema` 只支持 `required`/`additionalProperties` | `GisDeviceControlActionParameterValidator` | 范围约束必须补类型与 min/max 校验才有意义 |
| FBOX 报文必须「有且仅有一个 `remote_*` 且值为 1」 | `FboxJsonMqttProtocolAdapter#buildCommand` | 写值报文需放宽；放宽必须**条件化**以免破坏开关类动作 |
| `flexem_*` 字段由配置模板显式声明，平台不隐式注入 | `GIS-CHANGE-0184`、`FboxJsonMqttProtocolAdapterTest#preservesConfiguredControlFieldsWithoutInjectingFlexemFields` | 新模板必须自带 `flexem_message_id`/`flexem_timestamp` |
| 走状态确认时需 `state_confirmation_adapter_code` | `GisControlCommandReplyConsumer`（两阶段）、`GisControlCommandServiceImpl#execute` | 写值动作不配状态确认（`required=1`），避免引用不适用的适配器 |
| 前端 `GisNativeForm` 支持 `updateSchema` 运行时改 schema | `_shared/native-form.ts`、`native-form.vue` | 动态参数表单可复用既有组件，无需新造表单引擎 |
| 关系选择器 `change` 事件回传**完整行** | `_shared/relation-selector.vue#emitSelection` | 可从选中行直接取 `parameterSchema`，无需额外请求 |

## Goals / Non-Goals

**Goals:**

- 运维可在不写代码的前提下，把一个「写值型」控制动作配出来并下发（本用例：延迟关闭时间，0–120 分钟整数）。
- 参数值经模板插值进入实际 MQTT 报文，且插值结果**恒为合法 JSON**、用户输入无法逃逸 JSON 结构。
- 参数范围由 `parameter_schema` 在服务端强制，前端同步给出一致的输入约束。
- 既有 5 个 FBOX 开关类动作的行为、拒绝口径、回执判定**完全不变**。

**Non-Goals:**

- 不引入完整 JSON Schema 校验（不做 `pattern`/`enum`/`oneOf`/`$ref`/嵌套对象属性校验）。
- 不改 `gis_device_metric_config` 与设备上报（读）链路——`PUMP_DELAYED_STOP_TIME` 指标保持现状，
  用于回显设备当前值。
- 不新增控制指令表字段或字典项。
- 不做「一键设置」的专用业务页；参数表单在既有执行弹窗内动态渲染。
- 不实现单位换算——设备侧收的就是分钟整数。

## Decisions

### D1：参数插值采用 `{param.<name>}`，按 JSON 字面量语义替换

**决定**：在 `GisMqttDeviceControlAdapter` 的占位符替换中新增 `{param.<name>}`，
匹配到 `actionParams` 中的同名键后，把值渲染为 **JSON 字面量**：
字符串 → `jsonMapper.writeValueAsString(value)`（自带引号与转义）；
数值/布尔 → 原样文本；对象/数组 → JSON 序列化；缺失 → `null`。

**为什么不是纯字符串拼接**：模板里若写成 `"name":"{param.name}"`，用户输入 `a","admin":true,"x":"b`
就能篡改报文结构（JSON 注入）。按字面量语义替换后，字符串自带引号与转义，模板里写
`{param.name}`（不带引号）即可，注入面被彻底关闭。

**为什么不用 `{actionParams.xxx}` 或 `.` 之类的其它语法**：`{param.x}` 短、与既有 `{uuid}` 风格一致，
且不会与「设备参数」等未来占位符命名冲突。

**兼容**：`replaceVariables` 先处理既有三占位符再处理 `{param.*}`，既有模板不受影响。

### D2：FBOX 的 `remote_*` 校验改为条件触发，而非删除或放宽值

**决定**：`buildCommand` 统计报文中 `remote_*` 字段：
`remoteCount == 0` → 跳过校验（写值型动作）；
`remoteCount > 0` → 沿用原规则（必须恰好 1 个、且值为数字 `1`，出现非法值即拒绝）。

**为什么不能直接删掉校验**：该规则是开关类动作的安全底线——防止一份报文里同时触发多个远程动作
（例如同时 `remote_open` 与 `remote_descent`）。删除会让这类误配置静默通过。

**为什么不能改成「至少一个」或「忽略非 1 值」**：会让 `{"remote_open":0}` 这种「看似关闭实为无效」
的报文通过，现场无法区分「没生效」与「没下发」。

**取舍**：写值报文若同时含 `remote_*`，仍按开关类规则校验——即「启泵同时设置延时」这类组合报文
当前不支持。这是刻意的范围收口：需求确认走独立写值动作（见 D3），组合语义等硬件确认后再开。

### D3：新增独立动作 `PUMP_SET_DELAYED_STOP`，不与启泵合并

**决定**：新增独立控制动作与服务端模板，而非把参数挂到 `PUMP_START`。

**理由**：①需求方确认设备接受独立写值报文；②`uk_gis_control_command_device_action` 以
`(device_id, action_code)` 唯一，独立动作天然获得独立指令与独立执行日志，运维可单独追溯
「什么时候把延时改成了多少」；③合并进 `PUMP_START` 会让「只想改延时不想起泵」无法表达。

参数 Schema：

```json
{
  "type": "object",
  "required": ["delayed_pump_stop_time"],
  "properties": {
    "delayed_pump_stop_time": {
      "type": "integer", "minimum": 0, "maximum": 120,
      "description": "延迟关闭时间，单位分钟"
    }
  },
  "additionalProperties": false
}
```

请求模板（注意 `{param.*}` **不带引号**，由 D1 的字面量替换补引号）：

```json
{"delayed_pump_stop_time":{param.delayed_pump_stop_time},"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}
```

`state_confirmation_required = '1'`（不需要状态确认）：写值语义由回执 `flexem_error_code` 直接判定终态，
不存在「等待遥测达到目标」的第二阶段；若配成需要确认，会因 `state_confirmation_adapter_code` 指向
不适用的表达式适配器而引入无谓超时。

### D4：Schema 校验只补 `type` 与 `minimum`/`maximum`

**决定**：在既有校验器内追加基础类型判定与数值区间判定，仍不引入第三方库。

**理由**：本次需求的约束面就是「整数 + 区间」。补齐完整 JSON Schema 会显著扩大攻击面与测试矩阵，
与既有 `additionalProperties` 手写实现风格也不一致。未声明的关键字继续忽略，
这样存量的 `parameter_schema`（若有）行为不变。

**边界**：`integer` 明确拒绝 `5.0` 与 `5.5`（按 JSON 节点类型与小数位判定）；
`minimum`/`maximum` 仅对数值型生效，对字符串声明时忽略（不报错，避免把运维的冗余配置变成故障）。

### D5：执行弹窗按 schema 动态渲染，保留 JSON 兜底

**决定**：`control-command-execute-modal.vue` 的「动作编码」改为动作配置选择器；
选中后用 `updateSchema` 把参数控件注入表单；提交时把控件值组装成 `actionParams` JSON。
schema 无法解析或含不支持的类型时，回退到既有 JSON 文本框。

**理由**：手写 JSON 对终用户不可用（这是需求方明确点名的可用性问题）；但**完全移除** JSON 入口
会在配置异常时卡死运维，故保留兜底。

**实现约束**：参数控件字段名加固定前缀（`param_`）后注入，避免与 `deviceSN`/`actionCode`
等既有字段名冲突；提交时剥离前缀组装 JSON，不把前缀泄露到 `actionParams`。

**三态而非两态**（实现自查时的修正）：初版把「未声明 Schema」与「Schema 存在但渲染不了」都当成
「回退 JSON 文本框」，这会让**每个无参数动作**都多出一个无意义的 JSON 文本框，且掩盖了真正的配置错误。
正确语义是三态：`none`（无 Schema → 不显示参数区）、`json`（Schema 存在但无法可视化 → 回退 JSON）、
`fields`（可可视化 → 渲染控件）。判定函数返回判别联合类型，调用方无法再把两态混淆。

### D6：执行指令数据由 SQL 落地，认证状态直接置 `PASSED`

**决定**：为两台存量水泵设备插入 `PUMP_SET_DELAYED_STOP` 执行指令，`auth_status = 'PASSED'`。

**理由**：`execute` 强制要求指令已认证；若置 `PENDING`，运维必须先走认证接口才能用，而本次
不涉及认证流程的变更。若某现场要求二次认证，运维可在指令页面自行改回 `PENDING`。

## Risks / Trade-offs

| 风险 | 缓解 |
|---|---|
| `{param.*}` 替换引入注入 | 一律按 JSON 字面量替换（字符串带引号+转义），并加「恶意输入不能改变报文结构」的测试 |
| 放宽 FBOX 校验可能放过非法报文 | 仅在报文**完全不含** `remote_*` 时跳过；含 `remote_*` 的路径保持原严格规则，并为两种情况各写测试 |
| 动态表单在 schema 非法时崩溃 | 解析失败/类型不支持时回退 JSON 文本框，不阻断执行 |
| 插值后 JSON 非法（例如模板手写错误） | `buildCommand` 原本就会 `readValue` 反序列化，非法 JSON 已在适配器内抛出明确异常 |
| 状态确认误配导致超时 | 新动作明确置 `state_confirmation_required = '1'`，并在验收中实测一次下发拿到 `SUCCESS` |

## Migration Plan

1. 后端改动（模板插值、FBOX 校验、schema 校验）为**向后兼容**：既有模板与动作行为不变。
2. 前端改动为向后兼容：无 schema 的动作不显示参数区，行为与现在一致。
3. 数据侧：全量 `gis.sql` 补动作与指令种子；增量脚本幂等（`on duplicate key` / `where not exists`），
   可在存量库直接执行。
4. 回滚：删除新增的动作配置与执行指令行即可停止使用；代码侧三项改动均可独立保留
   （不影响既有动作）。

## Open Questions

- 设备侧 `delayed_pump_stop_time` 的合法上界确认（当前按需求方确认的 0–120 分钟落地，
  若硬件另有约束，改动作的 `parameter_schema` 即可，无需改代码）。
