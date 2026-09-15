# nanda-gis 项目长期记忆

## 架构与依赖
- `ruoyi-gis` 与 `ruoyi-system` 互不依赖，都只依赖 `ruoyi-api`（`org.dromara.system.api.*`）。
- **跨模块 SPI / 共享契约放 `ruoyi-api`**；通用枚举与工具放 `ruoyi-common-core`。
- 栈：JDK 21、MyBatis 3.5.19（支持 record，mapper 可用 `#{point.field}`）、MyBatis-Plus 3.5.17。

## 构建与测试
- `./mvnw` **无执行权限** → 用系统 `mvn`（3.9.16）或 `sh mvnw`。
- 父 pom 默认 `maven.test.skip=true` → 跑测试必须显式 `-Dmaven.test.skip=false`。
- surefire 按 `@Tag` 过滤 → **新测试必须打 `@Tag("local")` + `@Tag("dev")`**。
- 单模块要带 `-am`：
  `mvn -o -pl <模块> -am test -Dmaven.test.skip=false -Pdev -Dtest='XxxTest' -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false`
- 测试风格：JUnit5 + AssertJ + Mockito；`*PolicyTest`/`*ContractTest` 放 `src/test/java/org/dromara/<module>/`，Service 单测放 `.../service/`。

## 数据库与 SQL
- MySQL 8 主库；`script/sql/` 基础脚本，`script/sql/update/YYYY-MM-DD-描述.sql` 增量脚本，**必须幂等**（`information_schema` + `prepare/execute`，参考 `2026-07-14-gis-attachment-url-ossid.sql`）。
- 逻辑删除列统一 `del_flag char(1) default '0'`。
- dev 环境：MySQL `192.168.1.171:3306/nanda_gis`、Redis `192.168.1.171:6379` db0、TDengine `192.168.1.171:6041`（均 root/`muniu@2022`）。
  - TDengine 可直连实测：`curl -u 'root:muniu@2022' -d "select ..." http://192.168.1.171:6041/rest/sql`。⚠️ 必须用 `-d`，`--data-urlencode` 会编码坏 SQL。
- ⚠️ `sys_dict_data` **没有 `del_flag` 列**，别照搬业务表过滤条件。

## 字典（GIS）与缓存
- 协议类型是**两套字典**：`gis_device_protocol_type`（监测设备页、地图弹窗模拟器）vs `gis_device_access_protocol`（设备接入配置、设备原始数据页）。新增协议**两处都要加**。
- 新增品牌/型号要同步补 `gis_device_brand` / `gis_device_model` 字典，否则界面下拉框选不到。
- ⚠️ **字典缓存永不过期**：`CacheNames.SYS_DICT="sys_dict"` 在 Redis 是 hash（field = dictType）。改 SQL 后界面不生效，必须「刷新缓存」（`DELETE /system/dict/type/refreshCache`＝`DEL sys_dict`）或 `HDEL sys_dict <dictType>` 或重启；前端另有 pinia `useDictStore` → 还需**整页刷新**。

## 前端（nanda-gis-web）
- **独立 git 仓库**，提交/看 diff 需 `cd nanda-gis-web`。
- 单测 `npx vitest run --dom <路径>`；类型检查 `npx vue-tsc --noEmit --skipLibCheck`。
- **既有失败基线（2026-09-15，stash 已复现，勿误判回归）**：`vue-tsc` **210** 项报错（存量 `src/views/workflow/**` 等）；`vitest run --dom` 全量 **469 通过 / 3 失败**（global-search、enterprise-schema、detail-by-code）。
- 格式化先 `npx eslint --fix` 再 `npx prettier --write`；⚠️ `eslint --fix` 会顺改全文件 import 顺序，超长存量文件（`largeScreen/.../tables/index.tsx`）需手工回退无关 diff。
- 请求走 `alovaInstance`（`@/utils/http`），全局 `timeout: 10_000`；**单接口可用 method config 覆盖 `timeout`**（如 `{ params, timeout: 30_000 }`）。
- `*-search.vue` 统一 `defineExpose({ getValues, resetFields })` + `useTableQuery(searchFormRef, tableRef)`；列表导出走 `useBlobExport(api)`，**导出文件名前端拼**（后端只写 `{uuid}_{sheetName}.xlsx`）。
- 跨视图共享纯逻辑放 `views/gisControl/_shared/*.ts`（`<script setup>` 内不能 `export`），单测放 `_shared/__tests__/`。
- vxe-table + `withDefaultVxeGridOptions`（返回 `reactive()`）：动态列需**赋新数组**才触发 `loadColumn`；`proxyConfig.ajax.query` 返回 `{rows,total}` 即走全局映射。默认 `pageSize: 10`、`pageSizes: [10,20,30]`。
- 图表用 `@/components/echarts`（已按需注册），无共享图表组件，需自建薄封装。
- 时间串 `yyyy-MM-dd HH:mm:ss` **禁止 `new Date(x).toISOString()`**（UTC 偏移 8 小时）。
- ⛔ **`largeScreen/content/main/tables/index.tsx` 的地图打点/定位（`flyToPoint`）是禁改区**，改前先问；各面板（PFK/LLJC/YWJC/SZJC/BZJC/SZWZ…）须保持一致的调用模式。数组分支 2D 自动跳过 `lat/lng==null`、3D 不跳；单对象分支只查找不新建点位，且 `info_map` 必须传**字段完整的设备原对象**。

## 提交与 openspec
- 两个仓库两个分支：主 `gis-v1.0.0`（nanda-gis）、前端 `gis-v2.0.0`（nanda-gis-web）。
- 提交信息中文 + Conventional Commits（`feat(gis): …`），主变更与工具脚本分两个 commit。
- `openspec/changes/<change-id>/`：`proposal.md` / `design.md` / `tasks.md` / `specs/<capability>/spec.md`；收尾跑 `openspec validate <change-id> --strict` + `git diff --check`，`tasks.md` 实现后回填勾选并如实记录偏差。

## OSS 引用关系（2026-09-11）
- 全系统引用 `sys_oss.oss_id` 仅 4 处：`gis_attachment.oss_id`、`gis_attachment.thumbnail_oss_id`、`gis_layer.oss_id`、`sys_user.avatar`。
- **新增保存 ossId 的业务列必须同步 `OssReferenceContributor`**，否则文件会被误判无引用而误删。`sys_oss.ext1` 是弱绑定，**不可**用于引用判定。

## GIS 监测数据链路（2026-09-15）
统一三层模型，全在 `ruoyi-modules/ruoyi-gis` 的 `org.dromara.gis`；**新增监测数据源一律复用，不要另建专用表族**。

| 层次 | 表 | 要点 |
|---|---|---|
| 站点 | `gis_monitor_device` | `device_code` 是设备自然键；`device_type` **逗号分隔多值** |
| 因子 | `gis_device_metric_config` | 按 `device_brand`+`device_model`+`metric_code` 匹配（同型号共用一组指标） |
| 数据 | `gis_monitor_data_latest`(MySQL) + `gis_monitor_history`(TDengine 超级表) | |
| 接入配置 | `gis_device_access_config` | `access_mode`/`protocol_type`/`auth_type`/`auth_config`/`collect_interval`/`timeout_seconds`/`retry_count` |
| 采集任务 | `gis_device_collect_task` | `device_id` **not null**（一设备一任务），`collect_mode` 含 `PULL` |

- 统一写入口 `IGisMonitorDataWriteService.write()`：校验设备与指标 → SpEL 换算 → 原始报文 → TDengine 历史 → `latest` upsert（按 `collectTime` 比新旧）→ 设备采集时间 → 预警评估。
- `source_field` 匹配（`GisMetricSourceFieldIndex`）由 HTTP / MQTT / HJ212 共用，新通道直接复用，不要重写取值逻辑。
- 入站通道：HTTP 上报 / MQTT 订阅 / HJ212 TCP。**主动拉取**：`pull/IGisDevicePullAdapter` + `GisDevicePullAdapterRegistry`（按 `protocol_type` 选）+ `GisDevicePullExecutor`（扫描到期任务 → 按 `access_config_id` 分组只 `fetch` 一次 → 按 `device_code` 扇出）+ `scheduler/GisDevicePullScheduler`；首个适配器 `pull/pmc/GisPmcPullAdapter`（全椒县污染源平台，ASP.NET WebForms）。
- ⚠️ `report_log_enabled` 与 `history_enabled` 都是**反向语义**（`0`=是，`1`=否），极易写反。
- 数据源 `master`(MySQL) + `tdengine`（lazy，真在用）。`gis_monitor_history` 是**超级表**，tags 只有 `device_code`/`metric_code`，子表按该二元组哈希命名（`gis_mh_<24hex>`，310 张）；`enterprise_id`/`target_type`/`target_id`/`dept_id`/`data_status`/`source_type` 都是**普通列，不是 tag**。不能与 MySQL 关联 → 按设备类型/企业筛历史须先在 MySQL 解析出 `device_code` 集合，再在 TDengine 用 `in (...)` 走标签剪枝。
- ⚠️ **切库铁律**：`@DS("tdengine")` 必须搭配 `@Transactional(propagation = NOT_SUPPORTED)` 才在事务内生效（否则主库连接按路由对象绑线程，TDengine SQL 静默发给 MySQL，报 `Unknown database 'gis'`）。正确范式：`GisTdengineMonitorDataHistoryStore` / `GisMonitorDataHistoryTaosService`；**TDengine Mapper 只允许这两处引用**，其余一律注入 `GisTdengineMonitorDataHistoryStore`，由 `GisTdengineMapperAccessPolicyTest` 守着。
- ⚠️ **TDengine 排序铁律（2026-09-15 实测）**：`order by <ts> desc` 走倒序扫描（1800 万行取 limit 10 仅 0.12s）；**一旦追加次级排序键**（原 `order by collect_time desc, history_id desc`）退化为全量排序 → **6.1s**。`GisMonitorDataHistoryTaosMapper.xml` 的 `selectHistory` 已去掉次级键，**勿补回**。
- 定时任务：`snail-job.enabled: false`（dev 未启用）→ 用 `@Scheduled` + `@ConditionalOnProperty`（范式 `scheduler/GisDeviceHealthStatusScheduler.java`）；通道开关统一挂 `gis.*`（`gis.mqtt.enabled` / `gis.hj212.enabled` / `gis.device-pull-scheduler.enabled`）。
- ⚠️ **采集间隔有两处 `collect_interval`，只有任务那处生效，单位是秒**：
  - **生效**：`gis_device_collect_task.collect_interval`（秒）——`GisDevicePullExecutor#finish` 用 `now.plusSeconds(task.collect_interval)` 推进 `next_collect_time`；`GisDeviceCollectTaskMapper#selectDuePullTasks` 只按 `next_collect_time <= now` 判到期；`DEFAULT_INTERVAL_SECONDS = 60`。调度器每 30s 扫一轮，扫描频率 > 采集频率是安全的。
  - **无效**：`gis_device_access_config.collect_interval` **没有任何服务读取**（`GisDeviceAccessConfig.collectInterval` 只落库 + 回显），改它只影响界面观感；`GisDeviceCollectTaskMapper#selectMinEnabledIntervalByDeviceId` 也是死代码（仅出现在旧 plan 文档里）。
  - 改间隔**不用重启**（每轮扫描重新读库），且**不要动 `next_collect_time`**——本轮排定照旧执行，下一轮自然按新间隔排期，避免与运行中的调度器抢写。
  - 界面标签就是「采集间隔(秒)」，所以 10 分钟 = 600。
- 查询 BO 的 `device_type` 是逗号分隔多值 → 用 `find_in_set`，不要用 `=`。
- 前端：大屏入口 `views/gisControl/largeScreen/content/main/special.vue` 的 `check()` 把 `{id,type,title,table,map}` 写进 `checkMapStore`，内容由 `tables/index.tsx` 的 `tabItem[id]` 渲染；`views/gisControl/monitor-data/index.vue` 是通用监测数据页（最新/历史 Tab），历史 Tab 走 `/gis/monitor-data/history/list` → TDengine，**默认时间范围「今年整年」**。
- ⚠️ **导出隐患（未修）**：`/gis/monitor-data/history/export` → `queryList()` → `queryHistory(bo, codes, 0, null)`，**limit 为 null 时 SQL 不带 limit** → 默认整年范围会把千万行一次性拉进 JVM，有 OOM 风险，待加行数上限。

## `auth_config` 与字段加密（2026-09-15）
- 消费方 `hj212/service/GisHj212AccessConfigResolver.java`：`auth_type=NONE` 时**不读**该字段；`PASSWORD` 时按 `{"password":"…"}` 取密码，与报文 `PW` **明文逐字节比对**。
- 存量 `HJ212_2017_TCP` 为 `auth_type='NONE'`/`auth_config=NULL`；仓库里的 `123456789` 是 `GisHj212DeviceSimulator.PASSWORD`（测试报文用），**不是配置密码**。
- 字段级加密：`ruoyi-common-encrypt` 的 `@EncryptField` + `MybatisEncryptInterceptor`/`MybatisDecryptInterceptor`，开关 `mybatis-encryptor.enable`（**当前 false**）。
  - ⚠️ `mybatis-encryptor.algorithm` 默认值是 `BASE64`（只是编码）→ 启用必须显式改 AES/SM4 并配 `password` 密钥。
  - ⚠️ 解密按**查询结果实际类型**取注解字段 → `selectVo*` 场景注解加在 **VO** 上（写入路径加在实体上）。
  - `Constants.ENCRYPT_HEADER="ENC_"` 前缀机制：对存量明文零影响，但存量明文**不会自动加密**，需重新保存才落密文。
  - **种子 SQL 无法触发加密**（拦截点在 MyBatis 入参）→ **凭据不能写进种子脚本**，`auth_config` 留空由管理端录入。
  - 对称密钥长度：AES 16/24/32 位、SM4 固定 16 位；`EncryptorAutoConfiguration` 启动有校验，密钥为空直接抛异常，不静默降级。
- `api-decrypt`（`@ApiEncrypt` + `CryptoFilter`）是**传输层**加解密，与落库加密无关；`EncryptUtils` 提供 `encryptByAes/decryptByAes/encryptBySm4/decryptBySm4` 可复用。

## 已知既有失败（2026-09-15，非新改动引入）
`mvn -o -pl ruoyi-modules/ruoyi-gis -am test -Dmaven.test.skip=false -Pdev` 全量约 969 项 → **7 失败 + 1 错误**：
`GisDeptParkFieldPolicyTest`×2、`GisMqttCommentPolicyTest`、`GisPipelineExcelImportPolicyTest`×2、`GisRelationObjectVoPolicyTest`、`GisControlReplyRuleEvaluatorTest`、`GisPhase3ControllerPolicyTest`。
→ 判断回归用「与上表比对」，不要要求全绿。

> 坑：`GisTdengineSqlPolicyTest.historyMapperXmlParsesAndBuildsBoundSql` 会用 MyBatis 真实渲染 `GisMonitorDataHistoryTaosMapper.xml` 的 SQL 并断言字面量；**改该 XML 的 where/order 片段必须同步看它**，否则表现为「超出基线的第 8 个失败」。断言要贴合渲染形态：`device_code in ( ? , ? )`（带空格），不是 `(?,?)`。另 `everyTdengineDatePredicateUsesQuotedDateHandler` 断言「同时含 `collect_time` 与 `#{` 的行」共 14 行且都带 typeHandler。
