## Context

`ruoyi-gis` 的监测数据链路已经成型：三层模型（站点/因子/数据）+ 统一写入口 + 多协议适配器。三条既有通道（HTTP 上报、MQTT 订阅、HJ212 TCP 服务）都是**被动入站**——数据自己找上门。本次要接的是一个**外部平台**，数据只能主动去拉，而这条路径目前只搭了骨架没实现：

| 已有资产 | 现状 |
|---|---|
| `gis_device_access_config` | 字段齐备（`access_mode`/`protocol_type`/`endpoint_url`/`auth_type`/`auth_config`/`collect_interval`/`timeout_seconds`/`retry_count`）；`auth_config` 已被 HJ212 通道消费，见下 |
| `gis_device_collect_task` | 字段齐备（`collect_mode` 含 `PULL`、`collect_interval`、`last/next_collect_time`、`last_result_status`），但 `runOnce` 是空壳（只回写时间戳、状态置 `NOT_EXECUTED`） |
| `IGisMonitorDataWriteService.write` | 完整：校验设备与指标配置 → SpEL 换算 → 原始报文留存 → TDengine 历史 → `latest` upsert → 设备采集时间 → 预警评估 |
| `IGisDeviceCollectTaskService` | 只有 CRUD + 空壳 `runOnce`，无执行器、无调度器 |
| 前端大屏「水质监测」 | 入口项存在（`{title:'水质监测', icon:'SZJC.png', table:true}`），未接 `fn` |

目标平台侧的实测事实（已用 `tools/monitor_data_crawler.py` 验证）：

- 污水实时数据视图返回 **49 行 = 45 个企业编码 + 4 个双排放口企业**(`341124001`/`341124002`/`91341124MA8NFFJ812`/`34112432DSWS01`)，`(企业编码, 排放口名)` 恰好 49 个唯一键，**无空编码**。
- 指标 6 项：污水流量(l/s)、COD(mg/l)、氨氮(mg/l)、TOC(mg/l)、PH值(无量纲)、总磷(mg/l)。
- 页面提供的是**「每站点最新一条」**，不是历史序列，所以历史只能靠轮询累积。
- 平台服务器时钟比本机**快约 2 分钟**；实时数据本身另有 **2–3 分钟上报延迟**。
- 「废气 + 实时数据」组合在平台侧约 30s 后返回「您访问的页面不能正常显示，请联系系统管理员。」——平台自身故障。

约束：

- `snail-job.enabled: false`，dev 环境未启用；既有定时任务用 Spring `@Scheduled` + `@ConditionalOnProperty` 开关（见 `GisDeviceHealthStatusScheduler`）。
- `gis.*` 下每个接入通道都有独立开关（`gis.mqtt.enabled`、`gis.hj212.enabled`），本次沿用该范式。
- 数据源为 `master`(MySQL) + `tdengine`(lazy, `jdbc:TAOS-WS://…:6041`)。
- 目标平台是县级政务系统，**无 SLA、无频率承诺**；抓取实现不得依赖浏览器。

## Goals / Non-Goals

**Goals:**

- 用既有三层模型承载本次数据，**不新建水质专用表**。
- 补齐通用「主动拉取」执行能力，使 `PULL` 采集任务从空壳变为可运行；污染源平台只是该能力的一个适配器实现。
- 同一接入配置在同一轮次内**只发起一次远端抓取**，再按设备扇出写入。
- 站点、指标、接入、采集任务全部以幂等 SQL 种子化，可重复执行。
- 水质监测专题页可只展示水质设备，并接通大屏入口。

**Non-Goals:**

- 不做历史回补。平台企业明细页支持时间区间查询（实测单企业单排口一次请求返回流量/COD/氨氮三张表各 161 行），可作为独立变更单独推进。
- 不接废气数据（平台该组合本身故障），不接视频监控、报表类页面。
- 不改动三条被动通道的行为，不改动 `IGisMonitorDataWriteService` 的既有语义。
- 不引入新依赖：HTTP 客户端复用仓库已有的 `RestTemplate`（`GisConfig` 中已声明 bean）。
- 不做站点坐标的自动获取（平台不提供经纬度，见 Open Questions）。

## Decisions

### D1: 复用通用三层模型，不新建水质专用表

站点落 `gis_monitor_device`（`device_type` 含 `WATER_QUALITY`），因子落 `gis_device_metric_config`，数据走 `write()` → `gis_monitor_data_latest` + TDengine。

备选：新建 `gis_water_quality_*` 专用表族。否决原因：会与既有监测数据查询/预警/导出/大屏看板全部脱钩，需要重复实现一遍；而本项目已有的「设备类型 + 指标配置」抽象本来就足以表达水质监测（`GisDeviceTypeEnum` 里 `WATER_QUALITY` 已存在）。

### D2: 协议类型新增取值 + 拉取适配器 SPI，按 `protocol_type` 分发

新增 `IGisDevicePullAdapter`：`supports(accessConfig)` + `fetch(context) → List<PullReading>`；注册表按 `protocol_type` 选适配器。污染源平台以新增的 `PMC` 协议取值注册。

备选一：给 `gis_device_access_config` 加 `adapter_code` 列做更细的分发键。否决原因：`protocol_type` 已经是「一个接入配置 ↔ 一种通讯方式」的自然键，加列属于重复表达；且适配器内部差异可由 `auth_config` 承载。

备选二：做成完全配置驱动（用脚本表达式描述登录与解析流程）。否决原因：该平台的登录链路包含**前端生成的验证码**与 ASP.NET `__VIEWSTATE` 回传链，无法用声明式配置表达；强行抽象会得到一个需要图灵完备表达式的伪通用层。

### D3: 单轮次按 `access_config_id` 收敛为一次抓取

`gis_device_collect_task.device_id` 为 `NOT NULL`，即「一设备一任务」。若执行器逐任务抓取，49 个站点会变成 **49 次请求/分钟**——这是本设计要避免的主要陷阱。

执行器流程：取 `enabled='0' AND collect_mode='PULL' AND (next_collect_time IS NULL OR next_collect_time <= now())` 的任务 → 按 `access_config_id` 分组 → **每组只调用适配器一次** → 把返回的读数按 `device_code` 扇出到组内设备 → 逐任务回写 `last_collect_time`/`next_collect_time`/`last_result_status`。

保留「一设备一任务」而不把任务改成源级，理由：按设备记录采集结果是有价值的（能直接看出哪个站点在掉数），而抓取去重只是执行器的内部细节。

### D4: `collectTime` 取平台的**采样时间**，不取抓取时刻

`write()` 内部用 `collectTime` 做两件有语义的事：`isOlderThanLatest` 比较（跳过迟到的旧数据）和趋势图横轴。若用抓取时刻，则：

- 平台 2–3 分钟的固有延迟会被抹平，趋势图整体右移，且无法反映站点掉数；
- 重复轮询同一采样时刻会因「时间更新」而反复覆盖 `latest`，看不出「数据没更新」。

因此适配器把页面的「采样时间」（形如 `2026/9/15 10:54:00`）解析为 `LocalDateTime` 作为 `collectTime`。**平台采样时间无时区信息，按 `Asia/Shanghai` 处理**，同时用响应头 `Date` 校准平台时钟偏移，仅用于判断数据新鲜度、不参与入库时间。

### D5: 调度用 Spring `@Scheduled` + `gis.*` 开关，不用 SnailJob

`snail-job.enabled: false`，且本能力所需的「任务」语义（间隔、上次/下次时间、结果）已经由 `gis_device_collect_task` 承载，引入 SnailJob 会形成两套任务登记，且 1 分钟频率会在其后台产生大量执行记录。

实现为 `GisDevicePullScheduler`，`@ConditionalOnProperty(prefix="gis.device-pull-scheduler", name="enabled", havingValue="true")`，`fixedDelay` 可取 `gis.device-pull-scheduler.fixed-delay`（默认 30000ms）。调度器只负责**扫描到期任务**；真正的间隔由每个任务的 `collect_interval`（60s）控制，因此扫描频率高于采集频率是安全的（多轮扫描不会重复抓取，因为 `next_collect_time` 已推进）。

### D6: 指标配置按 `(device_brand, device_model)` 覆盖全部站点，`source_field` 用平台表头原文

`write()` 通过 `selectEnabledByBrandModelAndMetricCode(brand, model, metricCode)` 解析指标配置，因此**全部 49 个站点使用同一个品牌 + 型号**，只需 **6 条**指标配置即可覆盖，而非 49×6=294 条。

- `device_brand` = `QUANJIAO_EPB`（来源单位），`device_model` = `PMC_PLATFORM`（接入方式）
- `metric_code` 用规范编码：`FLOW` / `COD` / `NH3N` / `TOC` / `PH` / `TP`
- `source_field` 直接用页面表头原文（`污水流量(l/s)`、`COD(mg/l)`、…），由既有的 `GisMetricSourceFieldIndex` 做匹配——**不需要改解析层**
- `unit` 按实时数据视图的口径（流量为 `l/s`）
- `min_value`/`max_value` 先留空以稳定接入，待确认排放限值后再补（补值会立即改变 `latest.data_status`，属独立决策）

### D7: 关闭原始报文留存

`gis_device_monitor_device.report_log_enabled` 与 `gis_device_access_config.report_log_enabled` 均为**反向语义**（`0`=是，`1`=否）。本场景每分钟 294 条读数，若开启留存，`gis_device_raw_data` 将以 **42 万行/天**增长。

因此两处都置 `1`（否）。`GisReportLogPolicySupport.shouldRecord` 会据此跳过原始报文写入；失败信息改由 `last_result_status` + 采集结果字段承载。

### D8: 失败语义分级，不把平台故障算成自身故障

- **平台错误页**（`不能正常显示`/`请联系系统管理员`）：确定性故障，**不重试**，任务 `last_result_status=FAILED`，`remark` 记录原因。
- **会话失效 / 网络超时**：重新登录一次并重试（复用 `retry_count`），仍失败则 `FAILED`。
- **部分站点未匹配到设备**（平台新增站点、排放口改名）：写入成功的照常写入，任务置 `PARTIAL_SUCCESS`，并在 `remark` 中列出未匹配的 `(企业编码, 排放口)`。

这样「平台挂了」和「我们没配好站点」在运维视图里是可区分的。

### D9: 站点标识用 `(企业编码, 排放口)`，落在 `device_code`

`device_code` 是既有被动通道解析设备的自然键（`selectByDeviceCode`），因此沿用：

- `device_code` = `{pollution_code}`（该企业仅一个排放口时）
- `device_code` = `{pollution_code}_{排放口规范化名}`（多排放口时）

实测 45 个编码中 4 个是双排放口，49 个 `(编码, 排放口)` 唯一。`device_name` 用平台企业名，`address` 记录排放口名。

**已知风险**：平台若重命名排放口会导致 `device_code` 断链。缓解方式是把「未匹配站点」显式记为 `PARTIAL_SUCCESS` 并落 `remark`，让断链**可见**而不是静默丢数；若日后频繁改名，再引入 `(pollution_code, 排放口码)` 映射（平台明细页的 `DpSite` 提供稳定排放口码，可在建站时一次性解析）。

### D10: 接入凭据沿用 `auth_config` 的明文形态，不做字段级加密

`auth_config`（`varchar(2000)`）存放 JSON 凭据，约定为 `{"username":"…","password":"…","sysCode":"001"}`。**端口地址与账号密码不写进代码。**

**结论：不启用字段级加密。** 项目自带 `ruoyi-common-encrypt`（`@EncryptField` + MyBatis 加解密拦截器，开关 `mybatis-encryptor.enable`）本可做到对业务代码透明的密文存储，但经评估后不采用，理由是**收益与代价不成比例**：

- 该能力**只保护一个字段**（本系统仅此一处存第三方平台凭据），而它要求开启一个**全局**拦截器开关、引入新模块依赖、并强制配置对称密钥。密钥缺失时框架会在启动期直接抛异常（`EncryptorAutoConfiguration.validateEncryptorProperties`），意味着**每个开发环境都必须先设好环境变量才能起服务**——为一个低敏感度的县级平台账号付出这个代价不划算。
- 系统内同类凭据（`gis.geoserver.password`、`mqtt.client.password`）本来就是明文配置，单独加密这一处并不构成一致的安全边界。
- 因此沿用 `auth_config` 的既有明文形态，与既有两条接入配置保持一致。

**凭据不进种子脚本。** 种子 SQL 只建配置骨架、`auth_config` 留空，口令由管理员在接入配置页录入一次。这与既有 `HTTP_GENERIC_JSON` / `HJ212_2017_TCP` 两条配置的做法一致，避免平台口令随脚本进入版本库。这一约定由脚本注释与 `GisWaterQualitySeedSqlPolicyTest` 双重守住。

**遗留风险与后续选项：** 明文存储意味着库内可读、有库权限即可见。若后续安全评审要求收紧，可切到以下任一方案（均不影响本变更已落地的其余设计）：

1. **字段级透明加密**：给 `GisDeviceAccessConfig` 与 `GisDeviceAccessConfigVo` 的 `authConfig` 加 `@EncryptField`，并把 `mybatis-encryptor` 设为对称算法。注意两个坑：注解必须**同时加在实体与 VO 上**（`MybatisDecryptInterceptor` 按查询结果的实际类型取注解字段，`selectVo*` 返回的是 VO）；算法**不能沿用默认值 `BASE64`**（那是编码不是加密）。另因 `EncryptorManager` 用的是 `ENC_` 前缀双向幂等，存量明文既不会失效也**不会自动加密**，需重新保存一次才落成密文。
2. **局部加密**：仅在 `auth_config` JSON 内加密 password 值（如 `{"passwordCipher":"…"}`），并抽一个共享凭据解析组件，HJ212 与本适配器都走它。不动全局开关，但要改 HJ212 已上线验证过的解析路径，回归风险更高。

关键约束（无论选哪种）：HJ212 的认证是 `GisHj212AccessConfigResolver.parseConfiguredPassword()` 取 `password` 后与报文 `PW` 做**明文逐字节比对**。任何「库里存密文、读取方不解密」的改动都会直接打断 `auth_type=PASSWORD` 的认证，实施方案时必须让读取方拿到明文。

### D11: 前端按设备类型过滤需要扩展查询条件

`GisMonitorDataLatestBo` / `GisMonitorDataHistoryBo` 均无设备类型字段，`gis_monitor_data_latest` 表也不冗余 `device_type`。因此水质专题页无法只筛水质设备。

选择**扩展查询条件**（在 BO 加 `deviceType`，Mapper 关联 `gis_monitor_device` 过滤）而非冗余列，理由：`device_type` 是设备属性的唯一事实来源，冗余到数据表需要同步维护；过滤场景下 `gis_monitor_device` 只有百量级，关联成本可忽略。

备选：前端先查设备列表再传 `deviceId in (...)`。否决原因：设备量增长后 URL 长度与查询计划都会劣化，且语义应下沉到服务端。

## Risks / Trade-offs

- [Risk] 目标平台无 SLA，可能变更页面结构或策略性阻断我们 → 适配器把「平台错误页」与「解析结果为空」分开报错；`__VIEWSTATE` 回传链、字段名都集中在适配器一处，改版时只改一个类；Python 侧 `tools/monitor_data_crawler.py` 保留为**独立的可用对照实现**，Java 适配器出问题时可用它交叉验证是平台变了还是我们写错了。
- [Risk] 1 分钟轮询对一个县级政务系统可能不被欢迎 → 频率由 `collect_interval` 配置驱动，可随时下调；不做并发抓取（同一接入配置串行）；默认单轮次单请求。
- [Risk] 平台会话被并发挤掉（与其他客户端共用 `jkq` 账号）→ 会话失效按 D8 自动重登一次。已确认沿用 `jkq` 不另申请账号，若后续出现间歇性认证失败，优先怀疑会话互踢。
- [Risk] `auth_config` 明文存储，库权限即可读 → 与系统内既有的 `gis.geoserver.password`、`mqtt.client.password` 同级，未新增安全边界缺口。口令不进种子脚本与版本库；若后续安全评审要求收紧，按 D10 的遗留选项切换到加密方案即可。
- [Risk] `min_value`/`max_value` 留空意味着不产生超标告警，容易被误认为"预警已生效" → 在专题页与文档中明确当前未配置阈值，待确认排放限值后补配。
- [Risk] `PARTIAL_SUCCESS` 被忽略，站点漏采长期无人发现 → 水质专题页展示站点数与最后采集时间，采集任务列表已有 `last_result_status` 列，配合既有设备健康状态调度可暴露。
- [Risk] `latest` 表 294 行 + 每分钟 294 次 `write()` 带来的写放大（含预警评估）→ 1 分钟频率下约 5 次/秒，可接受；若后续降到秒级需改批量写入，属独立优化。
- [Risk] 历史写入量 42 万行/天进 TDengine → 复用既有按设备子表的设计，保留策略由 TDengine 侧管理；本次不新增保留策略，需在 Open Questions 里确认。

## Migration Plan

改动可以拆成「接入」与「展示」两个独立可上线的部分，建议按此顺序：

1. **接入先行**：拉取 SPI + 执行器 + 调度器 + 平台适配器 + 种子 SQL。此时数据已入库，可用既有「监测数据」页面按设备查看，验证正确性。
2. **展示随后**：扩展查询条件 + 水质专题页 + 大屏入口接线。

上线顺序与回滚：

1. 先在 dev 执行种子 SQL（幂等），此时调度器开关**保持关闭**。
2. 打开 `gis.device-pull-scheduler.enabled=true`，观察 `gis_device_collect_task.last_result_status` 与 `last_collect_time`。
3. 确认数据正确后再开前端入口。
4. 回滚：关闭调度器开关即停止采集；种子数据按 `del_flag` 逻辑删除，不需要删表。

## Open Questions

1. **TDengine 历史保留策略与量级确认**：42 万行/天是否符合既有运维容量预期，是否需要配置保留窗口。
2. **预警阈值取值依据**：本期不配阈值（`min_value`/`max_value` 留空），采集与告警评估链路保留。后续补配时，阈值依据是排放标准限值还是平台自身的超标判定口径。
3. **是否需要历史回补？** 平台企业明细页支持时间区间查询，可在本变更上线后作为独立变更补齐历史。
4. **排放口命名稳定性**：是否需要建站时解析平台稳定排放口码（`DpSite`）以替代用名称拼 `device_code`。当前按名称拼接，改名会导致断链，靠 `PARTIAL_SUCCESS` 暴露。

## 已确认事项

- **站点经纬度本期留空**，由运维后续补录；因此水质监测专题**不含地图落点**，只做列表与趋势。
- **沿用既有 `jkq` 账号**，不申请专用采集账号。
- **需要具备配置预警的能力，但本期不配置阈值**：`gis_device_metric_config` 的 `min_value`/`max_value` 与告警评估链路保持不变，留空即不产生告警，后续录入限值即生效。
- **`auth_config` 不做字段级加密**（D10）：沿用既有明文形态，不开启 `mybatis-encryptor` 全局开关、不引入 `ruoyi-common-encrypt` 依赖、不给实体加注解，因此**不需要任何环境变量即可启动**。免除了「每个开发环境必须先配好对称密钥，否则服务起不来」的成本；代价是库内明文可读，已在 Risks 中记录。
- **凭据不进种子脚本**：`auth_config` 留空，口令由管理员在接入配置页录入一次，与既有两条接入配置的做法一致。
- **存量 `HJ212_2017_TCP` 不受影响**：本次不改动 `auth_config` 的存储形态，也不改动 `GisHj212AccessConfigResolver`。该配置为 `auth_type=NONE`、`auth_config=NULL`，认证路径在读取 `auth_config` 之前即返回；即便运行库中被手工改成 `auth_type=PASSWORD` 并存了明文口令，其明文逐字节比对的语义也完全不变。
