# GIS MQTT/EMQX 部署约定

## 部署边界

- EMQX 5.x 独立部署，不在 `ruoyi-admin` 内嵌 Broker。
- 基线规模约 200 台设备；GIS 应用使用一个平台 MQTT 连接，通过共享订阅消费设备上报。
- `gis.mqtt.enabled` 默认关闭，生产环境显式开启 GIS MQTT 业务后再启用消费和控制能力。
- 平台实际 Broker 地址、端口、client ID 和可选凭据统一配置在 `mqtt.client.*`；`gis.mqtt.*` 只配置共享订阅、QoS、超时、重试和载荷限制等 GIS 业务参数。

## 连接与认证边界

- 设备和 GIS 平台都连接同一个 EMQX；是否启用匿名连接、用户名密码、TLS 和 Topic 授权由 EMQX 部署配置决定。
- 未启用认证时，`mqtt.client.username` 与 `mqtt.client.password` 留空；启用认证时填写 EMQX 为平台配置的凭据。设备凭据由 EMQX 的认证器管理，不要求 GIS 提供 HTTP 认证回调。
- GIS 不提供 `/gis/mqtt/auth` 或 `/gis/mqtt/acl`，也不规定设备用户名、固定客户端 ID 或 `passwordHash` 数据格式。
- 消息进入 GIS 后仍校验设备存在/启用、接入配置有效、Topic 路由、协议适配器和消息载荷；这些是业务校验，不是 Broker 认证。
- 若 EMQX 同时关闭认证和 Topic ACL，任何可连接客户端原则上都可能访问任意 Topic，仅适用于可信封闭内网；生产或不可信网络建议至少启用 EMQX 内置认证、Topic 授权和 TLS。

## 状态事件与 LWT

- EMQX 连接/LWT 状态事件是可选的运维集成，不属于认证链路。
- 状态事件入口：`POST /gis/mqtt/status-event`，仅允许 EMQX 管理网络访问，并由 GIS 映射为设备 `ONLINE/OFFLINE` 状态。
- 建议设备连接时设置：

```text
Will Topic: gis/{deviceCode}/status
Will Payload: {"event":"offline","deviceCode":"{deviceCode}"}
Will QoS: 1
Will Retain: true
```

## 共享订阅与运维检查

- 共享订阅组使用 `gis-access`，订阅过滤器由 `gis.mqtt.receive-topic-filters` 配置。
- FBOX 现场设备使用 `$share/gis-access/device/+/osd` 和 `$share/gis-access/device/+/server_reply`；控制仅发布到 `device/{SN}/server`，平台不订阅 `gis-access` 之外的设备主题。
- FBOX 控制回执只代表设备收到/处理请求；`flexem_error_code` 成功值未确认前进入等待状态，必须由后续 `osd` 达到目标状态才算最终成功。
- 检查 EMQX 客户端连接数、认证拒绝数（如启用）、ACL 拒绝数（如启用）、共享订阅成员数和离线事件延迟。
- 停止单个消费实例后，其他共享订阅成员应继续消费；恢复实例后确认 `(device_id,message_id)` 幂等键拦截重复消息。
- 不论 EMQX 是否启用认证，普通日志都不得记录密码或完整载荷。

## 上线验收清单

- EMQX `/status` 和 Dashboard 节点状态正常；按部署选择核对 TLS、认证器和 Topic 授权配置。
- 两个 GIS 实例使用不同 `mqtt.client.client-id`，但加入同一 `gis-access` 共享订阅组；任一实例停机后消息继续被另一实例消费。
- 在启用认证的环境验证平台凭据有效/无效连接行为；在可信匿名环境验证空凭据可连接；两种模式都确认 GIS 业务消费链路正常。
- 200 台设备持续上报期间核对接收、解析、拒绝、重复、发布、回执、重试和超时计数；普通日志不得输出完整 payload。
- 主动停止一个消费实例至少一个离线阈值周期，确认共享订阅接管、无监测数据缺口；恢复后确认幂等键不会重复写入。
- 分别验证控制成功、设备失败、无回执超时和重复回执，发布成功不得直接标记设备执行成功。
- FBOX 联调先使用人工选择的安全停止命令，记录 `flexem_error_code` 原值后再补充成功码配置；不得在无人确认时自动发送控制命令。
