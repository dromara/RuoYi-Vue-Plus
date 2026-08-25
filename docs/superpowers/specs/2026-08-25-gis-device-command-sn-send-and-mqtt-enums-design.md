# GIS设备指令SN发送与MQTT消息类型枚举设计

## 目标

远程控制指令支持按设备 SN（设备编号）直接指定目标设备并发送指定动作编码；修复 MQTT 回执落库时设备 ID 为空导致的插入失败；将 MQTT Topic 规则的消息类型由自由文本收口为枚举。

## 方案

### 1. 控制指令按设备 SN 发送

- `GisControlCommandBo` 增加 `deviceCode`（设备 SN）字段，仅作为发送/预检/新增时的设备解析入参，不持久化到 `gis_control_command`。
- `GisControlCommandServiceImpl` 增加统一的设备解析方法：设备 ID 为空且 SN 非空时按 `GisMonitorDeviceMapper.selectByDeviceCode` 查询并回填设备 ID，找不到时报“设备不存在”；新增、预检、发送三条链路共用同一解析与设备状态校验。
- 前端远程控制指令表单在“监测设备”选择器旁增加“设备SN”输入框，二者填其一即可提交；发送时后端按设备 ID 优先、SN 兜底解析。

### 2. 回执插入 device_id 修复

- MQTT 回执 Topic 通常不携带平台设备 ID，`GisFboxMqttInboundListener` 以 `deviceId=null` 调用回执消费者；原实现把 null 写入回执实体，MyBatis-Plus 默认策略不插入该列，而 `gis_control_command_reply.device_id` 非空无默认值，导致 SQLException。
- 修复：回执消费者已按 `messageId` 关联到 Outbox，插入回执时设备 ID 取入参，入参为空则回退到 Outbox 的设备 ID。

### 3. MQTT 消息类型枚举

- 新增 `GisMqttMessageTypeEnum`，枚举值：`TELEMETRY`（遥测数据）、`SERVER_REPLY`（服务器应答）、`REPLY`（通用回执）、`CONTROL_REPLY`（控制回执），校验兼容存量小写数据。
- MQTT 入站分派（`GisFboxMqttInboundListener`、`GisMqttTelemetryConsumer`）由字符串判断改为枚举方法收口。
- `GisMqttTopicRuleServiceImpl` 保存 Topic 规则时校验 `messageType` 必须为合法枚举。
- 前端 MQTT Topic 路由规则页的“消息类型”由文本输入改为枚举下拉选择，共享 options 增加 `gisMqttMessageTypeOptions`。

## 验收

- 控制指令新增/预检/发送只传设备 SN 时能解析设备并正常发送指定动作编码；SN 与设备 ID 都缺失时报“设备不存在”。
- MQTT 回执在设备 ID 为空时仍以 Outbox 设备 ID 成功落库，不再触发 `Field 'device_id' doesn't have a default value`。
- Topic 规则保存非法消息类型被拒绝，入站分派按枚举收口；前端消息类型为枚举下拉。
- 后端聚焦 JUnit、前端聚焦 Vitest、修改路径 ESLint 与类型检查通过。
