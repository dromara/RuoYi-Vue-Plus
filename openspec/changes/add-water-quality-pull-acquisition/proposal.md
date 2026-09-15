## Why

全椒县经开区分局需要把「全椒县污染源在线监测平台」（IIS + ASP.NET WebForms，`http://112.26.9.236:32000`）的污水实时监测数据接入本平台，并在水质监测专题中展示，采集频率 1 分钟。该平台覆盖 49 个污水监测点（企业排放口），指标为 污水流量/COD/氨氮/TOC/PH值/总磷。

当前 `ruoyi-gis` 模块具备完整的三层监测数据模型（站点 `gis_monitor_device` / 因子 `gis_device_metric_config` / 数据 `gis_monitor_data_latest` + TDengine 历史）、统一的写入入口 `IGisMonitorDataWriteService.write`、以及接入配置与采集任务模型，但**三条既有接入通道全部是被动入站**（HTTP 上报、MQTT 订阅、HJ212 TCP 服务），缺少「主动拉取外部平台」的执行能力：

- `gis_device_access_config` 已有 `access_mode`（含 `PLATFORM`/`DIRECT`）、`collect_interval`、`timeout_seconds`、`retry_count`、`auth_type`、`auth_config` 字段。`auth_config` 目前只被 HJ212 通道消费（`GisHj212AccessConfigResolver` 在 `auth_type=PASSWORD` 时按 `{"password":"…"}` 明文比对报文 `PW`）；存量 `HJ212_2017_TCP` 为 `auth_type=NONE`、`auth_config=NULL`（`script/sql/gis.sql:421`）。本次沿用该字段承载平台凭据，不改变其存储形态。
- `gis_device_collect_task` 已有 `collect_mode`（含 `PULL`）、`collect_interval`、`last_collect_time`、`next_collect_time`、`last_result_status`，但 `IGisDeviceCollectTaskService.runOnce` 是空壳：只回写时间戳并把结果置为 `NOT_EXECUTED`，**不做任何实际采集**。
- 前端大屏「监测专题」已有「水质监测」入口项（`table: true`），但未接 `fn`，点击只写选中态，无内容打开。

同时，`gis_monitor_data_latest` / `gis_monitor_data_history` 的查询条件均**不支持按设备类型过滤**，水质专题页无法只筛出水质设备。

## What Changes

**一、补齐主动拉取型采集能力（通用）**

- 新增拉取适配器 SPI（`IGisDevicePullAdapter`）与注册表，按接入配置的 `protocol_type` 选择适配器；适配器负责「一次抓取 → 产出多条带设备编码与采样时间的读数」，与既有被动通道的适配器并列。
- 新增拉取执行器：按 `collect_mode=PULL` 且到期的采集任务驱动执行；**同一 `access_config_id` 下的多个任务在同一轮次内只发起一次远端抓取**，再按设备扇出写入，避免 49 个站点变成 49 次/分钟的请求。
- 新增拉取调度器（Spring `@Scheduled` + `gis.*` 开关），与既有 `GisDeviceHealthStatusScheduler` 保持同一范式。
- 实现 `IGisDeviceCollectTaskService.runOnce` 的真实语义（手动触发一次拉取），替换当前只回写时间戳的空壳。

**二、实现污染源平台适配器**

- 新增 `PMC` 协议类型的拉取适配器，封装该平台的登录（前端生成本地验证码、密码 Base64）、ASP.NET 会话维持、筛选回传与数据表解析。
- 会话凭据（账号/密码/系统编号/接口地址）由 `gis_device_access_config` 承载，不硬编码。
- 只接污水 + 实时数据；「废气 + 实时数据」组合在平台侧约 30s 后返回错误页，识别为平台故障并记录，不做无效重试。

**三、种子数据与站点同步**

- 新增幂等 SQL 脚本：1 条接入配置、1 组指标配置（6 条，按设备品牌/型号覆盖全部站点）、49 个水质监测站点、49 条拉取采集任务。
- 站点以平台的企业编码为业务标识，支持后续新增站点时按同口径补录。经纬度本期留空，由运维后续补录。

**四、水质监测专题展示**

- 扩展监测数据查询条件，支持按设备类型（`device_type`）过滤。
- 新增「水质监测」专题页：站点 × 指标的最新值矩阵、单站点历史趋势、异常值高亮；本期不含地图落点。
- 接通大屏「监测专题 → 水质监测」入口。

## Capabilities

### New Capabilities

- `gis-device-pull-acquisition`：GIS 设备的主动拉取型采集能力——按接入配置选择拉取适配器、按采集任务调度执行、同一接入配置单轮次单次抓取后按设备扇出写入，并记录每次采集结果。
- `water-quality-monitoring-view`：水质监测专题展示——按设备类型筛选水质监测站点，展示各站点最新指标值与历史趋势。

### Modified Capabilities

无。本变更只新增能力，不改变既有三条被动通道的行为、不改动统一写入链路的既有语义。

## Impact

- 后端（`ruoyi-gis`）：
  - 新增 `service/pull/`（拉取适配器 SPI、注册表、执行器）、`scheduler/GisDevicePullScheduler`、`service/pull/adapter/pmc/`（平台适配器）。
  - 调整 `GisDeviceCollectTaskServiceImpl.runOnce` 接入真实拉取。
  - 扩展 `GisMonitorDataLatestBo`、`GisMonitorDataHistoryBo` 与对应 Mapper 查询，支持 `deviceType` 过滤。
  - `GisDeviceProtocolTypeEnum` 新增一个协议取值。
- 数据库：新增幂等增量脚本 `script/sql/update/2026-09-15-gis-water-quality-pull-acquisition.sql`（协议字典、接入配置、指标配置、站点、采集任务的种子数据），无表结构变更、无存量数据迁移。
- 配置：`application-dev.yml` / `application-prod.yml` 新增 `gis.device-pull-scheduler.*` 开关。
- 凭据存储：沿用 `auth_config` 的既有明文形态（与 `gis.geoserver.password`、`mqtt.client.password` 等同级别），**不做字段级加密**，因此不改动 `mybatis-encryptor` 配置、不给实体加注解、不引入 `ruoyi-common-encrypt` 依赖。种子脚本只建配置骨架、`auth_config` 留空，口令由管理员在接入配置页录入一次，避免凭据随脚本进入版本库。
- 前端（`nanda-gis-web`）：新增 `src/views/gisControl/water-quality-monitoring/`，接通 `largeScreen/content/main/special.vue` 的「水质监测」入口，扩展 `src/api/gis/monitor-data`。
- 数据量：1 分钟采集 49 站点 × 6 指标 ≈ 42 万条读数/天；历史走 TDengine，`gis_monitor_data_latest` 仅 49×6=294 行常驻。接入配置需关闭原始报文留存，避免 `gis_device_raw_data` 出现同量级增长。
- 外部依赖：目标平台为县级政务系统，无 SLA；1 分钟轮询频率已确认按现状执行，使用既有 `jkq` 账号，不另申请专用账号。
- 权限：复用既有 `gis:monitorData:latest` / `gis:monitorData:history` 权限码，无新增权限。
- 预警：保留告警评估链路，本期不配置阈值（`min_value`/`max_value` 留空），后续按排放限值补配即生效。
