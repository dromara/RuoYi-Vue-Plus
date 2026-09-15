# GIS 监测数据链路（细则）

全在 `ruoyi-modules/ruoyi-gis` 的 `org.dromara.gis`。**新增监测数据源一律复用本模型，不要另建专用表族。**

## 三层模型

| 层次 | 表 | 要点 |
|---|---|---|
| 站点 | `gis_monitor_device` | `device_code` 是设备自然键；`device_type` **逗号分隔多值** → 查询用 `find_in_set`，不要用 `=` |
| 因子 | `gis_device_metric_config` | 按 `device_brand` + `device_model` + `metric_code` 匹配（同型号共用一组指标） |
| 数据 | `gis_monitor_data_latest`(MySQL) + `gis_monitor_history`(TDengine 超级表) | |
| 接入配置 | `gis_device_access_config` | `access_mode`/`protocol_type`/`auth_type`/`auth_config`/`collect_interval`/`timeout_seconds`/`retry_count` |
| 采集任务 | `gis_device_collect_task` | `device_id` **not null**（一设备一任务），`collect_mode` 含 `PULL` |

## 写入与通道

- 唯一写入口 `IGisMonitorDataWriteService.write()`：校验设备与指标 → SpEL 换算 → 原始报文 → TDengine 历史 → `latest` upsert（按 `collectTime` 比新旧）→ 设备采集时间 → 预警评估。
- `source_field` 匹配（`GisMetricSourceFieldIndex`）由 HTTP / MQTT / HJ212 共用，新通道直接复用，**不要重写取值逻辑**。
- 入站通道：HTTP 上报 / MQTT 订阅 / HJ212 TCP。
- 主动拉取：`pull/IGisDevicePullAdapter` + `GisDevicePullAdapterRegistry`（按 `protocol_type` 选）+ `GisDevicePullExecutor`（扫描到期任务 → 按 `access_config_id` 分组只 `fetch` 一次 → 按 `device_code` 扇出）+ `scheduler/GisDevicePullScheduler`。首个适配器 `pull/pmc/GisPmcPullAdapter`（全椒县污染源平台，ASP.NET WebForms）。
- ⚠️ `report_log_enabled` 与 `history_enabled` 都是**反向语义**（`0`=是，`1`=否），极易写反。

## TDengine

- 数据源 `master`(MySQL) + `tdengine`（lazy，真在用）。
- `gis_monitor_history` 是**超级表**，tags 只有 `device_code` / `metric_code`，子表按该二元组哈希命名（`gis_mh_<24hex>`）。`enterprise_id`/`target_type`/`target_id`/`dept_id`/`data_status`/`source_type` 都是**普通列，不是 tag**。
- 不能与 MySQL 关联 → 按设备类型/企业筛历史须先在 MySQL 解析出 `device_code` 集合，再在 TDengine 用 `in (...)` 走标签剪枝。
- ⚠️ **切库铁律**：`@DS("tdengine")` 必须搭配 `@Transactional(propagation = NOT_SUPPORTED)` 才在事务内生效（否则主库连接按路由对象绑线程，TDengine SQL 静默发给 MySQL，报 `Unknown database 'gis'`）。正确范式：`GisTdengineMonitorDataHistoryStore` / `GisMonitorDataHistoryTaosService`；**TDengine Mapper 只允许这两处引用**，其余一律注入 `GisTdengineMonitorDataHistoryStore`，由 `GisTdengineMapperAccessPolicyTest` 守着。
- ⚠️ **排序铁律（2026-09-15 实测）**：`order by <ts> desc` 走倒序扫描（1800 万行取 limit 10 仅 0.12s）；**一旦追加次级排序键**（原 `order by collect_time desc, history_id desc`）退化为全量排序 → **6.1s**。`GisMonitorDataHistoryTaosMapper.xml` 的 `selectHistory` 已去掉次级键，**勿补回**。
- 改该 XML 的 where/order 片段必须同步看 `GisTdengineSqlPolicyTest.historyMapperXmlParsesAndBuildsBoundSql`（用 MyBatis 真实渲染 SQL 并断言字面量），否则表现为「超出基线的第 8 个失败」。断言要贴合渲染形态：`device_code in ( ? , ? )`（带空格），不是 `(?,?)`。
- 另 `everyTdengineDatePredicateUsesQuotedDateHandler` 断言「同时含 `collect_time` 与 `#{` 的行」共 14 行且都带 typeHandler。

## 定时任务与采集间隔

- `snail-job.enabled: false`（dev 未启用）→ 用 `@Scheduled` + `@ConditionalOnProperty`（范式 `scheduler/GisDeviceHealthStatusScheduler.java`）；通道开关统一挂 `gis.*`（`gis.mqtt.enabled` / `gis.hj212.enabled` / `gis.device-pull-scheduler.enabled`）。
- ⚠️ **采集间隔有两处 `collect_interval`，只有任务那处生效，单位是秒**：
  - **生效**：`gis_device_collect_task.collect_interval` —— `GisDevicePullExecutor#finish` 用 `now.plusSeconds(task.collect_interval)` 推进 `next_collect_time`；`GisDeviceCollectTaskMapper#selectDuePullTasks` 只按 `next_collect_time <= now` 判到期；`DEFAULT_INTERVAL_SECONDS = 60`。调度器每 30s 扫一轮，扫描频率 > 采集频率是安全的。
  - **无效**：`gis_device_access_config.collect_interval` **没有任何服务读取**（只落库 + 回显）；`GisDeviceCollectTaskMapper#selectMinEnabledIntervalByDeviceId` 是死代码。
  - 改间隔**不用重启**（每轮扫描重新读库），且**不要动 `next_collect_time`**。界面标签就是「采集间隔(秒)」，10 分钟 = 600。

## `auth_config` 与字段加密

- 消费方 `hj212/service/GisHj212AccessConfigResolver.java`：`auth_type=NONE` 时**不读**该字段；`PASSWORD` 时按 `{"password":"…"}` 取密码，与报文 `PW` **明文逐字节比对**。
- 存量 `HJ212_2017_TCP` 为 `auth_type='NONE'`/`auth_config=NULL`；仓库里的 `123456789` 是 `GisHj212DeviceSimulator.PASSWORD`（测试报文用），**不是配置密码**。
- 字段级加密：`ruoyi-common-encrypt` 的 `@EncryptField` + `MybatisEncryptInterceptor`/`MybatisDecryptInterceptor`，开关 `mybatis-encryptor.enable`（**当前 false**）。
  - ⚠️ `mybatis-encryptor.algorithm` 默认值是 `BASE64`（只是编码）→ 启用必须显式改 AES/SM4 并配 `password` 密钥。
  - ⚠️ 解密按**查询结果实际类型**取注解字段 → `selectVo*` 场景注解加在 **VO** 上（写入路径加在实体上）。
  - `Constants.ENCRYPT_HEADER="ENC_"` 前缀机制：对存量明文零影响，但存量明文**不会自动加密**，需重新保存才落密文。
  - **种子 SQL 无法触发加密**（拦截点在 MyBatis 入参）→ **凭据不能写进种子脚本**，`auth_config` 留空由管理端录入。
  - 对称密钥长度：AES 16/24/32 位、SM4 固定 16 位；`EncryptorAutoConfiguration` 启动有校验，密钥为空直接抛异常，不静默降级。
- `api-decrypt`（`@ApiEncrypt` + `CryptoFilter`）是**传输层**加解密，与落库加密无关；`EncryptUtils` 提供 `encryptByAes/decryptByAes/encryptBySm4/decryptBySm4` 可复用。

## 预警规则现状（2026-09-15）

- 表 `gis_warning_rule`：`rule_scope`(METRIC_DATA/DEVICE_STATUS)、`metric_code`、`condition_type`、`threshold_value`/`threshold_min`/`threshold_max`、`duration_minutes`、`rise_value`、`warning_level`(LEVEL_1/2/3)、`warning_type`、`enabled`、`content_template`。
- `condition_type` 枚举 9 种：`GT`/`LT`/`OUT_OF_RANGE`/`CONTINUOUS_EXCEEDED`/`DURATION_EXCEEDED`/`OFFLINE`/`FAULT`/`CONTINUOUS_RISING`/`DATA_ABNORMAL`。
- 评估入口 `GisWarningEvaluateServiceImpl.evaluateMonitorData()`，由 `GisMonitorDataWriteServiceImpl` 第 93 行在 **MySQL 事务内按单点同步触发**；`GisWarningRuleCacheService` 用 `@Cacheable(GIS_WARNING_RULE, key='metric:'+metricCode)`。
- **实际只实现了** `GT`/`LT`/`OUT_OF_RANGE`/`DATA_ABNORMAL`（单点比对）+ `CONTINUOUS_RISING`（按 `durationMinutes` 回看窗口，要求逐点不下降 + 总升幅 ≥ `riseValue`，可选叠加 `thresholdValue`）。`CONTINUOUS_EXCEEDED`/`DURATION_EXCEEDED` 落到 default 分支（不命中），`OFFLINE`/`FAULT` 走设备状态链路。
- 去重仅 `CONTINUOUS_RISING` 用 `GisWarningRecordMapper#selectOpenByRuleAndDeviceMetric`（无未闭环记录才新建）。
- **无自动恢复/闭环**：全模块搜不到 `setCloseTime` / `CLOSED` / `recover` 相关代码，记录不会自动关闭。
- **无任何统计阈值推导**：搜不到 MAD / 1.4826 / quantile / P95 / 众数 相关实现。
- 未闭环状态集合：`PENDING`/`PROCESSING`/`PROCESSED`（`FALSE_POSITIVE`、`CLOSED` 视为已终结）。
- 前端已齐备可复用：规则配置 `views/gisControl/warning-rule/`（CRUD 表单 + 字典下拉 `_shared/options.ts`）、记录处置 `views/gisControl/warning-record/`（含批量处置弹窗）、地图弹窗 `map-popup-simulator/map-popup-warning-records.vue`。

## 监测数据页

- 大屏入口 `views/gisControl/largeScreen/content/main/special.vue` 的 `check()` 把 `{id,type,title,table,map}` 写进 `checkMapStore`，内容由 `tables/index.tsx` 的 `tabItem[id]` 渲染。
- `views/gisControl/monitor-data/index.vue` 是通用监测数据页（最新/历史 Tab），历史 Tab 走 `/gis/monitor-data/history/list` → TDengine，**默认时间范围「今年整年」**。
- ⚠️ **导出隐患（未修）**：`/gis/monitor-data/history/export` → `queryList()` → `queryHistory(bo, codes, 0, null)`，**limit 为 null 时 SQL 不带 limit** → 默认整年范围会把千万行一次性拉进 JVM，有 OOM 风险，待加行数上限。
