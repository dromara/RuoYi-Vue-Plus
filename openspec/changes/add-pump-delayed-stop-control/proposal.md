## Why

水泵设备（FLEXEM/FBOX_PUMP）新增了一个可写属性**延迟关闭时间**（设备侧字段 `delayed_pump_stop_time`，
单位分钟）。该属性目前只落在**指标配置**（`gis_device_metric_config`，`metricCode=PUMP_DELAYED_STOP_TIME`）
里，语义是「设备上报 → 平台展示」的**读通道**；运维仍然没有任何入口**把设定值下发给设备**。

设备控制（下发）链路虽然已经是配置驱动的（动作编码、请求模板、回执规则全部存表），但存在两个硬缺口，
导致「填一个分钟数并下发」这件事**只靠配置数据无法实现**：

1. **动作参数进不了报文**。`actionParams` 全链路只在
   `GisDeviceControlActionParameterValidator` 里被校验（且只校验 `required` 与 `additionalProperties`），
   `GisMqttDeviceControlAdapter#replaceVariables` 只替换 `{deviceCode}` / `{uuid}` / `{timestamp}` 三个占位符。
   `parameter_schema` 里即使写了 `type`/`minimum`/`maximum` 也不产生任何运行时约束。
   也就是说，平台没有任何语法能把用户填的分钟数渲染进 `request_template`。
2. **FBOX 适配器拒绝写值报文**。`FboxJsonMqttProtocolAdapter#buildCommand` 强制要求报文
   「有且仅有一个 `remote_*` 字段且其值为 `1`」，这是开关类动作（`PUMP_START`/`PUMP_STOP`/闸门三动作）的
   契约；写一个数值型参数的报文会被直接拒绝。

第三个障碍在数据侧：`POST /gis/control-command/execute` 在解析动作配置之前，强制要求
`gis_control_command` 里存在 `(device_id, action_code)` 唯一一条**已认证通过**的执行指令，
因此新增动作必须在同一次变更里补齐动作配置、执行指令和前端入口，否则接口不可用。

三项缺口叠加的结果是：运维无法在不改 Java 代码的前提下新增一个「写值型」控制动作。

## What Changes

**一、报文模板支持动作参数插值**

- `GisMqttDeviceControlAdapter` 在渲染 `endpoint_template` / `request_meta` / `request_template` 时，
  除既有 `{deviceCode}` / `{uuid}` / `{timestamp}` 外，额外支持 `{param.<动作参数名>}` 占位符。
- 占位符按**JSON 字面量**语义替换：数值/布尔原样输出，字符串做 JSON 转义后**带引号**输出，
  对象/数组序列化为 JSON。这样模板里的裸占位符
  （`"delayed_pump_stop_time":{param.delayed_pump_stop_time}`）产出合法 JSON，
  且用户输入无法通过引号或反斜杠逃逸出 JSON 结构。
- 参数缺失（schema 未声明必填）时按 JSON `null` 处理，不静默产出非法 JSON。
- 既有三个占位符语义**保持不变**，`{timestamp}` 仍输出裸数字、`{uuid}` 仍按模板原样插入。

**二、FBOX 适配器放开写值报文**

- `FboxJsonMqttProtocolAdapter#buildCommand` 的校验规则调整为**条件触发**：
  报文**完全不含** `remote_*` 字段时跳过该校验（写值型动作）；
  一旦报文出现 `remote_*` 字段，仍保持原有严格规则（有且仅有一个、且值必须为 `1`），
  开关类动作的行为与拒绝口径不变。
- `flexem_message_id` / `flexem_timestamp` 继续由配置模板显式声明，平台不做隐式注入——沿用
  `GIS-CHANGE-0184` 已确立的口径。

**三、动作参数 Schema 补齐基础类型与数值范围校验**

- `GisDeviceControlActionParameterValidator` 在既有 `required` / `additionalProperties` 之外，
  增加 `type`（`string`/`integer`/`number`/`boolean`/`object`/`array`）与
  `minimum`/`maximum`（数值区间）校验，使「延迟关闭时间」的取值范围（0–120 分钟）真正生效。
- 仍是**轻量 JSON Schema 子集**，不引入第三方 schema 校验库，不实现 `pattern`/`enum`/`oneOf` 等能力；
  未声明的关键字一律忽略（与既有 `additionalProperties` 的实现风格一致）。

**四、新增「设置水泵延迟关闭时间」控制动作**

- 新增控制动作 `PUMP_SET_DELAYED_STOP`（动作名「设置水泵延迟关闭时间」），
  作用域与 `PUMP_START` / `PUMP_STOP` 对齐（`PUMP_STATION` + FBOX 接入配置 + `FLEXEM`/`FBOX_PUMP`），
  适配器沿用 `FBOX_JSON`。
- 请求模板：`{"delayed_pump_stop_time":{param.delayed_pump_stop_time},"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}`。
- 参数 Schema：`delayed_pump_stop_time` 为 `integer`、`minimum=0`、`maximum=120`、必填，
  `additionalProperties=false`。
- 回执规则与超时/重试沿用既有 FBOX 动作口径；状态确认为**不需要**（写值回执即终态，
  不依赖遥测二次确认）。
- 为两台存量水泵设备（`SN1787118957`、`SN1787124341`）各插入一条对应的执行指令，
  认证状态置 `PASSED`，使同步执行接口可用。
- 全量 `gis.sql` 与增量脚本同步：动作配置、执行指令、两处字典无需新增（复用 `FBOX_JSON` 等既有取值）。

**五、执行指令弹窗按参数 Schema 自动渲染表单**

- `control-command-execute-modal.vue` 目前只提供一个「动作参数(JSON)」文本框，要求操作者手写
  `{"delayed_pump_stop_time":5}`，对终用户不可用。改为：**用户选择动作编码后，按该动作的
  `parameterSchema` 动态渲染对应输入控件**（`integer`/`number` → 数字输入框并带 `min`/`max`；
  `string` → 文本输入；`boolean` → 开关），提交时把表单值组装为 `actionParams` JSON。
- 动作参数表单**仅在所选动作声明了 `parameterSchema` 时出现**；无 schema 的动作保持既有行为
  （不显示参数区，`actionParams` 为空）。
- 动作编码由自由文本改为**动作配置选择器**，避免手输编码导致的「动作未配置」错误。
- 既有 JSON 文本框作为**兜底**：schema 无法表达或渲染失败时仍允许直接填 JSON，保证不阻断运维。

## Impact

- 受影响规范：`gis-pump-delayed-stop-control`（新增）。
- 受影响代码：
  - 后端 `ruoyi-gis`：`GisMqttDeviceControlAdapter`、`FboxJsonMqttProtocolAdapter`、
    `GisDeviceControlActionParameterValidator`。
  - 前端 `nanda-gis-web`：`control-command-execute-modal.vue`（可视化参数表单）、
    `control-command/index.vue`（动作选择器）。
- 受影响数据：`script/sql/gis.sql`、新增增量脚本。
- 数据库结构**不变**——只新增配置数据行。这是本次设计的关键取舍：能力缺口全部在**代码**（模板插值、
  FBOX 校验、schema 校验、前端渲染），配置数据只是使用方。
- 兼容性：既有 5 个 FBOX 动作的报文、校验、回执行为均不变；`remote_*` 规则仅在报文不含该前缀时放宽。
