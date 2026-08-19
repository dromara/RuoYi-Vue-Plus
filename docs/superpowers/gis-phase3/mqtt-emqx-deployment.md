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

## 上线验收清单

- EMQX `/status` 和 Dashboard 节点状态正常，TLS 证书链、主机名与有效期检查通过。
- 两个 GIS 实例使用不同 `clientId`，但加入同一 `gis-access` 共享订阅组；任一实例停机后消息继续被另一实例消费。
- 轮换一台测试设备凭据，旧凭据立即拒绝、新凭据可连接，且认证失败日志不含明文密码。
- 200 台设备持续上报期间核对接收、解析、拒绝、重复、发布、回执、重试和超时计数；普通日志不得输出完整 payload。
- 原始消息日志按业务审计周期配置保留与归档，磁盘水位达到阈值前告警；清理前确认失败消息已进入问题排查流程。
- 主动停止一个消费实例至少一个离线阈值周期，确认共享订阅接管、无监测数据缺口；恢复后确认幂等键不会重复写入。
- 分别验证控制成功、设备失败、无回执超时和重复回执，发布成功不得直接标记设备执行成功。
