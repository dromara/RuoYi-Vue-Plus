# GIS SL 651-2014 TCP 设备接入设计

## 背景

RM-LS-400XC 管网图像液位一体机按《水文监测数据通信规约》SL 651-2014 通过 TCP 主动上报。现场样本由一条 70 字节定时报和一条 86 包图片报组成：设备先建立 TCP 连接并发送定时报，收到 `0x8008` 应答后继续发送图片分包，每包图片都要收到 `0x800B` 应答。

GIS 三期现有设备接入仅实现通用 HTTP JSON、MQTT、Modbus、GB28181 和 HJ 212-2017 TCP。`GisDeviceAccessProtocolEnum`、`GisDeviceProtocolTypeEnum`、`GisMonitorDataSourceTypeEnum` 均无 `SL651`，HJ 212 的 `GisHj212FrameDecoder` 只识别 `##` 文本帧，无法解析 SL 651 的 `7E7E` 二进制帧。

本次在 `ruoyi-gis` 内新增独立的 SL 651-2014 TCP 服务，监听 `tcp://0.0.0.0:9022`，实现定时报、图片报、逐包应答、CRC 校验、设备认证、监测指标写入和现场图片存档。样本报文是验收基线：70 字节定时报、86 包图片报的字段、长度、CRC 和应答必须逐字节一致。

## 目标

- 新增可配置启停、监听地址和端口的 SL 651-2014 TCP 服务，默认端口 9022。
- 支持 TCP 半包、粘包、连续多帧、噪声丢弃、空闲连接关闭和多设备并发。
- 解析定时报 `0x32` 和图片报 `0x36`，校验帧长度、起始符、结束符和 CRC-16/MODBUS。
- 按 SL 651-2014 返回定时报应答 `0x8008` 和图片报应答 `0x800B`。
- 按测站地址匹配 `gis_monitor_device.device_code`，按接入配置校验密码。
- 定时报指标按标识符映射 `gis_device_metric_config.source_field`，统一调用 `IGisMonitorDataWriteService`。
- 图片报按连接、流水号和总包数维护分片会话，全部收齐后重组 JPEG 并保存为设备现场图片。
- 一帧定时报保存一条 `gis_device_raw_data`；一条图片报在收齐或失败时保存一条汇总 raw。
- 不修改前端页面，仅补系统字典、后端枚举、初始化 SQL 和运行配置。

## 非目标

- 不实现平台主动下发查询、校时、参数设置、召测图片等下行命令。
- 不实现设备自动注册，设备必须提前维护到监测设备档案。
- 不实现图片 OCR、图像识别或视频流接入。
- 不新增 SL 651 专用监测数据表或图片表。
- 不在协议层对重复流水号或重复观测时间去重；重复上报事实继续保留。
- 不修改 GIS 地图、Mars3D/Cesium、一张图或设备详情页面。
- 不将 SL 651 与 HJ 212 合并到同一个 `ServerBootstrap` 端口；两个协议使用独立 Netty 服务。

## 方案比较

### 方案 A：独立 Netty TCP 服务

新增 `GisSl651TcpServer`，复用 HJ 212 已验证的 Netty 生命周期、线程隔离、空闲检测和业务线程模型，协议编解码、ACK 编码和图片会话单独实现。优点是协议边界清晰、互不影响、可按端口独立启停；缺点是新增一套服务类，但与 HJ 212 一个量级。

### 方案 B：复用 HJ 212 TCP 服务

在 `GisHj212FrameDecoder` 中按首字节分流，或在 `GisHj212ServerHandler` 中同时处理两套协议。缺点是 HJ 212 文本帧与 SL 651 二进制帧的帧边界、CRC 范围、应答编码和图片状态机完全不同，会把两个协议耦合成一个难测试的巨型 Handler。

### 方案 C：HTTP 或 MQTT 网关转换

在现场增加协议网关，把 SL 651 TCP 转成 HTTP JSON 或 MQTT。优点是平台侧不改；缺点是新增硬件和故障点，且图片分包、ACK 时序和重传语义在网关侧难以保证，不符合“与样本完全一致”的要求。

本次采用方案 A。

## 总体架构

```text
SL 651 设备 TCP 长连接
  -> Netty 连接与空闲管理
  -> SL 651 二进制帧拆包（13 字节基础头 + 长度 + 起始符 + 数据段 + 结束符 + CRC）
  -> 协议编解码、CRC-16/MODBUS、BCD 字段解析
  -> 测站地址匹配设备、接入配置与密码认证
  -> 定时报 0x32：指标映射 -> raw -> 统一监测写入 -> ACK 0x8008
  -> 图片报 0x36：分片会话 -> JPEG 重组 -> 附件存档 -> ACK 0x800B
```

组件边界：

- 配置层：`GisSl651Properties` 只承载 `gis.sl651.*` 运行参数。
- 网络层：`GisSl651TcpServer`、`GisSl651ChannelInitializer`、`GisSl651FrameDecoder`、`GisSl651ServerHandler`，负责监听、连接、拆包、空闲检测和生命周期。
- 协议层：`GisSl651ProtocolCodec`、`GisSl651Crc`、`GisSl651Bcd`、`GisSl651Frame`、`GisSl651TimingMessage`、`GisSl651ImagePacket`、`GisSl651MetricValue`、`GisSl651ProtocolException`，负责帧结构、CRC、BCD、指标和应答编码。
- 业务层：`GisSl651AccessConfigResolver`、`GisSl651UploadServiceImpl`、`GisSl651ImageSessionManager`，负责认证、raw、指标写入、图片会话和附件存档；图片字节通过 `GisAttachmentService.uploadBytes` 与 `OssService` 字节数组重载落库。
- 既有写入层：继续由 `IGisMonitorDataWriteService` 负责 history/latest、设备最新采集时间和预警计算。

## TCP 服务配置

新增 `GisSl651Properties`：

```properties
gis.sl651.enabled=false
gis.sl651.bind-address=0.0.0.0
gis.sl651.port=9022
gis.sl651.boss-threads=1
gis.sl651.worker-threads=0
gis.sl651.business-threads=0
gis.sl651.idle-timeout-seconds=300
gis.sl651.max-frame-length=8192
```

配置规则：

- 使用 `@ConfigurationProperties(prefix = "gis.sl651")`，不得在监听器中硬编码端口。
- `enabled=false` 为代码默认值，避免未配置防火墙或设备时意外开放监听；`application-dev.yml` 和 `application-prod.yml` 显式设置为 `true`，便于现场联调。
- `workerThreads`、`businessThreads` 为 `0` 时按 CPU 数计算合理默认值。
- Netty IO 线程只执行连接和轻量编解码，数据库业务提交到独立 `DefaultEventExecutorGroup`。
- Spring 启动完成后按 `enabled` 启动监听；监听失败必须中止启动，不能形成“端口未开但服务正常”的假可用状态。
- Spring 关闭时停止接收新连接、关闭现有连接并释放 Netty 和业务线程池。
- 多实例部署时每个实例独立配置监听；多节点接入由四层负载均衡转发 TCP 长连接。

## SL 651 帧结构

### 基础头

所有上行帧固定 13 字节基础头：

```text
7E 7E | 中心地址 1B | 测站地址 5B | 密码 2B | 功能码 1B | 数据段长度 2B
```

- `7E7E`：帧起始标志。
- 中心地址、测站地址、密码：BCD 编码；中心地址 1 字节、测站地址 5 字节、密码 2 字节。
- 功能码：`0x32` 定时报，`0x36` 图片报。
- 数据段长度：2 字节无符号整数，表示起始符与结束符之间的数据段字节数，**不包含起始符、结束符和 CRC**。
- 整帧总长 = 13 + 1（起始符）+ 数据段长度 + 1（结束符）+ 2（CRC）。

### 定时报 0x32

```text
7E7E | 中心地址 | 测站地址 | 密码 | 32 | 长度 | 02 | 数据段 | 03 | CRC
```

数据段：

```text
流水号 2B | 发报时间 6B(BCD yyMMddHHmmss) | F1F1 | 测站地址 5B | 测站分类码 1B
| F0F0 | 观测时间 5B(BCD yyMMddHHmm) | 标识符/数据对...
```

样本 70 字节定时报：

```text
7E7E0100000000010000320035020016230719134029F1F1000000000148F0F02307191340392300001234371B005678272B000000556660300000000077883812120003294D
```

标识符和数据长度固定映射：

| 标识符 | 指标 | 数据长度 | 示例 | 含义 |
| --- | --- | --- | --- | --- |
| `3923` | 水位 | 4B | `00001234` | 1.234 m |
| `371B` | 表面流速 | 3B | `005678` | 5.678 m/s |
| `272B` | 瞬时流量 | 4B | `0000005566` | 5.566 m³/s |
| `6030` | 累计流量 | 5B | `000000007788` | 7788 m³ |
| `3812` | 电压 | 2B | `1200` | 12.00 V |

未识别的标识符无法确定数据长度，整帧按协议错误处理；已识别标识符的值统一按 BCD 转十进制字符串，再由 `gis_device_metric_config.convert_expr` 完成量纲换算，例如水位 `value / 1000`、电压 `value / 100`。

### 图片报 0x36

首包：

```text
7E7E | 中心地址 | 测站地址 | 密码 | 36 | 长度 | 16 | 总包数/分包号 3B
| 流水号 2B | 发报时间 6B | F1F1 | 测站地址 5B | 48 | F0F0 | 观测时间 5B
| F3F3 | JPEG 数据 | 17 | CRC
```

中间包：

```text
7E7E | 中心地址 | 测站地址 | 密码 | 36 | 长度 | 16 | 总包数/分包号 3B | 数据 | 17 | CRC
```

末包：

```text
7E7E | 中心地址 | 测站地址 | 密码 | 36 | 长度 | 16 | 总包数/分包号 3B | 数据 | 03 | CRC
```

- `总包数/分包号` 是 3 字节 24 位整数：高 12 位为总包数，低 12 位为分包号；样本 `0x056001` 表示总 86 包、第 1 包，`0x056056` 表示总 86 包、第 86 包。
- 首包数据段包含 3 字节包号、2 字节流水号、6 字节发报时间、`F1F1`、5 字节测站地址、1 字节测站分类码、`F0F0`、5 字节观测时间、`F3F3` 和最多 512 字节图片数据。
- 中间包和末包只包含 3 字节包号及图片数据，不再重复扩展头。
- 单包图片数据最多 512 字节；样本首包 557 字节、中间包 532 字节、末包 360 字节。
- 86 包重组后得到 43,860 字节 JPEG，`FFD8` 开头、`FFD9` 结尾，640×480、RGB。图片内容为管网井内抓拍图。
- 总包数最多 4095，单图最大约 2 MB；服务端必须限制单连接会话数量和单图总字节数，防止内存放大。

## 应答帧结构

### 定时报应答 0x8008

```text
7E7E | 测站地址 5B | 中心地址 1B | 密码 2B | 32 | 80 08 | 02 | 流水号 2B
| 发报时间 6B(BCD) | 04 | CRC
```

共 25 字节。注意应答帧的测站地址在前、中心地址在后，与上行基础头相反；流水号回显上行值，发报时间由平台按当前时间生成。

### 图片报应答 0x800B

```text
7E7E | 测站地址 5B | 中心地址 1B | 密码 2B | 36 | 80 0B | 16
| 总包数/分包号 3B | 流水号 2B | 发报时间 6B(BCD) | 06 | CRC
```

共 28 字节。每收到一个图片包都必须回复，不能只在末包回复；应答回显总包数和分包号，发报时间由平台按当前时间生成。

### CRC

- 算法：CRC-16/MODBUS。
- 多项式：`0xA001`。
- 初始值：`0xFFFF`。
- 输入/输出反射：是。
- 异或输出：`0x0000`。
- 计算范围：整帧除最后 2 字节 CRC 外的全部字节，包含 `7E7E` 起始标志。
- 字节序：CRC 高字节在前、低字节在后。

现有 `GisHj212Crc` 只接受 ASCII 字符串，SL 651 需要新增 `GisSl651Crc.calculate(byte[] data, int offset, int length)` 并返回 int。

## 设备与认证

- 测站地址固定匹配 `gis_monitor_device.device_code`，匹配时保留前导零，不做数值化。
- 设备必须存在、未禁用，并且 `protocol_type=SL651`。
- 设备使用的接入配置为 `SL651_2014_TCP`，raw 记录关联该配置 ID。
- `auth_type=NONE` 时不校验密码。
- `auth_type=PASSWORD` 时，从 `auth_config` JSON 读取 `password` 并与报文密码比较，日志不得输出明文密码。
- `auth_config` 可同时保存中心地址和密码，例如：

```json
{"password":"0000","centerAddress":"01"}
```

- 认证失败时保存失败 raw（能识别设备时），返回 ACK 或按错误类型关闭连接，不写监测数据。

## 指标映射

- 定时报标识符按大写十六进制字符串匹配 `gis_device_metric_config.source_field`；匹配时统一转小写，兼容配置录入大小写。
- 指标配置作用域复用现有品牌 + 型号：`GisDeviceMetricConfigCacheService.selectEnabledByDeviceBrandModel(device)`。
- 命中后传 `metricConfigId/metricCode/metricName/metricUnit`；`metricValue` 为 BCD 转十进制字符串。
- `collectTime` 使用定时报的观测时间 `yyMMddHHmm`，秒补 `00`；无法解析时整帧按失败处理，不使用服务端时间冒充采集时间。
- `sourceType=SL651`。
- 某标识符无启用映射时跳过并记录提示，不阻断同帧其他指标；raw 仍可标记成功。
- 水位、电压等量纲换算由 `convert_expr` 完成，不在协议代码中写死业务换算。

## 原始报文与图片存储

### 定时报 raw

1. 完成帧结构、CRC、设备、认证校验。
2. 保存一条 `gis_device_raw_data`，写入 `deviceId`、`accessConfigId`、`protocolType=SL651`、完整十六进制帧、接收时间。
3. 解析全部可写指标，构造 `GisMonitorDataWriteBo`，统一调用 `IGisMonitorDataWriteService.write(...)`。
4. 全部写入成功时 raw 为 `SUCCESS`；无指标配置时 raw 仍为 `SUCCESS` 并在 `error_message` 记录提示；已配置指标写入失败时按成功数量标记 `PARTIAL_SUCCESS` 或 `FAILED`。

### 图片报会话

- 会话键：`connectionId + stationAddress + serialNo`。
- 首包创建会话并记录总包数、流水号、发报时间、观测时间、设备 ID、接入配置 ID。
- 每包校验总包数一致、分包号连续、单包数据不超过 512 字节。
- 非末包只回复 ACK，不写 raw、不写监测数据。
- 末包收齐后按分包号顺序拼接 JPEG，校验 `FFD8` 开头和 `FFD9` 结尾，保存为 `gis_attachment` 记录。
- 图片报 raw 在收齐或失败时保存一条汇总记录，`rawContent` 为各包十六进制按换行拼接，`errorMessage` 记录失败包号和原因。
- 连接关闭时清理该连接的全部会话；未收齐会话保存失败 raw 并记录已收包数。

### 图片附件

- `bizType=MONITOR_DEVICE`。
- `bizId=deviceId` 的字符串形式，符合 2026-09-02 附件主键口径。
- `attachmentType=SITE_IMAGE`，设备详情附件面板可直接展示。
- `fileName=SL651_{deviceCode}_{yyyyMMddHHmmss}.jpg`，`fileExtension=jpg`，`contentType=image/jpeg`。
- `sortOrder` 按 `countByBiz(MONITOR_DEVICE, deviceId, SITE_IMAGE) + 1`。
- OSS 上传通过 `OssService` 新增的字节数组重载完成，不直接依赖 `ISysOssService`。

## 应答与异常策略

- 定时报解析、认证、设备校验成功后返回 `0x8008` ACK；重复定时报仍返回 ACK 并保留 raw/history。
- 图片包每包校验通过即返回 `0x800B` ACK；末包在图片保存成功或失败后仍返回 ACK，避免设备无限重发同一包。
- CRC 错误、长度错误、起始符/结束符错误：不进入业务链路，记录失败 raw（能取得原始字节时），根据错误类型关闭连接。
- 设备不存在、设备禁用、协议不匹配、密码错误：保存失败 raw，返回 ACK 并关闭当前连接，避免设备继续发送大量图片包。
- 图片分包不连续、总包数不一致、单图超限：终止当前会话，返回 ACK 并关闭连接，设备重新连接后重新发送整条图片报。
- 单连接异常不得影响监听服务和其他设备连接。
- 空闲超过 `idleTimeoutSeconds` 的连接由服务端关闭，设备按现场策略重新连接。

## 数据库、枚举和字典

全量 `script/sql/gis.sql` 与独立增量 SQL 同步以下内容：

- `GisDeviceProtocolTypeEnum` 和 `gis_device_protocol_type` 增加 `SL651`。
- `GisDeviceAccessProtocolEnum` 和 `gis_device_access_protocol` 增加 `SL651`。
- `GisMonitorDataSourceTypeEnum` 和 `gis_monitor_data_source_type` 增加 `SL651`。
- `gis_device_brand` 增加 `RM-LS`，`gis_device_model` 增加 `RM-LS-400XC`；设备档案必须选择品牌和型号，否则指标配置无法按品牌+型号匹配。
- 初始化接入配置 `SL651_2014_TCP`：`access_mode=DIRECT`、`protocol_type=SL651`、`endpoint_url=tcp://0.0.0.0:9022`、`auth_type=NONE`、`enabled=0`、`status=0`。
- 不新增业务表；现有 `gis_device_raw_data`、`gis_attachment`、`gis_monitor_data_history`、`gis_monitor_data_latest` 可直接承载。

## 测试设计

### 协议单元测试

- 样本 70 字节定时报解析：中心地址、测站地址、密码、流水号、发报时间、观测时间、五个指标。
- 样本 86 包图片报解析：首包扩展头、中间包、末包、总包数/分包号、JPEG 数据长度。
- 样本 CRC 校验：定时报 `294D`、首包 `3DFE`、应答 `AA36`/`41E1`。
- CRC 错误、长度错误、起始符/结束符错误、未知功能码、未知标识符。
- BCD 非法半字节。
- `0x8008` 和 `0x800B` 应答帧长度、地址顺序、流水号、CRC。

### Netty 编解码测试

- 单帧分多次发送的半包。
- 多帧一次发送的粘包。
- 帧头前噪声、连续帧和下一帧部分内容。
- 超长数据段、错误起始符、错误结束符。

### 业务测试

- 样本定时报正确写入五个指标，`sourceType=SL651`，观测时间正确。
- 未知设备、禁用设备、设备协议不匹配、密码错误。
- 无指标配置、单指标失败、多指标部分成功。
- 图片 86 包会话重组、逐包 ACK、末包附件保存。
- 分包缺失、总包数不一致、JPEG 头尾错误、连接关闭清理。
- 图片 raw 只生成一条汇总记录，不按 86 包各写一条。

### TCP 回环测试

使用随机空闲端口启动真实 Netty 服务，客户端连接后发送样本定时报和 86 包图片报，逐包读取 ACK，验证定时报指标写入和图片附件保存。测试不得占用默认 9022 端口。

### 回归验证

- JDK 21 运行 SL651 聚焦测试。
- 运行 `GisPhase3SqlPolicyTest` 和相关枚举策略测试。
- 编译 `ruoyi-gis` 及依赖模块。
- 执行 `git diff --check` 和临时标记扫描。

## 部署要求

- 在目标环境 properties 中显式设置 `gis.sl651.enabled=true` 和监听端口 9022。
- 开放主机、防火墙、安全组及四层负载均衡的 TCP 9022 端口。
- 设备档案 `device_code` 必须与报文测站地址完全一致，协议类型选择 `SL651`。
- 指标配置按设备品牌 + 型号维护 `source_field`：`3923` 水位、`371B` 表面流速、`272B` 瞬时流量、`6030` 累计流量、`3812` 电压。
- 接入配置选择 `SL651_2014_TCP`；需要密码认证时选择 `PASSWORD` 并在 `auth_config` 中维护密码。
- 现场设备需支持配置平台 IP、端口、中心地址、测站地址和密码；联调前确认设备的 ACK 超时、重传和断线重连策略。
- 图片存储依赖 OSS 配置；设备详情附件面板只展示 `SITE_IMAGE`，不会展示其他附件类型。

## 验收标准

- 启用 properties 配置后，应用可在 9022 端口监听 SL 651 TCP 连接；禁用时不监听。
- 样本 70 字节定时报能够返回 25 字节 `0x8008` 应答，CRC 正确，并写入五个指标。
- 样本 86 包图片报能够逐包返回 28 字节 `0x800B` 应答，CRC 正确。
- 86 包重组后 JPEG 为 43,860 字节、640×480，并保存为设备 `SITE_IMAGE` 附件。
- 定时报 raw 和图片报 raw 均可追踪；图片报不产生 86 条 raw。
- CRC、认证、设备、分包错误不会写入监测数据，失败原因可在 raw 中追踪。
- 半包、粘包、连续多帧、空闲连接和单连接异常不会影响其他设备。
- 现有 HTTP、MQTT、HJ 212 接入链路回归测试保持通过。

## 已确认决策

- ✅ 使用独立 Netty TCP 服务，端口 9022，不与 HJ 212 的 9021 共用。
- ✅ 只实现数据接收，不实现平台主动反控。
- ✅ 定时报 `0x32` 和图片报 `0x36` 与样本逐字节一致。
- ✅ 应答 `0x8008` 和 `0x800B` 按 SL 651-2014 编码。
- ✅ 图片按 86 包会话重组，逐包 ACK，JPEG 存 `gis_attachment` 的 `SITE_IMAGE`。
- ✅ 指标复用 `IGisMonitorDataWriteService`，不直接写 history/latest。
- ✅ 不修改前端页面，只补字典、枚举、SQL 和运行配置。
