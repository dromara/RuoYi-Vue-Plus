# nanda-gis 项目长期记忆

## 模块与依赖
- `ruoyi-gis` 与 `ruoyi-system` **互不依赖**，都只依赖 `ruoyi-api`（`org.dromara.system.api.*`）。
- **跨模块 SPI / 共享契约必须放 `ruoyi-api`**；通用枚举与工具放 `ruoyi-common-core`。
- 栈：JDK 21 编译目标、MyBatis 3.5.19（`Reflector` 支持 record，mapper 可用 `#{point.field}` / `${point.field}`）、MyBatis-Plus 3.5.17。

## 构建与测试
- `./mvnw` **无执行权限** → 用系统 `mvn`（3.9.16）或 `sh mvnw`。
- 父 pom 默认 `maven.test.skip=true`，跑测试必须显式 `-Dmaven.test.skip=false`。
- surefire 按 `@Tag` 过滤 → **新测试必须打 `@Tag("local")` + `@Tag("dev")`**，否则不执行。
- 单模块编译/测试要带 `-am`（仓库里没 install 过同级 jar）：
  - `mvn -o -pl <模块> -am test-compile -Dmaven.test.skip=false -Pdev`
  - `... test -Dmaven.test.skip=false -Pdev -Dtest='XxxTest' -DfailIfNoTests=false -Dsurefire.failIfNoSpecifiedTests=false`
- 测试风格：JUnit5 + AssertJ + Mockito；`*PolicyTest` / `*ContractTest` 放 `src/test/java/org/dromara/<module>/`，Service 单测放 `.../service/`。

## 数据库与 SQL
- MySQL 8 主库；`script/sql/` 基础脚本，`script/sql/update/YYYY-MM-DD-描述.sql` 增量脚本。
- 增量脚本必须**幂等**（`information_schema` + `set @sql / prepare / execute / deallocate`，参考 `2026-07-14-gis-attachment-url-ossid.sql`）。
- 逻辑删除列统一 `del_flag char(1) default '0'`，未删除即 `del_flag='0'`。
- dev 库 `jdbc:mysql://192.168.1.171:3306/nanda_gis`（root/`muniu@2022`）；Redis 同在 `192.168.1.171:6379` db0（`muniu@2022`）。
- ⚠️ `sys_dict_data` **没有 `del_flag` 列**，别照搬业务表的过滤条件。

## 字典（GIS）
- **协议类型在项目里是两套字典，极易踩**：
  - `gis_device_protocol_type` —— 「监测设备」页（`gis_monitor_device.protocol_type`）、地图弹窗模拟器；
  - `gis_device_access_protocol` —— 「设备接入配置」「设备原始数据」页（`gis_device_access_config.protocol_type`）。
  新增一种协议**两处都要加**，只加一套的表现是「某个页面下拉框选不到」。
- 新增设备品牌/型号时，`gis_device_brand` / `gis_device_model` 也要同步补字典，
  否则「监测设备」「设备指标配置」页的品牌/型号下拉框选不到（数据能插进去，但界面选不了）。
- ⚠️ **字典缓存永不过期**：`CacheNames.SYS_DICT = "sys_dict"` 无 TTL 后缀 →
  Redis 里是个 **hash，字段名 = dictType**。直接改 SQL **界面看不到**，必须：
  ① 管理端「字典管理 → 刷新缓存」（`DELETE /system/dict/type/refreshCache`，等价 `DEL sys_dict`），或
  ② 手工 `HDEL sys_dict <dictType>` 精准驱逐，或 ③ 重启后端。
  前端另有 pinia `useDictStore` 缓存 → 清完后端后浏览器还需**整页刷新**。

## 前端（nanda-gis-web）
- **独立 git 仓库**（自带 `.git`），提交/看 diff 需 `cd nanda-gis-web`。
- 单测 `npx vitest run --dom <路径>`；类型检查 `npx vue-tsc --noEmit --skipLibCheck`。
- **既有失败基线（2026-09-15，`git stash` 已复现，勿误判为回归）**：`vue-tsc` **210** 项报错（存量 `src/views/workflow/**` 等，只看新增文件）；`vitest run --dom` 全量 **469 通过 / 3 失败**（固定为 global-search、enterprise-schema、detail-by-code 三个用例）。
- 格式化先 `npx eslint --fix` 再 `npx prettier --write`；⚠️ `eslint --fix` 会顺改全文件（import 顺序等），超长存量文件（如 `largeScreen/.../tables/index.tsx`）需手工回退无关 diff。
- `*-search.vue` 统一 `defineExpose({ getValues, resetFields })` + `useTableQuery(searchFormRef, tableRef)`。
- 列表导出走 `useBlobExport(api)`；**导出文件名前端拼**（后端 `ExcelBuilder` 只写 `{uuid}_{sheetName}.xlsx`）。
- 跨视图共享的纯逻辑放 `views/gisControl/_shared/*.ts`（SFC 的 `<script setup>` 内不允许 `export`），单测放 `_shared/__tests__/`。
- vxe-table + `withDefaultVxeGridOptions`（返回 `reactive()`）：动态列需**赋新数组**才触发 `watch(()=>props.columns)` → `loadColumn`，原地 push 无效；`VxeGridProps['columns']` 为可选类型需 `NonNullable<>` 收窄；`proxyConfig.ajax.query` 返回 `{rows,total}` 即走全局 response 映射。
- 图表用 `@/components/echarts`（已按需注册），无现成共享图表组件，需自建薄封装。
- 时间串 `yyyy-MM-dd HH:mm:ss` **禁止 `new Date(x).toISOString()`**（会转 UTC 造成 8 小时偏移），保留原字符串。
- ⛔ **`largeScreen/content/main/tables/index.tsx` 的地图打点/定位（`flyToPoint`）是禁改区**（用户明确要求）。改该文件前先问，别自作主张加「无坐标就不打点」之类的防御；同文件各面板（PFK/LLJC/YWJC/SZJC/BZJC/SZWZ…）须保持一致的调用模式。
  - `flyToPoint(list, type, idField, subType)` 数组分支：2D 自己会跳过 `lat/lng == null`，3D 不跳。
  - 单对象分支：只 `layer.getGraphicById(info_T[idField])` 查找并飞行，**不新建点位**；但 `info_map.value = info_T` 会被右侧详情面板消费 → **必须传字段完整的设备原对象，不能传精简行**。

## 提交约定
- 两个仓库、两个分支：主仓库 `gis-v1.0.0`（`nanda-gis`），前端 `gis-v2.0.0`（`nanda-gis-web`）。
- 提交信息中文 + Conventional Commits（`feat(gis): …`），主变更与工具脚本分两个 commit。

## openspec 流程
- `openspec/changes/<change-id>/`：`proposal.md` / `design.md` / `tasks.md` / `specs/<capability>/spec.md`。
- 收尾跑 `openspec validate <change-id> --strict` + `git diff --check`；`tasks.md` 实现后回填勾选并如实记录偏差。

## OSS 引用关系（2026-09-11）
- 全系统引用 `sys_oss.oss_id` 仅 4 处：`gis_attachment.oss_id`、`gis_attachment.thumbnail_oss_id`、`gis_layer.oss_id`、`sys_user.avatar`。
- **新增保存 ossId 的业务列必须新增/扩展 `OssReferenceContributor`**，否则文件会被误判无引用而误删。
- `sys_oss.ext1`（bizType/refType/refId/isTemp）是弱绑定，**不可**用于引用判定。

## GIS 监测数据链路（2026-09-15）
统一三层模型，全在 `ruoyi-modules/ruoyi-gis` 的 `org.dromara.gis`；**新增监测数据源一律复用，不要另建专用表族**。

| 层次 | 表 | 要点 |
|---|---|---|
| 站点 | `gis_monitor_device` | `device_code` 为设备自然键；`device_type` 是**逗号分隔多值** |
| 因子 | `gis_device_metric_config` | 按 `device_brand` + `device_model` + `metric_code` 匹配（同型号共用一组指标） |
| 数据 | `gis_monitor_data_latest`(MySQL) + `gis_monitor_data_history`(TDengine) | |
| 接入配置 | `gis_device_access_config` | `access_mode`/`protocol_type`/`auth_type`/`auth_config`/`collect_interval`/`timeout_seconds`/`retry_count` |
| 采集任务 | `gis_device_collect_task` | `device_id` **not null**（一设备一任务），`collect_mode` 含 `PULL` |

- 统一写入口 `IGisMonitorDataWriteService.write()`：校验设备与指标 → SpEL 换算 → 原始报文 → TDengine 历史 → `latest` upsert（按 `collectTime` 比新旧）→ 设备采集时间 → 预警评估。
- `source_field` 匹配（`GisMetricSourceFieldIndex`）由 HTTP / MQTT / HJ212 三通道共用，新通道直接复用，不要重写取值逻辑。
- 被动入站通道：HTTP 上报 / MQTT 订阅 / HJ212 TCP。**主动拉取**（2026-09-15 新增）：`pull/IGisDevicePullAdapter` + `GisDevicePullAdapterRegistry`（按 `protocol_type` 选适配器）+ `GisDevicePullExecutor`（扫描到期任务 → **按 `access_config_id` 分组，每组只 `fetch` 一次** → 按 `device_code` 扇出）+ `scheduler/GisDevicePullScheduler`；首个适配器 `pull/pmc/GisPmcPullAdapter`（全椒县污染源平台，ASP.NET WebForms）。
- ⚠️ `report_log_enabled` 与 `history_enabled` 都是**反向语义**（`0`=是，`1`=否），极易写反。
- 数据源：`master`(MySQL) + `tdengine`（`jdbc:TAOS-WS://…:6041`，lazy，**真在用**）。TDengine 历史表**按设备分子表**，**不能与 MySQL 关联** → 按设备类型/企业筛历史数据须先在 MySQL 解析出 `device_code` 集合，再在 TDengine 用 `in (...)`。
- ⚠️ **切库铁律（2026-09-15 踩过）**：`@DS("tdengine")` **必须搭配 `@Transactional(propagation = Propagation.NOT_SUPPORTED)`** 才在事务内生效。原因：`@Transactional` 开启时把主库连接按「路由数据源对象」绑定到线程，之后同线程的 `getConnection` 一律拿回这根连接，`@DS` 的 ThreadLocal 栈被无视 → TDengine 的 SQL 静默发给 MySQL，报 **`Unknown database 'gis'`（MySQL 的措辞，可据此区分不是 TDengine 的连接问题）**。
  - 正确范式：`GisTdengineMonitorDataHistoryStore` / `GisMonitorDataHistoryTaosService`（两个注解都在）。
  - **TDengine 的 Mapper 只允许这两处引用**，其余地方一律注入 `GisTdengineMonitorDataHistoryStore` 读历史；由 `GisTdengineMapperAccessPolicyTest` 守着。
  - 教训来源：`GisWarningEvaluateServiceImpl` 直连 Taos Mapper 查「连续上升」窗口，而它在 `write()` 的事务里 → 有该规则的指标（当时是 COD）**100% 写入失败**。
- 定时任务：`snail-job.enabled: false`（dev 未启用）→ 用 Spring `@Scheduled` + `@ConditionalOnProperty`（范式 `scheduler/GisDeviceHealthStatusScheduler.java`）；通道开关统一挂 `gis.*`（`gis.mqtt.enabled` / `gis.hj212.enabled` / `gis.device-pull-scheduler.enabled`）。
- 查询 BO 已支持 `device_type`（`GisMonitorDataLatestBo` / `GisMonitorDataHistoryBo`），逗号分隔多值 → **用 `find_in_set`，不要用 `=`**。
- 前端：大屏入口 `views/gisControl/largeScreen/content/main/special.vue` 的 `check()` 把 `{id,type,title,table,map}` 写进 `checkMapStore`，内容由 `largeScreen/content/main/tables/index.tsx` 的 `tabItem[id]` 渲染（`table: true` 走该 map）；`views/gisControl/monitor-data/index.vue` 是通用监测数据页（最新/历史 Tab）。

## `auth_config` 与字段加密（2026-09-15）
- 消费方 `hj212/service/GisHj212AccessConfigResolver.java`：`auth_type=NONE` 时**不读该字段**；`PASSWORD` 时按 `{"password":"…"}` 取密码，与报文 `PW` **明文逐字节比对**（`MessageDigest.isEqual`）。
- 存量 `HJ212_2017_TCP` 为 `auth_type='NONE'`、`auth_config=NULL`；仓库里的 `123456789` 是 `GisHj212DeviceSimulator.PASSWORD`（测试报文用），**不是配置密码**。
- 字段级加密设施：`ruoyi-common-encrypt` 的 `@EncryptField` + `MybatisEncryptInterceptor`/`MybatisDecryptInterceptor`，开关 `mybatis-encryptor.enable`（**当前 false**）。
  - ⚠️ `mybatis-encryptor.algorithm` 默认值是 `BASE64`（只是编码，不是加密）→ 启用必须显式改 AES/SM4 并配 `password` 密钥。
  - ⚠️ 解密按**查询结果实际类型**取注解字段 → `selectVo*` 场景注解要加在 **VO** 上（写入路径加在实体上）。
  - 全仓业务表尚无使用，仅 demo `TestDemoEncrypt`。
- **`Constants.ENCRYPT_HEADER = "ENC_"` 前缀机制**：`encrypt` 对已带前缀的值原样返回（不重复加密）；`decrypt` 对不带前缀的值原样返回 → 开启加密对存量明文零影响，但存量明文**不会自动加密**，需重新保存才落密文。
- **种子 SQL 无法触发加密**（拦截点在 MyBatis 入参）→ **凭据不能写进种子脚本**，`auth_config` 留空由管理端录入。
- `EncryptorAutoConfiguration.validateEncryptorProperties` 已有启动校验，密钥为空直接抛异常，不静默降级；对称密钥长度：AES 16/24/32 位、SM4 固定 16 位。
- `api-decrypt`（`@ApiEncrypt` + `CryptoFilter`）是**传输层**加解密，与落库加密无关；`EncryptUtils` 提供 `encryptByAes/decryptByAes/encryptBySm4/decryptBySm4` 可复用。

## 已知既有失败（2026-09-15，非新改动引入）
`mvn -o -pl ruoyi-modules/ruoyi-gis -am test -Dmaven.test.skip=false -Pdev` 全量约 969 项 → **7 失败 + 1 错误**：
`GisDeptParkFieldPolicyTest`×2、`GisMqttCommentPolicyTest`、`GisPipelineExcelImportPolicyTest`×2、`GisRelationObjectVoPolicyTest`、`GisControlReplyRuleEvaluatorTest`、`GisPhase3ControllerPolicyTest`。
→ 判断回归用「与上表比对」，不要要求全绿。

> 坑：`GisTdengineSqlPolicyTest.historyMapperXmlParsesAndBuildsBoundSql` 会用 MyBatis 真实渲染 `GisMonitorDataHistoryTaosMapper.xml` 的 SQL 并断言字面量；**改该 XML 的 where 片段必须同步改测试**，否则表现为「超出基线的第 8 个失败」。断言要贴合 MyBatis 渲染形态：`<foreach>` 产出 `device_code in ( ? , ? )`（带空格），不是 `(?,?)`。
