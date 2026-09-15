## 1. 测试约束（先行）

- [x] 1.1 新增 `GisDevicePullAdapterRegistryTest`：按 `protocol_type` 选中适配器、无匹配时返回空/受检异常、多适配器候选时优先级确定
- [x] 1.2 新增 `GisDevicePullExecutorTest`：同一 `access_config_id` 下 N 个任务只触发一次适配器 `fetch`、读数按 `device_code` 扇出到对应设备、未匹配站点计入 `PARTIAL_SUCCESS`、`next_collect_time` 按 `collect_interval` 推进
- [x] 1.3 新增 `GisPmcPullAdapterTest`：登录报文构造（密码 Base64、验证码字段一致）、`__VIEWSTATE`/`__EVENTVALIDATION` 回传、数据表解析、平台错误页识别、空表与缺列容错；用离线 HTML fixture，不联网
- [x] 1.4 新增 `GisPmcSampleTimeSupportTest`（原计划名为 `GisPmcCollectTimeTest`）：`2026/9/15 10:54:00` 解析为 `LocalDateTime`、脏值不抛异常且不丢记录、平台时钟偏移校准
- [x] 1.5 扩展 `GisDeviceCollectTaskServiceImplTest`：`runOnce` 改为真实执行后，任务不存在/非 PULL 任务/平台故障/成功四种结果的状态与时间戳断言
- [x] 1.6 扩展监测数据查询测试（`GisMonitorDataDeviceTypeQueryTest`）：`deviceType` 过滤命中与不命中、与其他条件组合

## 2. 数据模型与种子数据

- [x] 2.1 `GisDeviceProtocolTypeEnum` 新增协议取值（污染源在线监测平台），含 `code`/`info` 与 `isValid` 覆盖
- [x] 2.2 新增幂等增量脚本 `script/sql/update/2026-09-15-gis-water-quality-pull-acquisition.sql`：沿用 `insert ... select ... where not exists(...)` 的既有幂等写法，且**不使用 delete 重插**（避免抹掉运维后续补录的字段）
- [x] 2.3 种子 1 条 `gis_device_access_config`：`access_mode=PLATFORM`、新增协议取值、`endpoint_url` 指向平台、`auth_type=PASSWORD`、`auth_config` **留空**、`collect_interval=60`、`report_log_enabled='1'`
- [x] 2.4 明确凭据**不进种子脚本**并写入脚本注释：口令由管理员在接入配置页录入一次，与既有 `HTTP_GENERIC_JSON` / `HJ212_2017_TCP` 两条配置的做法一致，避免凭据随脚本进入版本库
- [x] 2.5 种子 6 条 `gis_device_metric_config`：同一 `device_brand`+`device_model`，`metric_code` 为 `FLOW`/`COD`/`NH3N`/`TOC`/`PH`/`TP`，`source_field` 用平台表头原文，`unit` 按实时数据视图口径（流量 `l/s`），`display_order` 与页面列序一致
- [x] 2.6 6 条指标配置的 `min_value`/`max_value` **留空**（本期不配置预警阈值），`warning_enabled` 保持默认，确认留空即不产生超标告警
- [x] 2.7 种子 49 条 `gis_monitor_device`：`device_type` 含 `WATER_QUALITY`、`device_brand`/`device_model` 与 2.5 一致、`access_config_id` 指向 2.3、`device_code` 按 `(企业编码, 排放口)` 规则生成、`protocol_type` 与 2.1 一致、`report_log_enabled='1'`、`address` 记排放口名
- [x] 2.8 `longitude`/`latitude` **本期置空**（已确认后续由运维补录），在脚本注释中标注该字段待补
- [x] 2.9 种子 49 条 `gis_device_collect_task`：`collect_mode=PULL`、`collect_interval=60`、`access_config_id` 指向 2.3、`enabled='0'`
- [x] 2.10 用现有抓取工具导出 49 个站点清单，校对种子数据条数与 `device_code` 唯一性（应为 45 个企业编码、4 个双排放口企业、49 条设备）
- [x] 2.11 确认 49 个站点的 `device_brand`/`device_model` 与 2.5 的指标配置完全一致，否则 `write()` 会因「设备指标配置不存在或未启用」拒绝写入
- [x] 2.12 新增 `tools/gen_water_quality_seed_sql.py` 从真实站点清单生成脚本，避免手写 49 条出错；生成器与产出脚本保持同步
- [x] 2.13 新增 `GisWaterQualitySeedSqlPolicyTest`：守住「凭据不出现」「全部判重新增且不 delete 业务表」「站点/任务/指标数量」「任务 device_id 与站点一一对应」四点

## 3. 拉取适配器 SPI 与执行器

- [x] 3.1 新增 `IGisDevicePullAdapter`（`supports` + `fetch`）与 `GisDevicePullContext`、`GisDevicePullReading`（设备编码、指标 `source_field` 键值、采样时间、原始内容摘要）
- [x] 3.2 新增 `GisDevicePullAdapterRegistry`，按接入配置的 `protocol_type` 选适配器（参考既有 `GisMqttAdapterRegistry` / `GisDeviceControlAdapterRegistry` 的写法保持范式一致）
- [x] 3.3 新增 `GisDevicePullExecutor`：扫描到期任务 → 按 `access_config_id` 分组 → 每组单次 `fetch` → 按 `device_code` 扇出 → 逐指标调用 `IGisMonitorDataWriteService.write`（`sourceType` 用 `HTTP`，`collectTime` 用平台采样时间）
- [x] 3.4 扇出时复用既有「按 `source_field` 匹配指标配置」机制，不重复实现取值逻辑
- [x] 3.5 实现 D8 的失败分级：平台错误页不重试、会话失效重登一次、未匹配站点计 `PARTIAL_SUCCESS` 并写 `remark`
- [x] 3.6 逐任务回写 `last_collect_time`、`next_collect_time`、`last_result_status`

## 4. 调度器与配置

- [x] 4.1 新增 `GisDevicePullScheduler`，`@Scheduled(fixedDelayString="${gis.device-pull-scheduler.fixed-delay:30000}")` + `@ConditionalOnProperty` 开关，范式对齐 `GisDeviceHealthStatusScheduler`
- [x] 4.2 `application-dev.yml` / `application-prod.yml` 的 `gis:` 下新增 `device-pull-scheduler`（`enabled` 默认 `false`、`fixed-delay` 默认 `30000`）
- [x] 4.3 `GisDeviceCollectTaskServiceImpl.runOnce` 改为调用执行器真实采集，替换当前只回写时间戳的空壳；保留「任务不存在」的既有异常语义

## 5. 污染源平台适配器

- [x] 5.1 新增 `GisPmcPullAdapter`（实现 `IGisDevicePullAdapter`），注册为 2.1 新增的协议取值
- [x] 5.2 实现登录：GET 登录页取 `__VIEWSTATE`/`__EVENTVALIDATION` → POST 凭据（密码 Base64、验证码字段两侧填同值）→ 校验 302 与 `.ASPXAUTH` → 访问业务入口页建立会话上下文；`allow_redirects=false` 以获取判定依据
- [x] 5.3 实现会话复用与失效重登：适配器实例持有会话，失效时按 D8 重登一次
- [x] 5.4 实现筛选回传：触发类型与时间类型单选组的 `__doPostBack`，每次回传重新取 `__VIEWSTATE`/`__EVENTVALIDATION` 并带上当前选中值
- [x] 5.5 实现数据表解析：定位内层数据表（要求表头行**直接子单元格**数量足够且首列为「污染企业」）、按表头映射列、排除嵌套表行、表头行不计入数据
- [x] 5.6 实现企业编码提取：从 `href="javascript:OpenDetail('编码','名称')"` 取编码（注意不在 `onclick` 上）
- [x] 5.7 实现平台错误页与未登录识别：`get_text()` **不返回 `<script>` 内容**，判定必须同时检查原始 HTML
- [x] 5.8 凭据从 `auth_config` 的 JSON（`username`/`password`/`sysCode`）读取，沿用既有明文形态；复用 `GisConfig` 中已有的 `RestTemplate` bean，不引入新 HTTP 客户端；超时与重试读 `timeout_seconds`/`retry_count`
- [x] 5.9 只请求污水 + 实时数据；对「废气 + 实时数据」的平台故障不做特殊兼容

## 6. 查询条件扩展

- [x] 6.1 `GisMonitorDataLatestBo` / `GisMonitorDataHistoryBo` 新增 `deviceType` 查询字段
- [x] 6.2 对应 Mapper 查询关联 `gis_monitor_device` 按 `device_type` 过滤（注意 `device_type` 是逗号分隔多值，需匹配包含关系）
- [x] 6.3 确认 `GisMonitorDeviceLatestQueryBo.type` 的既有语义，避免与新增 `deviceType` 语义重叠（`type` 是时间粒度 MINUTE/HOUR/DAY，与设备类型无关，未新增 `deviceType` 到该 BO）

## 7. 前端水质监测专题

- [x] 7.1 扩展 `src/api/gis/monitor-data`：查询参数补 `deviceType`，补充按设备分组最新值的调用（`monitorDataDevicesLatest` → `/gis/monitor-data/devices/latest`）
- [x] 7.2 新增 `src/views/gisControl/water-quality-monitoring/`：站点 × 指标最新值矩阵（`vxe-table` + `withDefaultVxeGridOptions`），列按 `display_order` 排列
- [x] 7.3 站点行内下钻：单站点历史趋势（复用 `/gis/monitor-data/device/{deviceId}/history`）
- [x] 7.4 展示数据状态（`latest.data_status`）异常高亮，并展示每站点最后采集时间以暴露掉数
- [x] 7.5 搜索表单按既有 `*-search.vue` + `defineExpose({ getValues, resetFields })` + `useTableQuery` 范式
- [x] 7.6 接通大屏 `largeScreen/content/main/special.vue` 的「水质监测」入口（当前为 `table: true` 无 `fn`），对齐同类入口的既有接线方式
- [x] 7.7 本期**不含地图落点**（经纬度置空）；页面不依赖坐标，后续补录坐标后再评估加点位图层

> 矩阵构造逻辑抽到 `_shared/water-quality-matrix.ts`（纯函数 + 单测），管理专题页与大屏面板共用，
> 保证两处对「无数据 vs 零值」「异常状态」「掉数」的判定完全一致。

## 8. 验证

- [x] 8.1 运行 `ruoyi-gis` 全部测试。**注意**：仓库既有 7 失败 + 1 错误（见 `.workbuddy/memory/MEMORY.md` 的「已知既有测试失败」），判断是否回归应比对失败清单而非要求全绿
- [x] 8.2 dev 执行种子 SQL 两遍，确认幂等（第二遍无新增、无报错），并确认重跑不会覆盖手工补录的经纬度
      —— 实测列 `站点/指标/任务/接入配置/相关字典` 两遍均为 `49 / 6 / 49 / 1 / 4`，无新增无报错；
      脚本内**不存在 `update` 语句**，`delete` 仅出现在字典（重插前清同名取值），故补录的经纬度/阈值不可能被覆盖
- [ ] 8.3 在接入配置页录入平台账号/口令并保存，确认 `auth_config` 落库内容与录入一致（明文，与既有配置同级）
- [ ] 8.4 验证存量 `HJ212_2017_TCP` 行为不变：`auth_type=NONE`，模拟器上报仍可正常入库
- [ ] 8.5 开启调度器开关，观察至少 10 个采集周期：`last_result_status` 全为 `SUCCESS`、`last_collect_time` 按分钟推进、`gis_monitor_data_latest` 稳定为 294 行、TDengine 历史持续增长
- [ ] 8.6 交叉验证：同一时刻用 `tools/monitor_data_crawler.py` 抓取一次，与库内最新值逐站点比对，确认指标值、采样时间与设备映射一致
- [ ] 8.7 关闭调度器开关后确认不再采集；`runOnce` 手动触发可采集一次
- [x] 8.8 运行 `openspec validate add-water-quality-pull-acquisition --strict`、前端 `npx vue-tsc --noEmit --skipLibCheck`（关注新增文件报错）与 `git diff --check`
- [x] 8.9 回填本文件勾选状态，并如实记录与计划的偏差（含 Open Questions 的最终结论）

> **8.3–8.7 未执行**：这 5 项需要可用的 dev 环境并在服务运行态下观察（录入凭据、HJ212 存量不受影响、
> 开启开关跑 10 个采集周期、与 Python 爬虫交叉验证、关开关确认停采），留给部署后由运维按序执行。
> 8.1、8.2 与 8.8 已在本地跑完。

## 9. 运维交接

- [x] 9.1 在 `tools/README-monitor-data.md` 补充「Java 侧已接入」的说明与两套实现的定位差异（Java 为生产链路，Python 为对照验证工具）
- [x] 9.2 记录平台侧对接信息：账号 `jkq`、采集频率 1 分钟、平台故障组合（废气+实时数据）、数据固有延迟 2–3 分钟
- [x] 9.3 交接 49 个站点的经纬度补录待办，以及预警阈值（`min_value`/`max_value`）的补配方式

---

## 实施偏差记录

| 项 | 计划 | 实际 | 原因 |
|---|---|---|---|
| 1.4 测试类名 | `GisPmcCollectTimeTest` | `GisPmcSampleTimeSupportTest` | 实现类命名为 `GisPmcSampleTimeSupport`，测试跟随实现；覆盖点未变 |
| 1.5 断言场景 | 「设备未匹配」 | 改为「非 PULL 任务」「任务不存在」「平台故障」「成功」 | `runOnce` 改为委派执行器后，「设备未匹配」的处理下沉到执行器，由 `GisDevicePullExecutorTest` 的 `PARTIAL_SUCCESS` 用例覆盖；`runOnce` 侧改为守住委派与异常语义 |
| 6.3 | 待确认 `type` 语义 | 确认 `type` 为时间粒度，`.type` 与 `deviceType` 不重叠 | 未把 `deviceType` 加进 `GisMonitorDeviceLatestQueryBo`；矩阵页改为先按类型取站点再传 `deviceIds`，避免改动已验证的 §6 接口面 |
| 7 前端 | 仅新增专题页 | 抽取 `_shared/water-quality-matrix.ts` 供专题页与大屏共用 | 大屏面板同样需要矩阵与状态判定，抽公共纯函数避免两处口径漂移 |
| 7.6 大屏定位 | 沿用既有 `flyToPoint` | 无坐标时改为提示、不打点 | 本期经纬度有意置空，直接打点会把点位落到 (0,0)；补录坐标后自动生效 |
| 8.1 回归判定 | 期望 7 失败 + 1 错误 | 首轮跑出 **8 失败 + 1 错误**，多出 `GisTdengineSqlPolicyTest` | 该契约测试断言的是旧契约 `device_code = ?`；§6 已把设备维度改为编码集合 `device_code in (...)`，属漏改测试。已把断言更新为新契约，复跑恢复 7 失败 + 1 错误 |
| 5 字典（**漏配，已修**） | 只提「协议类型字典」 | 实际漏了 3 处：`gis_device_access_protocol` 的 `PMC`、`gis_device_brand` 的 `QUANJIAO_EPB`、`gis_device_model` 的 `PMC_PLATFORM` | **协议类型在项目里是两套字典**（`gis_device_protocol_type` 给设备表、`gis_device_access_protocol` 给接入配置表），原脚本只补了前者；品牌/型号则完全漏掉。表现为「数据已入库但管理端下拉框选不到」。已补齐并新增契约测试 `everyValueUsedBySeededRowsHasADictionaryEntry` 防复现 |

### 复跑结论（8.1）

- `ruoyi-gis` 全量 **975 项 / 7 失败 + 1 错误**，失败清单与 `.workbuddy/memory/MEMORY.md` 的既有基线逐条一致，**无回归**。
- 相比基线记录的 912 项，新增 58 项（本期新增/扩展测试，含上线前修订追加 6 项），全部通过：
  `GisPmcPullAdapterTest` 25、`GisDevicePullExecutorTest` 8、`GisPmcCredentialsTest` 8、
  `GisDevicePullAdapterRegistryTest` 6、`GisPmcSampleTimeSupportTest` 5、`GisWaterQualitySeedSqlPolicyTest` 7、
  `GisMonitorDataDeviceTypeQueryTest` 9、`GisDeviceConfigServiceImplTest` 12、
  `GisMonitorDataQueryServiceImplTest` 23、`GisTdengineMonitorDataHistoryStoreTest` 9、
  `GisMonitorHistoryMigrationServiceImplTest` 5、`GisMonitorDeviceServiceImplTest` 20。

### 前端校验结论（8.8）

- `npx vue-tsc --noEmit --skipLibCheck`：210 项报错，与改动前**完全一致**，新增文件 **0 报错**（存量为仓库既有问题）。
- `npx vitest run --dom`：469 通过 / 3 失败。3 个失败用例（`search-panel`、`enterprise-schema`、`detail-by-code`）
  已用 `git stash` 在干净基线上复现，确认是**既有失败**，与本改动无关。
- 新增纯逻辑单测 `water-quality-matrix.test.ts` **21 项全通过**。
- `openspec validate add-water-quality-pull-acquisition --strict` → `Change ... is valid`。
- 两个仓库 `git diff --check` 均无空白字符问题。

---

## 上线前修订（上线后验收反馈）

原始 9 节之外的追加项，均由已部署环境的实际使用反馈驱动。

### R1 新增站点归属与安装日期

- 生成器为站点补 `dept_id = 十潭园区`（原为行政区划节点 `create_dept`）与 `install_date = curdate()`。
- 已入库的 49 行不会被「纯新增」脚本回填 → 新增**只填空值**的回填段（`where <字段> is null`），
  **不覆盖已补录的经纬度**。
- 设备表单 `installDate` 默认今天。
- dev 库验两遍幂等：49/49 归园区、49/49 安装日期=今天、经纬度仍全空（符合本期设计）。

### R2 设备列表「在线优先」排序

`GisMonitorDeviceServiceImpl` 由 `order_by device_id` 改为
`CASE health_status`（ONLINE→OFFLINE→ABNORMAL→FAULT→其它，`ELSE` 收尾，NULL 归入末尾）+ `device_id`。
**不用 MySQL `FIELD()`**：它对未列出的值返回 `0`，会把未知/空状态排到最前。

### R3 采集任务展示优化

- 后端 `GisDeviceCollectTaskVo` 补 `deviceName` / `accessConfigName`（非表字段），
  由 Service 在 `queryById` / `queryPageList` / `queryList` 用 `selectVoByIds` 批量补全
  （不用 `selectVoList`，避免数据权限影响展示名补全）。
- 前端：列表与详情显示名称；新增/编辑表单的 `accessConfigId` 由数字输入改为
  `GisRelationSelector`（`target: deviceAccessConfig`）弹窗选择。

### R4 采集任务不执行的根因（**已定位并处置**）

| 阻塞 | 证据 | 处置 |
|---|---|---|
| 调度器开关关闭 | dev `gis.device-pull-scheduler.enabled = false` | 改为 `true`（prod 保持 `false`，部署后按清单开启） |
| 平台凭据未录 | `auth_config` 为 `NULL`；唯一执行过的任务 `remark` = 「接入配置未录入平台凭据」 | 写入 `{"username":"jkq","password":"…","sysCode":"001"}` |

- 排查时的库内状态：仅 1/49 任务有 `last_collect_time`（`FAILED`，来自手动 `runOnce`），
  其余 48 个 `next_collect_time` 为 `NULL`。
- `selectDuePullTasks` 把 `next_collect_time IS NULL` 视为「从未采集」**立即到期** →
  开关生效后 49 个任务同轮次全部命中，按 `access_config_id` 收成 1 组，**单次抓取 + 扇出**，
  不会退化为 49 次请求。
- ⚠️ 开关是 Spring **启动期**条件（`@ConditionalOnProperty`），**改 yml 必须重启**才生效。
- 已用真实平台验证适配器链路：登录 → 取数 → 解析跑通，**平台 49 行与库内 49 台设备 1:1 零未匹配**
  （验证用临时探针已删除，仓库内无残留）。
