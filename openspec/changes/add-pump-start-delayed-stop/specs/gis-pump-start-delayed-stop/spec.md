## ADDED Requirements

### Requirement: 可选参数成员占位符的模板渲染

设备控制适配器 SHALL 在 `endpoint_template`、`request_meta` 与 `request_template` 中支持
`{#param.<参数名>}` 形式的**可选参数成员**占位符：

- 参数存在且不为 `null` 时，SHALL 展开为 `"<参数名>":<JSON字面量>,`；
- 参数缺失或为 `null` 时，SHALL 展开为空串（连同其自带的分隔逗号一起省略）；
- `<JSON字面量>` 的转义规则 SHALL 与既有 `{param.<参数名>}` 一致：字符串 SHALL 带引号并转义，
  数值与布尔 SHALL 输出不带引号的字面量，对象与数组 SHALL 输出 JSON 序列化结果；
- 参数值 SHALL NOT 能改变报文的 JSON 结构。

既有 `{param.<参数名>}`（缺失渲染为 `null`）与 `{deviceCode}`、`{uuid}`、`{timestamp}` 的语义
SHALL 保持不变。

#### Scenario: 可选成员有值时按 JSON 字面量展开

- **WHEN** 模板为 `{"remote_open":1,{#param.delayed_pump_stop_time}"flexem_message_id":"{uuid}"}`
  且 `actionParams` 为 `{"delayed_pump_stop_time":5}`
- **THEN** 渲染结果 SHALL 为
  `{"remote_open":1,"delayed_pump_stop_time":5,"flexem_message_id":"<uuid>"}`

#### Scenario: 可选成员缺失时整段省略

- **WHEN** 同一模板在 `actionParams` 为空或参数不存在时渲染
- **THEN** 渲染结果 SHALL 为 `{"remote_open":1,"flexem_message_id":"<uuid>"}`
- **AND** 渲染结果 SHALL NOT 含 `null`

#### Scenario: 可选成员的零值不被当作缺失

- **WHEN** 可选成员的参数值为 `0`
- **THEN** 该成员 SHALL 被渲染（`"delayed_pump_stop_time":0`），SHALL NOT 被省略

#### Scenario: 可选成员的值无法逃逸 JSON 结构

- **WHEN** 可选成员的参数值为含引号与反斜杠的字符串
- **THEN** 渲染结果 SHALL 是合法 JSON，且解析后的字符串值 SHALL 与原始输入逐字相等

#### Scenario: 既有占位符语义不变

- **WHEN** 模板只使用 `{param.<参数名>}`、`{deviceCode}`、`{uuid}` 或 `{timestamp}`
- **THEN** 渲染结果 SHALL 与变更前完全一致，`{param.<参数名>}` 缺失时 SHALL 仍渲染为 `null`

### Requirement: 启动水泵时可选携带延迟关闭时间

系统 SHALL 在既有 `PUMP_START`（水泵启动）动作上支持同一条 MQTT 报文携带
`delayed_pump_stop_time`（延迟关闭时间，单位分钟），SHALL NOT 为此新增动作编码，
SHALL NOT 为此新增执行指令。

`PUMP_START` 的请求模板 SHALL 使用可选参数成员占位符引用该参数，使其在参数缺失时整段省略。
`PUMP_START` 的参数 Schema SHALL 声明 `delayed_pump_stop_time` 为**可选**整数，`minimum` 为 `0`，
SHALL NOT 声明 `maximum`，并 SHALL 拒绝未声明的参数。

该组合报文 SHALL 继续通过 FBOX `remote_*` 校验：报文含且仅含一个值为 1 的 `remote_*` 字段。

#### Scenario: 启动并设置延迟关闭时间

- **WHEN** 对水泵执行 `PUMP_START` 且传入 `{"delayed_pump_stop_time":30}`
- **THEN** 下发的请求载荷 SHALL 同时含 `"remote_open":1` 与 `"delayed_pump_stop_time":30`
- **AND** 报文 SHALL 含模板声明的 `flexem_message_id` 与 `flexem_timestamp`

#### Scenario: 留空启动不产生 null 字段

- **WHEN** 对水泵执行 `PUMP_START` 且不传 `actionParams`
- **THEN** 下发的请求载荷 SHALL NOT 含 `delayed_pump_stop_time`
- **AND** 请求载荷 SHALL NOT 含 `null`

#### Scenario: 显式 0 被保留

- **WHEN** 传入 `{"delayed_pump_stop_time":0}`
- **THEN** 参数校验 SHALL 通过，且请求载荷 SHALL 含 `"delayed_pump_stop_time":0`

#### Scenario: 负数被拒绝

- **WHEN** 传入 `{"delayed_pump_stop_time":-1}`
- **THEN** 参数校验 SHALL 失败，SHALL NOT 产生任何 MQTT 下发

#### Scenario: 非整数被拒绝

- **WHEN** 传入 `{"delayed_pump_stop_time":5.5}` 或 `{"delayed_pump_stop_time":"5"}`
- **THEN** 参数校验 SHALL 失败

#### Scenario: 未声明的参数被拒绝

- **WHEN** 在 `delayed_pump_stop_time` 之外额外传入其它字段
- **THEN** 参数校验 SHALL 失败

### Requirement: 执行指令弹窗提供可选延迟关闭输入

控制指令页「执行指令」弹窗 SHALL 在所选动作声明了可选数值参数时渲染数字输入控件，
并 SHALL 应用 Schema 的 `minimum` 作为下界；Schema 未声明 `maximum` 时 SHALL NOT 限制上界。

操作者留空该输入时，弹窗 SHALL NOT 携带 `actionParams`；填入 `0` 时 SHALL 提交
`{"delayed_pump_stop_time":0}`。

#### Scenario: 选择水泵启动后显示可选延迟关闭输入

- **WHEN** 在「执行指令」弹窗选择水泵启动动作（Schema 为可选整数、`minimum` 为 0、无 `maximum`）
- **THEN** 弹窗 SHALL 显示「延迟关闭时间（分钟）」数字输入，下界 SHALL 为 0，SHALL NOT 有上界
- **AND** 该输入 SHALL NOT 被标记为必填

#### Scenario: 留空不携带参数

- **WHEN** 操作者不填延迟关闭时间并提交
- **THEN** 请求体 SHALL NOT 含 `actionParams`

#### Scenario: 显式填 0 会携带参数

- **WHEN** 操作者填入 0 并提交
- **THEN** 请求体的 `actionParams` SHALL 为 `{"delayed_pump_stop_time":0}`

#### Scenario: 弹窗不硬编码动作

- **WHEN** 弹窗渲染参数输入
- **THEN** 参数来源 SHALL 是所选动作行的 `parameterSchema`
- **AND** 弹窗源码 SHALL NOT 出现 `PUMP_START` 或 `delayed_pump_stop_time`
