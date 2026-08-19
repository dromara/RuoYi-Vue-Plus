# GIS MQTT 设备接入与控制设计

## 1. 背景与目标

系统需要支持约 200 台设备通过 MQTT 直连平台，并兼容不同厂家的 Topic、报文格式和控制回执。平台独立部署 EMQX，GIS 业务系统负责消息消费、协议适配、监测数据写入和远程控制闭环；EMQX 是否要求认证由部署环境决定。

本设计复用现有设备接入配置、`IGisMonitorDataWriteService`、设备状态服务和 `GisControlCommand`，不在控制器中直接处理 MQTT 报文，也不把厂家协议差异泄漏到 GIS 业务层。

## 2. 范围

### 本期实现

- 独立部署 EMQX 5.x，设备通过 MQTT/TLS 连接。
- 认证、TLS 和 Topic 授权由独立 EMQX 按部署配置提供，GIS 不实现 HTTP 认证和 ACL 回调。
- GIS MQTT 接入服务支持共享订阅、Topic 规则匹配和厂家适配器。
- 兼容 JSON 及可扩展的二进制/签名报文适配器。
- 上报消息保存原始报文，并转换为统一监测数据，调用 `IGisMonitorDataWriteService.write()`。
- 处理设备上线、离线和 LWT 状态。
- 控制指令支持 Outbox、QoS 1、设备回执、幂等、重试和超时。
- 支持两实例 GIS MQTT 接入服务水平扩展。

### 不在本期

- 不在 `ruoyi-admin` 内嵌 MQTT Broker。
- 不引入 Kafka；后续设备规模或吞吐量显著增加时再评估 EMQX Rule Engine 转发。
- 不为每台设备创建独立线程或独立业务客户端连接。

## 3. 架构

```text
设备 -- MQTT/TLS --> EMQX 集群
                       | 可选认证、可选ACL、LWT、共享订阅
                       v
             GIS MQTT Access Service (2 instances)
                       |
          +------------+-------------+
          |                          |
    厂商协议适配器              控制发布/回执
          |                          |
          v                          v
  统一监测数据写入          GisControlCommand + Outbox
```

EMQX 负责连接、认证、授权和传输；接入服务负责 Topic 路由和报文协议；GIS 业务服务只处理统一模型。

200 台设备的初始资源建议为单个 EMQX 节点 `2C4G`，生产高可用使用两个节点；GIS 接入服务部署两个实例，使用共享订阅避免重复消费。Redis 缓存设备在线状态、Topic 路由和热配置，MySQL 保存配置、原始消息、监测数据、控制命令和回执。

## 4. 接入模型

现有 `gis_device_access_config` 保存连接地址、认证方式和启停状态。新增 MQTT 领域配置：

- `gis_mqtt_topic_rule`：Topic 匹配、设备编码提取、消息类型和适配器编码。
- MQTT 指标解析复用 `gis_device_metric_config.source_field -> metric_code`，不再维护协议专用指标映射表。
- `gis_mqtt_command_mapping`：系统控制类型到厂家控制 Topic、报文字段和回执规则的映射。
- `gis_mqtt_message_log`：原始 Topic、payload、QoS、接收时间、解析状态和错误原因。
- `gis_control_command_outbox`：待发送控制命令、重试次数、下次发送时间和发送状态。
- `gis_control_command_reply`：设备回执原文、关联 `messageId`、回执时间和解析结果。

接入配置至少包含：厂家编码、适配器编码、订阅 Topic、控制 Topic 模板、回执 Topic 模板、在线状态 Topic、QoS、报文格式和设备身份提取规则。通用认证字段继续保留在接入配置模型中，但 MQTT 连接凭据由 EMQX 管理，GIS 不读取 `passwordHash`。

## 5. 协议适配器

定义统一适配器边界：

```java
public interface GisMqttProtocolAdapter {
    boolean supports(String topic, byte[] payload, GisMqttDeviceContext context);
    GisMqttTelemetryMessage parseTelemetry(String topic, byte[] payload,
                                           GisMqttDeviceContext context);
    GisMqttCommandMessage buildCommand(GisControlCommand command,
                                       GisMqttDeviceContext context);
    GisMqttReplyMessage parseReply(String topic, byte[] payload,
                                   GisMqttDeviceContext context);
}
```

接入链路为：

```text
topic + payload
  -> TopicRuleMatcher
  -> 设备和接入配置解析
  -> 厂家适配器
  -> 保存原始消息
  -> 统一监测数据
  -> IGisMonitorDataWriteService.write()
```

字段差异较小的厂家使用配置映射；二进制、签名、校验或复杂状态机使用独立 Java 适配器。新增厂家只新增适配器和配置，不修改预警、历史数据、看板和控制业务。

## 6. Topic、认证边界与安全

推荐使用厂家自有 Topic 规则，例如：

```text
$share/gis-access/factoryA/+/telemetry
$share/gis-access/factoryB/+/data
```

设备和平台都直接连接同一个 EMQX。EMQX 是否启用匿名连接、用户名密码、TLS 和 Topic ACL 由部署环境决定；GIS 不提供 `/gis/mqtt/auth` 或 `/gis/mqtt/acl` 回调，也不规定固定客户端 ID。平台真实连接参数统一来自 `mqtt.client.*`，其中 `username/password` 可按 EMQX 配置留空或填写。消息进入 GIS 后仍执行设备存在、启用状态、接入配置、Topic 路由和协议适配器校验。

若 EMQX 未启用认证和 Topic 授权，任何能够连接 Broker 的客户端原则上都可能访问任意 Topic，只适用于可信封闭内网；生产或不可信网络至少启用 EMQX 内置认证和 Topic 授权，并使用 TLS。

生产环境强制 MQTT over TLS，启用 LWT 处理离线状态，记录认证失败、非法 Topic、连接断开和协议解析异常。

## 7. 监测数据流程

```text
设备发布消息
  -> EMQX（按部署配置执行可选认证/ACL）
  -> 接入服务共享订阅
  -> Topic 匹配和设备解析
  -> 保存原始报文
  -> 厂家适配器解析
  -> IGisMonitorDataWriteService.write()
  -> 最新值、历史值、设备状态和预警
```

解析失败、设备不存在或映射缺失时仍保存原始消息，并记录明确错误状态，不能静默丢弃。

## 8. 控制流程

```text
HTTP 控制请求
  -> 权限和二次认证
  -> 校验设备在线及控制能力
  -> 保存 GisControlCommand
  -> 保存 Outbox
  -> MQTT QoS 1 发布
  -> 设备回执
  -> 更新执行状态和回执记录
```

控制状态至少区分：待发送、发送中、已发送、设备已接收、执行中、成功、失败、超时和取消。每条命令生成唯一 `messageId`；服务端和设备端按 `messageId` 幂等。MQTT 发布成功不等于设备执行成功，只有合法回执才能标记成功。Outbox 首期使用 MySQL 表和定时扫描实现有限重试与超时处理。

## 9. 可观测性与测试

- 记录连接数、在线设备数、消息吞吐、解析失败、控制发送失败和回执超时。
- 所有消息使用 `messageId`、`deviceId` 和 `accessConfigId` 关联日志。
- 使用 MQTT 模拟器覆盖至少一个 JSON 厂家和一个异常报文场景。
- 测试 Topic 匹配、设备身份提取、字段映射、重复消息、乱序回执、重试和超时。
- 做 200 台设备的并发上报和控制回执联调。

## 10. 实施顺序

1. 部署 EMQX，按网络信任等级配置 TLS、可选认证、可选 ACL 和 LWT。
2. 建立 MQTT Topic、指标和控制映射配置。
3. 实现共享订阅、通用 JSON 适配器和原始消息记录。
4. 接入统一监测数据写入和设备在线状态。
5. 接入控制 Outbox、MQTT 发布、回执、重试和超时。
6. 使用第二个厂家验证适配器隔离，再进行双实例和故障切换测试。

## 11. 验收标准

- 未授权设备无法连接或发布越权 Topic。
- 两个接入服务实例不会重复处理同一条消息。
- 不同厂家只需新增配置或适配器即可接入。
- 上报数据统一落入现有监测数据链路，原始报文可追溯。
- 控制命令能明确区分发布成功、设备执行成功、失败和超时。
- 重复消息和重复回执不会造成重复写入或重复执行。
