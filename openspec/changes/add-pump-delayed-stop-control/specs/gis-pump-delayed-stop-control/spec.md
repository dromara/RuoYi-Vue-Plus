## ADDED Requirements

### Requirement: 控制动作参数的模板插值

设备控制适配器 SHALL 支持在 `endpoint_template`、`request_meta` 与 `request_template` 中通过
`{param.<动作参数名>}` 引用 `actionParams` 的字段值。插值 SHALL 遵循 JSON 字面量语义：

- 字符串 SHALL 输出为带引号且已转义的 JSON 字符串；
- 数值与布尔 SHALL 输出为不带引号的 JSON 字面量；
- 对象与数组 SHALL 输出为 JSON 序列化结果；
- 参数不存在 SHALL 输出 JSON `null`。

插值结果 SHALL NOT 允许通过参数值改变报文的 JSON 结构。

#### Scenario: 数值参数渲染为裸数字

- **WHEN** `actionParams` 为 `{"delayed_pump_stop_time":5}`，模板为
  `{"delayed_pump_stop_time":{param.delayed_pump_stop_time}}`
- **THEN** 渲染结果 SHALL 为 `{"delayed_pump_stop_time":5}`

#### Scenario: 字符串参数自带引号与转义

- **WHEN** 参数值为含引号与反斜杠的字符串，模板中占位符**不带**引号
- **THEN** 渲染结果 SHALL 是合法 JSON，且解析后的字符串值 SHALL 与原始输入逐字相等

#### Scenario: 参数值无法逃逸 JSON 结构

- **WHEN** 参数值为 `a","admin":true,"x":"b`
- **THEN** 渲染结果 SHALL NOT 出现额外的 `admin` 字段，报文结构 SHALL 保持不变

#### Scenario: 缺失参数渲染为 null

- **WHEN** 模板引用了 `actionParams` 中不存在的键
- **THEN** 该占位符 SHALL 渲染为 `null`，SHALL NOT 抛异常

#### Scenario: 既有占位符语义不变

- **WHEN** 模板使用 `{deviceCode}`、`{uuid}` 或 `{timestamp}`
- **THEN** 渲染结果 SHALL 与变更前完全一致

### Requirement: FBOX 写值报文的支持

FBOX JSON 适配器 SHALL 在构建控制报文时按 `remote_*` 字段是否存在分流校验：

- 报文完全不含 `remote_*` 字段时，SHALL 跳过「有且仅有一个 `remote_*` 且值为 1」的校验；
- 报文含 `remote_*` 字段时，SHALL 沿用原校验：`remote_*` 字段恰好一个，且其值为数字 1，
  否则 SHALL 拒绝并给出明确错误。

`flexem_message_id` 与 `flexem_timestamp` SHALL 继续由配置模板显式声明，平台 SHALL NOT 隐式注入。

#### Scenario: 写值报文被接受

- **WHEN** 报文为 `{"delayed_pump_stop_time":5,"flexem_message_id":"...","flexem_timestamp":...}`
- **THEN** 适配器 SHALL 成功构建命令，SHALL NOT 因缺少 `remote_*` 而拒绝

#### Scenario: 开关类报文的严格校验保持不变

- **WHEN** 报文含两个值为 1 的 `remote_*` 字段
- **THEN** 适配器 SHALL 拒绝，并提示必须包含且仅包含一个值为 1 的 remote 动作字段

#### Scenario: 非法 remote 值仍被拒绝

- **WHEN** 报文为 `{"remote_open":0}`
- **THEN** 适配器 SHALL 拒绝该报文

### Requirement: 动作参数的类型与数值范围校验

动作参数校验器 SHALL 在既有 `required` 与 `additionalProperties` 校验之外，支持
`type`（`string`/`integer`/`number`/`boolean`/`object`/`array`）与
`minimum`/`maximum` 数值区间校验。未声明的关键字 SHALL 被忽略，SHALL NOT 导致校验失败。

`integer` 类型 SHALL 拒绝带小数部分的数值。

#### Scenario: 超出上界被拒绝

- **WHEN** Schema 声明 `maximum` 为 120，参数值为 121
- **THEN** 校验 SHALL 失败并给出包含参数名的错误提示

#### Scenario: 低于下界被拒绝

- **WHEN** Schema 声明 `minimum` 为 0，参数值为 -1
- **THEN** 校验 SHALL 失败

#### Scenario: 类型不匹配被拒绝

- **WHEN** Schema 声明 `integer`，参数值为 `"5"` 或 `5.5`
- **THEN** 校验 SHALL 失败

#### Scenario: 合法取值通过

- **WHEN** Schema 声明 `integer`、`minimum` 为 0、`maximum` 为 120，参数值为 5
- **THEN** 校验 SHALL 通过

#### Scenario: 未声明的关键字被忽略

- **WHEN** Schema 含 `pattern` 或 `enum` 等未实现关键字
- **THEN** 校验器 SHALL 忽略该关键字，SHALL NOT 因此报错

### Requirement: 水泵延迟关闭时间控制动作

系统 SHALL 提供动作编码 `PUMP_SET_DELAYED_STOP`（动作名「设置水泵延迟关闭时间」）的设备控制动作配置，
作用域为水泵设备（`FLEXEM` / `FBOX_PUMP`），适配器为 `FBOX_JSON`。

该动作的请求参数 SHALL 为必填整数 `delayed_pump_stop_time`，单位分钟，取值区间 `0`–`120`，
且 SHALL NOT 接受未声明的参数。请求载荷 SHALL 把该值写入设备的 `delayed_pump_stop_time` 字段。

该动作 SHALL 不要求设备状态确认，执行结果由设备回执判定。

#### Scenario: 合法分钟数成功下发

- **WHEN** 对已配置该动作的水泵设备执行 `delayed_pump_stop_time = 5`
- **THEN** 下发的请求载荷 SHALL 含 `"delayed_pump_stop_time":5`，并 SHALL 含配置模板声明的
  `flexem_message_id` 与 `flexem_timestamp`

#### Scenario: 缺少必填参数被拒绝

- **WHEN** 未提供 `delayed_pump_stop_time`
- **THEN** 校验 SHALL 失败并提示缺少该必填字段

#### Scenario: 非法值不下发

- **WHEN** 传入 `delayed_pump_stop_time` 为 `-1`、`121` 或 `5.5`
- **THEN** 校验 SHALL 失败，SHALL NOT 产生任何 MQTT 下发

#### Scenario: 未声明的参数被拒绝

- **WHEN** 在 `delayed_pump_stop_time` 之外额外传入其它字段
- **THEN** 校验 SHALL 失败

### Requirement: 执行指令弹窗的参数可视化输入

执行指令弹窗 SHALL 在所选动作声明了 `parameter_schema` 时，按 Schema 动态渲染参数输入控件：
数值型渲染为数字输入框并应用 `minimum`/`maximum` 约束，字符串渲染为文本输入，布尔渲染为开关。

弹窗 SHALL 把控件输入组装为 `actionParams` JSON 后提交。
弹窗 SHALL 明确区分三种参数输入形态，SHALL NOT 混为一谈：

- 动作**未声明** `parameter_schema`：视为该动作不需要参数，SHALL NOT 显示参数输入区，
  提交时 SHALL 不携带 `actionParams`；
- 动作**声明了** `parameter_schema` 但无法可视化（非法 JSON、非 object、含嵌套对象/数组等不支持类型）：
  SHALL 回退为直接填写 JSON，SHALL NOT 静默丢弃参数、SHALL NOT 阻断执行；
- `parameter_schema` 可可视化：SHALL 渲染为表单控件。

#### Scenario: 按 Schema 渲染数字输入

- **WHEN** 选择动作 `PUMP_SET_DELAYED_STOP`（参数为整数、区间 0–120）
- **THEN** 弹窗 SHALL 显示「延迟关闭时间」数字输入，且其取值范围 SHALL 为 0–120

#### Scenario: 提交时组装为动作参数 JSON

- **WHEN** 在数字输入中填入 5 并提交
- **THEN** 请求体的 `actionParams` SHALL 为含 `delayed_pump_stop_time` 为 5 的 JSON

#### Scenario: 无 Schema 动作不显示参数区

- **WHEN** 选择的动作未声明 `parameter_schema`
- **THEN** 弹窗 SHALL NOT 显示参数输入控件，且提交时 SHALL 不携带 `actionParams`

#### Scenario: Schema 存在但含不支持类型时回退 JSON

- **WHEN** 动作声明了 `parameter_schema`，但其属性类型为嵌套对象等当前不支持可视化的类型
- **THEN** 弹窗 SHALL 显示 JSON 文本输入供运维填写，SHALL NOT 显示空白参数区

#### Scenario: Schema 异常时回退 JSON 输入

- **WHEN** `parameter_schema` 不是合法 JSON 或含不支持的类型
- **THEN** 弹窗 SHALL 回退为 JSON 文本输入，SHALL NOT 阻断执行
