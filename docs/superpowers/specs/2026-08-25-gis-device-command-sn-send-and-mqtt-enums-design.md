# GIS设备指令同步执行与MQTT消息类型枚举设计

## 目标

远程控制指令通过设备 SN 直接指定目标设备并同步执行指定动作编码；发送前强制要求认证通过；移除指令重试机制；进度查询改为按指令聚合多次执行日志；MQTT Topic 消息类型收口为枚举。

## 方案

### 1. 同步执行指令接口

- 新增 `POST /gis/control-command/execute`，入参为 `deviceSN`（设备SN）+ `actionCode`（动作编码）+ 可选 `actionParams`，不在指令实体上增加 SN 字段。
- 执行流程：按 SN 查询设备 → 按设备 ID 与动作编码查询唯一执行指令（`gis_control_command` 增加 `(device_id, action_code)` 联合唯一索引）→ 校验设备状态与指令认证状态 → 解析动作配置并构造请求 → 插入 Outbox 并立即发布 → 同步等待设备回执。
- 等待超时固定 10 秒：收到回执返回执行结果；超过 10 秒回写指令与 Outbox 为超时并返回“执行指令超时”。
- 新增 `GisMqttCommandReplyWaiter`：按 `messageId` 注册/完成/放弃等待；回执消费者落库后完成对应等待，HTTP 线程通过 `CompletableFuture` 阻塞接收。

### 2. 发送前强制认证通过

- `send` 与 `execute` 在发送前校验指令认证状态必须为 `PASSED`，否则拒绝并提示“指令未认证通过”。
- Outbox 调度器同步收紧为仅发布认证通过的指令，`NOT_REQUIRED` 不再豁免。

### 3. 移除指令重试机制

- 发布失败直接进入 `FAILED` 终态，不再递增重试次数、不再排下次重试时间。
- 调度器只对 `PENDING` 且认证通过的 Outbox 发布一次；超时统一按“执行指令超时”置 `TIMEOUT`。
- `retry_count`、`next_retry_time` 字段保留兼容历史数据，但代码不再读写重试语义。

### 4. 进度查询改为执行日志

- 一个控制指令可执行多次，一次执行对应一条 Outbox 投递记录（一对多）。
- 新增 `GET /gis/control-command/{commandId}/execute-logs` 分页接口，按分页规范返回 `PageResult`，每条日志为一次执行（Outbox + 关联回执），不再一次接口查出全部数据。
- 前端“进度”弹窗改为“执行日志”右侧抽屉：打开时先调用详情接口展示控制指令信息，再单独调用分页接口加载日志列表；日志列表使用 VXE Grid，展示每次执行的投递状态、消息ID、发布时间、超时时间与回执，可展开查看请求/回执原始载荷，表格内滚动与后端分页，未终态轮询刷新。

### 5. 消息类型枚举与回执设备ID修复（保留前轮调整）

- 新增 `GisMqttMessageTypeEnum`（TELEMETRY/SERVER_REPLY/REPLY/CONTROL_REPLY），MQTT 入站分派与 Topic 规则保存校验统一使用枚举，前端消息类型改为枚举下拉。
- MQTT 回执落库时设备 ID 为空则回退 Outbox 设备 ID，修复 `Field 'device_id' doesn't have a default value`。

## 验收

- 前端通过“执行指令”弹窗输入设备 SN 与动作编码即可同步执行，成功展示回执，超过 10 秒返回“执行指令超时”。
- 未认证通过的指令无法通过 `send` 或 `execute` 发送。
- 发布失败不再自动重试；同一指令多次执行产生多条执行日志，日志弹窗按一对多展示。
- 同一设备同一动作编码只能存在一条执行指令，全量与增量 SQL 均带联合唯一约束。
- 后端聚焦 JUnit、前端聚焦 Vitest、修改路径 ESLint 与类型检查通过。
