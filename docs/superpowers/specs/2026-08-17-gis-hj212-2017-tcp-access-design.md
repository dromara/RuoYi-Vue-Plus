# GIS HJ 212-2017 TCP 设备接入设计

## 背景

GIS 三期已经完成监测设备、设备接入配置、指标配置、原始报文、历史数据、最新数据、设备状态和预警闭环。当前真实设备接入仅实现 `POST /data/upload` 的通用 HTTP JSON 主动上报，运行时尚无标准 TCP 长连接协议服务。

本次新增《污染物在线监控（监测）系统数据传输标准》HJ 212-2017 TCP 接入能力。现场设备采用标准 TCP 长连接，由设备主动连接平台并上传报文。本期只建设数据接收闭环，不实现平台主动下发校时、参数查询、即时采样、零点校准等反控命令。

## 目标

- 在 `ruoyi-gis` 内提供可配置启停和端口的 HJ 212-2017 TCP 服务。
- 支持 TCP 半包、粘包、连续多帧、空闲连接关闭和多设备并发接入。
- 校验 HJ 212 帧长度、数据段格式和 CRC16。
- 通过 `MN` 匹配 `gis_monitor_device.device_code`，按配置选择是否校验 `PW`。
- 接收实时、分钟、小时和日数据，解析 `CP` 中的 `DataTime` 与污染物指标。
- 一帧报文只保存一条 `gis_device_raw_data`，帧内多个指标共享同一个 `raw_data_id`。
- 所有有效指标调用 `IGisMonitorDataWriteService`，复用 history/latest、设备状态和预警链路。
- 按 HJ 212-2017 约定返回成功或失败应答，不让单设备异常影响其他连接。

## 非目标

- 不实现平台主动下发命令及其状态管理。
- 不实现设备自动注册；设备仍须提前维护到监测设备档案。
- 不新增 HJ 212 专用监测数据表。
- 不在协议层对重复 `QN` 去重；重复上报事实继续保留。
- 不修改前端页面；现有设备和接入配置页面通过系统字典获取新增选项。
- 不修改 GIS 地图、Mars3D/Cesium 或一张图相关前端代码。

## 方案比较

### 方案 A：Netty TCP 服务

使用 Netty 管理 TCP 监听、连接、粘包拆包、空闲检测和优雅关闭。协议解析、网络 IO 与数据库业务写入分层，后续扩展平台下行命令时可以复用连接和编解码基础设施。

优点是长连接能力成熟、并发和异常隔离清晰，适合 HJ 212 协议。缺点是需要为 `ruoyi-gis` 增加显式 Netty 依赖和运行线程配置。

### 方案 B：Spring Integration IP

使用 Spring Integration 的 TCP 入站适配器和消息通道。生命周期和消息分发封装完整，但会引入当前项目未使用的集成框架，单一协议首期收益有限。

### 方案 C：JDK ServerSocket/NIO

只使用 JDK 网络 API，依赖最少，但连接管理、缓冲区、拆包、空闲检测、线程隔离和关闭流程都需要自行维护，后续扩展成本较高。

本次采用方案 A。

## 总体架构

```text
HJ 212 设备 TCP 长连接
  -> Netty 连接与空闲管理
  -> HJ 212 帧拆包
  -> 长度、字段、CRC 校验
  -> MN/PW 设备认证
  -> CN 数据类型识别
  -> CP DataTime 与污染物指标解析
  -> 保存一条原始报文
  -> 多指标调用统一监测写入服务
  -> 返回 HJ 212 协议应答
```

组件边界：

- 配置层：`GisHj212Properties` 只承载 TCP 服务运行参数。
- 网络层：负责监听、连接、拆包、编码、空闲检测和生命周期，不直接访问数据库。
- 协议层：负责帧格式、CRC、数据段、`CP` 和应答报文的解析与构造。
- 业务层：负责接入配置、设备认证、指标配置选择、raw 保存和统一监测写入。
- 既有写入层：继续由 `IGisMonitorDataWriteService` 负责 history/latest、设备最新采集时间和预警计算。

## TCP 服务配置

新增 `GisHj212Properties`：

```properties
gis.hj212.enabled=false
gis.hj212.bind-address=0.0.0.0
gis.hj212.port=9021
gis.hj212.boss-threads=1
gis.hj212.worker-threads=0
gis.hj212.business-threads=0
gis.hj212.idle-timeout-seconds=300
gis.hj212.max-frame-length=8192
```

配置规则：

- 使用 `@ConfigurationProperties(prefix = "gis.hj212")`，不在监听器中硬编码端口。
- `enabled=false` 为默认值，避免未配置防火墙、端口或设备时意外开放监听。
- `workerThreads`、`businessThreads` 为 `0` 时按运行环境 CPU 数计算合理默认值。
- Netty IO 线程只执行连接和轻量编解码，数据库业务提交到独立业务线程池。
- Spring 启动完成后按 `enabled` 启动监听；监听失败应明确中止启动，不能形成协议服务假可用状态。
- Spring 关闭时停止接收新连接，关闭现有连接并释放 Netty 与业务线程池。
- 多实例部署时由每个实例独立配置是否监听和端口；多节点接入由四层负载均衡转发 TCP 长连接。

## HJ 212 帧处理

标准帧结构：

```text
## + 4 位十进制数据段长度 + 数据段 + 4 位十六进制 CRC + CRLF
```

处理要求：

- 解码器从字节流中定位 `##`，允许丢弃帧头前的少量噪声。
- 按 4 位长度读取完整数据段，再读取 CRC 和 `CRLF`。
- 支持一次读取半帧、多个完整帧以及完整帧加下一帧部分内容。
- 数据段超过 `maxFrameLength` 时记录错误并关闭当前连接，避免内存放大。
- CRC 按 HJ 212-2017 要求对数据段字节计算 CRC16，接收大小写十六进制表示。
- 长度、CRC、结束符或核心字段不合法时，不进入监测写入链路。

协议数据段解析以下字段：

- `QN`：请求编号，用于关联应答。
- `ST`：系统编码。
- `CN`：命令编码。
- `PW`：访问密码。
- `MN`：设备唯一编码。
- `Flag`：应答和分包标记。
- `CP`：数据区，保留 `&&...&&` 内部内容后再解析。

本期接收的数据命令：

| CN | 数据类型 | 采集时间 | 指标值字段 |
| --- | --- | --- | --- |
| `2011` | 实时数据 | `DataTime` | 优先读取污染物 `Rtd` |
| `2051` | 分钟数据 | `DataTime` | 优先读取污染物 `Avg` |
| `2061` | 小时数据 | `DataTime` | 优先读取污染物 `Avg` |
| `2031` | 日数据 | `DataTime` | 优先读取污染物 `Avg` |

不在上述范围内的 `CN` 不写监测数据；能够识别请求上下文时返回命令不支持的失败应答。

## 设备与认证

- `MN` 固定匹配 `gis_monitor_device.device_code`。
- 设备必须存在、未禁用，并且 `protocol_type=HJ212`。
- 设备使用的接入配置为 `HJ212_2017_TCP`，raw 记录关联该配置 ID。
- 接入配置认证类型新增 `PASSWORD`。
- `auth_type=NONE` 时不校验 `PW`。
- `auth_type=PASSWORD` 时，从 `auth_config` JSON 读取密码并与报文 `PW` 比较。
- 认证失败时保存失败 raw，返回认证失败应答，不写监测数据。
- 认证配置读取、比较和错误日志不得输出明文密码。

`auth_config` 示例：

```json
{"password":"123456"}
```

## 指标映射

HJ 212 污染物字段一般形如：

```text
w01018-Rtd=7.23,w01018-Flag=N
w01018-Avg=7.18,w01018-Min=7.01,w01018-Max=7.35,w01018-Flag=N
```

映射规则：

- 从字段名中提取基础污染物编码，例如 `w01018-Rtd`、`w01018-Avg` 均归一为 `w01018`。
- 基础污染物编码匹配 `gis_device_metric_config.source_field`。
- 指标配置复用当前分支已有的品牌 + 型号作用域，通过 `GisDeviceMetricConfigCacheService.selectEnabledByDeviceBrandModel(...)` 获取启用配置；本次不扩展设备 ID、接入配置 ID 或设备类型作用域模型。
- 命中的 `metricConfigId`、标准 `metricCode`、指标名称和单位传入统一写入服务。
- `DataTime` 使用 `yyyyMMddHHmmss` 解析为 `LocalDateTime`；无法解析时该帧按失败处理，不使用服务端时间冒充采集时间。
- `Flag`、`Min`、`Max`、`Cou` 等扩展值首期保留在原始报文，不单独建监测指标；实际写入值为实时 `Rtd` 或统计数据 `Avg`。
- 某污染物无启用映射时跳过该指标并记录平台配置提示，不阻断同帧其他有效指标，也不将该情况视为设备上报失败。

## 原始报文与统一写入

处理顺序：

1. 完成帧格式、CRC、命令、设备和认证校验。
2. 保存一条 `gis_device_raw_data`，写入设备、接入配置、`protocol_type=HJ212`、完整原始帧和接收时间。
3. 解析帧内所有可写指标，构造 `GisMonitorDataWriteBo`。
4. 每个指标设置同一个 `rawDataId`，调用 `IGisMonitorDataWriteService.write(...)`。
5. 全部写入成功时 raw 为 `SUCCESS`；污染物无映射时 raw 仍为 `SUCCESS` 并在 `error_message` 保留平台配置提示；只有已配置指标实际写入失败时才按成功数量标记 `PARTIAL_SUCCESS` 或 `FAILED`；未解析出当前命令要求的 `Rtd/Avg` 时仍标记 `FAILED`。

统一写入对象：

- `deviceId`：由 `MN` 匹配设备得到。
- `metricConfigId`：由 HJ 212 污染物编码映射得到。
- `metricCode/metricName/metricUnit`：来自指标配置。
- `metricValue`：实时数据取 `Rtd`，分钟/小时/日数据取 `Avg`。
- `collectTime`：来自 `CP.DataTime`。
- `sourceType`：固定为 `HJ212`。
- `rawDataId`：当前帧对应的原始报文 ID。
- `rawContent`：完整 HJ 212 帧。
- `remark`：记录 `QN/CN/ST` 等非敏感协议上下文。

重复 `QN` 或重复采集时间不在协议层去重。每次上报都保留 raw 和 history；既有 latest 逻辑继续保证乱序旧数据不覆盖较新的正常值。

## 应答与异常策略

- `Flag` 表示需要应答时，平台返回符合 HJ 212-2017 格式、长度和 CRC 的应答帧。
- 成功处理返回成功应答；认证失败、设备不存在、设备禁用、协议不匹配、命令不支持或数据解析失败返回相应失败结果。
- 业务写入采用逐指标容错：单指标实际写入失败时继续处理其他指标，并按成功数量将 raw 标为部分成功或失败；污染物编码未配置只记录提示，raw 保持成功。
- 协议应答与内部异常堆栈隔离，响应中不暴露数据库或 Java 异常信息。
- 无法可靠解析 `QN/MN` 的非法帧只保存失败 raw；不能构造可信应答时不返回伪造应答，可根据错误类型关闭连接或等待下一帧。
- 单连接解码、认证或业务异常不得关闭监听服务，也不得影响其他设备连接。
- 空闲超过 `idleTimeoutSeconds` 的连接由服务端关闭，设备按现场策略重新连接。

## 数据库、枚举和字典

全量 `script/sql/gis.sql` 与独立增量 SQL 同步以下内容：

- `GisDeviceProtocolTypeEnum` 和 `gis_device_protocol_type` 增加 `HJ212`。
- `GisDeviceAccessProtocolEnum` 和 `gis_device_access_protocol` 增加 `HJ212`。
- `GisMonitorDataSourceTypeEnum` 和 `gis_monitor_data_source_type` 增加 `HJ212`。
- `GisDeviceAuthTypeEnum` 和 `gis_device_auth_type` 增加 `PASSWORD`。
- 初始化接入配置 `HJ212_2017_TCP`，接入模式为 `DIRECT`，协议为 `HJ212`，连接地址说明使用 `tcp://0.0.0.0:9021`，实际监听以 properties 为准。

不新增业务表。现有 `gis_device_raw_data.protocol_type`、监测设备协议字段和接入配置字段可直接承载新枚举值。

## 测试设计

### 协议单元测试

- 合法实时、分钟、小时和日数据帧。
- 长度错误、CRC 错误、结束符错误和字段缺失。
- CRC 大小写十六进制兼容。
- 多污染物、`Rtd/Avg/Min/Max/Flag` 混合字段解析。
- `DataTime` 合法与非法格式。
- 成功和失败应答帧的长度与 CRC。

### Netty 编解码测试

- 单帧分多次发送的半包。
- 多帧一次发送的粘包。
- 连续完整帧和下一帧部分内容。
- 帧头前噪声、超长帧和空闲连接关闭。

### 业务测试

- 四类 `CN` 正确选择 `Rtd` 或 `Avg`。
- 未知设备、禁用设备和设备协议不匹配。
- `PW` 校验关闭、正确和错误。
- 无指标映射、单指标失败和多指标部分成功。
- 一帧只生成一条 raw，多指标共享 `raw_data_id`。
- 写入对象使用 `sourceType=HJ212`，采集时间来自 `DataTime`。
- 重复 `QN` 仍保留两次上报事实。

### TCP 回环测试

使用随机空闲端口启动真实 Netty 服务，由测试客户端建立连接、分段发送报文并读取应答。测试不得占用或依赖默认 `9021` 端口。

### 回归验证

- JDK 25 运行 HJ 212 聚焦测试。
- 运行 `GisPhase3SqlPolicyTest` 和相关枚举策略测试。
- 编译 `ruoyi-gis` 及依赖模块。
- 执行 `git diff --check` 和临时标记扫描。

## 部署要求

- 在目标环境 properties 中显式设置 `gis.hj212.enabled=true` 和监听端口。
- 开放主机、防火墙、安全组及四层负载均衡的 TCP 端口。
- 设备档案 `device_code` 必须与报文 `MN` 完全一致，协议类型选择 `HJ212`。
- HJ 212 污染物编码通过指标配置 `source_field` 映射到系统标准 `metric_code`。
- 需要密码认证时，接入配置选择 `PASSWORD` 并维护 `auth_config`，配置内容按系统敏感配置管理要求控制访问。
- 应在真实设备联调前确认设备厂商对 `Flag`、应答命令、CRC 字节口径和断线重连策略是否存在兼容差异。

## 验收标准

- 启用 properties 配置后，应用可在指定地址和端口监听 HJ 212 TCP 连接；禁用时不监听。
- 合法的四类数据报文能够正确应答，并写入一条 raw 和对应的多条 history。
- 正常数据按既有规则更新 latest、设备最新采集时间并触发预警评估。
- CRC、认证、设备或命令错误不会写入监测数据，失败原因可在 raw 中追踪。
- 同一帧多指标共享 raw，单指标失败不影响其他有效指标。
- 半包、粘包、连续多帧、空闲连接和单连接异常不会影响其他设备。
- HTTP `/data/upload` 既有接入链路及三期监测写入回归测试保持通过。

## 已确认决策

- ✅ 使用标准 TCP 长连接，而不是 HTTP 承载 HJ 212 报文。
- ✅ 使用 Netty 实现 TCP 服务。
- ✅ 本期只建设数据接收闭环，不实现平台主动反控。
- ✅ 端口和线程等参数使用 `@ConfigurationProperties` properties 配置。
- ✅ `PW` 支持可配置校验，默认不校验。
- ✅ 接收实时、分钟、小时和日数据。
- ✅ 一帧一条 raw，多指标统一调用现有监测写入服务。
- ✅ 本期不修改前端页面。
