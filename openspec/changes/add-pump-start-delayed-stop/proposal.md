## Why

大屏泵站详情「启动」弹窗与控制指令页「执行指令」弹窗都已提供「自动关闭时间（分）」输入，
但填了以后没有任何效果：泵启动了，分钟数被静默丢弃。根因是三处叠加（均读代码确认，非推测）：

1. `PUMP_START` 的动作配置 `request_template` 只有
   `{"remote_open":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}`，
   **没有引用任何动作参数**，`{param.*}` 插值能力对它等于没接；
2. `PUMP_START` 的 `parameter_schema` 为空，而
   `GisDeviceControlActionParameterValidator#validate` 遇到空 Schema 直接 return，
   连「多传了未声明参数」都不会报错——参数在这一步被无声放过；
3. 因此参数一路走到适配器后无人消费，最终报文里根本没有 `delayed_pump_stop_time`。

同时，直接照搬既有 `{param.<名>}` 会把「留空」变成下发 `"delayed_pump_stop_time":null`：
既有占位符的既定语义是「缺失渲染为 JSON `null`」，而设备侧对 `null` 的行为未经确认，
不能赌。留空必须真的「不下发这个字段」。

## What Changes

**一、请求模板新增「可选参数成员」占位符 `{#param.<参数名>}`**

- `GisMqttDeviceControlAdapter` 在既有 `{param.<名>}` 之外，支持 `{#param.<名>}`：
  参数存在时展开为 `"<名>":<JSON字面量>,`，缺失（或为 `null`）时展开为空串，连同分隔逗号一起省略。
- 取值仍走 `renderJsonLiteral`，与既有占位符同一套 JSON 字面量语义与转义规则，
  参数值无法改变报文结构。
- 既有 `{param.<名>}`、`{deviceCode}`、`{uuid}`、`{timestamp}` 语义完全不变——
  用**增量语法**而不是修改既定语义，避免影响 `PUMP_SET_DELAYED_STOP` 等既有动作。
- 约束：可选成员必须放在对象内其他成员之前（占位符自带尾随逗号）。

**二、直接在 `PUMP_START` 上扩展，不新增动作码**

- `PUMP_START` 的 `request_template` 改为
  `{"remote_open":1,{#param.delayed_pump_stop_time}"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}`；
- `PUMP_START` 的 `parameter_schema` 声明 `delayed_pump_stop_time` 为
  **可选** `integer`、`minimum=0`、**不设 `maximum`**、`additionalProperties=false`；
- 留空 = 不下发该字段（沿用设备当前设定）；`0` = 显式下发 0，含义由设备侧定义。
- 不新增动作配置、不新增执行指令：`PUMP_START` 在两台水泵上的执行指令
  （`2026-08-19-gis-fbox-mqtt-device-access.sql`）继续复用，`uk_gis_device_control_action_code`
  唯一键也不被搬动。

**三、组合报文沿用既有 FBOX 校验路径**

`FboxJsonMqttProtocolAdapter#buildCommand` 的 `remote_*` 校验是条件触发的：
报文含**恰好一个值**为 1 的 `remote_*` 字段就放行。`PUMP_START` 的报文恰好满足
（`remote_open:1`），所以「启泵 + 写延时」是同一条报文、同一条校验路径，
既不需要放宽校验，也不会因为多了 `delayed_pump_stop_time` 而被拒。

**四、前端范围收口**

- 只涉及控制指令页（`src/views/gisControl/control-command`）的「执行指令」弹窗链路；
- 该弹窗本就是 Schema 驱动（`execute-param-schema.ts` 解析所选动作的 `parameter_schema` 并动态渲染控件，
  提交时组装 `actionParams`），加了 Schema 之后无需改动生产代码即可出现「延迟关闭时间（分钟）」数字输入；
- 本次只补测试锁定该契约：可选整数（`minimum=0`、无 `maximum`）渲染为下界 0 且无上界的数字输入、
  留空不携带 `actionParams`、显式 `0` 必须保留。
- **不改**大屏泵站启动弹窗等其它前端页面。

## Impact

- 受影响规范：`gis-pump-start-delayed-stop`（新增）。
- 受影响代码：
  - 后端 `ruoyi-gis`：`GisMqttDeviceControlAdapter`（新增可选参数成员占位符渲染）。
  - 前端 `nanda-gis-web`：`control-command/__tests__/execute-param-schema.test.ts`（契约测试，无生产代码改动）。
- 受影响数据：新增增量脚本 `script/sql/update/2026-10-08-gis-pump-start-delayed-stop.sql`；
  **数据库结构不变**，只 `update` 已有 `PUMP_START` 动作配置的一行。
- 兼容性：
  - 留空启动时渲染结果与扩展前逐字段一致（不会多出 `null` 字段），大屏启动链路零行为变化；
  - `PUMP_SET_DELAYED_STOP`（只改延时、不起泵）与其它开关类动作完全不受影响；
  - 已填「自动关闭时间」的大屏启动链路会**顺带被修好**（这是配置变更的自然结果，大屏代码未改动）。
