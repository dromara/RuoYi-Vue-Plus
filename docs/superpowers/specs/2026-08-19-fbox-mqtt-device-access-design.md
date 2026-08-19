# 水泵、闸门和电柜 FBOX MQTT 接入设计规格

## 1. 背景与目标

现场有 5 台 FBOX 设备通过既有 EMQX 接入 GIS：两台闸门、两台水泵和一台电柜。设备使用 JSON 报文，遥测 Topic、控制 Topic 和控制回执 Topic 固定，控制请求需要携带 UUID 格式的 `flexem_message_id` 与毫秒级 `flexem_timestamp`。

本次目标是在现有 GIS MQTT 基础设施上完成这批设备的配置驱动接入，不改变统一监测数据、设备状态和控制业务的上层接口。

## 2. 已确认的现场协议

### 2.1 Broker 与订阅

- Broker：`mqtt://36.138.207.41:11883`
- 认证：当前无用户名和密码，由 EMQX 部署决定
- 上报订阅：`$share/gis-access/device/+/osd`
- 控制回执订阅：`$share/gis-access/device/+/server_reply`
- 控制发布：`device/{SN}/server`
- MQTT QoS：1

### 2.2 设备清单

| 设备编码 | 设备类型 | 上报 Topic |
| --- | --- | --- |
| `SN1787116630` | `GATE` | `device/SN1787116630/osd` |
| `SN1787123452` | `GATE` | `device/SN1787123452/osd` |
| `SN1787118957` | `PUMP_STATION` | `device/SN1787118957/osd` |
| `SN1787124341` | `PUMP_STATION` | `device/SN1787124341/osd` |
| `SN1787123482` | 电柜 | `device/SN1787123482/osd` |

系统设备的 `device_code` 使用 SN 原值，Topic 中的设备编码直接绑定到 `gis_monitor_device`。电柜如果现有设备类型枚举没有专用值，新增 `ELECTRIC_CABINET`，不得复用水泵或闸门类型。

### 2.3 遥测字段与标准化

水泵字段：`mode`、`status`、`remote_open`、`remote_stop`、`fault`。

闸门字段：`mode`、`remote_ascent`、`remote_stop`、`remote_descent`、`ascending_state`、`descending_state`。

电柜字段：`electricity`、`A_voltage`、`B_voltage`、`C_voltage`、`A_current`、`B_current`、`C_current`。

- `A/B/C_voltage`、`A/B/C_current`、`electricity` 原始值除以 `100` 后写入统一监测数据。
- 电压单位为 `V`，电流单位为 `A`，电量单位为 `kWh`（度）。
- `mode`、`status`、各状态字段及远程字段保持原始 `0/1`。
- `hour`、`minute`、`second` 与服务器接收日期组合为采集时间；跨日时选择与接收时间最近的日期。
- `fbox_password` 只保留在原始报文审计中，不写入指标、不进入普通日志。
- 报文没有 `messageId`，由接入层依据设备、Topic、载荷和短时间接收窗口生成内部幂等标识，不能要求设备补字段。

### 2.4 控制与回执

控制请求统一发布到 `device/{SN}/server`，字段值为 `1`，并增加：

```json
{
  "remote_ascent": 1,
  "flexem_message_id": "550e8400-e29b-41d4-a716-446655440000",
  "flexem_timestamp": 1787112345678
}
```

控制映射：

| 系统指令 | 设备字段 | 目标状态 |
| --- | --- | --- |
| 水泵启动 | `remote_open=1` | `status=1` |
| 水泵停止 | `remote_stop=1` | `status=0` |
| 闸门上升 | `remote_ascent=1` | `ascending_state=1` |
| 闸门停止 | `remote_stop=1` | `ascending_state=0 && descending_state=0` |
| 闸门下降 | `remote_descent=1` | `descending_state=1` |

设备在 `device/{SN}/server_reply` 原样返回控制字段，并返回 `flexem_message_id`、`flexem_message`、`flexem_error_code`、`flexem_timestamp`。

- `flexem_message_id` 按字符串 UUID 精确关联 Outbox。
- `flexem_timestamp` 按毫秒时间戳解析并保存原文/标准时间。
- `flexem_message` 保存为设备反馈说明。
- `flexem_error_code` 暂不假定成功值；代码需要兼容数字和字符串，并保留原值。首次现场联调确认成功码后再增加配置，不硬编码未知值。
- 回执表示设备已收到/处理请求，不直接代表实际动作完成。
- 成功码未配置前，任何结构合法且能关联 Outbox 的回执只进入 `REPLIED/WAITING_STATE`，不根据未知错误码判定成功或失败。
- 成功码配置后，命中成功码的回执进入“等待状态确认”，未命中成功码的回执直接失败。
- 后续 `osd` 达到目标状态才标记控制最终成功；发布失败按既有 Outbox 有界重试，回执或状态确认超时标记超时。

## 3. 设计方案

新增 `FBOX_JSON` 专用协议适配器，复用现有 Topic matcher、适配器注册表、原始消息日志、`IGisMonitorDataWriteService`、控制 Outbox 和回执表。专用适配器负责字段别名、时间组合、数值缩放、`flexem_*` 控制载荷和回执解析；通用 JSON 适配器行为保持不变。

接入流程：

```text
EMQX 共享订阅
  -> Topic 路由提取 SN 和消息类型
  -> FBOX_JSON 适配器解析
  -> gis_device_raw_data / gis_mqtt_message_log
  -> IGisMonitorDataWriteService
  -> 最新值、历史值、设备状态和预警
```

控制流程：

```text
控制请求
  -> 校验设备与控制映射
  -> UUID + 毫秒时间戳 + 字段值1
  -> Outbox QoS1 发布
  -> server_reply 按 flexem_message_id 关联
  -> 已配置成功码时校验 flexem_error_code
  -> osd 状态确认目标状态
  -> SUCCESS / FAILED / TIMEOUT
```

状态至少区分 `PENDING`、`SENT`、`REPLIED`、`WAITING_STATE`、`SUCCESS`、`FAILED`、`TIMEOUT`。现有没有 `REPLIED/WAITING_STATE` 时，增加枚举/状态兼容，不得把 MQTT 发布成功直接写成最终成功。

## 4. 数据与配置落地

- 新增/更新 MQTT 接入配置，订阅两个 `$share/gis-access` 过滤器。
- 新增 Topic 规则：`device/{deviceCode}/osd` 与 `device/{deviceCode}/server_reply`。
- 新增 FBOX 指标映射和除以 100 的转换规则。
- 新增水泵、闸门控制映射和目标状态确认规则。
- 初始化 5 台 `gis_monitor_device` 与对应设备指标配置时，使用可回滚的增量 SQL；若现场库已有设备编码，脚本必须采用更新或幂等插入策略，不能重复创建。
- 不在脚本中写入未知的 `flexem_error_code` 成功值，使用接入配置的待确认状态或空值。

## 5. 异常、幂等与安全

- 解析失败、未知 SN、未知字段映射、非法 Topic 和超限载荷均保存原始记录并记录原因。
- MQTT QoS 1 重投按 `(device_id, message_id)` 幂等；没有设备消息 ID 时使用内部短窗口 ID，不能永久丢弃相同状态上报。
- 回执按 `flexem_message_id` 幂等，校验 Topic 中 SN 与 Outbox 设备一致。
- 不记录 `fbox_password` 和完整控制密钥到普通日志；原始审计按现有权限访问。
- 不自动向真实设备发送控制命令；现场联调必须由人工选择设备和安全指令。

## 6. 测试与验收

- 适配器测试：水泵、闸门、电柜三类报文和 5 台设备 fixture，覆盖数值缩放、时间组合、缺失字段、重复上报。
- 控制测试：5 类控制映射、UUID/毫秒时间戳、回执数字/字符串错误码、错误码未知兼容、回执幂等。
- 状态确认测试：水泵启停、闸门升停降目标状态及超时。
- SQL 契约测试：设备、接入配置、Topic、指标、控制映射和增量脚本幂等。
- JDK 25 下运行 `ruoyi-gis` MQTT 聚焦测试、主代码编译和 `git diff --check`。
- 现场验收先执行安全停止命令，采集一条 `server_reply`，记录实际 `flexem_error_code` 后补充成功码配置，再验证状态确认闭环。

## 7. 当前待确认项

| 编号 | 事项 | 影响 | 状态 |
| --- | --- | --- | --- |
| FBOX-001 | `flexem_error_code` 成功值 | 回执成功/失败判断 | 待首次现场发送后确认 |

## 8. 设计阶段进度

- ✅ 已读取现场需求和现有 MQTT 实现。
- ✅ 已确认 Topic、设备 SN、指标缩放、控制字段和回执字段。
- ✅ 已确认采用 `FBOX_JSON` 专用适配器和 `$share/gis-access` 共享订阅。
- ✅ 已明确回执确认与设备状态确认的双阶段控制闭环。
- ❌ 尚未确认 `flexem_error_code` 成功值，留待首次安全现场联调。
- ❌ 尚未进入实施计划和代码修改，需先完成书面规格审核。
