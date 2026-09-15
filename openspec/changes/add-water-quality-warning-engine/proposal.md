## Why

全椒县经开区分局提供了一份《水质报警规则》，要求对 COD 与电导率两个指标做**自适应阈值**判定与**多级报警**。该规则的数据口径（15 分钟/点、阈值每 30 天滚动重算）、判定口径（连续 4 次上涨、4 点确认、三级立即报警）、恢复口径（连续 N 点回归）都与平台现有的预警引擎**不是同一套语义**。

现有预警引擎（`GisWarningEvaluateServiceImpl`）的实际能力边界：

- **触发模型**：由 `GisMonitorDataWriteServiceImpl.write()` 在写库事务内**按单个点同步触发**，一次只看得见「当前点 + 该指标的历史窗口」。
- **阈值模型**：全部是人工录入的常量（`gis_warning_rule.threshold_value` / `threshold_min` / `threshold_max`），一次录入不再变化。全模块**没有任何统计学阈值派生实现**（`MAD` / `1.4826` / `quantile` / `P95` / 众数 均无匹配）。
- **判定模型**：实际只实现了 `GT` / `LT` / `OUT_OF_RANGE` / `DATA_ABNORMAL` 四个单点比较，以及 `CONTINUOUS_RISING` 一个窗口判定（语义为「窗口内逐点不下降 + 总升幅达标」）。`CONTINUOUS_EXCEEDED` / `DURATION_EXCEEDED` 是**死枚举**，落到 `default -> false` 永不命中。
- **状态模型**：无跨点状态记忆。除了「是否已存在未闭环记录」这一条去重查询外，不保存任何计数或阶段。
- **恢复模型**：**没有自动闭环能力**。全模块搜不到任何设置 `close_time` 或流转到终态的代码路径；预警记录只能由人工在处置页关闭。
- **指标维度**：一次只看一个 `metricCode`，无法做跨指标联合判定。

而这套新规则要求的是：**批量窗口 + 派生阈值 + 按指标独立的状态机 + 显式恢复条件**。逐项对照：

| 新规则要求 | 现有引擎 |
|---|---|
| 阈值从近 30 天数据派生（85% 众数区间、MAD、P95） | 无，只有人工常量 |
| 阈值每 30 天滚动重算、期间冻结 | 无 |
| 设备异常判定需要 `x_{t-1}`、`x_{t+1}` 与 8 点窗口 | 写时触发，`x_{t+1}` 尚不存在 |
| 连续 4 次上涨 / 4 点确认 / 连续 2 次不再上涨 | 无状态计数 |
| 水位异常需 COD 与电导率**同时**贴底 | 单指标 |
| 每条规则都有显式恢复条件 | 无自动恢复 |

同时，实测数据证明这些规则不是纸上要求：近两个月 TDengine 中 COD 有 51326 点（其中 `<=0.1` 贴底 7955 点、`>=499` 超量程 162 点），电导率有 47332 点（其中 `=0` 贴底 7530 点）；同一 `(device_code, metric_code, collect_time)` 存在最多 23 条重复写入，**去重是真实需求**。

## What Changes

**一、新增自适应阈值能力**

- 新增阈值派生算法：按 85% 众数区间求 `L_mode`/`U_mode`，导出容差 `ε`、日常上界 `U_normal`、异常上界 `U_abnormal`；COD 用 `median + 3 × 1.4826 × MAD` 求 `T2`，电导率用 `P95`、`median + 3 × 1.4826 × MAD`、`U_normal` 三者取最小求 `T2`。**算法常数全部固化为引擎内的具名常量**，不做配置化。
- 新增阈值落库表，按「一设备一指标一条当前有效阈值」保存派生结果与计算窗口，供报警判定读取、供运维核查。
- 新增阈值滚动刷新任务：按 30 天周期从 TDengine 前 30 天窗口重算，期间阈值保持固定；窗口内样本不足时不产出阈值（保守不报警）并留下可排查的状态。

**二、新增水质规则评估引擎**

- 新增独立评估引擎，实现《水质报警规则》§1 的计算顺序：去重 → 时间连续性 → 有效值 → 水位异常 → 设备异常 → 阈值 → 三级报警 → 连续 4 次上涨 → 二级破阈 → 超阈值报警。
- 引擎按**定时增量扫描**驱动，而非写时触发——这是让 `x_{t+1}` 邻点、8 点窗口、跨指标对齐三件事同时成立的前提。
- 新增按指标独立的状态表，保存连续上涨次数、阈值窗口确认点数、恢复点数、连续段边界等状态；COD 与电导率互不共用。
- 新增自动恢复：恢复条件满足时把预警记录流转到新的终态，且**不产生人工处置记录**。

**三、复用既有预警外壳**

- 规则配置复用 `gis_warning_rule`：新增 `confirm_points` / `recover_points` / `threshold_multiplier` 三列，并新增 6 个条件类型取值。规则名、等级、类型、内容模板、启停全部沿用既有的规则管理页与字典。
- 报警产出复用 `gis_warning_record` + `GisNotificationLog` + 处置页 + 看板，**新增一个终态枚举值**用于承载自动恢复。
- 停用既有的两条 COD/电导率 `CONTINUOUS_RISING` 规则（避免与新引擎的「持续上涨风险」重复出报）。

**四、种子数据**

- 新增幂等增量脚本：11 条水质报警规则、相关字典取值、表结构增量。
- 规则按《水质报警规则》§4 总表逐行落库，规则名采用「指标 + 级别 + 报警类型」口径。

## Capabilities

### New Capabilities

- `water-quality-adaptive-threshold`：水质指标的自适应阈值派生——按 85% 众数区间、中位数绝对偏差、分位数与日常上界推导两级阈值，并按 30 天周期从滚动窗口重算、期间冻结。
- `water-quality-warning-evaluation`：水质规则评估引擎——采样点去重与连续性判定、有效值与设备异常前置检查、水位异常跨指标判定、三级/二级/超阈值/持续上涨各报警的确认与恢复，以及按指标独立的状态机。

### Modified Capabilities

无。本变更只新增能力。虽然复用了 `gis_warning_rule` / `gis_warning_record` 两张既有表与 `GisWarningStatusEnum`，但不改变现有预警引擎（`GisWarningEvaluateServiceImpl`）的行为语义、不改动三条被动接入通道、不改动统一写入链路的既有语义；新增的条件类型取值在现有引擎中落入 `default -> false` 分支，不会被误触发。

## Impact

- 后端（`ruoyi-modules/ruoyi-gis`，包 `org.dromara.gis`）：
  - 新增 `warning/water/`（评估引擎、阈值派生器、状态机、统计工具）与对应 DTO/Mapper/`scheduler`。
  - `GisWarningConditionTypeEnum` 新增 6 个取值（`WATER_LEVEL_ABNORMAL` / `DEVICE_VALUE_ABNORMAL` / `SEVERE_EXCEED` / `LEVEL2_BREACH` / `RISING_RISK` / `DIRECT_BREACH`）。
  - `GisWarningStatusEnum` 新增 1 个终态取值用于自动恢复。
  - `GisWarningRule` / `GisWarningRuleVo` / `GisWarningRuleBo` 新增 3 个字段。
  - **不修改** `GisWarningEvaluateServiceImpl`、`GisMonitorDataWriteServiceImpl` 的既有逻辑。
- 数据库：新增 2 张表（阈值表、状态表），扩展现有 `gis_warning_rule` 3 列；新增幂等增量脚本 `script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql`。
  - ⚠️ `gis_warning_rule` / `gis_warning_record` 的建表语句**不在** `script/sql/` 中（仅出现在 `docs/requirements/` 与既有 plan 文档里），因此本脚本需自带建表兜底与 `information_schema` 判重，不能假设基础脚本可重放。
- 字典：`gis_warning_condition_type` 新增 6 条、`gis_warning_status` 新增 1 条、`gis_warning_type` 复用既有 `WATER_QUALITY`。⚠️ `sys_dict` 缓存永不过期，脚本执行后需刷新缓存并前端整页刷新。
- 配置：`application-dev.yml` / `application-prod.yml` 的 `gis:` 下新增 `water-quality-warning.*`（评估开关、扫描间隔、阈值刷新开关、水位异常对齐容忍窗口）。
- 定时任务：沿用 `@Scheduled` + `@ConditionalOnProperty` 范式（`snail-job.enabled: false`），新增 2 个任务（阈值刷新、规则评估）。
- 数据访问：阈值计算与评估窗口读 TDengine，**必须经 `GisTdengineMonitorDataHistoryStore`**（切库铁律），不得直接注入 TDengine Mapper。
- 前端（`nanda-gis-web`）：规则管理页新增字段与条件类型的联动显隐；预警记录页新增自动恢复状态的展示与筛选；新增阈值核查页（只读）。
- 数据量：单设备单指标 30 天窗口约 2880 个原始点（10 分钟采集口径）。按当前 55 台 COD + 11 台电导率设备估算，阈值重算单轮读取量在十万点量级，可在 JVM 内存内完成统计，不需要 SQL 侧聚合。
- 回归风险：`GisTdengineSqlPolicyTest` 会真实渲染 `GisMonitorDataHistoryTaosMapper.xml` 的 SQL 并断言字面量，**若复用既有查询方法则不受影响**；如新增查询方法或调整 where 片段，必须同步更新该契约测试。
