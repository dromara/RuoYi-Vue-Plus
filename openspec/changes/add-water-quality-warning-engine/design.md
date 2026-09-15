## Context

需求来源是甲方提供的《水质报警规则》（以下简称「规则文档」）。它不是一组阈值，而是**一套判定算法**：数据要先经过质量过滤，阈值要从历史数据自己算出来，报警要靠跨点计数确认，恢复也要靠跨点计数确认。

现有预警链路的资产与边界：

| 已有资产 | 现状 |
|---|---|
| `gis_warning_rule` | 完整 CRUD + 前端管理页 + 字典化下拉（`views/gisControl/warning-rule/`）；字段为 `rule_scope` / `metric_code` / `condition_type` / `threshold_value` / `threshold_min` / `threshold_max` / `duration_minutes` / `rise_value` / `warning_level` / `warning_type` / `content_template` / `enabled` / `status` |
| `GisWarningEvaluateServiceImpl` | 由 `GisMonitorDataWriteServiceImpl:93` 在写库事务内**按单点同步**触发；只实现 `GT`/`LT`/`OUT_OF_RANGE`/`DATA_ABNORMAL`/`CONTINUOUS_RISING` |
| `gis_warning_record` + `GisNotificationLog` | 完整：记录落库 → 待发送通知 → 处置页（`warning-record/`）→ 批量处置 → 看板统计 |
| `GisWarningRecordMapper` | 已定义「未闭环」= `warning_status in ('PENDING','PROCESSING','PROCESSED')`；`countUnhandled` 用 `('PENDING','PROCESSING')` |
| 自动恢复 | **完全没有**：全模块无 `setCloseTime` / 流转到 `CLOSED` 的代码路径 |
| 统计阈值派生 | **完全没有**：无 `MAD` / `1.4826` / `quantile` / `P95` / 众数 的任何实现 |
| TDengine 历史 | `gis_monitor_history` 超级表，tags 仅 `device_code` / `metric_code`；有 `metric_value_num DOUBLE` 列可直接参与数值统计 |
| 定时任务范式 | `snail-job.enabled: false`；既有任务用 `@Scheduled` + `@ConditionalOnProperty`（`GisDeviceHealthStatusScheduler`） |

已实测的库内事实（本次设计的事实基础，全部为 dev 库真实数据）：

- **重复点普遍存在**：按 `(device_code, metric_code, collect_time)` 分组，COD 的 51326 点中有 93 组各 4 条、78 组各 2 条，最多一组 23 条；只有 50418 组是单条。「去重」是必须实现的步骤，不是防御性代码。
- **采样间隔落在连续性窗口内**：对单设备去重后统计相邻间隔，26/26 全部落在 5–25 分钟（21 次 5 分钟、5 次 10 分钟）。规则文档的 `5 <= Δt <= 25` 与实测口径相符。
- **贴底与超量程真实发生**：COD `<=0.1` 有 7955 点（15.5%）、`>=499` 有 162 点；电导率 `=0` 有 7530 点（15.9%）。因此「设备异常（8 点贴底率 ≥75%）」与「水位异常（COD 与电导率同时贴底）」都有实际触发可能。
- **采集间隔与规则文档不一致**：`gis_device_collect_task.collect_interval = 600`（10 分钟），规则文档写「15 分钟/点」。
- **既有两条规则当前启用**：`cod_continuous_rising` / `conductivity_continuous_rising` 的 `enabled='0'`、`status='0'`，而该表语义是**反向**的（`0`=启用），即这两条规则**正在生效**，会与新引擎的「持续上涨风险」重复出报。
- **规则表无仓库建表脚本**：`gis_warning_rule` / `gis_warning_record` 只出现在 `docs/requirements/` 与 `docs/superpowers/plans/` 的文档里，`script/sql/` 下没有任何包含它们的脚本。

约束：

- 切库铁律：`@DS("tdengine")` 必须搭配 `@Transactional(propagation = NOT_SUPPORTED)`；TDengine Mapper 只允许 `GisTdengineMonitorDataHistoryStore` / `GisMonitorDataHistoryTaosService` 引用，由 `GisTdengineMapperAccessPolicyTest` 守着。**引擎必须注入 store，不得注入 TDengine Mapper。**
- TDengine 排序铁律：`order by collect_time desc` 不要追加次级键。
- 新增测试必须打 `@Tag("local")` + `@Tag("dev")`；跑测试必须 `-Dmaven.test.skip=false`。
- 既有失败基线：`ruoyi-gis` 全量约 969 项，7 失败 + 1 错误；判断回归应比对清单而非要求全绿。

## Goals / Non-Goals

**Goals:**

- 让《水质报警规则》可被**逐条验证**：算法常数、计算顺序、确认点数、恢复条件都要能在单测里断言。
- 复用既有预警外壳（规则管理页、报警记录、处置闭环、通知、看板），不另建一套平行的预警体系。
- 阈值派生结果**可核查**：库里能直接看到某设备某指标当前用的 `T2`、`U_normal`、`U_abnormal`、样本数与计算窗口。
- 评估过程**可重放**：同一批采样点重复评估不产生重复报警。
- 冷启动行为保守：数据不足以支撑阈值时，宁可不报警，也不产生误报。

**Non-Goals:**

- 不改写 `GisWarningEvaluateServiceImpl`，不改变现有规则的判定语义。
- 不扩展 `CONTINUOUS_EXCEEDED` / `DURATION_EXCEEDED` 这两个死枚举（属独立的既有缺陷）。
- 不做历史报警回算。规则从启用时刻起增量生效；历史数据的阈值可以补算，但历史报警不回填。
- 不修改三条被动接入通道与统一写入链路的既有语义。
- 不引入新的统计库依赖（不引 Apache Commons Math / Smile），统计量用 JDK 集合在内存里实现。
- 不改采集间隔（见 Open Questions Q1）。
- 不做规则的可视化编辑器（阈值不可手改，只可查看）。

## Decisions

### D1: 新建独立评估引擎，不改写现有引擎

新增 `GisWaterQualityWarningEvaluator`（及配套的阈值派生器、状态机），与 `GisWarningEvaluateServiceImpl` **并存**。

备选一：扩展现有 `GisWarningEvaluateServiceImpl`。否决原因：两者触发模型冲突（单点写时 vs 批量窗口）、阈值模型冲突（常量 vs 派生）、状态模型冲突（无状态 vs 有状态）。合并后会出现大量 `if (是新规则)` 分支，且现有引擎的既有行为会被裹进一次高风险改动。

备选二：把新规则做成现有 `condition_type` 枚举的普通扩展。否决原因：`GisWarningEvaluateServiceImpl.matches()` 是 `switch (conditionType)` 结构，新增跨点状态语义会撑爆该方法；而现有引擎已有的 6 个 `condition_type` 中已有 2 个是死枚举，再叠加语义只会让这个类更难维护。

代价：系统内会存在两套评估逻辑。缓解：两者的**产出**统一（都写 `gis_warning_record`），且新引擎的规则用**独立的 `condition_type` 取值**，现有引擎遇到这些取值落入 `default -> false`，天然不会误触发。

### D2: 复用 `gis_warning_rule` 承载规则，新增 3 列 + 6 个条件类型取值

规则表新增：

| 列 | 用途 |
|---|---|
| `confirm_points` | 确认所需连续点数（水位异常/设备异常/三级=1，超阈值=3，二级破阈=4，持续上涨=5） |
| `recover_points` | 恢复所需连续点数（三级/设备异常/水位异常=1，持续上涨=2，二级破阈/超阈值=4） |
| `threshold_multiplier` | 倍数型阈值（电导率三级 `1.3 × T2`）；绝对阈值型（COD 三级 `40`）继续用既有 `threshold_value` |

新增条件类型取值（6 个）：`WATER_LEVEL_ABNORMAL`（水位异常）、`DEVICE_VALUE_ABNORMAL`（设备异常，COD/电导率靠 `metric_code` 区分）、`SEVERE_EXCEED`（三级严重超标）、`LEVEL2_BREACH`（二级破阈）、`RISING_RISK`（持续上涨风险）、`DIRECT_BREACH`（未先形成上涨风险的超阈值报警）。

**为什么 `RISING_RISK` 不复用既有 `CONTINUOUS_RISING`**：`CONTINUOUS_RISING` 的现有语义是「窗口内逐点不下降 + 总升幅达到 `rise_value`」（`matchesRising` 实现），而规则文档的「持续上涨风险」是「连续 4 次上涨、共 5 点、均合格且同一连续段，**不设最小涨幅**」。语义不同，复用会让现有引擎在规则被重新启用时按旧语义抢先出报。两者并存确实会让字典里出现两个相近的条件类型，缓解方式是在字典标签上写清差异并在规则管理页说明仅新引擎使用新取值。

**为什么不新增专用规则表**：规则管理页、字典、报警记录、处置闭环、看板统计全部围绕 `gis_warning_rule` 构建；另建表意味着这些全部要重做一遍。复用只需加 3 列，且现有引擎不会因为多出 3 列而改变行为。

### D3: 阈值派生结果落独立表，按「一设备一指标一条当前有效」维护

新增 `gis_water_quality_threshold`，唯一键 `(device_id, metric_code)`：

- 输入侧可核查：`window_start` / `window_end` / `sample_count` / `calc_time`
- 中间量可核查：`lower_mode`(L_mode) / `upper_mode`(U_mode) / `epsilon` / `median_value` / `mad_value` / `sigma_value` / `p95_value`
- 输出侧供判定：`upper_normal`(U_normal) / `upper_abnormal`(U_abnormal) / `t2`
- 调度用：`next_calc_time`（= `calc_time` + 30 天）
- 状态用：`calc_status`（`OK` / `INSUFFICIENT`）与 `remark`

备选：保存历史阈值快照（每次重算追加一行）。否决原因：规则文档只要求「30 天内保持固定」，判定只需当前有效值；快照表会让「当前有效」需要靠时间区间查询才能确定，反而增加判定路径的复杂度。代价是丢失历史阈值的追溯能力，记录在 Risks 中。

备选：把阈值写进 `gis_warning_rule.threshold_value`。否决原因：阈值是**按设备**派生的，而规则表是**按指标**配置的；把 55 台设备的阈值塞进规则表会让规则表退化成设备维表。

### D4: 状态机落独立表，按「设备 + 指标 + 报警类型」维护

新增 `gis_water_quality_warning_state`，唯一键 `(device_id, metric_code, state_key)`，`state_key` 取条件类型取值：

- 计数：`rise_count`（连续上涨次数）、`confirm_count`（阈值窗口内连续达标点数）、`recover_count`（连续满足恢复条件的点数）、`flat_count`（连续不再上涨次数）
- 阶段：`state`（`NORMAL` / `RISING_RISK` / `PENDING_CONFIRM` / `FIRING` / `RECOVERING`）
- 连续性：`last_point_time`（上一个已评估采样点的时刻，用于算 Δt 与判连续段）、`segment_start_time`
- 追溯：`last_value` / `last_eval_time` / `open_warning_id`（当前未闭环的预警记录 ID，用于恢复时精确定位）

`open_warning_id` 是本设计的关键字段：恢复时直接按 ID 定位要闭环的记录，不需要再靠「设备 + 指标 + 规则」模糊查询，避免误关到别的规则产生的记录。

> 「水位异常」是跨指标的瞬时判定，不累计计数，但需要一个状态键来保证「已报就不重复报」，`state_key = WATER_LEVEL_ABNORMAL`，`metric_code` 取值固定为 `COD`（该规则的左值指标）。

### D5: 评估用「定时增量扫描」，不用写时触发 ⭐

**这是本变更最关键的架构决策。**

规则文档有三处硬性要求，在写时触发模型下无法满足：

1. 设备异常第 4 条尖峰判据 `x_t > 3·max(x_{t-1}, x_{t+1})` 需要**下一个点**；
2. 水位异常需要**同一时刻的另一个指标**，而 COD 与电导率是两次独立的 `write()` 调用；
3. 设备异常需要**最近 8 点**、持续上涨需要**5 点**、确认需要**4 点**，都是窗口判定。

因此改为：新增 `GisWaterQualityWarningScheduler`，`@Scheduled(fixedDelayString="${gis.water-quality-warning.scan-interval:300000}")`（默认 5 分钟）+ `@ConditionalOnProperty` 开关。每轮：

```
1. 取「已启用且属于水质指标（COD / 电导率）」的规则，按 metric_code 归组
2. 取候选设备集合：有水质采集任务且启用的设备（MySQL 解析 device_code 集合）
3. 对每个 (device, metric)：从 TDengine 读「上次评估时间 - 回看余量」以来的点
4. 去重 → 按 collectTime 升序 → 逐点推进状态机
5. 每个点判定时，前向窗口（8/5/4 点）与 x_{t-1} 从已加载序列取，x_{t+1} 从序列下一条取
6. 序列末尾的点若没有下一点，本轮跳过，留待下一轮（此时它已成为中间点）
7. 水位异常：同一轮内把 COD 与电导率的点按 collectTime 建索引后逐点对齐判定
8. 提交状态与报警，回写 last_eval_time
```

为什么默认 5 分钟扫描：采样间隔是 10 分钟（实测口径），5 分钟扫描保证每个新点最多延迟一轮就被评估，同时远高于业务对水质报警的时效要求。

为什么不用写时触发的「延迟一个点评估」（写入 t 点时评估 t-1 点）：该方案确实能让 `x_{t+1}` 可得，但**跨指标对齐仍不成立**（COD 与电导率的 t 点到达顺序不确定），且设备停采时 t-1 会永远悬空。定时扫描对三种情形都成立。

代价：报警延迟从「实时」变为「最长一轮扫描间隔」。对 10 分钟一个采样点的水质场景不构成问题。

### D6: 口径参数进数据库表，工程常量留在代码 ⭐（已修订）

> **本条经历过一次修订**，修订原因是实施期的评审意见：早期版本把所有算法取值都固化为代码常量，理由是「这些是算法定义而非运营可调项，配置化会让算法正确性无法被单测守住」。这个理由**只对一半成立**——它对数学常量成立，对「口径标定值」不成立。

**修订后的划分**（按「改它算不算改变算法定义」划线）：

| 类别 | 处置 | 包含 |
|---|---|---|
| **口径参数**（甲方定的标定值，试运行阶段几乎一定会调） | **数据库表 `gis_water_quality_warning_param` + 内存缓存** | 众数覆盖率、MAD→σ 系数、σ 倍数、容差比例与下限、异常上界倍数、最小样本数、阈值周期与窗口、回看点、贴底率、尖峰倍数与邻点比、连续性上下界、各指标量程与贴底判据 |
| **工程常量**（改了影响运行行为，但不是业务口径） | 代码常量 | 单轮/单窗口读取上限、评估上下文分钟数、首次回溯分钟数、规则默认确认与恢复点数、三级报警的默认阈值与倍数 |

为什么口径参数选**数据库表**而不是 yml：

1. **不需要重启**。yml 由 Spring 在启动期绑定，改一次要重启服务；试运行期调参是高频动作，重启成本不可接受。
2. **可以在管理端自助调整**，运维不必每次都找开发。对应提供一个只读列表 + 改值的界面（`/gis/water-quality-warning-param`），**不提供增删**——参数的键、作用域与值类型是算法的结构，改它们等于换了一套算法，应由开发侧用增量脚本处理。
3. 表结构用「一参数一行」而非「一列一参数」：规则文档后续很可能再补口径，一参数一行意味着新增参数只需插一行数据，不必改表结构、实体与管理端表单。

代价与配套：

- **必须缓存**：参数在每个采样点、每条规则上都要读，不缓存会打爆数据库。缓存在 `GisCacheNames.GIS_WATER_QUALITY_PARAM`，改值后由服务清缓存，即改即生效。
- **必须校验**：写入时校验为正数、数值可解析，并做**跨字段校验**（连续性下界不得大于上界）。后者是最难排查的一类配置事故——写反之后「任何间隔都不同段」，整套报警静默失效且不报任何错。
- **必须有默认值兜底**：`GisWaterQualityAlgorithmParams.DEFAULT_VALUES` 是完整的出厂清单，表里缺键回落默认值、多出未声明的脏键被忽略并告警。这样「表被改坏」不会让引擎崩，也允许补丁式增补参数。
- **脚本初始值必须与代码默认值一致**：否则界面上「是否已改」的标记在刚初始化完就全是「已改」，运维再也无法分辨哪些参数被人动过。由 `GisWaterQualityWarningParamPolicyTest#seedScriptValuesMatchCodeDefaults` 逐键比对守住。

实现形态：纯函数不再自己读常量，而是接收一个 `GisWaterQualityAlgorithmParams`；调用方（评估服务、阈值服务）从缓存服务取一次、沿调用链传下去。这样纯函数仍然无状态、可直接用参数对象构造测试。**刻意不保留「不传参数」的重载**——那会让新增调用点悄悄绕过表值，编译器强制每个调用点显式给出参数来源。

### D7: 去重口径 = 同 (设备, 指标, 采样时刻) 取最后写入的一条

实测确认重复点普遍存在（最多一组 23 条），且 `history_id` 是随写入单调递增的雪花号（实测 `2099831768057745408` 对应较新时刻）。因此去重规则：

- 键：`(device_code, metric_code, collect_time)`
- 保留：`history_id` 最大者
- 理由：同一采样时刻被多次上报时，最后一次写入代表最新的修正值（平台侧数据修正、或重试补写）。保留首条会让「平台先报错值再修正」的场景固化成错值。

该口径编码为独立的纯函数（`GisWaterQualityPointDedup`）以便单测直接断言，不藏在 SQL 里。

### D8: 自动恢复引入新终态，不复用 `CLOSED`

自动恢复把预警记录流转到一个**新终态**（`AUTO_RECOVERED`），而不是复用既有的 `CLOSED`。

理由：`CLOSED` 在现有语义中是**人工处置动作**的结果——`GisWarningRecordServiceImpl.processBatch` 在流转到 `CLOSED` 时会校验合法前置状态并写入 `gis_warning_process_record`（处置轨迹）。若自动恢复复用 `CLOSED`：

- 处置轨迹会失真（看起来像有人手工关过单）；
- 现有流程的 `if (CLOSED.equals(afterStatus) ...)` 分支可能被自动流转意外触发；
- 运维无法区分「自动恢复」与「人工关闭」。

新终态天然排除在既有「未闭环」判定之外——`GisWarningRecordMapper` 的未闭环集合是硬编码的 `('PENDING','PROCESSING','PROCESSED')`，新终态不在其中，因此**不需要改任何既有查询**。同时 `countUnhandled` 用的是 `('PENDING','PROCESSING')`，自动恢复的记录也不再计入未闭环数，符合业务直觉。

自动恢复**只写** `warning_status` / `close_time` / `remark`，**不写** `gis_warning_process_record`。需要在同步的表里加 `gis_warning_status` 字典取值。⚠️ 该字典在 Redis 中永不过期，脚本执行后必须刷新缓存 + 前端整页刷新。

### D9: 冷启动样本不足时保守不出阈值、不报警

规则文档没有写「设备没有 30 天数据时怎么办」。本设计的选择：**窗口内有效样本不足以支撑统计量时，不产出阈值，判定链在「阈值取值」这一步对该指标终止**——即该设备该指标不产生**依赖阈值**的报警，阈值表记 `calc_status = INSUFFICIENT` 并留下 `sample_count` 与 `remark`。

理由：用不足的样本算 `median + 3 × 1.4826 × MAD` 会得到极不稳定的阈值，宁可静默也不误报。反过来「先报警后调阈值」会让运维对报警失去信任。

**哪些报警不受影响**（按公式实际依赖关系划分，而非按「水质报警」这个分类）：

| 报警 | 是否依赖阈值 | 冷启动时 |
|---|---|---|
| 水位异常 | 否（只看是否贴底） | 照常 |
| 指标设备异常 | 仅「超过异常上界」一条判据依赖，其余三条不依赖 | 照常（该判据暂不参与） |
| 三级严重超标 —— COD | 否（固定阈值 40） | 照常 |
| 三级严重超标 —— 电导率 | 是（`1.3 × T2`） | 不产出 |
| 二级破阈 / 超阈值 | 是（窗口判据 `x >= T2`） | 不产出 |
| 持续上涨风险 | **否**（纯趋势判据，不含 `T2`） | **照常** |

> **修正说明**：本条早期版本把「持续上涨风险」也列进了依赖阈值的集合，那是按「水质报警」这一分类想当然划分的结果。实际实现后发现它的判据只有「连续 4 次上涨」，与 `T2` 无关，把它挡在阈值之外等于用一个不相关的统计量去抑制一个纯趋势信号。因此改为**不依赖阈值、冷启动照常**。spec 中「不依赖阈值的报警不受影响」列举了水位异常、设备异常与固定阈值报警，本项不与该表述冲突（该表述列举的是「照常」项，而非穷举排除项）。

最小样本量取「能够算出有统计意义的 MAD」的经验下界（20 点），并以常量 `MIN_THRESHOLD_SAMPLE_COUNT` 表达，待甲方确认后调整（见 Open Questions Q3）。

### D10: 停用既有两条 COD/电导率 `CONTINUOUS_RISING` 规则

实测确认 `cod_continuous_rising` / `conductivity_continuous_rising` 当前是**启用**状态（`enabled='0'` = 启用），会由现有引擎按旧语义出报，与新引擎的「持续上涨风险」重复。

处置：增量脚本把这两条规则置为停用（`enabled='1'`），并在脚本注释中写明原因与新引擎的接管关系。**不删除**这两条规则（保留可回溯，且运维若发现新引擎行为不符预期，可临时启用回退）。

### D11: 水位异常按同一采样时刻精确对齐，容忍窗口可配

规则文档写「当前点同时满足 `x_COD <= 0.1` 且 `x_EC = 0`」，但没说两个指标的采样时刻是否严格相同。实测两者来自同一平台的同一次拉取，理论上 `collectTime` 一致。

选择：**默认按 `collectTime` 精确相等对齐**（容忍窗口 `0`），同时把容忍窗口做成配置项 `gis.water-quality-warning.water-level-align-tolerance-seconds`，以便出现实际错位时可调整而不必改代码。

理由：精确对齐语义最清晰、最容易单测；而容忍窗口是「语义放宽」，放宽幅度应由实际数据决定而不是先验猜测。

### D12: 报警判定顺序严格按规则文档 §1，水位异常前置

规则文档 §1 给出的顺序是「去重 → 时间连续性 → 有效值 → 设备异常 → 阈值 → 三级 → 连续4次上涨 → 二级破阈 → 超阈值」，但 §2.5 又说水位异常「优先于设备异常和其他水质报警」。合并后的实际执行顺序：

```
去重
→ 时间连续性（不满足则断段，本点不参与报警）
→ 有效值检查（识别 无效 / 超量程 / 贴底）
→ 水位异常（两指标同时贴底 ⇒ 立即报警，本轮判定终止）
→ 设备异常（命中 ⇒ 只报对应指标设备异常，本轮判定终止）
→ 阈值取值（冷启动不足 ⇒ 本轮判定终止）
→ 三级报警（立即，不累计）
→ 连续 4 次上涨
→ 二级破阈
→ 超阈值报警
```

「水位异常」与「设备异常」在文档中是**互斥门**语义（"不进入水质报警"、"覆盖设备异常和其他水质报警"），因此命中即终止本轮判定，不是并列产出多条报警。这一点会被单测显式守住（同时满足时只出一条水位异常）。

### D13: 报警命名沿用规则表的 `rule_name`

规则文档 §4 要求「按 指标 + 级别 + 报警类型 细化」报警名称，例如 `COD三级严重超标报警`、`电导率二级破阈报警`。

`gis_warning_rule` 已有 `rule_name`，且 `GisWarningEvaluateServiceImpl.createWarning` 本就把 `rule_name` 写进 `warning_title`。因此**不需要新的命名逻辑**，只需在种子数据中按「指标名 + 级别 + 报警类型」的口径命名。11 条规则的名称在种子脚本中固化。

### D14: 阈值计算与评估都经 `GisTdengineMonitorDataHistoryStore`

阈值派生需要读 30 天窗口（单设备单指标约 2880 点），评估需要读增量窗口。两者都读 TDengine。

必须经 store（`@DS("tdengine")` + `@Transactional(NOT_SUPPORTED)`），**不得**注入 `GisMonitorDataHistoryTaosMapper`——否则 `GisTdengineMapperAccessPolicyTest` 会失败，且在事务内会静默把 TDengine SQL 发给 MySQL。

若既有 store 方法不足以支撑（例如需要按 `collect_time` 区间 + 全量拉取 2880 点），优先**扩展 store 的既有方法签名**而非新增 Mapper 引用点；任何对 `GisMonitorDataHistoryTaosMapper.xml` 的 where / order 片段改动都必须同步 `GisTdengineSqlPolicyTest`。

### D15: 「有效样本」的口径 = 可参与判定的样本，贴底与超量程都排除

规则文档 §3.1 写「有效样本排序」，但没有定义「有效」。实测数据让这个口径变得关键：dev 库 COD 有 7955 个点 `<= 0.1`（15.5%）、电导率有 7530 个点 `= 0`（15.9%）。

本设计取：**有效样本 = 通过有效值检查、可参与判定的样本**，即 COD 的 `0.1 < x < 499` 与电导率的 `x > 0`。贴底值与超量程值都不进入统计。

理由：贴底通常意味着传感器干涸或无水（这正是「水位异常」要表达的场景），把它计入会让 `L_mode` 被拉到 0、窗口宽度被撑大，由此导出的 `U_normal` 明显偏高——等于**人为抬高报警门槛**，越是设备异常频发的站点越报不出来。这与「自适应阈值」的初衷相反。

该口径由 `GisWaterQualityThresholdCalculatorTest#codBottomAndOverRangeSamplesAreExcluded` 与 `#conductivityBottomSamplesAreExcluded` 守住。

### D16: `U_normal` 是兜底项而非会独立胜出的分支（实现观察）

规则文档的电导率公式是 `T2 = min(P95, median + 3×1.4826×MAD, U_normal)`，其中阈值样本集是 `S_EC = {x | L_mode <= x <= U_mode}`。

实现后发现一个数学事实：**第三个待选项 `U_normal` 永远不可能成为最小值**。因为阈值样本被限定在 `[L_mode, U_mode]` 内，所以 `P95 <= U_mode`；而 `U_normal = U_mode + ε` 且 `ε >= 容差下限 = 1.0 > 0`，于是恒有 `P95 < U_normal`。

这意味着第三项的实际作用是「保证阈值不超过日常上界」的**兜底语义**，而不是一个会独立胜出的分支。本实现仍按文档逐字实现三项取最小值（`Math.min` 三个参数），不删减该项，以免日后规则文档调整样本集时失效；同时在单测里把不变式 `T2 <= U_normal` 与 `T2 <= P95` 固定下来，使该观察可见。

若甲方本意是「`U_normal` 作为阈值上界参与裁剪」（与当前实现的结论一致），则无需改动；若本意是别的（例如样本集应放宽到全部有效样本），需要调整并同步单测。

### D17: 建表列名避开 MySQL 8 保留字

实测踩到：状态表的「上一个采样点数值」若命名为 `last_value`，建表直接语法错误（`last_value` 是 MySQL 8 保留字），而 MyBatis-Plus 生成的 SQL **不会**给列名加反引号，因此即便建表成功，运行期查询也会失败。

处置：改名为 `last_point_value`，并由 `GisWaterQualityWarningSqlPolicyTest#reservedWordsAreNotUsedAsColumnNames` 与 `#tableColumnsCoverEntityFields` 双重守住——后者以实体字段反射反查建表列，能同时发现「加了字段忘了加列」与「字段名撞保留字」两类问题。

### D18: 11 条规则归约为一个通用计数状态机

《水质报警规则》§4 的 11 条规则形态一致：**连续满足触发条件 N 个点则报警，连续满足恢复条件 M 个点则恢复**。差别只在 N、M 与「什么算满足」。因此只实现一套计数逻辑（`GisWaterQualityRuleStateMachine`），由调用方逐点求出 `conditionMet` / `recoverMet` 传进来，避免 11 份相似的状态流转代码。

各规则的 N / M：

| 规则 | N | M |
|---|---|---|
| 水位异常、指标设备异常、三级严重超标 | 1 | 1 |
| 持续上涨风险 | 5 个点（= 4 次上涨） | 2 |
| 二级破阈 | 4 | 4 |
| 超阈值 | 3 | 4 |

**「5 个点」到「4 次上涨」的换算**由 `GisWaterQualityRuleSupport#requiredRiseCount` 承担：逐点判定时每个点只能回答「本点相对前一点是否上涨」，因此需要累计的是 `确认点数 - 1`。<b>这是整套规则里唯一一处「配置点数 ≠ 累计次数」的地方</b>，刻意收拢到一个具名方法里并配单测，避免以后被当作 off-by-one 改掉。

### D19: 恢复计数只由「合格点」累加，非合格点既不确认也不恢复

规则文档里，值比较型规则的恢复条件写得很朴素（「连续 4 点低于 T2」）。若照字面把贴底点（`COD <= 0.1`、电导率 `= 0`）也算作「低于 T2」，就会出现**干涸的传感器把水质报警关掉**的情形——而这恰恰是最不该被当作恢复证据的形态。

因此统一约定：**非合格点（贴底、无效、超量程）在触发与恢复两个方向上都记为「不满足」**，计数一并清零。配合 D12 的互斥门，得到三条一致的行为：

- 水位异常命中时，该时刻其他规则既不确认也不恢复；
- 设备异常命中时，该指标的阈值驱动规则（三级、持续上涨、二级破阈、超阈值）既不确认也不恢复；
- 空窗（断段）时确认与恢复计数都清零，但**已经在报警中的记录保持**——空窗不是恢复证据，报警要等到明确的恢复点才闭环。

代价：一台长期处于设备异常的设备，其三级报警会一直挂到数据恢复正常，不会自动关闭。这是有意为之——数据不可信时不应当声称风险已解除。

### D20: 预警记录的企业维度取自历史数据行，不取自设备

`GisMonitorDevice` 实体上**没有** `enterpriseId` 字段（实测），而 `GisWarningRecord` 需要它做企业维度的看板统计。既有引擎是从 TDengine 历史行的 `enterprise_id` 列取的。

处置：把 `deptId` / `enterpriseId` 一并带进 `GisWaterQualitySamplePoint`，开单时优先用采样点上的值、`deptId` 缺失时回落设备的园区。这样新引擎与既有引擎的企业归属口径一致，不会出现「同一台设备的报警在两个引擎里归到不同企业」。

### D21: 三道互斥门抽为纯函数 `GisWaterQualityGateSupport` ⭐

规则文档 §1 的「例外优先」条款在实现上是三道互斥门（水位异常 > 设备异常 > 阈值缺失）。原实现把它们内联在 `resolveGround` 的 `if` 与 `switch` 分支里，要验证只能装配 9 个 Spring Bean。

处置：抽成 `GisWaterQualityGateSupport`（3 个单一职责方法 + 1 个 `blocked` 组合方法），`resolveGround` 只调用 `blocked(...)`。收益有三：

1. **可穷举验证**：11 项单测覆盖每道门的正反两面、门间优先级、冷启动期望，无需 Spring 上下文。
2. **顺序不会被写反**：门序集中在 `blocked` 一处，调用方无从写错。顺序写反的表现只是「水位异常被设备异常抢先报出」，不会有任何报错，属最难自查的一类缺陷。
3. **反向约束显式化**：把「设备异常**不**挡设备异常自身」与「**不**挡持续上涨风险」写成断言与注释——这两条是最容易被「顺手加进门槛」改坏的。

原 `THRESHOLD_DRIVEN_RULES` 常量删除：它的语义（哪些规则依赖 T2）已由门控类唯一表达，两处定义迟早会漂移。

### D22: 预警内容与规则备注解耦，阈值说明只覆盖确实带阈值的类型

阶段二实现的 `thresholdDesc` 在非「三级严重超标」时回落 `rule.remark`，而 `remark` 在种子数据里承载的是给人看的规则说明（如「按 COD 状态机独立判断」「不设最小涨幅」）。两者混用会让这类文字出现在**报警正文**里，与现场判断无关。

处置：

- `thresholdDesc` 只对确实带阈值的类型产出说明：三级严重超标给「阈值 > 40 / 1.3×T2」；二级破阈与超阈值给「二级阈值 T2 = {值}」；水位异常、设备异常、持续上涨风险返回空串。
- 顺带把派生 `T2` 作为模板变量 `{t2}` 暴露，并把默认模板的硬编码「数值异常」换成 `{ruleName}`，让不同报警的正文可区分。

处置的副产品：种子数据可以放心把规则文档的备注原文写进 `remark`，不必担心泄漏到告警文本。

### D23: 阈值查询按部门数据权限过滤，详情走独立端点

阈值核查页面向登录用户，必须与列表页可见范围一致。两处修正：

1. **查询 Mapper 改继承 `GisDeptDataPermissionMapper`**（原为 `BaseMapperPlus`）。⚠️ 数据权限只作用于 `selectVoPage` / `selectVoList` / `selectById` / `selectByIds`；定时任务与判定链走的 `selectByDeviceAndMetric` 用的是 `selectOne`，**不带**权限——任务里没有登录上下文，带权限会静默漏设备。这个边界写在 Mapper 的类注释里。
2. **详情用 `GET /{thresholdId}` 独立端点**，而非复用列表行数据。后者会让 `gis:waterQualityThreshold:query` 权限点在后端无人校验、形同虚设（按钮藏了，接口却能被直接调用）。端点走 `selectVoById` → `selectById`，天然带部门数据权限。

## Risks / Trade-offs

- [Risk] **算法实现偏差**：规则文档以 LaTeX 公式表达（85% 众数区间、`median + 3 × 1.4826 × MAD`、`min(P95, median + 3σ, U_normal)`），实现细节有歧义空间（如众数区间的并列最小宽度如何取舍、`P95` 的插值口径、`k = ceil(0.85n)` 的取整方向）→ 把每个统计量实现为独立纯函数并配独立单测；对并列最小宽度取**下标最小**的窗口（确定性选择），对 `P95` 用**最近秩法**（不插值）。这些口径写进 spec 并被测试固定，避免「实现随风飘」。
- [Risk] **两套评估逻辑并存导致认知负担** → 用独立的 `condition_type` 取值把两者在数据层就分开；在规则管理页对新增取值加说明；`RISING_RISK` 与 `CONTINUOUS_RISING` 的差异写入字典标签与设计文档。
- [Risk] **TDengine 读取路径未在运行期验证过** → 阈值刷新开关默认关闭，首次启用时需专人看日志；`loadWindow` 复用既有的 `queryDeviceHistory`（第 3 个 `type` 参数被底层实现忽略），排序与去重在 Java 侧完成。
- [Risk] **菜单与权限点写错只在运行时暴露**（白页或 403）→ 用脚本策略测试反向校验：每个 `perms` 必须在控制器上有对应 `@SaCheckPermission`，每个 `component` 必须指向前端真实存在的页面文件。
- [Risk] 阈值表只存当前有效值，**丢失历史阈值追溯** → 判定只需当前值；若后续需要追溯（例如解释「为什么上个月报了警」），可加一张快照表按 `calc_time` 追加，不影响本变更的判定路径。
- [Risk] 定时扫描是单实例假设，多实例部署时会**并发重复评估** → 状态表的唯一键 `(device_id, metric_code, state_key)` 承担并发保护：用「先按唯一键 upsert 状态、再据状态产出报警」的顺序，且 `open_warning_id` 非空时不重复开单。若后续多实例部署，需补分布式锁（属独立的部署话题，记录在 Open Questions）。
- [Risk] 历史数据不补算，**上线初期阈值基于现有数据**（dev 库 COD 有 56 天数据，够 30 天窗口；但新接入设备可能不足）→ 冷启动按 D9 保守处理，`calc_status=INSUFFICIENT` 在阈值核查页可见。
- [Risk] 新增建表脚本写在增量脚本里，与既有表定义来源不一致（`script/sql/` 无 `gis_warning_rule` 建表）→ 脚本用 `information_schema` 判重 + `prepare/execute` 幂等，既有运行时存在的表不会被重建；同时在脚本注释中记录这一不一致，避免后人误以为基础脚本可重放。
- [Risk] 字典新增取值后**未刷缓存**导致界面选不到 → 脚本注释 + `GisWaterQualityWarningSeedSqlPolicyTest` 守住「新增条件类型取值都有字典条目」；运维步骤写入 tasks 的验证节。
- [Risk] 5 分钟扫描间隔 × 55 台 COD 设备 + 11 台电导率设备，单轮 TDengine 读取量为增量窗口（通常 1–2 个点/设备）→ 读取量极小。真正的重读发生在 30 天阈值的重算（单设备约 2880 点，66 个组合约 19 万点），且每天只为到期的那部分设备重算 → 可接受；若后续设备数大幅增长需分批。
- [Risk] `confirm_points` / `recover_points` / `threshold_multiplier` 三列对旧数据为 `NULL` → 引擎对 `NULL` 取规则文档的默认值（而非报错），保证脚本执行前的窗口期不产生异常。

## Migration Plan

改动可拆成三段，每段独立可验证：

1. **数据模型 + 阈值派生**：建表、扩列、`GisWaterQualityThresholdCalculator` + 纯统计函数 + 单测。此时阈值可算可查，尚不影响任何既有行为。
2. **评估引擎 + 状态机**：D12 的判定流水线、状态表读写、自动恢复、调度器。此时报警开始产出，但调度开关默认**关闭**。
3. **种子数据 + 前端**：11 条规则、字典取值、停用既有两条规则、规则管理页字段与联动、阈值核查页。

上线顺序与回滚：

1. dev 执行增量脚本（幂等，跑两遍验证无新增无报错）。
2. **刷新字典缓存**（`DELETE /system/dict/type/refreshCache`），前端整页刷新，确认新增条件类型与状态在界面可选。
3. 打开 `gis.water-quality-warning.threshold-refresh-enabled=true`，在阈值核查页确认 66 个 (设备, 指标) 组合陆续算出阈值；`INSUFFICIENT` 的逐个确认样本量。
4. 打开 `gis.water-quality-warning.evaluation-enabled=true`，观察一个扫描周期：`gis_water_quality_warning_state` 出现状态行、`gis_warning_record` 出现新规则产出的记录。
5. 人工构造一条可恢复的数据序列，确认记录被自动流转到新终态且**未产生** `gis_warning_process_record`。
6. 确认既有预警行为不变：现有 `GT`/`LT`/`OUT_OF_RANGE` 规则照常命中。
7. 回滚：两个开关置 `false` 即停止新引擎（既不评估也不重算阈值）；种子数据按 `del_flag` 逻辑删除；新增表可保留（不影响既有链路）。

## Open Questions

1. **采集间隔按 10 分钟还是 15 分钟？** 规则文档写「15 分钟/点」，实测 `gis_device_collect_task.collect_interval = 600`（10 分钟）。连续性判据 `5 <= Δt <= 25` 对两者都成立，但「连续 4 次上涨」的时间跨度会从 30 分钟变为 60 分钟。**本变更不改采集间隔**，按现状（10 分钟）实现；若甲方要求改，属采集配置变更，不影响本引擎代码。
2. **规则文档 §3.7 与 §4 总表的口径冲突**：§3.7 标题为「设备异常高值报警」，写「等级为 1 级」，未写「确认点数」；§4 总表第 9/10 行的名称是「COD/电导率超阈值报警，可能检测设备出现异常」，确认点数为 3 点。**本变更以 §4 总表为准**（名称与确认点数按表格），并在种子数据中固化。需甲方确认 §3.7 是否为同一规则的另一表述。
3. **冷启动最小样本量**：规则文档未定义。本设计取 20 点（`MIN_THRESHOLD_SAMPLE_COUNT`）作为「能算出有统计意义的 MAD」的经验下界，需甲方确认。
4. **历史报警是否补算**：本变更**不回算**历史。若甲方希望上线时立即看到历史区间的报警，需要单独评估数据量与性能。
5. **多实例部署的并发保护**：本设计的并发保护依赖状态表唯一键，是「单实例安全、多实例可能出现重复评估」的水平。若生产为多实例，需要补充分布式锁或把评估任务收敛到单节点。
6. **是否需要阈值历史快照**：若运维需要解释「某次报警当时用的阈值是多少」，需加快照表。当前不实现。
7. **`P95` 的插值口径**：本设计取最近秩法（不插值）。若甲方有明确的分位数算法要求（如 Excel 的 `PERCENTILE.INC` 插值口径），需调整并同步单测。
8. **阈值刷新周期的起算点**：规则文档写「每 30 天更新一次」，未定义起算点是「首次计算时刻」还是「自然月」。本设计取「首次计算时刻 + 30 天」，即每台设备各自滚动。
9. **电导率公式第三项的意图**（实现观察，见 D16）：`T2 = min(P95, median + 3×1.4826×MAD, U_normal)` 中的 `U_normal` 在数学上永不可能成为最小值，实际起兜底作用。若本意是让 `U_normal` 参与裁剪（与当前实现结论一致），无需改动；若本意是别的（例如阈值样本集应放宽到全部有效样本而不限于 `[L_mode, U_mode]`），需要调整公式并同步单测。
10. **增量脚本的拆分为两份**（实施期决定）：引擎脚本只做附加性变更（建表、加列、加字典），规则种子脚本负责 11 条规则与**停用既有两条 `CONTINUOUS_RISING`**。理由是停用属行为变更——若与引擎脚本一同上线，在引擎尚未部署的环境里会出现「COD/电导率完全无报警」的回退。

## 已确认事项

- **不改采集间隔**：按现状 10 分钟实现，规则文档的「15 分钟/点」作为待确认项（Q1）保留。
- **算法常数不配置化**（D6）：`0.85` / `1.4826` / `3` / `0.05` / `2` / `8` / `0.75` / `0.3` / `5` / `25` / `0.1` / `499` / `1.0` 全部固化为具名常量。
- **不复用 `CONTINUOUS_RISING`**（D2）：新增 `RISING_RISK`，并停用既有两条规则（D10）。
- **自动恢复用新终态**（D8）：不复用 `CLOSED`，不写 `gis_warning_process_record`。
- **冷启动保守**（D9）：样本不足不出阈值、不报警，`calc_status=INSUFFICIENT` 可查。
- **不复用现有引擎、不修改其行为**（D1）：新引擎产出统一写 `gis_warning_record`，规则管理页、处置页、看板全部零改动复用。
- **水位异常默认精确对齐**（D11）：容忍窗口默认 0，可配置放宽。
