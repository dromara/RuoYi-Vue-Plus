# GIS 三期进度台账

> 本文档是 GIS 三期的阶段进度台账，用于维护实时监测、预警闭环、看板汇总、视频通道和远程控制底座的任务状态、待确认事项和验收记录。
>
> 详细设计和实施步骤保留在 `docs/superpowers/specs` 与 `docs/superpowers/plans`，本页只做台账和索引。
> 所有跨阶段或不明确属于某一期的设计变更，统一记录到 [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md)。

## 使用规则

- 每次新增、调整或撤销需求时，先或同步更新 [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md)。
- 每次完成一个可验收任务时，同步更新“任务台账”的状态、提交和验证结果。
- 每次出现影响实现方向的取舍时，先判断是否为全局设计决策；全局决策写入 [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md)，仅影响三期执行的事项写入本台账。
- 每次有设备、协议、平台账号、视频服务、通知渠道、部署联调或产品确认问题时，追加到“待确认事项”。
- 状态统一使用：✅ 已完成、🔄 进行中、⏸️ 暂缓、⚠️ 待确认、❌ 未开始。

## 文档索引

| 类型 | 文档 | 说明 |
| --- | --- | --- |
| 需求 | [三期需求拆解](../../requirements/gis-realtime-warning-dashboard-phase3.md) | 实时监测、预警闭环、看板指挥、视频联动和远程控制完整三期范围 |
| 设计 | [三期实时监测与预警全量底座设计](../specs/2026-07-15-gis-phase3-monitoring-foundation-design.md) | 本轮用户确认采用方案 3：先实现全量业务表、后端接口和汇总口径，真实设备协议接入后续补适配器 |
| 计划 | [三期实时监测与预警底座实施计划](../plans/2026-07-15-gis-phase3-monitoring-foundation.md) | 将三期全量底座拆成 SQL/枚举、配置 CRUD、监测写入、设备状态、预警闭环、视频控制、看板汇总和文档复盘 |
| 前端设计 | [三期前端后台管理设计](../specs/2026-07-15-gis-phase3-frontend-admin-design.md) | 用户确认方案 A：只实现后台管理页和 API 接入，不建设大屏，不修改真实一张图 |
| 前端计划 | [三期前端后台管理实施计划](../plans/2026-07-15-gis-phase3-frontend-admin.md) | 按字典/API、配置类页面、监测数据、预警处置、后台看板和文档验收拆分 |
| 真实设备接入设计 | [SCJ-RTU01 HTTP 设备接入设计](../specs/2026-07-20-gis-scj-rtu01-http-adapter-design.md) | 真实设备文档确认 `/data/upload`、ACK、设备编号和指标字段映射；当前 SCJ 已收口为通用 HTTP JSON 上报链路 |
| 真实设备接入设计 | [HJ 212-2017 TCP 设备接入设计](../specs/2026-08-17-gis-hj212-2017-tcp-access-design.md) | 标准 TCP 长连接，使用 Netty、properties 监听配置、可选 PW 校验，首期接收实时/分钟/小时/日数据 |
| 计划 | [HJ 212-2017 TCP 设备接入实施计划](../plans/2026-08-17-gis-hj212-2017-tcp-access.md) | 按配置与 SQL、协议编解码、Netty 拆包、业务写入、服务生命周期、TCP 回环和文档验收分步实施 |
| 设计 | [GIS MQTT 设备接入与控制设计](../specs/2026-08-18-gis-mqtt-device-access-and-control-design.md) | 独立 EMQX、共享订阅、Topic 适配、统一监测写入和控制 Outbox 闭环 |
| 计划 | [GIS MQTT 设备接入与控制实施计划](../plans/2026-08-18-gis-mqtt-device-access-and-control.md) | 按运行配置、领域模型、协议适配、上报消费、认证状态和控制闭环分步实施 |
| 计划 | [设备上报异常记录实施计划](../plans/2026-07-21-gis-device-raw-data-exception-records.md) | 复用 `gis_device_raw_data` 记录 HTTP 上报早期异常，并新增后台只读展示页面 |
| 计划 | [多品牌指标作用域映射实施计划](../plans/2026-07-21-gis-device-metric-scope-mapping.md) | 指标配置支持设备、接入配置、品牌和型号作用域，解决不同品牌字段含义冲突 |
| 设计 | [预警规则按指标编码匹配设计](../specs/2026-07-22-gis-warning-rule-metric-only-design.md) | 预警规则只按标准指标编码匹配，规则不再配置对象类型、对象 ID 或设备类型 |
| 设计 | [设备在线离线 Spring 定时刷新设计](../specs/2026-07-22-gis-device-online-offline-scheduler-design.md) | 设备超过 1 分钟无监测数据视为离线，先用普通 Spring 定时任务批量刷新 |
| 计划 | [设备在线离线 Spring 定时刷新实施计划](../plans/2026-07-22-gis-device-online-offline-scheduler.md) | 固定 60 秒阈值，新增批量刷新服务和 GIS 调度组件 |
| 设计 | [预警记录批量处置与模板变量修复设计](../specs/2026-07-23-gis-warning-record-batch-process-and-template-context-design.md) | 预警记录统一批量处置接口和内容模板上下文补齐 |
| 计划 | [预警记录批量处置与模板变量修复实施计划](../plans/2026-07-23-gis-warning-record-batch-process-and-template-context.md) | 批量处置后端接口、前端弹窗和模板变量回归验证 |
| 全局变更 | [GIS 全局设计变更记录](../GIS-DESIGN-CHANGES.md) | 所有阶段、所有模块的设计变更统一入口 |

## 总体状态

| 方向 | 状态 | 当前结论 | 主要限制 |
| --- | --- | --- | --- |
| 后端 | ✅ 已完成 | 已完成三期表结构/枚举、配置管理 CRUD、监测数据统一写入、设备状态、预警闭环、视频控制记录和看板汇总接口 | 真实设备、视频平台、通知渠道和控制网关尚未接入 |
| 前端 | ✅ 已完成 | 已完成三期后台管理页、三期 API、字典接入和后台式监测看板；不建设大屏，不修改真实 GIS 一张图 | 全量 typecheck 仍受非 GIS/workflow 既有基线阻塞，三期验收使用聚焦测试、聚焦 ESLint、三期路径 typecheck 过滤和静态边界扫描 |
| 联调 | ⚠️ 待确认 | 设备到场前通过手工/模拟数据入口验证业务逻辑 | 真实协议、采集频率、认证方式和设备字段映射需设备到场后确认 |
| 验收 | ✅ 通过 | JDK 25 三期 9 个目标测试类 29 个测试通过，`ruoyi-gis` 主代码编译和静态检查通过 | 本轮验收不包含真实设备、真实视频平台、通知渠道或控制网关联调 |
| 真实设备接入 | ✅ 已完成 | HTTP JSON 与 HJ 212-2017 标准 TCP 长连接均已完成，并提供独立 HJ212 设备模拟器用于持续上报联调 | 本期 HJ 212 只接收实时、分钟、小时、日数据，不实现平台主动反控；真实设备兼容差异仍需现场联调 |

## 任务台账

| 阶段 | 任务 | 任务说明 | 设计/计划 | 实现提交 | 验证记录 | 状态 |
| --- | --- | --- | --- | --- | --- | --- |
| 三期底座 | 第 1 步设计 | 确认三期首轮采用全量底座方案：设备接入配置、指标配置、采集任务、监测数据、设备状态、预警、通知、视频通道、控制指令和监测汇总后端接口 | [设计](../specs/2026-07-15-gis-phase3-monitoring-foundation-design.md) / [GIS-CHANGE-0066](../GIS-DESIGN-CHANGES.md) | `470082e85` | 文档自检通过 | ✅ 已完成 |
| 三期底座 | 实施计划 | 将全量底座拆分为数据库/枚举、配置 CRUD、监测写入、状态日志、预警闭环、视频控制记录、看板汇总和验证复盘 | [计划](../plans/2026-07-15-gis-phase3-monitoring-foundation.md) | `ccd92e69c` | 计划自检通过 | ✅ 已完成 |
| 数据库与字典 | 表结构与菜单权限 | 新增三期业务表、枚举字典、菜单和按钮权限 SQL | [计划 Task 1](../plans/2026-07-15-gis-phase3-monitoring-foundation.md) | `fe57bb49c` | `GisPhase3SqlPolicyTest,GisPhase3EnumPolicyTest` 3 个测试通过；`git diff --check` 通过 | ✅ 已完成 |
| 配置管理 | 接入配置、指标配置、采集任务 | 后端 CRUD、测试连接记录和无设备采集任务运行记录 | [计划 Task 2](../plans/2026-07-15-gis-phase3-monitoring-foundation.md) | `4a2b1535d` | `GisDeviceConfigServiceImplTest,GisPhase3ControllerPolicyTest` 相关目标测试通过 | ✅ 已完成 |
| 监测数据 | 统一写入服务 | 手工/模拟数据写入、原始数据、历史数据、最新数据、设备最新采集时间和预警计算入口 | [计划 Task 3](../plans/2026-07-15-gis-phase3-monitoring-foundation.md) | `b2481647d`、`c62dbe13e` | `GisMonitorDataWriteServiceImplTest,GisPhase3ControllerPolicyTest` 5 个测试通过；`GisPhase3SqlPolicyTest` 2 个测试通过；`git diff --check` 通过 | ✅ 已完成 |
| 设备状态 | 状态日志与人工标记 | 设备健康状态刷新、人工标记和状态变化留痕 | [计划 Task 4](../plans/2026-07-15-gis-phase3-monitoring-foundation.md) | `753128310` | `GisDeviceStatusServiceImplTest,GisPhase3ControllerPolicyTest` 相关目标测试通过 | ✅ 已完成 |
| 预警闭环 | 规则、记录和处置 | 预警规则 CRUD、规则计算、预警记录、处置记录和通知日志 | [计划 Task 5](../plans/2026-07-15-gis-phase3-monitoring-foundation.md) | `460af3010` | `GisWarningServiceImplTest,GisPhase3ControllerPolicyTest` 相关目标测试通过 | ✅ 已完成 |
| 视频控制 | 视频通道和控制指令 | 视频通道维护、播放地址配置返回、云台请求记录、远程控制指令记录和状态流转 | [计划 Task 6](../plans/2026-07-15-gis-phase3-monitoring-foundation.md) | `08e7ade84` | `GisVideoControlServiceImplTest,GisPhase3ControllerPolicyTest,GisPhase3SqlPolicyTest` 相关目标测试通过 | ✅ 已完成 |
| 监测汇总 | 看板后端接口 | 设备统计、预警统计、预警趋势、设备状态、排水排行、实时动态和地图态势接口 | [计划 Task 7](../plans/2026-07-15-gis-phase3-monitoring-foundation.md) | `5d14e2da5` | `GisDashboardServiceImplTest,GisPhase3ControllerPolicyTest` 相关目标测试通过 | ✅ 已完成 |
| 前端后台 | 方案 A 设计与计划 | 明确三期前端只做后台管理闭环，不建设大屏，不修改真实一张图 | [前端设计](../specs/2026-07-15-gis-phase3-frontend-admin-design.md) / [前端计划](../plans/2026-07-15-gis-phase3-frontend-admin.md) / [GIS-CHANGE-0067](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 文档自检通过 | ✅ 已完成 |
| 前端后台 | 字典、API 和页面 | 新增三期字典、API 模块、共享 CRUD 后台页、8 个业务管理页和后台式监测看板 | [前端计划](../plans/2026-07-15-gis-phase3-frontend-admin.md) | 本轮待提交 | `pnpm exec vitest run --dom src/views/gisControl/phase3/__tests__/phase3-contract.test.ts` 5 个测试通过；三期相关路径 ESLint 通过；三期路径 typecheck 过滤无诊断；前端 `git diff --check` 通过；旧 adapter/地图/大屏边界扫描无输出 | ✅ 已完成 |
| 真实设备接入 | SCJ-RTU01 HTTP 适配器设计 | 读取真实 POST JSON 文档，确认 `/data/upload`、ACK、设备编号和指标字段映射口径 | [设计](../specs/2026-07-20-gis-scj-rtu01-http-adapter-design.md) / [GIS-CHANGE-0082](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 文档自检通过 | ✅ 已完成 |
| 真实设备接入 | 通用 HTTP JSON 上报实现 | 固定设备上传入口、通用 JSON 解析、指标映射和统一监测写入调用；SCJ-RTU01 不保留专用 adapter | [计划](../plans/2026-07-20-gis-scj-rtu01-http-adapter.md) / [GIS-CHANGE-0082](../GIS-DESIGN-CHANGES.md) / [GIS-CHANGE-0088](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisGenericHttpJsonUploadAdapterTest,GisPhase3ControllerPolicyTest,GisMonitorDataWriteServiceImplTest` 目标测试通过；`git diff --check` 通过 | ✅ 已完成 |
| 真实设备接入 | 上报异常记录和后台展示 | JSON 解析失败、无 adapter、adapter 异常和设备不存在等上报问题统一记录到 raw，并提供设备上报记录页面 | [计划](../plans/2026-07-21-gis-device-raw-data-exception-records.md) / [GIS-CHANGE-0091](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端 `GisDeviceRawDataServiceImplTest,GisHttpDeviceUploadServiceImplTest,GisPhase3ControllerPolicyTest,GisPhase3SqlPolicyTest` 目标测试通过；前端 `device-raw-data` 与 `phase3` 聚焦测试通过 | ✅ 已完成 |
| 真实设备接入 | 多品牌指标作用域映射 | 同一 HTTP JSON 入口下，不同设备、接入配置、品牌或型号可配置不同 `sourceField -> metricCode` 映射 | [计划](../plans/2026-07-21-gis-device-metric-scope-mapping.md) / [GIS-CHANGE-0092](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端覆盖品牌字段冲突、配置作用域校验和 SQL 契约；前端覆盖指标配置作用域字段 | ✅ 已完成 |
| 真实设备接入 | 来源字段路径和指标编码标准化 | 设备原始字段或 JSON 点路径通过 `sourceField` 取值，最终统一写入系统标准 `metricCode` | [GIS-CHANGE-0093](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端覆盖 `DATA.A -> VT` 点路径映射，并通过门面服务模拟 A/B/SCJ 三类 JSON 上报；前端三期契约覆盖“来源字段/路径”配置口径 | ✅ 已完成 |
| 真实设备接入 | 多品牌真实库联调 | 模拟 A/B/C 三台 HTTP JSON 设备，设备编码和采集时间字段统一为顶层 `ST/TT`，上报指标字段和嵌套结构不同但统一落 17 个标准指标 | [GIS-CHANGE-0094](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 真实 MySQL 复核三台设备各 `raw=1/history=17/latest=17`，raw 状态均为 `SUCCESS`；后端目标测试 `GisGenericHttpJsonUploadAdapterTest,GisHttpDeviceUploadServiceImplTest` 11 个通过 | ✅ 已完成 |
| 真实设备接入 | HJ 212-2017 TCP 接入设计 | 标准 TCP 长连接接收实时、分钟、小时和日数据，完成 Netty 拆包、CRC、MN/PW 认证、污染物映射、一帧一条 raw、统一监测写入和协议应答设计 | [设计](../specs/2026-08-17-gis-hj212-2017-tcp-access-design.md) / [GIS-CHANGE-0117](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 用户已分节确认架构、协议映射、运行配置、认证、异常处理和测试验收范围；占位、矛盾、范围和歧义自检通过 | ✅ 已完成 |
| 真实设备接入 | HJ 212-2017 TCP 接入实施 | 按设计新增 properties、Netty TCP 服务、协议解析与应答、业务适配、枚举字典、SQL 和测试 | [计划](../plans/2026-08-17-gis-hj212-2017-tcp-access.md) | `0cdd2a3a1`、`afb9c09aa`、`caa30ec96`、`61c5c394e`、`7134c3900`、`ea1f83712` | 13 个目标测试类共 90 个测试通过；JDK 25 模块编译和范围扫描通过 | ✅ 已完成 |
| 真实设备接入 | HJ212 独立设备模拟器 | 从 IDE 运行独立 `main`，通过 TCP 长连接按间隔发送有效实时数据并打印脱敏后的 `CN=9014/QnRtn` 应答 | [设计](../specs/2026-08-17-hj212-device-simulator-design.md) / [计划](../plans/2026-08-17-hj212-device-simulator.md) / [GIS-CHANGE-0118](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 模拟器、协议、TCP 回环和生命周期 4 个测试类共 34 个测试通过；`git diff --check` 通过 | ✅ 已完成 |
| 真实设备接入 | HJ212 未配置污染物编码按成功处理 | 平台未配置污染物映射时不判定设备上报失败，raw 保持成功并记录配置提示 | [设计](../specs/2026-08-17-hj212-unconfigured-pollutant-success-design.md) / [计划](../plans/2026-08-17-hj212-unconfigured-pollutant-success.md) / [GIS-CHANGE-0119](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | JDK 25 `GisHj212UploadServiceImplTest` 16 个测试通过；HJ212 非模拟器聚焦回归 7 个测试类 61 个通过；模拟器既有默认密码断言不一致单独记录，不属于本次改动 | ✅ 已完成 |
| 真实设备接入 | HJ212 厂商 CRC16 算法修正 | 按厂商文档的字节注入方式计算 CRC16，使现场设备报文通过服务端校验 | [设计](../specs/2026-08-18-hj212-vendor-crc16-design.md) / [计划](../plans/2026-08-18-hj212-vendor-crc16.md) / [GIS-CHANGE-0120](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 厂商示例 CRC 为 `3480`，现场 277 字节数据段 CRC 为 `8EC1`；JDK 25 HJ212 非模拟器 7 个测试类 62 个测试通过 | ✅ 已完成 |
| 真实设备接入 | MQTT Task 1 运行配置 | GIS MQTT 依赖、`gis.mqtt.*` 配置绑定、默认关闭和条件客户端 Bean | [计划](../plans/2026-08-18-gis-mqtt-device-access-and-control.md) | `817a5f47e` | `GisMqttPropertiesTest,GisPhase3ControllerPolicyTest` 11 个测试通过；ruoyi-common-mqtt 与 ruoyi-gis reactor 编译通过；JDK 25 | ✅ 已完成 |
| 真实设备接入 | MQTT Task 2 领域模型 | Topic/指标/控制映射、入站消息日志、控制 Outbox 和设备回执六类 Entity/BO/VO/Mapper；消息幂等、优先级规则、Outbox 行锁领取和回执 messageId 关联 | [计划 Task 2](../plans/2026-08-18-gis-mqtt-device-access-and-control.md) / [GIS-CHANGE-0122](../GIS-DESIGN-CHANGES.md) | 本轮提交 | `GisMqttSqlPolicyTest,GisPhase3SqlPolicyTest` 13 个测试通过；ruoyi-gis 主代码编译通过；`git diff --check` 通过；JDK 25 | ✅ 已完成 |
| 真实设备接入 | MQTT Task 3 Topic 路由与厂商协议适配器 | 分段 Topic 匹配、设备编码提取、适配器注册、通用 JSON 指标/控制/回执模型和第二厂商报文 fixture | [计划 Task 3](../plans/2026-08-18-gis-mqtt-device-access-and-control.md) / [GIS-CHANGE-0123](../GIS-DESIGN-CHANGES.md) | 本轮提交 | `GisMqttTopicMatcherTest,GenericJsonMqttProtocolAdapterTest` 11 个测试通过；JDK 25 `ruoyi-gis` reactor 聚焦测试通过；`git diff --check` 通过 | ✅ 已完成 |
| 真实设备接入 | MQTT Task 4 上报消费与统一监测写入 | 上报消费入口、原始消息日志服务、设备和适配器校验、消息幂等、失败审计、raw 关联和统一监测数据写入 | [计划 Task 4](../plans/2026-08-18-gis-mqtt-device-access-and-control.md) / [GIS-CHANGE-0124](../GIS-DESIGN-CHANGES.md) | 本轮提交 | `GisMqttTelemetryServiceImplTest,GisMonitorDataWriteServiceImplTest` 15 个测试通过；`git diff --check` 通过；JDK 25 | ✅ 已完成 |
| 真实设备接入 | MQTT Task 5 EMQX 认证、ACL 与设备在线状态 | EMQX HTTP 认证/ACL、设备级 Topic 权限、连接/LWT 状态事件和 MQTT 来源状态日志 | [计划 Task 5](../plans/2026-08-18-gis-mqtt-device-access-and-control.md) / [部署约定](mqtt-emqx-deployment.md) | 本轮提交 | `GisMqttAclServiceTest,GisMqttDeviceStatusConsumerTest,GisMqttTelemetryServiceImplTest` 9 个测试通过；ruoyi-gis 编译通过；`git diff --check` 通过；JDK 25 | ✅ 已完成 |
| 后台展示 | 关联名称和上报记录详情 | 指标配置、设备上报记录和监测数据列表不裸显关键关联主键，监测数据可直接查看对应上报记录详情 | [GIS-CHANGE-0095](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端 `GisDeviceConfigServiceImplTest,GisDeviceRawDataServiceImplTest` 7 个通过；前端 `device-metric-config/device-raw-data/monitor-data` schema 测试 9 个通过；触达路径 typecheck 过滤无诊断 | ✅ 已完成 |
| 后台展示 | 设备指标配置表单交互 | 新增和编辑指标配置时通过选择器选择接入配置；选择监测设备后自动带出设备类型、设备品牌和设备型号 | [GIS-CHANGE-0096](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 前端 `device-metric-config` 与 `_shared/relation-resources` 聚焦测试覆盖；触达路径 typecheck 过滤无诊断 | ✅ 已完成 |
| 实时监控 | 设备监控接口 | 分页获取监控设备列表，并按设备获取实时指标和历史趋势数据 | [设计](../specs/2026-07-21-gis-device-monitor-api-design.md) / [计划](../plans/2026-07-21-gis-device-monitor-api.md) / [GIS-CHANGE-0097](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端目标测试覆盖 Controller 路由权限、设备维度实时数据、历史数据指标和时间范围过滤 | ✅ 已完成 |
| 实时监控 | 监测数据时间粒度 | 设备最新和历史接口通过 `type` 区分分钟值、小时值和日均值，小时/日均从历史表按平均值聚合 | [设计](../specs/2026-07-23-gis-monitor-data-time-type-design.md) / [计划](../plans/2026-07-23-gis-monitor-data-time-type.md) / [GIS-CHANGE-0111](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端目标测试覆盖 Controller 入参、分钟值兼容、小时/日均聚合 Mapper 分支；主代码编译通过 | ✅ 已完成 |
| 实时监控 | 监测数据代码聚合 | 设备最新和历史接口的小时值、日均值不再通过复杂手写 SQL 聚合，改为 Service 代码计算 | [设计](../specs/2026-07-24-gis-monitor-data-java-aggregation-design.md) / [计划](../plans/2026-07-24-gis-monitor-data-java-aggregation.md) / [GIS-CHANGE-0113](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest` 19 个测试通过；17 个 reactor 模块主代码编译通过；`git diff --check` 通过 | ✅ 已完成 |
| 实时监控 | latest 最近桶优化 | 设备最新接口的小时值、日均值先查最新监测表定位最近时间桶，再只查询桶内历史数据 | [设计](../specs/2026-07-24-gis-monitor-data-java-aggregation-design.md) / [GIS-CHANGE-0114](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | `GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest` 20 个测试通过；17 个 reactor 模块主代码编译通过；`git diff --check` 通过 | ✅ 已完成 |
| 预警增强 | 规则按指标编码匹配 | 预警规则不再配置对象类型、对象 ID 和设备类型，指标编码通过设备指标配置弹窗选择；真实上报触发预警时仍补齐业务对象归属 | [设计](../specs/2026-07-22-gis-warning-rule-metric-only-design.md) / [计划](../plans/2026-07-22-gis-warning-rule-metric-only.md) / [GIS-CHANGE-0099](../GIS-DESIGN-CHANGES.md) | 后端 `cd4027be3`、`113cd10cd`；前端仓库 `2b2625de7` | 后端目标测试、前端聚焦测试、类型过滤和前后端 `git diff --check` 通过 | ✅ 已完成 |
| 设备状态 | 在线离线定时刷新 | 设备超过 1 分钟无监测数据刷新为离线，最近 1 分钟有数据刷新为在线；先使用普通 Spring 定时任务自动批量处理 | [设计](../specs/2026-07-22-gis-device-online-offline-scheduler-design.md) / [计划](../plans/2026-07-22-gis-device-online-offline-scheduler.md) / [GIS-CHANGE-0101](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端 `GisDeviceStatusServiceImplTest,GisDeviceHealthSchedulerPolicyTest,GisMonitorDeviceServiceImplTest` 目标测试通过；`ruoyi-gis` 主代码编译和 `git diff --check` 通过 | ✅ 已完成 |
| 预警增强 | 统一规则范围和内容模板 | 预警规则统一支持指标数据和设备状态，设备离线按规则持续分钟触发，预警内容按模板变量渲染，规则页面按条件动态展示阈值字段 | [设计](../specs/2026-07-22-gis-warning-rule-unified-scope-design.md) / [计划](../plans/2026-07-22-gis-warning-rule-unified-scope.md) / [GIS-CHANGE-0102](../GIS-DESIGN-CHANGES.md) | 后端 `2ab5fe435`、`adab9a921`、`8d950ec34`、`bcb06cc0c`；前端仓库 `84b5a6acb` | 后端目标测试、前端聚焦测试、类型过滤和前后端 `git diff --check` 通过 | ✅ 已完成 |
| 设备状态 | 历史离线阈值调整为 20 分钟 | 设备离线阈值曾调整为 20 分钟，默认 30 秒扫描频率保持不变；该口径后续已由 `60cf694ac` 调整为 60 分钟 | [设计](../specs/2026-07-23-gis-device-offline-threshold-20-minutes-design.md) / [计划](../plans/2026-07-23-gis-device-offline-threshold-20-minutes.md) / [GIS-CHANGE-0103](../GIS-DESIGN-CHANGES.md) | `60cf694ac` 后续覆盖 | 历史验收覆盖 19 分钟仍在线、21 分钟离线；现行验收见 `GIS-CHANGE-0116` | ✅ 已被后续口径覆盖 |
| 设备状态 | 60 分钟离线阈值测试对齐 | 生产代码保持 60 分钟离线阈值，旧 20 分钟测试边界改为 59 分钟仍在线、61 分钟离线 | [GIS-CHANGE-0116](../GIS-DESIGN-CHANGES.md) | 生产 `60cf694ac`；测试本轮待提交 | `GisMonitorDeviceServiceImplTest,GisDeviceBindServiceImplTest` 共 27 个测试通过，旧基线失败已收口 | ✅ 已完成 |
| 预警记录 | 批量处置与模板变量修复 | 预警记录页支持勾选多条后选择接收、处置、关闭或误报并一次提交；指标预警内容模板补齐设备、企业和业务对象上下文 | [设计](../specs/2026-07-23-gis-warning-record-batch-process-and-template-context-design.md) / [计划](../plans/2026-07-23-gis-warning-record-batch-process-and-template-context.md) / [GIS-CHANGE-0104](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端 `GisWarningServiceImplTest,GisMonitorDataWriteServiceImplTest` 19 个测试通过；前端 `warning-record-schema.test.ts` 4 个测试通过；触达路径 typecheck 过滤无诊断 | ✅ 已完成 |
| 性能优化 | GIS 后端缓存优化 | 接入配置、指标配置、预警规则、图层基础列表使用可失效缓存；看板和地图周边候选池使用短 TTL 权限安全缓存 | [计划](../plans/2026-07-23-gis-cache-optimization.md) / [GIS-CHANGE-0112](../GIS-DESIGN-CHANGES.md) | 本轮待提交 | 后端目标测试覆盖缓存策略、接入配置/指标配置、预警规则、图层、看板和地图周边候选池；`-am` 测试阶段当前受 common 子模块 Surefire/TestNG 基线影响，本轮目标测试使用不带 `-am` 的 `ruoyi-gis` 模块命令 | ✅ 已完成 |

## 待确认事项

| 编号 | 事项 | 影响 | 负责人 | 当前处理建议 | 状态 |
| --- | --- | --- | --- | --- | --- |
| GIS-P3-Q001 | 真实设备到场时间、设备类型和协议清单 | 影响协议适配器、字段映射和采集频率 | 产品/现场 | 当前先按手工/模拟入口实现业务逻辑，设备到场后补协议适配 | ⚠️ 待确认 |
| GIS-P3-Q005 | SCJ-RTU01 设备 HTTP JSON 接入 | 影响 `/data/upload` 协议适配、字段映射和 ACK 口径 | 产品/现场/开发 | 已确认并收口为通用 HTTP JSON 上报，`ST` 对应设备编号，指标字段通过 `source_field` 映射；未知设备、无指标配置和部分指标失败仍尽量 ACK，并记录原始数据便于联调排查 | ✅ 已确认 |
| GIS-P3-Q002 | 第三方视频平台类型、播放地址获取方式和鉴权方式 | 影响视频播放、录像回放和云台控制真实接入 | 产品/现场 | 当前只维护视频通道和流地址配置，不调用真实平台 | ⚠️ 待确认 |
| GIS-P3-Q003 | 短信、邮件、企业微信、钉钉等通知渠道配置 | 影响通知日志是否能真实发送 | 产品/运维 | 当前先记录通知日志，第三方发送后续单独接入 | ⚠️ 待确认 |
| GIS-P3-Q004 | 远程控制对象和网关能力 | 影响二次认证、参数校验、指令下发和回执处理 | 产品/现场 | 当前只记录控制指令，不真实下发 | ⚠️ 待确认 |

## 验收记录

| 日期 | 范围 | 验证命令或方式 | 结果 | 说明 |
| --- | --- | --- | --- | --- |
| 2026-07-15 | 三期全量底座设计 | 文档自检 | ✅ 通过 | 规格文档、全局变更和三期台账已检查临时标记、范围边界、状态口径和文档链接 |
| 2026-07-15 | 三期全量底座实施计划 | 计划自检 | ✅ 通过 | 计划已覆盖设计范围，按 8 个可验收任务拆分，并列出目标测试和最终验证命令 |
| 2026-07-15 | 三期数据库与字典 | `mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest,GisPhase3EnumPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | Task 1 共 3 个测试通过，已提交 `fe57bb49c` |
| 2026-07-15 | 三期配置管理 CRUD | `mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisDeviceConfigServiceImplTest,GisPhase3ControllerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 接入测试和采集任务运行均不连接真实设备，只写入 `NOT_EXECUTED` |
| 2026-07-15 | 三期监测数据统一写入 | `mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisMonitorDataWriteServiceImplTest,GisPhase3ControllerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | Task 3 共 5 个测试通过；手工/模拟入口统一写入原始数据、历史数据和正常最新值，超范围数据不覆盖最新值 |
| 2026-07-15 | 三期设备状态 | `mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisDeviceStatusServiceImplTest,GisPhase3ControllerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 设备健康状态刷新、人工标记和状态日志留痕已覆盖 |
| 2026-07-15 | 三期预警闭环 | `mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest,GisPhase3ControllerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 预警规则计算、重复触发、处置状态流转和通知日志已覆盖 |
| 2026-07-15 | 三期视频控制记录 | `mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisVideoControlServiceImplTest,GisPhase3ControllerPolicyTest,GisPhase3SqlPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 视频播放地址、录像地址、云台支持判断和控制指令记录已覆盖，不下发真实指令 |
| 2026-07-15 | 三期监测汇总接口 | `mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisDashboardServiceImplTest,GisPhase3ControllerPolicyTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 汇总、趋势、状态、排行、实时事件和地图态势接口已覆盖 |
| 2026-07-15 | 三期全量后端目标测试 | `mvn -pl ruoyi-modules/ruoyi-gis -am -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest,GisPhase3EnumPolicyTest,GisPhase3ControllerPolicyTest,GisDeviceConfigServiceImplTest,GisMonitorDataWriteServiceImplTest,GisDeviceStatusServiceImplTest,GisWarningServiceImplTest,GisVideoControlServiceImplTest,GisDashboardServiceImplTest -Dgroups=dev -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 9 个测试类、29 个测试通过，0 失败、0 错误、0 跳过 |
| 2026-07-15 | 三期主代码编译 | `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` | ✅ 通过 | `ruoyi-gis` 及依赖模块主代码编译通过 |
| 2026-07-15 | 三期静态检查 | `git diff --check`、临时标记扫描、`decimal(` 扫描 | ✅ 通过 | `git diff --check` 无输出；生产代码无临时标记；`decimal(` 仅命中既有 `gis_layer_config.opacity`，不属于三期新增表 |
| 2026-07-15 | 三期前端后台管理 | `pnpm exec vitest run --dom src/views/gisControl/phase3/__tests__/phase3-contract.test.ts` | ✅ 通过 | 1 个测试文件、5 个测试通过，覆盖三期字典、API、菜单组件路径、权限动作和地图/大屏边界 |
| 2026-07-15 | 三期前端聚焦 ESLint | `pnpm exec eslint src/views/gisControl/device-access-config src/views/gisControl/device-metric-config src/views/gisControl/device-collect-task src/views/gisControl/monitor-data src/views/gisControl/warning-rule src/views/gisControl/warning-record src/views/gisControl/video-channel src/views/gisControl/control-command src/views/gisControl/dashboard src/views/gisControl/phase3 src/api/gis/device-access-config src/api/gis/device-metric-config src/api/gis/device-collect-task src/api/gis/monitor-data src/api/gis/device-status src/api/gis/warning-rule src/api/gis/warning-record src/api/gis/video-channel src/api/gis/control-command src/api/gis/dashboard` | ✅ 通过 | 三期新增 API 和页面路径无 ESLint 输出 |
| 2026-07-15 | 三期前端类型过滤 | `pnpm exec vue-tsc --noEmit --skipLibCheck --pretty false --ignoreDeprecations 6.0` 后过滤三期路径 | ✅ 通过 | 三期相关路径无诊断；全量仍失败于 workflow 等既有非 GIS 基线 |
| 2026-07-15 | 三期前端边界扫描 | `rg -n "useVbenForm|useVbenVxeGrid|@/adapter/form|@/adapter/vxe-table|gisControl/home|components/map|mars3d|Cesium" <三期路径>` | ✅ 通过 | 生产路径无输出，确认未回退旧 adapter，未触碰真实地图/大屏边界 |
| 2026-07-20 | SCJ-RTU01 HTTP 设备接入 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisScjRtu01UploadServiceImplTest,GisPhase3ControllerPolicyTest,GisMonitorDataWriteServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 3 个测试类、17 个测试通过，覆盖 `/data/upload` 契约、ACK、设备编号匹配、`source_field` 指标映射、异常容忍和统一写入回归 |
| 2026-07-20 | SCJ-RTU01 主代码编译与静态检查 | `mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`、`git diff --check`、临时标记扫描 | ✅ 通过 | 17 个 reactor 模块编译通过；`git diff --check` 无输出；临时标记扫描未命中本次 SCJ 生产代码 |
| 2026-07-21 | 设备上报异常记录 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceRawDataServiceImplTest,GisHttpDeviceUploadServiceImplTest,GisPhase3ControllerPolicyTest,GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`；`pnpm exec vitest run --dom src/views/gisControl/device-raw-data/__tests__/device-raw-data-schema.test.ts src/views/gisControl/phase3/__tests__/phase3-contract.test.ts` | ✅ 通过 | 后端覆盖 raw 查询、设备对象补齐、JSON 解析失败、无 adapter、adapter 异常、Controller 和 SQL 权限；前端覆盖 API、只读页面字段和三期页面契约 |
| 2026-07-21 | 多品牌指标作用域映射 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisGenericHttpJsonUploadAdapterTest,GisDeviceConfigServiceImplTest,GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`；`pnpm exec vitest run --dom src/views/gisControl/phase3/__tests__/phase3-contract.test.ts` | ✅ 通过 | 覆盖同一设备类型下品牌字段冲突、指标配置作用域唯一校验、SQL 字段/索引和前端指标配置作用域字段 |
| 2026-07-21 | 多品牌真实库联调 | 真实 `POST /data/upload` 三份顶层 `ST/TT` 报文；MySQL 查询 `gis_monitor_device/gis_device_metric_config/gis_device_raw_data/gis_monitor_data_history/gis_monitor_data_latest`；`mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisGenericHttpJsonUploadAdapterTest,GisHttpDeviceUploadServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | `品牌A-模拟设备/GIS-SIM-A-001`、`品牌B-模拟设备/GIS-SIM-B-001`、`品牌C-模拟设备/GIS-SIM-C-001` 各 17 条配置；三台设备各 `raw=1/history=17/latest=17`，标准 `metric_code` 全部统一；目标测试 11 个通过 |
| 2026-07-21 | 后台关联名称和上报记录详情 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceConfigServiceImplTest,GisDeviceRawDataServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`；`pnpm exec vitest run --dom src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts src/views/gisControl/device-raw-data/__tests__/device-raw-data-schema.test.ts src/views/gisControl/monitor-data/__tests__/monitor-data-schema.test.ts`；触达路径 typecheck 过滤；双仓库 `git diff --check` | ✅ 通过 | 后端 2 个测试类 7 个测试通过，前端 3 个测试文件 9 个测试通过；全量前端 typecheck 仍失败于既有非本次范围基线 |
| 2026-07-21 | 设备指标配置表单交互 | `pnpm exec vitest run --dom src/views/gisControl/device-metric-config/__tests__/device-metric-config-schema.test.ts src/views/gisControl/_shared/__tests__/relation-resources.test.ts`；触达路径 typecheck 过滤；双仓库 `git diff --check` | ✅ 通过 | 接入配置改为 `GisRelationSelector`，选择监测设备后自动写入 `deviceType/deviceBrand/deviceModel`；无园区字段的接入配置选择资源不展示园区筛选 |
| 2026-07-21 | 设备监控接口 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest,GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`；`git diff --check` | ✅ 通过 | 覆盖设备分页监控入口、设备最新指标、设备历史趋势时间过滤和权限 SQL 契约 |
| 2026-07-22 | 设备最新指标占位补齐 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`；`git diff --check` | ✅ 通过 | 设备维度最新指标接口按配置指标返回完整列表，同一指标编码按设备 ID、品牌+型号、设备类型默认优先级选择配置，缺采集数据的指标保留空值占位；历史接口保持原状 |
| 2026-07-21 | 监测数据重复上报直接入库 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataWriteServiceImplTest,GisPhase3SqlPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 写入服务不再查询历史数据重复；历史表移除 `(device_id, metric_code, collect_time, source_type)` 唯一键，已有库通过 `2026-07-21-gis-monitor-history-no-dedup.sql` 删除旧索引 |
| 2026-07-22 | 预警规则按指标编码匹配 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest,GisMonitorDataWriteServiceImplTest,GisHttpDeviceUploadServiceImplTest,GisPhase3SqlPolicyTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`；`mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`；后端 `git diff --check` 和规则模型旧字段扫描；前端 `pnpm exec vitest run --dom src/views/gisControl/_shared/__tests__/relation-resources.test.ts src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`；前端触达路径 typecheck 过滤；前端 `git diff --check` | ✅ 通过 | 后端 5 个测试类 35 个测试通过，17 个 reactor 模块编译通过；前端 3 个测试文件 12 个测试通过；前端触达路径 typecheck 过滤无诊断 |
| 2026-07-22 | 设备在线离线 Spring 定时刷新 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisDeviceStatusServiceImplTest,GisDeviceHealthSchedulerPolicyTest,GisMonitorDeviceServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`；`mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`；`git diff --check` | ✅ 通过 | 覆盖 60 秒离线阈值、批量刷新只写变化状态、独立 Spring Scheduling 配置和可关闭定时组件；主代码编译通过，静态 diff 检查无输出 |
| 2026-07-23 | 统一预警规则范围和内容模板 | 后端 `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisPhase3SqlPolicyTest,GisWarningServiceImplTest,GisMonitorDataWriteServiceImplTest,GisDeviceStatusServiceImplTest,GisDeviceStatusWarningEvaluateServiceImplTest,GisDashboardServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`；`mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`；`git diff --check`；`rg -n "selectEnabledRules\\(" ruoyi-modules/ruoyi-gis/src/main/java/org/dromara/gis /dev/null`；前端 `pnpm exec vitest run --dom src/views/gisControl/warning-rule/__tests__/warning-rule-schema.test.ts src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts src/views/gisControl/phase3/__tests__/phase3-contract.test.ts`；前端触达路径 typecheck 过滤；前端 `git diff --check` | ✅ 通过 | 后端 6 个测试类 34 个测试通过，17 个 reactor 模块编译通过，旧规则查询方法扫描无匹配；前端 3 个测试文件 11 个测试通过，触达路径 typecheck 过滤无诊断 |
| 2026-07-23 | 历史设备离线阈值调整为 20 分钟 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDeviceServiceImplTest,GisDeviceHealthSchedulerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`；`mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`；`git diff --check` | ✅ 当时通过 | 覆盖 19 分钟未上报仍在线、21 分钟未上报离线；生产阈值后续由 `60cf694ac` 调整为 60 分钟，现行验收见 2026-07-24 记录 |
| 2026-07-23 | 预警记录批量处置与模板变量修复 | 后端 `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisWarningServiceImplTest,GisMonitorDataWriteServiceImplTest -Dsurefire.failIfNoSpecifiedTests=false test`；前端 `pnpm exec vitest run --dom src/views/gisControl/warning-record/__tests__/warning-record-schema.test.ts`；前端触达路径 typecheck 过滤 | ✅ 通过 | 后端 2 个测试类 19 个测试通过；前端 1 个测试文件 4 个测试通过；`warning-record/phase3/shared/api/gis/warning-record` 路径无类型诊断 |
| 2026-07-23 | 监测数据时间粒度接口 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`；`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile` | ✅ 通过 | 后端 2 个测试类 19 个测试通过；17 个 reactor 模块主代码编译通过；`type=MINUTE` 兼容旧行为，`type=HOUR/DAY` 从历史表聚合平均 |
| 2026-07-23 | GIS 后端缓存优化 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisCachePolicyTest,GisDeviceAccessConfigCacheServiceTest,GisDeviceMetricConfigCacheServiceTest,GisWarningRuleCacheServiceTest,GisGenericHttpJsonUploadAdapterTest,GisMonitorDataWriteServiceImplTest,GisWarningServiceImplTest,GisDeviceStatusWarningEvaluateServiceImplTest,GisLayerServiceImplTest,GisDashboardServiceImplTest,GisMapServiceImplTest,GisMapNearbyPolicyTest,GisLayerPreferencePolicyTest -Dsurefire.failIfNoSpecifiedTests=false test` | ✅ 通过 | 13 个目标测试类覆盖缓存策略、设备接入配置、指标配置、预警规则、图层、看板和地图周边候选池；测试阶段不使用 `-am`，避免当前环境 common 子模块 Surefire/TestNG 基线问题 |
| 2026-07-24 | 监测数据时间粒度代码聚合 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`；`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`；`git diff --check` | ✅ 通过 | 后端 2 个测试类 19 个测试通过；17 个 reactor 模块主代码编译通过；设备维度 HOUR/DAY 聚合已从复杂手写 SQL 改为 Service 代码聚合 |
| 2026-07-24 | latest 时间粒度最近桶优化 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisMonitorDataQueryServiceImplTest,GisPhase3ControllerPolicyTest -Dsurefire.failIfNoSpecifiedTests=false test`；`JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -am -DskipTests compile`；`git diff --check` | ✅ 通过 | 后端 2 个测试类 20 个测试通过；17 个 reactor 模块主代码编译通过；latest 的 `HOUR/DAY` 聚合改为先查最新监测表定位时间桶，再查桶内历史数据 |
| 2026-07-24 | 60 分钟离线阈值测试对齐 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -DskipTests=false -Dmaven.test.skip=false -Dtest=GisMonitorDeviceServiceImplTest,GisDeviceBindServiceImplTest -Dgroups=dev test`；`git diff --check` | ✅ 通过 | 修改前 27 个测试中旧 20 分钟断言失败 1 个；改为 59/61 分钟边界后 27 个测试全部通过 |
| 2026-08-17 | HJ212 独立设备模拟器 | `mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisHj212DeviceSimulatorTest,GisHj212ProtocolCodecTest,GisHj212TcpLoopbackTest,GisHj212TcpServerPolicyTest test`；`git diff --check` | ✅ 通过 | 4 个测试类、34 个测试通过，覆盖参数、动态报文、CRC、应答解析、Socket 半包读取、真实 TCP 回环和 Netty 生命周期 |
| 2026-08-18 | HJ212 厂商 CRC16 算法修正 | `JAVA_HOME=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home PATH=/Users/ahao/Library/Java/JavaVirtualMachines/azul-25.0.3/Contents/Home/bin:$PATH mvn -pl ruoyi-modules/ruoyi-gis -Dmaven.test.skip=false -Dtest=GisHj212FrameDecoderTest,GisHj212ServerHandlerTest,GisHj212TcpLoopbackTest,GisHj212TcpServerPolicyTest,GisHj212ProtocolCodecTest,GisHj212AccessConfigResolverTest,GisHj212UploadServiceImplTest test`；`git diff --check` | ✅ 通过 | 7 个测试类、62 个测试通过；厂商文档示例为 `3480`，现场 277 字节数据段为 `8EC1` |

## 后续维护模板

### 新增任务台账模板

```md
| 阶段 | 任务 | 任务说明 | 设计/计划 | 实现提交 | 验证记录 | 状态 |
```

### 新增待确认事项模板

```md
| 编号 | 事项 | 影响 | 负责人 | 当前处理建议 | 状态 |
```
