# 预警规则与水质报警引擎

## 既有预警引擎（勿改语义）

- 规则表 `gis_warning_rule`；`enabled` / `status` 都是**反向语义**（`0`=启用、`1`=停用）。
  `rule_scope` = `METRIC_DATA` / `DEVICE_STATUS`。
- 触发点：`GisMonitorDataWriteServiceImpl:93` 在**写库事务内按单个点同步**调用
  `GisWarningEvaluateServiceImpl.evaluateMonitorData(vo)`。
- 实际实现的条件类型只有 5 个：`GT` / `LT` / `OUT_OF_RANGE` / `DATA_ABNORMAL` / `CONTINUOUS_RISING`。
  `CONTINUOUS_EXCEEDED` / `DURATION_EXCEEDED` 是**死枚举**（落 `default -> false`，永不命中）。
- `CONTINUOUS_RISING` 的语义是「窗口内逐点不下降 + 总升幅 ≥ `rise_value`」（见 `matchesRising`），
  按 `duration_minutes` 取窗口，与水质规则的「持续上涨风险」**不是一回事**。
- 去重：仅 `CONTINUOUS_RISING` 用 `GisWarningRecordMapper#selectOpenByRuleAndDeviceMetric`。
- **无自动恢复**：全模块没有设置 `close_time` 或流转到终态的代码路径。
- **无统计阈值派生**：搜不到 `MAD` / `1.4826` / `quantile` / `P95` / 众数的任何实现。
- 未闭环集合硬编码在 `GisWarningRecordMapper`：未闭环 = `('PENDING','PROCESSING','PROCESSED')`，
  `countUnhandled` = `('PENDING','PROCESSING')`。**新增终态会自动落在集合之外，无需改既有查询。**
- ⚠️ `gis_warning_rule` / `gis_warning_record` 的**建表语句不在 `script/sql/`**
  （只出现在 `docs/requirements/` 与 `docs/superpowers/plans/`），
  增量脚本加列必须**同时守卫「表存在」与「列不存在」**，不能假设基础脚本可重放。
- `CLOSED` 是人工处置动作的结果，`GisWarningRecordServiceImpl.processBatch` 会写
  `gis_warning_process_record`；自动恢复**不要**复用 `CLOSED`。

## 水质报警引擎（openspec: `add-water-quality-warning-engine`）

> **状态（2026-09-15）：阶段一/二/三全部完成**，`openspec validate --all --strict` 5/5 通过。
> 唯一未做的是**运行期验证**（dev 8081 已被 IDE 启动的在用实例占用，未另起实例）。
> 待执行清单与首次启用时的风险点见 `openspec/changes/add-water-quality-warning-engine/tasks.md`
> 的「阶段三实施记录」。

阶段一（数据模型 + 阈值派生）与阶段二（评估引擎 + 状态机 + 自动恢复 + 调度）已落地；
阶段三（规则种子 + 前端）未开始。

### 代码位置（`org.dromara.gis`）

| 分类 | 文件 |
|---|---|
| 常量 | `constant/GisWaterQualityWarningConstants`（全部算法常数 + 默认点数 + 窗口参数） |
| 枚举 | `enums/GisWaterQualityMetricEnum`、`GisWaterQualityPointKindEnum`、`GisWaterQualityThresholdStatusEnum`、`GisWaterQualityRulePhaseEnum` |
| 纯函数 | `service/support/GisWaterQuality{Stat,Validity,PointDedup,Segment,ThresholdCalculator,Rule}Support`、`GisWaterQualityDeviceAbnormalSupport`、`GisWaterQualityRuleStateMachine`、`GisWaterQualityRuleDecision` |
| 载体 | `domain/param/GisWaterQualitySamplePoint`（record）、`GisWaterQualityThresholdResult`（`@Value @Builder`） |
| 模型 | `domain/GisWaterQualityThreshold`、`GisWaterQualityWarningState` + VO + `mapper/GisWaterQuality*Mapper` |
| 服务 | `service/IGisWaterQuality{Threshold,Warning}Service` + Impl |
| 调度 | `scheduler/GisWaterQuality{Threshold,Warning}Scheduler`（默认关闭） |
| SQL | `script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql` |
| 配置 | `gis.water-quality-warning.*`（dev/prod 各 10 项，两个总开关默认 `false`） |

### 评估模型（关键，改前必读）

**定时增量扫描，不是写时触发**。原因：尖峰判据要 `x_{t+1}`、水位异常要跨指标同刻对齐、设备异常要 8 点窗口，
这三件事在数据写入的瞬间都不成立。默认 5 分钟一轮（采样间隔本身 10 分钟）。

判定顺序固化为 `GisWaterQualityWarningServiceImpl.RULE_ORDER` 常量，**不依赖数据库返回顺序**：
水位异常 → 设备异常 → 三级 → 持续上涨 → 二级破阈 → 超阈值。

**四道互斥门**（命中即终止本轮，不是并列产出多条）：
- 水位异常命中 → 该时刻其他规则一律不参与；
- 设备异常命中 → 该指标的阈值驱动规则（三级/持续上涨/二级破阈/超阈值）不参与；
- **设备异常静默窗口**（2026-09-16 新增）命中 → 该指标除设备异常自身与水位异常外的规则不参与，
  **含点位级门刻意放过的 `RISING_RISK`**（这是本门相对第二道门的唯一增量）；
- 无可用 T2 → 见下方「门控」小节。
- 被门挡住时确认与恢复计数**一并清零**（`RuleGround.NEITHER`），**且不自动闭环**（静默期数据不可信，不作恢复证据）。

**游标推进**：游标存在状态表的 `last_eval_time`（取该设备该指标下所有状态行的最大值）。
- 加载范围 = `游标 - 240 分钟`（上下文），只评估游标之后的点；
- **跳过序列最后一个点**（缺后继点，尖峰判据不可得），留到下一轮补判；
- 游标回写为「最后一个真正评估过的点」的时刻 → 天然支持重复调用不重复报警。

### 数据模型

- 阈值表 `gis_water_quality_threshold`，唯一键 `(device_id, metric_code)`，保存全部中间量供核查，
  `next_calc_time` 驱动 30 天滚动。
- 状态表 `gis_water_quality_warning_state`，唯一键 `(device_id, metric_code, state_key)`，
  含 `open_warning_id`（恢复时按 ID 精确定位待闭环记录）。
  ⚠️ 曾有一列 `flat_count`，**已删除**（守卫式 `drop column`），「连续不再上涨」复用 `recover_count`。
- `gis_warning_rule` 加 3 列：`confirm_points` / `recover_points` / `threshold_multiplier`，
  对存量行是 `NULL`，引擎取总表默认值（**不抛异常**）。

### 状态机（`GisWaterQualityRuleStateMachine`）

11 条规则归约为「连续满足触发条件 N 点则报警、连续满足恢复条件 M 点则恢复」：

| 规则 | N | M |
|---|---|---|
| 水位异常、指标设备异常、三级严重超标 | 1 | 1 |
| 持续上涨风险 | 5 个点（**= 4 次上涨**） | 2 |
| 二级破阈 | 4 | 4 |
| 超阈值 | 3 | 4 |

⚠️ **唯一换算点**：`GisWaterQualityRuleSupport#requiredRiseCount(confirmPoints) = confirmPoints - 1`。
逐点判定只能回答「本点相对前一点是否上涨」，所以累计的是 4 次而非 5 点。
**别把这里当 off-by-one 改掉**，有单测守着。

⚠️ **`phase == FIRING` 时不再重复开单**；断段调用 `resetOnSegmentBreak` 只清计数、**保持 FIRING**
（空窗不是恢复证据）。

### 关键口径（易被后人改错）

- **有效样本** = 可参与判定 = COD `0.1 < x < 499`、电导率 `x > 0`；
  **贴底与超量程都排除**。理由：dev 库 COD 有 15.5% 贴底，计入会把 `L_mode` 拉到 0、
  撑大窗口 → 导出的 `U_normal` 偏高 = 人为抬高报警门槛。
- **恢复计数只由合格点累加**（D19）：贴底/无效/超量程点在触发与恢复两个方向都记「不满足」。
  否则**干涸传感器会把水质报警关掉**。代价：长期设备异常的三级报警会一直挂着不自动关（有意为之）。
- **企业维度取自历史数据行**（D20）：`GisMonitorDevice` **没有 `enterpriseId` 字段**，
  企业归属取自 TDengine 历史行的 `enterprise_id`（经 `GisWaterQualitySamplePoint` 带出）。
- **冷启动**：无可用阈值时，只有**依赖阈值**的报警被抑制（电导率三级、二级破阈、超阈值）；
  水位异常、设备异常、COD 三级、**持续上涨风险**均照常（D9 已修正，持续上涨不依赖 T2）。
- **去重口径** = 同 `(deviceId, metricCode, collectTime)` 取 `history_id` 最大者
  （`history_id` 是随写入单调递增的雪花号）。实测重复极普遍：COD 51326 点里最多一组 23 条。
- **时间连续性**用 `Duration` 精确比较 `5..25` 分钟，**不要取整为分钟**（25 分 30 秒会被误留段内）。
- ⚠️ 电导率公式 `T2 = min(P95, median + 3×1.4826×MAD, U_normal)` 的第三项
  **数学上永不可能成为最小值**：样本限定在 `[L_mode, U_mode]`，故 `P95 <= U_mode < U_mode + ε = U_normal`。
  实际是「不超过日常上界」的兜底语义。仍按文档逐字实现 `Math.min` 三项，
  单测固定 `T2 <= U_normal` / `T2 <= P95`。**待甲方确认意图。**
- 众数区间并列最小宽度取**起始下标最小者**（保证可重复）；`P95` 用**最近秩法，不插值**。
- **派生量保留两位小数，且是「链式取整」**（2026-09-15 追加）：`L_mode`/`U_mode` → `W` → `ε` →
  `U_normal` → `U_abnormal`，`median` → `MAD` → `σ` → `median + 倍数×σ`，以及 `P95`，
  **后继步骤消费取整后的值**。这样核查页上的每个量都能由同页上游量按公式复算
  （`U_abnormal = 倍数 × U_normal`、`T2 = median + 倍数 × σ` 直接成立），
  由 `GisWaterQualityThresholdCalculatorTest#roundedChainIsReproducibleFromStoredValues` 固定。
  取整放在**派生器内**而非只在前端格式化 → 落库值、导出值与**判定所用的 T2** 是同一个数；
  COD 的物理范围校验也移到取整之后（避免「状态正常但 T2 越界」的行）。
  小数位 = 工程常量 `THRESHOLD_VALUE_SCALE = 2`（改它同时影响落库/导出/判定，故不进参数表）。
  取整口径 `BigDecimal.valueOf(v).setScale(2, HALF_UP)` —— 不能用 `Math.round(v*100)/100`，见 `MEMORY.md` 铁律 18。

### 算法口径参数（`gis_water_quality_warning_param`）

⚠️ **规则文档里的标定值不再硬编码**，改由该表承载 + 内存缓存，**改值不重启即生效**。

- 载体 `domain/param/GisWaterQualityAlgorithmParams`：`DEFAULT_VALUES` 是 22 个出厂默认值清单；
  `of(Map)` 用表值覆盖。**表里缺键回落默认值、多出未声明脏键被忽略并告警**。
- 作用域：`metric_code = '*'` 全局；否则按指标，键拼成 `指标编码.参数键`（如 `COD.tolerance_floor`）。
  ⚠️ **刻意用字面量 `*` 而非 NULL**——MySQL 唯一索引把多个 NULL 视为互不相同，
  用 NULL 会让全局作用域失去唯一约束、能插出重复全局参数。
- 缓存 `GisCacheNames.GIS_WATER_QUALITY_PARAM`（**当前 `_v3`**）；`GisWaterQualityParamCacheService#clearAll()` 清缓存。
  ⚠️ **缓存的根值类型绝不能是 `final` 类**——2026-09-15 实测踩过：`GisWaterQualityAlgorithmParams` 原是
  `final class`，值写进 Redis 不带类型信息、读时按 `Object` 反序列化又强制要求类型信息，**每读必炸**
  （首次未命中正常、第二次必炸），阈值重算与报警评估全线失败。详见 `MEMORY.md` 铁律 17。
  修完顺手把缓存名升到 `_v2`，让 Redis 里的旧格式值不再被读到（这正是各缓存名带版本号的用途）。
  ⚠️ **`_v2` → `_v3`（2026-09-16）**：缓存的值是整个 `GisWaterQualityAlgorithmParams` 对象，
  新增参数键后旧对象里没有该键，新代码读出来会走 `value()` 兜底返回 `0`——例如
  `device_abnormal_silence_minutes` 被读成 0 = 静默窗口当成「关闭」，**不报任何错**。
  ⇒ **凡新增/重命名算法参数键，都要同时升缓存版本号**（见 `MEMORY.md` 铁律 17）。
- 接口 `/gis/water-quality-warning-param`（只读列表 + 改值 + 恢复默认值，**不提供增删**）。
- ⚠️ **纯函数刻意不保留「不传参数」的重载**——那会让新增调用点静默绕过表值，
  编译器现在强制每个调用点显式给出参数来源。改签名时别图方便加回无参重载。
- ⚠️ **写入校验含跨字段检查**：连续性下界不得大于上界。写反后「任何间隔都不同段」，
  **整套报警静默失效且不报任何错**，是最难排查的配置事故，由 `validateCrossField` 拦住。
- ⚠️ **脚本初始值必须与代码默认值一致**（`GisWaterQualityWarningParamPolicyTest` 逐键比对）：
  不一致会让界面「是否已改」的标记在刚初始化完就全是「已改」，运维再也分不清哪些参数被动过。
- ⚠️ 参数**暂无管理端界面**（阶段三补），目前只能用 SQL 或接口改。

**已参数化的 22 个值**：
全局 15 个 —— `mode_window_ratio`(0.85)、`mad_to_sigma`(1.4826)、`sigma_multiplier`(3)、
`tolerance_ratio`(0.05)、`abnormal_upper_multiplier`(2)、`min_threshold_sample_count`(20)、
`threshold_refresh_period_days`(30)、`threshold_sample_window_days`(30)、`device_abnormal_lookback`(8)、
`device_abnormal_bottom_ratio`(0.75)、`spike_multiplier`(3)、`spike_neighbor_diff_ratio`(0.3)、
`continuity_min_minutes`(5)、`continuity_max_minutes`(25)、
`device_abnormal_silence_minutes`(30，**置 0 关闭窗口**)；
COD 5 个 —— `tolerance_floor`(0.1)、`bottom_upper`(0.1)、`over_range`(499)、`t2_lower_bound`(0.1)、`t2_upper_bound`(499)；
电导率 2 个 —— `tolerance_floor`(1.0)、`bottom_value`(0)。

**仍留在代码里的工程常量**（`GisWaterQualityWarningConstants`，改了会影响运行行为但非业务口径）：
单轮/单窗口读取上限、评估上下文分钟数、首次回溯分钟数、规则默认确认与恢复点数、三级默认阈值与倍数。

### 阈值派生实测参考值（可用于回归）

- COD 10..39 共 30 点：`k=26`、`L_mode=10`、`U_mode=35`、`ε=1.25`、`U_normal=36.25`、
  `U_abnormal=72.5`、`median=24.5`、`MAD=7.5`、`σ=11.12`（1.4826×7.5=11.1195 取整）、`T2=57.86`。
- COD 15 个 1 + 15 个 498：`MAD=248.5`、`σ=368.43`、`T2=1354.79` → 超出 `(0.1, 499)` → `OUT_OF_RANGE`，不产出。
- 电导率 100..139 共 40 点：`L_mode=100`、`U_mode=133`、`ε=1.65`、`U_normal=134.65`、
  `median=116.5`、`MAD=8.5`、`σ=12.6`、`P95=132` → `T2=132`（P95 胜出）。
- ⚠️ 这些值都带两位小数取整，改动取整口径时以上全部数字都要一起改（测试期望同源）。

### 规则命名规范（2026-09-16 改名，openspec: `rename-water-quality-warning-rules`）

规则名会作为 `gis_warning_record.warning_title` 直接落入报警列表（列表既不展示规则编码、
也不展示条件类型），是运维区分触发源的唯一信息。规范为「**【级别】+ 指标 + 类型**」，
级别前置以便按处置优先级扫读。

| rule_code | 规则名 | level | 指标 |
|---|---|---|---|
| `wq_water_level_abnormal` | 水位较低 | LEVEL_1 | COD（跨指标） |
| `wq_cod_device_abnormal` | 【重视】COD设备健康情况 | LEVEL_1 | COD |
| `wq_conductivity_device_abnormal` | 【重视】电导率设备健康情况 | LEVEL_1 | CONDUCTIVITY |
| `wq_cod_severe_exceed` | 【三级风险】COD超标 | LEVEL_3 | COD |
| `wq_conductivity_severe_exceed` | 【三级风险】电导率超标 | LEVEL_3 | CONDUCTIVITY |
| `wq_cod_level2_breach` | 【二级风险】COD破阈 | LEVEL_2 | COD |
| `wq_conductivity_level2_breach` | 【二级风险】电导率破阈 | LEVEL_2 | CONDUCTIVITY |
| `wq_cod_rising_risk` | 【一级风险】COD持续上涨 | LEVEL_1 | COD |
| `wq_conductivity_rising_risk` | 【一级风险】电导率持续上涨 | LEVEL_1 | CONDUCTIVITY |
| `wq_cod_direct_breach` | COD超阈值报警（停用，未改名） | LEVEL_1 | COD |
| `wq_conductivity_direct_breach` | 电导率超阈值报警（停用，未改名） | LEVEL_1 | CONDUCTIVITY |

三个例外：

- **设备异常类用【重视】而非风险前缀**：它表达检测设备本身不可信，不是水质超标；
  冠以风险级别会让现场误判成「水质出问题了」，而实际要做的是去看设备。
- **水位较低不带任何前缀也不带指标名**：它跨指标判定（COD 与电导率同时贴底），
  冠指标名会误导现场只去看一个指标。
- **超阈值规则保持旧形态**：停用中，改名未涉及，由 `legacyNamedRulesKeepOldForm` 显式守住。

**两个载体必须同步**（改名时最容易漏，且只在运行期看列表时暴露）：
种子脚本 `script/sql/update/2026-09-15-gis-water-quality-warning-rules.sql`（面向新装环境）
与增量改名脚本（面向已落库环境），由 `renameScriptAgreesWithSeedScript` 静态对齐。

⚠️ **用 SQL 直接改规则后必须清 Redis 规则缓存**：引擎经
`GisWarningRuleCacheService.selectEnabledMetricRules` 读规则，缓存名
`gis:warning_rule_v2#10m#5m#1000`（条目 TTL 10 分钟），而 `clearAll()` 只在
`GisWarningRuleServiceImpl` 的增删改路径上触发。不清则最长 10 分钟引擎仍读旧名。
清法：RESP 删 `*warning_rule_v2*`（实测 6 个 key，见 `reference/dev-env.md`）。

⚠️ **改名后要重建测试数据，必须「清游标 + 清记录」**，只删记录不会重建——评估是增量的，
游标（`last_eval_time`）不回退就不会重新评估已过的点。清游标后引擎按
`initial-lookback-minutes`(1440) 整条重跑。

守住规范的测试：`GisWaterQualityWarningNamePolicyTest`（前缀 = `warning_level`、指标名、
唯一性、跨指标无前缀、停用规则旧形态、种子脚本 ↔ 增量脚本一致）、
`GisWaterQualityWarningSeedSqlPolicyTest`（规则字段全量期望值）。

### 管理端页面（阶段三新增）

| 页面 | 路径 | 权限点 |
|---|---|---|
| 阈值核查（只读） | `views/gisControl/water-quality-threshold/` | `gis:waterQualityThreshold:list` / `:query`（详情端点）/ `:export` |
| 算法参数 | `views/gisControl/water-quality-warning-param/` | `gis:waterQualityWarningParam:list` / `:edit` |

- **接口路径对照**（前端 `src/api/gis/<模块>/index.ts` ↔ 后端控制器）：

| 前端调用 | 后端映射 | 返回 |
|---|---|---|
| `GET /gis/water-quality-threshold/list` | `@GetMapping("/list")` | `R<PageResult<Vo>>`（服务端分页） |
| `GET /gis/water-quality-threshold/{thresholdId}` | `@GetMapping("/{thresholdId}")` | 详情 |
| `POST /gis/water-quality-threshold/export` | `@PostMapping("/export")` | 导出 |
| `GET /gis/water-quality-warning-param/list` | `@GetMapping("/list")` | `R<PageResult<Vo>>`（服务端分页） |
| `PUT /gis/water-quality-warning-param` | 裸 `@PutMapping`（改值） | — |
| `PUT /gis/water-quality-warning-param/reset/{paramId}` | `@PutMapping("/reset/{paramId}")` | — |

⚠️ **参数列表端点带 `/list` 后缀**——它和「改值」共用同一个根路径，根路径只映射了 PUT，
所以把列表打到根路径会回 405「不支持 GET 请求」。这一条由
`GisWaterQualityApiContractPolicyTest` 双向守住（前端漏了哪个请求、后端多出哪个端点都会报）。

⚠️ **列表端点一律分页**：本模块（乃至整个 gis 模块）的列表端点统一是
`R<PageResult<Vo>> list(Bo bo, PageQuery pageQuery)`，前端统一用
`pagerConfig: {}` + `proxyConfig.ajax.query` + `useTableQuery` 对接。
**反面教材**：参数页最初返回裸 `List<Vo>`、前端用 `:data="rows"` 直铺——分页器是全局 vxe 配置
默认注入的，照样渲染出来，但只对一个本地数组做客户端切分，**翻页毫无效果**（且页面上看不出异常，
需要点一下才会发现）。判断方法就一条：**列表端点返回 `PageResult` 才叫分页**。
前端合同测试已加「参数页必须走分页契约」一项守住（断言含 `pageNum: page.currentPage`、
且不得出现 `:data="rows"`）。

⚠️ 分页查询的**排序必须显式写死且能唯一定序**（参数页用 `metricCode, paramId`）：
没有确定排序时数据库可任意切分同一批行，翻页会出现记录重复或漏读。

- 规则管理页新增 `confirmPoints` / `recoverPoints` / `thresholdMultiplier` 三字段，并按条件类型联动；
  6 个新条件类型各有一段说明文案（`WATER_QUALITY_CONDITION_HINTS`）。
- 菜单挂在「监测预警」组下，`menu_id` 用 `…2001/…2011` 段（`…530/…540` 段已被占用）。
- ⚠️ 「预警记录页」**未改动**：状态下拉与标签由 `gis_warning_status` 字典驱动，自动恢复终态落库后自动出现。

### 门控（`GisWaterQualityGateSupport`，改判定顺序前必读）

四道**互斥门**，优先级 水位异常 > 设备异常 > **设备异常静默窗口** > 阈值缺失，
由 `blocked(...)` 统一判定（调用方不要自己写 if；签名含 `silenced`，**刻意不保留旧重载**）：

1. 水位异常命中 → 除水位异常自身外**全部**规则本点既不确认也不恢复。
2. 设备异常命中 → 只挡 `SEVERE_EXCEED` / `LEVEL2_BREACH` / `DIRECT_BREACH`。
   ⚠️ **不挡**设备异常自身（否则永远无法自动恢复）与 `RISING_RISK`（纯趋势信号）。
3. **设备异常静默窗口**命中 → 除 `WATER_LEVEL_ABNORMAL` 与 `DEVICE_VALUE_ABNORMAL` 外**全挡**。
   豁免清单写成「不挡谁」而非「挡谁」，将来新增规则默认落在静默范围内。
4. 无 T2 → 挡 `LEVEL2_BREACH` / `DIRECT_BREACH` 与**电导率**的 `SEVERE_EXCEED`；
   ⚠️ COD 三级用固定阈值 40，**不挡**；`RISING_RISK` 与 T2 无关，**不挡**。

**静默窗口（`GisWaterQualityDeviceSilenceSupport#silencedTimes`）的口径**——2026-09-16 与使用方逐条确认：

| 项 | 口径 |
|---|---|
| 触发认定 | **逐点判定为设备异常**即触发，不依赖 `DEVICE_VALUE_ABNORMAL` 规则是否启用、是否开单 |
| 窗口 | `[触发点, 触发点 + `device_abnormal_silence_minutes` 分钟)`，**含触发点**，默认 30 分钟（≈3 个采样点） |
| 续期 | **固定不续期**：生效期内后续的设备异常点不挪锚点；**到期时该点仍判为设备异常则开新窗口** |
| 解除 | 窗口内出现「数值分类为 `VALID`、未被判为设备异常、且 `x <= U_normal`」的**单点**即立刻解除，解除点自身正常参与 |
| 不可解除 | 贴底 / 无效 / 超量程值，以及「8 点连续同值」型的设备异常点——**不能只按数值大小判**（COD 贴底 0 天然 ≤ `U_normal`，会让干涸传感器把静默关掉） |
| 无阈值 | 拿不到 `U_normal`（冷启动）时**不提前解除**，按窗口自然到期 |
| 作用面 | **按指标**：只挡同指标其余规则；另一指标与水位异常照常 |

⚠️ **推导必须「一次性扫过全部已加载点」**，不要在评估循环里维护可变窗口：评估是增量的（只评估游标之后的点），
上一轮已发生、窗口尚未结束的设备异常会被漏掉。⚠️ 前提是 `EVALUATION_CONTEXT_MINUTES`(240) 大于窗口长度，
写入校验与参数策略测试双重守住。⚠️ 「编排层有没有把结果用上」由 `GisWaterQualityDeviceSilenceWiringPolicyTest`
源码契约守住（删掉调用时全部行为单测照样全绿）。

「门挡住」= 计数清零后跳过，不是「顺延到下一条」。由 `GisWaterQualityGateSupportTest`（15 项）守住。

### 一个 `condition_type` 在后端的 5 个分叉点（改判定逻辑前先看这张图）

「分叉」全部集中在**判据层**；计数与流程（去重/连续性/有效值 → 计数状态机 → 开单/自动恢复）
对 11 条规则完全共用。新增一条规则通常只需动 ④ 并视情况动 ②③⑤。

| # | 位置 | 按类型分叉的内容 |
|---|---|---|
| ① | `GisWaterQualityWarningServiceImpl#resolveWaterQualityRules` | `GisWarningConditionTypeEnum.isWaterQualityRule` 只挑 6 个新类型；再按 `RULE_ORDER` 常量排序（水位异常 → 设备异常 → 三级 → 持续上涨 → 二级破阈 → 超阈值） |
| ② | `GisWaterQualityGateSupport#blockedByDeviceAbnormal` | 只挡 `SEVERE_EXCEED` / `LEVEL2_BREACH` / `DIRECT_BREACH`（**点位级**，已被静态的第三道门在行为上覆盖，靠参数置 0 关闭窗口时单独生效） |
| ②' | `GisWaterQualityGateSupport#blockedByDeviceSilence` | 不按 `condition_type` 分叉，按**豁免清单**：除水位异常与设备异常自身外全挡 |
| ③ | `GisWaterQualityGateSupport#blockedByMissingThreshold` | 挡 `LEVEL2_BREACH` / `DIRECT_BREACH` + **电导率的** `SEVERE_EXCEED` |
| ④ | `GisWaterQualityWarningServiceImpl#resolveGround` | **核心**：6 个类型 → 5 个 `case`，决定「什么算满足 / 什么算恢复」 |
| ⑤ | `GisWaterQualityRuleSupport` 的 `defaultConfirmPoints` / `defaultRecoverPoints` | `RISING_RISK` 5/2、`LEVEL2_BREACH` 4/4、`DIRECT_BREACH` 3/4、其余 1/1（仅当规则表列为 NULL 时生效） |

**两个容易漏的分叉**：

- **`SEVERE_EXCEED` 是「类型 × 指标」二维的**：`severeThreshold(rule, metric, t2)` 里 COD 取固定阈值 40、
  电导率取 `1.3 × T2`。只看 `conditionType` 会以为它们同一条路径。
- **状态隔离靠 `stateKey(conditionType) = conditionType`**：状态表唯一键是
  `(device_id, metric_code, state_key)`，所以每个类型各自一行计数，「连续上涨」的累计不会污染「二级破阈」。

**`LEVEL2_BREACH` 与 `DIRECT_BREACH` 共用同一个 case**，只差一个布尔：前者要求
`risingActive == true`（先形成上涨风险），后者要求 `!risingActive`（未形成）。这是 6 个类型里
唯一的「同形反向」关系——改其中一个务必同时看另一个。

**两套引擎互相隔离**（这是并排共存的基石）：旧引擎 `GisWarningEvaluateServiceImpl#evaluateCondition`
只认 `GT` / `LT` / `OUT_OF_RANGE` / `CONTINUOUS_RISING`，其余落 `default -> false`；
新引擎只挑 6 个新类型。因此新增类型不会在旧引擎里误触发，反之亦然。
⚠️ `CONTINUOUS_EXCEEDED` / `DURATION_EXCEEDED` 是**死枚举**（在旧引擎里落 `default -> false`，永不命中），
现有规则未使用，别误以为它们在生效。

**前端也有一处联动**：`warning-rule/index.vue` 的字段显隐与「条件说明」文案按 `conditionType` 分支
（`confirmPointsDependencies` / `thresholdMultiplierDependencies` / `WATER_QUALITY_CONDITION_HINTS`）。

### 设备异常静默窗口（openspec: `add-device-abnormal-silence-window`，2026-09-16 下午）

> **状态**：代码/脚本/测试/文档全部完成（`validate --all --strict` 7/7），回归与基线一致。
> ✅ **运行期验证已完成**（2026-09-16 15:03 调度轮次，任务 4.5）。

**运行期验证结果（三项验收标准全过）**。方法：把该设备的**评估游标 + 预警记录清空**，让引擎
按 `initial-lookback-minutes`(1440) 整条重跑（见文末「运行期 A/B 验证配方」）。

- **窗口内压掉**：`03:15` 两条三级严重超标（COD 45 / 电导率 900）**不再产生**。
  `03:00` 设备异常（80 / 1500）照常开出——静默豁免设备异常自身。
- **窗口外不受影响**：`01:15` 持续上涨风险、`02:30`/`02:45` 二级破阈、`04:45` 水位异常 **逐字段一致**。
- **提前解除**：追加场景 `07:05` 触发设备异常 → `07:10`（COD 45 / 电导率 900，本该三级）**被压掉**
  → `07:15` 出现 ≤`U_normal` 合格点（22 / 580）→ `07:20` **仍在原窗口 `07:05–07:35` 之内**
  却恢复判定并产出两条三级（48 / 950）。
  ⚠️ **`07:20` 落在窗口内是这条证据的关键**：若未解除必然被压掉，它出了记录即证明解除生效。

⚠️ **实测复现的行为收窄，勿误判为缺陷**：「持续上涨风险」在静默期内不放行，导致该记录
**最后一次刷新由 `03:15` 移到 `03:30`**（`trigger_count` 9→10、`metric_value` 45→30）。
两版字段值差异**完全由「记录的是哪个点的读数」解释**。
⚠️ **细节**：`applyDecision` 里只要 `phase == FIRING` 就调 `refreshOpenWarning`，
**被静默挡下的点也会刷新**（`RuleGround.NEITHER` 只表示「不触发、不计入恢复」，不表示停止刷新）。
所以 `trigger_count` 会因被挡而保持不变，但 `latest_trigger_time` 仍前移；
而**恢复计数会被推迟**（`03:15` 不计入恢复 → 恢复从 `03:30` 挪到 `03:45`），这才是位移的成因。

口径与实现细节见下方「门控」小节的静默窗口表。要点：

- 新增参数 `device_abnormal_silence_minutes`（默认 30，置 0 关闭窗口），参数行 `param_id = …022`。
- 新增 `service/support/GisWaterQualityDeviceSilenceSupport`（纯函数，一次性扫过全部已加载点）。
- ⚠️ **已知行为收窄（唯一一处）**：`RISING_RISK`（持续上涨风险）在静默期内**不再放行**，
  与点位级门刻意放过它的既有语义相反；由 `GisWaterQualityGateSupportTest` 两侧同时断言钉住。
- 测试：`GisWaterQualityDeviceSilenceSupportTest`(10) / `GisWaterQualityGateSupportTest`(15) /
  `GisWaterQualityDeviceSilenceWiringPolicyTest`(5，源码契约)。
  红检查注入 8 处缺陷全部被拦（含「去掉提前解除」「到期边界右开变右闭」「门未接入 `blocked`」
  「编排层去掉推导调用」「豁免清单写错」「贴底守卫被删」）。

### 已知待办 / 风险

- ⚠️ **dev 的两个验证开关仍是 `true` 且已提交**：`ruoyi-admin/.../application-dev.yml` 的
  `evaluation-enabled: true` 与 `threshold-refresh-enabled: true`（`ad53655d5` 留下，文件注释自己写着
  「验证完应改回 false」）。**是否改回需用户决定**：改回后引擎不再评估、需重启生效；
  且 `threshold-refresh-enabled=true` 会顺带重算全部水质设备的阈值。
- ⚠️ **模拟设备 `0032006999` 里留有验证用数据**：原有 `00:00–06:15`（15 分钟一步）之外，
  又追加了 `07:00–07:30`（5 分钟一步，`remark = '静默窗口验证-追加'`，`history_id ≥ 2100240000000000001`）
  以及它产出的 4 条记录（`07:05` 设备异常 ×2、`07:20` 三级 ×2）。清理时这几项要一起删。
  改动前那 9 条记录已按运行期验证的需要清空（备份在 `/tmp/nanda-verify-4.5/`，⚠️ **`/tmp` 重启即丢**）。
- ✅ **运行期验证已完成**（2026-09-16 上午，两个开关临时打开）：阈值刷新、评估、互斥门、自动恢复全部实机跑通。
  模拟设备 `0032006999` 的清空重跑产出 **9 条预警**，覆盖**全部 9 条启用规则，每条恰好 1 次**，
  且 9 条全部 `AUTO_RECOVERED`、12 行状态全 `NORMAL`、`open_warning_id` 为空。
  复现配方见文末「模拟触发配方」。
- ✅ **⚠️ 上一轮「预警条数与离线预检差 1 条」已查明，结论与原先猜测相反**：`wq_cod_direct_breach`
  缺失**不是因为「同点同指标互斥压掉」**，而是该规则**当前是停用状态**（`gis_warning_rule.status = '1'`）。
  引擎查规则走 `GisWarningRuleMapper#enabledMetricRulesWrapper`，同时要求 `enabled = '0'` **且** `status = '0'`，
  不满足者根本不进规则列表。教训：**离线预检脚本必须复刻启用位过滤**，否则会把「规则没开」误判成「判定互斥」。
  另：现行实现确实不存在「同点同指标只出一条」的压条逻辑——`advancePoint` 是每个条件类型各推进各的状态机，
  同点可同时开出多条（实测 03:00 同点开出 COD 与 COND 两条设备异常）。
- ⚠️ **TDengine 读取路径从未在运行期执行过**：`GisWaterQualityThresholdServiceImpl#loadWindow` 复用既有的
  `queryDeviceHistory`（第 3 个 `type` 参数被底层实现忽略，传 null 无副作用），排序与去重在 Java 侧完成。
  首次开启阈值刷新时重点看这条路径的日志。
- ⏸ **仍缺两项单测**（阶段一任务 1.8 的残留）：「重复评估同一批点不重复报警」与「序列末尾缺后继点则跳过」，
  属状态游标推进，需要状态表与采样序列的夹具。
- ⏸ **状态表有 3 个只写不读/完全未使用的列**（实现期遗留，非功能问题但属负债）：
  `rise_count` 从未读写；`segment_start_time` 从未读写；`last_point_time` 与 `last_point_value` 只写不读（仅便于人工查看状态表）。
  状态机实际只依赖 `confirm_count` / `recover_count` / `state` / `open_warning_id` / `last_eval_time`。
  ⚠️ 清理时注意：`GisWaterQualityWarningSqlPolicyTest#tableColumnsCoverEntityFields` 以实体字段反向校验建表列，
  删实体字段与删列必须同步，且要加「存在才删」的守卫段（对齐 `flat_count` 的处理）。
- 📌 **连续性判断不依赖状态表**：`sameSegment` 由本轮重新加载的采样序列里相邻两点的 `collectTime` 判定
  （`GisWaterQualitySegmentSupport`），不是靠状态表的 `last_point_time` 跨轮记忆。
  因此状态表**不需要**保存上一个采样时刻就能保证「同一连续段」约束——这是增量扫描 + 回看窗口的直接结果。
- 📌 **`risingActive` 在同一点内即时可见，且双向**：`RULE_ORDER` 把 `RISING_RISK` 排在 `LEVEL2_BREACH` / `DIRECT_BREACH`
  **之前**，且 `risingActive` 是在 per-rule 循环里**实时**从 states map 取的。因此：
  ① 某点刚开出的「上涨风险」，在**同一个点**上就能让二级破阈通过前置门；
  ② 反向也成立——**上涨风险在某个点刚恢复，同一个点上 `DIRECT_BREACH`（门是 `!risingActive`）就开始计数**。
  实测（2026-09-16 序列）：COD 上涨风险在 03:30 恢复，`DIRECT_BREACH` 同点 confirm=1，
  于是确认点落在 04:00 而非「恢复点 + 4 个点」的 04:15。改动 `RULE_ORDER` 会静默改变这个行为。
  ⚠️ 判据是「该点推进后的状态」，不是「上一点的状态」——这条极易写错离线预检。
- ⏸ 多实例并发保护：当前靠状态表唯一键（单实例安全）；多实例需分布式锁或把评估收敛到单节点。
- ⚠️ **规则表建表语句不在 `script/sql/` 里**（`gis_warning_rule` / `gis_warning_record` 只见于需求文档），
  增量脚本对这两张表的改动不能假设基础脚本可重放。
- 两份脚本的上线顺序（引擎脚本纯附加、可先跑；规则脚本停用旧规则、须与代码同上线）写在各自脚本头部注释里，
  由 `GisWaterQualityWarningSeedSqlPolicyTest` 守住。

### 模拟触发配方（2026-09-16 实测跑通，9/9 命中）

目标：用一台模拟设备的一条时间序列，**一次跑完全部启用规则**，供人工核对数据。
设备：`0032006999`「全椒河道1号点位-模拟」（`device_id = 2067487086127341701`，品牌/型号 SCJ/RTU01 → 来源字段 `COD` / `COND`）。
脚本目录 `/tmp/gis-sim/`（⚠️ **`/tmp` 重启即丢**，需要长期保留应另存）：`01-reset.sql` / `02-reset.sh` /
`upload.py`（含设计说明）/ `03-verify.sh` / `04-wait-eval.sh`。

**前置口径**（实测值，别照抄文档）：手工写入的阈值 COD `T2=25 / U_normal=30 / U_abnormal=60 / 三级=40`；
电导率 `T2=600 / U_normal=700 / U_abnormal=1400 / 三级=1.3×T2=780`。`next_calc_time` 放到 30 天后，
避免被阈值刷新任务覆盖。相邻点间隔统一 **15 分钟**（必须落在 `[5,25]` 内，否则断段、计数清零）。

**序列设计原则**（每条都踩过才写下来）：

1. **清空重跑**才有可读结果：预警记录 / 通知 / 状态 / `latest` / TDengine 历史 / raw 全清。
   TDengine 用 `delete from gis.gis_monitor_history where device_code='...'`（实测可用）。
2. **状态清空 = 游标归零**：`resolveCursor` 在无状态行时取 `now - 1440min`，于是可以直接用
   **当天历史时刻**上报（不必等真实时间流逝）；但所有点的 `collectTime` 必须 **≤ 评估时刻**，
   否则 `queryDeviceHistory(..., loadFrom, now, ...)` 取不到。
3. **同一时刻成对上报**：水位异常要求 COD 与电导率**同刻同时贴底**（`water-level-align-tolerance-seconds=0` 为精确相等）。
4. **先上涨后破阈**：二级破阈以「上涨风险处于报警中」为门，顺序反了永远不触发。
5. **破除互斥要选对量级**：设备异常会挡住同指标的三级/二级/超阈值，所以三级必须取
   `三级阈值 < x <= U_abnormal`（COD 取 45、电导率取 900）；设备异常取 `x > U_abnormal`。
6. **尾部留回落段**才能验证自动恢复（恢复点数 1~4 不等，尾部至少 4 点低于 T2）。

**实测序列**（起点 2026-09-16 00:00，15 分钟一步，`(COD, COND)`）：

```
(18,560) (18,560) (19,570) (20,580) (21,590) (22,595)   # 起涨 → 01:15 上涨风险 ×2
(23,598) (24,610) (26,620) (27,640) (28,660) (29,680)   # → 02:30 电导率二级破阈 / 02:45 COD 二级破阈
(80,1500) (45,900)                                        # → 03:00 设备异常 ×2 / 03:15 三级超标 ×2
(30,700) ×5                                               # 03:30 上涨风险恢复 → 04:00 超阈值（如启用）
(0.05,0)                                                  # 04:45 水位异常
(20,550) ×6                                               # 回落，逐条自动恢复
```

**实测产出 9 条，触发时刻与设计完全一致**：

| 规则 | 指标 | 触发时刻 | 首次触发值 | 级别 |
|---|---|---|---|---|
| `wq_cod_rising_risk` | COD | 01:15 | 22 | LEVEL_1 |
| `wq_conductivity_rising_risk` | 电导率 | 01:15 | 595 | LEVEL_1 |
| `wq_conductivity_level2_breach` | 电导率 | 02:30 | 660 | LEVEL_2 |
| `wq_cod_level2_breach` | COD | 02:45 | 29 | LEVEL_2 |
| `wq_cod_device_abnormal` | COD | 03:00 | 80 | LEVEL_1 |
| `wq_conductivity_device_abnormal` | 电导率 | 03:00 | 1500 | LEVEL_1 |
| `wq_cod_severe_exceed` | COD | 03:15 | 45 | LEVEL_3 |
| `wq_conductivity_severe_exceed` | 电导率 | 03:15 | 900 | LEVEL_3 |
| `wq_water_level_abnormal` | COD | 04:45 | 0.05 | LEVEL_1 |

且 9 条全部 `AUTO_RECOVERED`、9 条 `gis_notification_log`（PENDING）、12 行状态全 `NORMAL`。

**⚠️ 读数据时最容易被质疑的一点**：`gis_warning_record.metric_value` 会被
`refreshOpenWarning` 在报警期间**逐点刷成「最近一次触发值」**，`trigger_count` 同步累加。
所以列表里看到的值 ≠ 首次触发值（如二级破阈显示 20，而首次触发是 29）。
**首次触发值只在 `warning_content`（建单时渲染一次，不再更新）与 `trigger_time` 里。**
这不是 bug，是既有设计；核对时看正文，别只看列表列。

**规则启用位（13 条中只有 9 条生效）**：`enabled='0'` **且** `status='0'` 才算启用。
当前停用：`DIRECT_BREACH`×2（`status='1'`）、`CONTINUOUS_RISING`×2（`enabled='1'` 且 `status='1'`，旧引擎）。
若要一并模拟这两类，需先改启用位（跑完复原）。

### 运行期 A/B 验证配方（验证「引擎改动」用，2026-09-16 实测）

**目的**：证明某次引擎改动的效果，而不是重造一套场景。**不要新造数据**——把目标设备的
**评估游标清掉 + 清掉它的预警记录**，让引擎按 `initial-lookback-minutes`(1440) 整条重跑。
这样「改动前 N 条」与「改动后」是**同一份数据上新旧两版代码的对照**，对照才干净。

1. **备份再动**：先把该设备的 `gis_warning_record` 与 `gis_water_quality_warning_state` 全量
   `select *` 存成 tsv（含表头）。删记录不可逆，留档是唯一退路。
2. **清游标**：`gis_water_quality_warning_state` 里**只有 `last_eval_time` 影响游标**
   （`resolveCursor` 取 `max(last_eval_time)`，为空时回落 `now - initial-lookback-minutes`）。
   但**建议 12 行整体 UPDATE 回干净基线**（`state='NORMAL'`、计数 0、`open_warning_id=NULL`、
   `last_eval_time=NULL`）——否则「写入过程中夹进一轮调度」会污染结果。
3. **等一轮**（`scan-interval` 默认 5 分钟）。判据：状态行 `last_eval_time` 前移
   （等于 `points.size()-2` 那个点的时刻，**末尾点按设计被跳过**）。
4. **对照**：逐条比 `rule_id + trigger_time + latest_trigger_time + trigger_count`。
   ⚠️ 不要只比条数——条数相同也可能内容不同。

**造数的三个坑（实测）**：

1. ⚠️ **TDengine 服务端时区是 `Etc/UTC`**（`select timezone()` 可确认，实测 `Etc/UTC (UTC, +0000)`）。
   写入字面量要用 **`北京时间 - 8h`**；驱动读出来会转成 JVM 时区（CST）。
   **映射对不对必须回读确认**，别凭推断（本次 `07:00 CST` 写入 `2026-09-15 23:00:00` 后回读确认无误）。
2. ⚠️ **`history_id` 无唯一约束，但去重依赖它**（`GisWaterQualityPointDedup` 同刻多点取最后写入的一条）。
   造数前先查 `max(history_id)`，取**严格大于 max** 的段。直接写子表 `gis_mh_<hash>`
   （子表名用 `select distinct tbname ... where device_code='...'` 取）比写超表省心。
3. ⚠️ `GisWaterQualitySamplePoint.parse` 读的是 **`metric_value_raw`（文本）**，不是 `metric_value_num`；
   `data_status` **不参与解析**。所以 `metric_value_raw` 必须写成数值文本，否则该点被当成「无有效值」。

**挑规则看证据时记住确认点数**（`gis_warning_rule.confirm_points`）：
**`SEVERE_EXCEED`（三级严重超标）是唯一的 `confirm_points=1` 瞬时规则**——想在运行期看到
「单点触发 / 单点被压掉」的证据**只能用它**。`DEVICE_VALUE_ABNORMAL` / `WATER_LEVEL_ABNORMAL` 也是 1；
但 `LEVEL2_BREACH` 要 4 点、`RISING_RISK` 要 5 点（换算成 4 次上涨）、`DIRECT_BREACH` 要 3 点，
单点造数看不见它们。
⚠️ 推论：**静默窗口的「压制」与「提前解除」在同一指标上是互斥的观测**——
30 分钟窗口配 15 分钟采样时窗口内**只有一个点**，不可能既让它「本该报警被压掉」又让它「正常值解除」。
要在一轮里同时看到两侧，得把窗口内加密到 5 分钟采样（本次做法）。
