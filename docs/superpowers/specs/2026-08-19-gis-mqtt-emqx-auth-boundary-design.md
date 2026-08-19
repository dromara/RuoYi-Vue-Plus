# GIS MQTT 与 EMQX 认证边界调整设计

## 背景

当前 GIS MQTT 实现提供了 `/gis/mqtt/auth` 和 `/gis/mqtt/acl` 两个 EMQX HTTP 回调，并以设备编号、固定客户端 ID、接入配置中的 `passwordHash` 和设备级 Topic 白名单完成认证授权。实际部署架构是独立 EMQX Broker：设备与 GIS 平台都直接连接同一个 EMQX，是否要求用户名和密码由该 EMQX 实例的部署配置决定。

现有实现把 Broker 基础设施认证与 GIS 设备业务校验混在一起，还同时存在 `mqtt.client.*` 与 `gis.mqtt.broker-url/client-id-prefix` 两套连接配置。mica MQTT Starter 实际只使用 `mqtt.client.*` 创建平台连接，GIS 自定义的 Broker 地址和客户端 ID 前缀并未参与连接，容易造成运维误判。

## 目标

- 删除 GIS 自实现的 EMQX HTTP 认证与 ACL 回调。
- EMQX 是否允许匿名连接、是否要求用户名密码以及 Topic 授权策略全部由部署环境决定。
- 平台 MQTT 连接统一使用 mica Starter 的 `mqtt.client.*` 配置，可按 EMQX 配置选择是否填写 `username/password`。
- `gis.mqtt.*` 只保留 GIS 业务开关、共享订阅、QoS、超时、重试和载荷限制等业务参数。
- 保留设备存在、启用状态、接入配置和 Topic/协议映射等消息进入 GIS 后的业务校验。
- 保留独立的 EMQX 连接状态事件回调，用于更新设备在线/离线状态，但明确其不属于认证链路。

## 架构边界

```text
设备 ──(可选用户名/密码、TLS)──> EMQX
平台 ──(可选用户名/密码、TLS)──> EMQX
                         │
                         └── GIS 共享订阅接收 / 平台发布
```

EMQX 负责网络连接、TLS、可选认证和可选 Topic 授权。GIS 负责 Topic 路由、协议解析、设备与配置有效性校验、消息审计、监测数据写入、控制 Outbox 和设备状态更新。

## 实现方案

### 移除 GIS 认证与 ACL

删除 `GisMqttAclService`、`GisMqttAclServiceTest` 和 `GisMqttAuthController` 中的 `/auth`、`/acl` 路由，不再读取 `auth_config.passwordHash`，不再要求设备客户端 ID 固定为 `mqtt-{deviceCode}`，也不再由 GIS 判断设备可发布或订阅的 Topic。

数据库中的通用 `auth_type/auth_config` 字段继续保留，避免改变设备接入配置模型；本次只取消 MQTT 链路对 `passwordHash` 约定的依赖。

### 独立状态事件入口

新增 `GisMqttStatusController`，保留 `POST /gis/mqtt/status-event` 和 `@SaIgnore`，将请求转交给 `GisMqttDeviceStatusConsumer.onEvent(...)`。该入口是可选的 EMQX 事件转发能力，不参与客户端连接认证。

### 统一连接配置

删除 `GisMqttProperties.brokerUrl`、`clientIdPrefix` 及对应 `gis.mqtt` YAML 项。平台实际连接继续由 `mqtt.client.ip/port/client-id/username/password` 配置；当 EMQX 未启用认证时用户名和密码留空，启用认证时填写 EMQX 中配置的平台凭据。

`gis.mqtt.enabled` 仍只控制 GIS MQTT 业务 Bean，不能替代 `mqtt.client.enabled`。部署时两个开关应按是否启用平台 MQTT 接入同时配置。

### 安全口径

匿名连接只适用于可信、封闭、网络边界受控的环境。若 EMQX 未启用认证和 Topic 授权，任何能够连接 Broker 的客户端原则上都可能发布或订阅任意 Topic；不可信网络和生产环境建议至少启用 EMQX 内置认证，并按设备或客户端配置 Topic 授权，生产链路同时使用 TLS。

## 测试与验收

1. 先增加策略测试，确认旧认证 Controller、认证服务和认证测试仍存在时失败。
2. 策略测试要求独立状态 Controller 存在且只暴露 `/status-event`。
3. 配置测试要求 `GisMqttProperties` 不再声明 Broker 地址、客户端 ID 和平台用户名密码等连接属性。
4. 删除旧实现并完成状态 Controller 后，运行 MQTT 聚焦测试和 `ruoyi-gis` 完整测试。
5. 使用 JDK 25 执行 reactor 编译，并运行 `git diff --check`。

## 不在本次范围

- 不修改 EMQX 实例本身的认证器、授权数据源、TLS 证书或监听器配置。
- 不新增前端页面。
- 不删除通用设备接入配置表中的认证字段。
- 不改变 Topic 路由、协议适配、消息幂等、监测写入或控制 Outbox 业务行为。
