# GIS 控制指令配置载荷与实时进度设计

## 1. 背景

当前 FBOX 控制适配器会在动作请求模板之外自动加入 `flexem_message_id` 和 `flexem_timestamp`。这使最终设备报文不完全由设备控制动作配置决定，也会让配置页面展示的请求模板与实际下发载荷不一致。

控制指令可靠投递已经使用 `gis_control_command_outbox` 保存发布、重试和超时状态，并使用 `gis_control_command_reply` 保存设备原始回执，但现有控制指令接口只返回 `gis_control_command` 主记录，前端发送后也只立即刷新一次，无法持续观察异步进度。

## 2. 目标

- 最终协议请求载荷中的字段只能来自设备控制动作的请求模板，协议适配器不得自动新增或覆盖字段。
- 继续支持 `{deviceCode}`、`{uuid}`、`{timestamp}` 模板变量，其中 `{uuid}` 必须与 Outbox 的请求关联 ID 一致。
- 现有 FBOX 专用配置显式声明协议需要的 `flexem_message_id` 和 `flexem_timestamp`，保证升级后的现场控制与回执关联能力不丢失。
- 后端提供单条控制指令的聚合进度查询，统一返回主指令、最新 Outbox、关联回执和终态标志。
- 前端列表和进度弹窗通过有限轮询展示异步投递与设备执行过程，不引入 SSE 或 WebSocket。

## 3. 协议载荷设计

### 3.1 配置决定字段

`FboxJsonMqttProtocolAdapter.buildCommand` 只校验请求中恰好存在一个值为 `1` 的 `remote_*` 动作字段，并序列化传入的 JSON，不再执行：

```java
body.put("flexem_message_id", messageId);
body.put("flexem_timestamp", System.currentTimeMillis());
```

因此配置为：

```json
{"remote_ascent":1}
```

最终请求只包含 `remote_ascent`。配置为：

```json
{"remote_ascent":1,"flexem_message_id":"{uuid}","flexem_timestamp":{timestamp}}
```

最终请求才包含三个字段。

### 3.2 模板变量

- `{deviceCode}`：目标设备编号。
- `{uuid}`：控制服务创建并写入 Outbox `message_id`、`correlation_id` 的同一个请求关联 ID。
- `{timestamp}`：本次模板准备阶段生成的 Unix 毫秒时间戳，同一次请求在端点、元数据和载荷中保持一致。

适配器不再额外生成与关联 ID 无关的第二个 UUID。配置选择是否使用变量，系统只负责替换已经出现在配置中的占位符。

### 3.3 存量配置升级

FBOX 专用初始化 SQL 和新增幂等升级 SQL 需要将五个 FBOX 动作的请求模板显式调整为：

- 水泵启动：`remote_open=1` 加两个 `flexem_*` 配置字段。
- 水泵停止、闸门停止：`remote_stop=1` 加两个 `flexem_*` 配置字段。
- 闸门上升：`remote_ascent=1` 加两个 `flexem_*` 配置字段。
- 闸门下降：`remote_descent=1` 加两个 `flexem_*` 配置字段。

升级脚本只更新既有 FBOX 动作和旧 MQTT 控制映射，不修改通用 `gis.sql`、其他协议或用户自定义动作。

## 4. 进度查询设计

新增 `GET /gis/control-command/{commandId}/progress`，权限沿用 `gis:controlCommand:query`。

响应包含：

- `command`：控制主记录。
- `outbox`：该指令最新一条 Outbox；不存在时为空。
- `reply`：按 Outbox `messageId` 关联的设备回执；不存在时为空。
- `terminal`：主指令或 Outbox 是否已进入 `SUCCESS/FAILED/TIMEOUT/CANCELED`。

Outbox 查询按 `outbox_id` 倒序选择最新记录，兼容历史指令终态后再次发送生成新 Outbox 的情况。Reply 继续按唯一 `message_id` 关联。

查询不到控制指令时返回明确的“远程控制指令不存在”业务异常。接口不修改数据库状态。

## 5. 状态流转

```text
控制请求记录
  -> Outbox PENDING（待认证或待发布）
  -> Outbox SENT + 主指令 EXECUTING（MQTT 已接受发布）
  -> Reply REPLIED
  -> Outbox/主指令 WAITING_STATE（等待遥测状态确认）
  -> SUCCESS / FAILED / TIMEOUT / CANCELED
```

MQTT 发布成功只代表传输层接受发布，不能直接标记设备执行成功。发布器仅将主指令从 `PENDING` 推进到 `EXECUTING`，已经进入其他状态时不回退。

## 6. 前端展示

### 6.1 列表刷新

远程控制指令列表当前页存在 `PENDING`、`EXECUTING`、`REPLIED` 或 `WAITING_STATE` 记录时，每 2 秒按当前分页和筛选条件重新查询。当前页全部终态或组件卸载时停止轮询。

### 6.2 进度弹窗

列表增加“进度”操作。弹窗展示：

- 主指令：指令编号、动作、认证状态、业务执行状态和执行结果。
- 投递信息：适配器、端点/Topic、消息 ID、投递状态、重试次数、发布时间、超时时间和最近错误。
- 请求载荷：实际下发载荷。
- 设备回执：回执状态、回执时间、原因、Topic 和原始载荷。

弹窗打开且指令未终态时每 1 秒查询一次；达到终态、切换指令、关闭弹窗或组件卸载时停止旧轮询。接口临时失败时保留最后一次成功数据并显示错误提示，后续轮询可继续恢复。

## 7. 测试与验收

### 7.1 后端

- FBOX 构建请求不再自动增加 `flexem_*` 字段。
- 配置显式包含 `{uuid}`、`{timestamp}` 时正确替换，且 `{uuid}` 与 Outbox `messageId` 一致。
- 进度接口返回最新 Outbox、对应 Reply 和正确终态标志。
- MQTT 发布成功只将待执行主指令推进为 `EXECUTING`。
- FBOX 专用初始化与存量升级 SQL 显式配置协议字段。

### 7.2 前端

- API 和类型包含控制进度契约。
- 进度弹窗按未终态轮询，终态和关闭时停止。
- 列表只在当前页存在未终态记录时轮询。
- 页面展示投递、请求、回执和错误信息，不把 `SENT` 渲染为最终成功。

### 7.3 验证

- 使用 JDK 25 运行 `ruoyi-gis` 控制服务、FBOX 适配器、发布器、回执和 Controller 聚焦测试。
- 运行 GIS SQL 契约测试。
- 运行前端控制指令聚焦 Vitest、修改文件 ESLint 和触达路径类型检查。
- 两个仓库运行 `git diff --check`。

## 8. 范围外事项

- 不新增 Outbox 或 Reply 独立菜单及通用 CRUD。
- 不引入 SSE、WebSocket、消息队列推送或新的前端状态管理。
- 不改变设备回执成功码和遥测状态确认规则。
- 不向真实设备自动发送控制命令。
