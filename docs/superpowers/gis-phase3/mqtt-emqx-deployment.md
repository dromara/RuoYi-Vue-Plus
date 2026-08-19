# GIS MQTT/EMQX 部署约定

## 部署边界

- EMQX 5.x 独立部署，不在 `ruoyi-admin` 内嵌 Broker。
- 基线规模约 200 台设备；GIS 应用使用一个平台 MQTT 连接，通过共享订阅消费设备上报。
- MQTT 客户端默认关闭，生产环境显式配置 `gis.mqtt.enabled=true` 后再启用。

## 监听与安全

- 明文监听仅用于内网联调：`1883`。
- 生产使用 TLS 监听：`8883`，设备证书、信任链和主机名校验按现场证书策略配置。
- EMQX HTTP 认证回调：`POST /gis/mqtt/auth`。
- EMQX HTTP ACL 回调：`POST /gis/mqtt/acl`。
- 回调接口必须只允许 EMQX 管理网络访问，响应不返回密码或认证配置。
- EMQX 连接/LWT 状态回调：`POST /gis/mqtt/status-event`。

## 认证与 ACL

设备用户名使用 `gis_monitor_device.device_code`，客户端 ID 固定为 `mqtt-{deviceCode}`。设备必须处于启用状态，且默认接入配置同时满足启用、正常和 `protocol_type=MQTT`。

设备密码以接入配置 `auth_config` 的 `passwordHash` 保存为 SHA-256 十六进制摘要：

```json
{"passwordHash":"<sha256-hex>"}
```

ACL 只允许设备发布自身遥测 Topic `gis/{deviceCode}/telemetry`，以及订阅自身控制 Topic `gis/{deviceCode}/command` 或其子级；跨设备 Topic、客户端通配符和反向权限均拒绝。

## 在线状态与 LWT

设备连接成功时调用在线事件入口，设备异常断开由 EMQX LWT 发布离线事件。应用将两类事件映射为 `ONLINE/OFFLINE`，来源固定为 `MQTT`，并使用 EMQX 事件时间写入状态日志和离线告警评估。

建议设备连接时设置：

```text
Will Topic: gis/{deviceCode}/status
Will Payload: {"event":"offline","deviceCode":"{deviceCode}"}
Will QoS: 1
Will Retain: true
```

## 共享订阅与运维检查

- 共享订阅组使用 `gis-access`，订阅过滤器由 `gis.mqtt.receive-topic-filters` 配置。
- 检查 EMQX 客户端连接数、认证拒绝数、ACL 拒绝数、共享订阅成员数和离线事件延迟。
- 密码轮换应先更新接入配置摘要，再滚动重连设备；不要在日志中记录明文密码或完整 payload。
- 停止单个消费实例后，其他共享订阅成员应继续消费；恢复实例后确认 `(device_id,message_id)` 幂等键拦截重复消息。
