## ADDED Requirements

### Requirement: 重置周期的参数化

系统 SHALL 提供一个全局作用域的算法口径参数 `reset_interval_hours`，取值类型为 `INT`，
语义为**周期长度（小时）**，出厂默认 `24`。该参数 SHALL 与既有算法口径参数同样由
`gis_water_quality_warning_param` 表承载并经内存缓存生效，改值后 SHALL 在缓存刷新后即时生效，
SHALL NOT 需要重启服务。

参数取值 SHALL 为任意正整数（`>= 1`）；取值 `0`、负数或非整数 SHALL 被拒绝。

#### Scenario: 读取到配置的周期

- **WHEN** 参数 `reset_interval_hours` 的值为 `24`
- **THEN** 引擎 SHALL 以 24 小时作为重置周期

#### Scenario: 未配置时回落到默认值

- **WHEN** 参数表中不存在 `reset_interval_hours` 行
- **THEN** 引擎 SHALL 回落到出厂默认 `24`，SHALL NOT 抛异常或跳过重置

#### Scenario: 改值后即时生效

- **WHEN** 运维把 `reset_interval_hours` 由 `24` 改为 `12`
- **THEN** 缓存刷新后的评估 SHALL 以 12 小时为周期，SHALL NOT 需要重启服务

#### Scenario: 拒绝非法取值

- **WHEN** 写入 `0`、`-6` 或 `1.5`
- **THEN** 系统 SHALL 拒绝写入并给出参数值不合法的错误

### Requirement: 重置边界的计算口径

重置边界 SHALL 由「锚定每日 `00:00` 的等间隔网格」确定：以固定基准日 `2026-01-01 00:00` 为第 0 期
起点，边界序列为 `基准日 + k × 周期小时数`（`k` 为非负整数）。基准日 SHALL 为代码常量，
SHALL NOT 随参数改动而平移——否则运维每改一次参数（甚至只改备注）重置日就会整体位移，
历史数据重放也无法复现。

周期为 24 的因数或倍数时，全部边界 SHALL 落在 `00:00`；其余取值（如 `5`、`36`）的边界会在一周内
轮转出不同钟点，此为等间隔网格的固有结果。

#### Scenario: 周期 24 小时

- **WHEN** 周期为 `24`
- **THEN** 重置边界 SHALL 为每日 `00:00`

#### Scenario: 周期 12 小时

- **WHEN** 周期为 `12`
- **THEN** 重置边界 SHALL 为每日 `00:00` 与 `12:00`

#### Scenario: 周期 48 小时按固定基准日展开

- **WHEN** 周期为 `48` 且基准日为 `2026-01-01 00:00`
- **THEN** 重置边界 SHALL 落在 `2026-09-22 00:00`、`2026-09-24 00:00`、`2026-09-26 00:00` 等
  相隔 48 小时的时刻

#### Scenario: 非整日倍数的周期

- **WHEN** 周期为 `5`
- **THEN** 边界 SHALL 依次落在 `00:00`、`05:00`、`10:00`、`15:00`、`20:00`、次日 `01:00` 等时刻，
  相邻边界间隔恒为 5 小时

#### Scenario: 周期为 1 小时

- **WHEN** 周期为 `1`
- **THEN** 重置边界 SHALL 为每个整点

### Requirement: 重置周期的跨越判定

判定 SHALL 以「同一状态行上次评估的采样点」与「本次评估的采样点」为输入，比较两点归属的重置周期：
两点落入不同周期时，SHALL 认定跨过了一次重置。

判定 SHALL 在状态机推进之前逐点进行，SHALL NOT 依赖独立的定时任务——定时任务在服务停机期间
会永久漏掉那次重置，且无法在历史数据重放时复现。同一批采样点重复评估 SHALL 得到相同的跨越判定。

#### Scenario: 同一周期内不触发重置

- **WHEN** 周期为 `24`，上次评估点为 `23:00`、本次为 `23:45`
- **THEN** 系统 SHALL NOT 认定跨过重置，累计计数 SHALL 照常累加

#### Scenario: 跨过边界触发重置

- **WHEN** 周期为 `24`，上次评估点为 `23:45`、本次为 `00:15`
- **THEN** 系统 SHALL 认定跨过了一次重置

#### Scenario: 采样点恰好落在边界上

- **WHEN** 周期为 `24`，上次评估点为 `23:45`、本次评估点为 `00:00`
- **THEN** `00:00` SHALL 归属新的重置周期，系统 SHALL 认定跨过了一次重置

#### Scenario: 跨过多个周期

- **WHEN** 上次评估点为 3 天前的 `23:45`、本次为今天的 `00:15`
- **THEN** 系统 SHALL 认定跨过了重置（跨越次数不影响结果，计数一律清零）

#### Scenario: 周期 12 小时下的两次边界

- **WHEN** 周期为 `12`，上次评估点为 `11:45`、本次为 `12:15`
- **THEN** 系统 SHALL 认定跨过了一次重置

#### Scenario: 周期 12 小时下不跨边界时照常累加

- **WHEN** 周期为 `12`，上次评估点为 `12:15`、本次为 `23:45`
- **THEN** 系统 SHALL NOT 认定跨过重置

#### Scenario: 重放同一批点结果一致

- **WHEN** 对同一段跨边界的采样点重复执行评估
- **THEN** 每次 SHALL 得到相同的跨越判定，SHALL NOT 因重放而多报或漏报

### Requirement: 跨重置边界时累计计数清零

认定跨过一次重置时，该设备该指标下**全部**水质规则的状态行 SHALL 被重置：确认计数、恢复计数、
上涨计数清零，阶段回到 `NORMAL`，未闭环指针清空。

该次重置 SHALL 同时断开连续段：跨重置边界的两个采样点 SHALL NOT 被视为同一连续段，
SHALL NOT 参与同一次窗口判定。

#### Scenario: 累计计数清零

- **WHEN** 持续上涨风险已累计 3 次上涨，下一个采样点跨过了重置边界
- **THEN** 该点 SHALL 不计入前一次的累计，上涨计数 SHALL 从零重新开始

#### Scenario: 截断语义使报警推迟

- **WHEN** 周期为 `24`，上一周期已累计 3 次上涨，新周期的第一个点继续上涨
- **THEN** 系统 SHALL NOT 因「累计 4 次」而触发报警，SHALL 重新累计至满足确认点数才触发

#### Scenario: 跨重置边界的两点不构成连续段

- **WHEN** 上次评估点为 `23:45`、本次为 `00:15`，间隔 30 分钟且周期为 `24`
- **THEN** 两点 SHALL NOT 被视为同一连续段

#### Scenario: 单点即报的规则不受计数清零影响

- **WHEN** 某指标在新周期的第一个点即满足水位异常、设备异常或三级严重超标的判据
- **THEN** 系统 SHALL 照常判定并报出该类报警（这些规则不依赖累计计数）

#### Scenario: 未发生跨越时不重置

- **WHEN** 上一轮评估与本次评估落在同一个重置周期内
- **THEN** 全部状态行的计数 SHALL 保持不变

### Requirement: 新增「已过期」终态

系统 SHALL 新增预警处置状态 `EXPIRED`（字典文案「已过期」），作为**周期重置关闭的专用终态**。
该状态 SHALL 为终态：记录一旦置为 `EXPIRED`，后续任何评估 SHALL NOT 再改动它。

与既有终态的关系 SHALL 保持可区分：人工关闭用 `CLOSED`（写处置轨迹、写操作人），
自动恢复用 `AUTO_RECOVERED`（引擎判定结果），周期重置用 `EXPIRED`（系统时间行为）。

`EXPIRED` SHALL 落在既有「未闭环」硬编码集合 `('PENDING','PROCESSING','PROCESSED')` 之外，
因此列表默认筛选、看板未处置统计、单条操作按钮的状态白名单 SHALL NOT 需要修改。
字典取值 SHALL 通过幂等脚本写入，SHALL NOT 依赖人工配置。

#### Scenario: 新状态落在未闭环集合之外

- **WHEN** 某记录被置为 `EXPIRED`
- **THEN** 它 SHALL NOT 被计入未处置统计，SHALL NOT 出现在以未闭环集合过滤的查询结果中

#### Scenario: 已过期是终态

- **WHEN** 某记录已为 `EXPIRED`，其后同一设备同一指标的数据继续上报或满足恢复条件
- **THEN** 该记录的状态与关闭时间 SHALL 保持不变

#### Scenario: 与人工关闭、自动恢复可区分

- **WHEN** 查看一条 `EXPIRED` 记录
- **THEN** 其状态 SHALL 与 `CLOSED`（人工关闭）、`AUTO_RECOVERED`（自动恢复）区分开，
  运维无需依赖 `close_time` 猜测关单来源

### Requirement: 跨重置边界时关闭未闭环报警

认定跨过一次重置时，系统 SHALL 将关闭该重置边界之前产生、且仍处于未闭环状态的预警记录置为
`EXPIRED`。关闭范围 SHALL 为预警类型 `WATER_QUALITY` 且处置状态属于未闭环集合
`('PENDING','PROCESSING','PROCESSED')` 的记录；**既有终态记录 SHALL NOT 被覆盖**——
`CLOSED`、`FALSE_POSITIVE`、`AUTO_RECOVERED` 三类以及已为 `EXPIRED` 的记录 SHALL 保持原状态。

关闭 SHALL 以时间为判据（`trigger_time` 早于本次重置边界），SHALL NOT 依赖状态行的未闭环指针，
使设备停报后遗留的未闭环报警同样被关闭。

该关闭动作 SHALL 幂等，且 SHALL 在每轮评估开始时执行至多一次全局清扫。关闭时
`close_time` SHALL 取被跨越的那个重置边界时刻，SHALL NOT 取当前时刻。

周期小于 24 小时时，每一次重置 SHALL 都执行该关闭动作，SHALL NOT 只在每日一次的重置上执行。

该关闭 SHALL NOT 写入处置轨迹 `gis_warning_process_record`——它是系统时间行为，
写进去会与人工处置无法区分；关单来源由 `EXPIRED` 状态自身表达。

#### Scenario: 关闭上一周期未闭环的报警

- **WHEN** 某报警在 `2026-09-20 17:15` 触发且仍为 `PENDING`，评估在 `2026-09-21` 跨过重置边界
- **THEN** 该记录 SHALL 变为 `EXPIRED`，`close_time` SHALL 为 `2026-09-21 00:00`

#### Scenario: 处理中与已处置一并关闭

- **WHEN** 上一周期的报警状态为 `PROCESSING` 或 `PROCESSED`
- **THEN** 该记录 SHALL 一并变为 `EXPIRED`

#### Scenario: 既有终态记录不被覆盖

- **WHEN** 上一周期的报警已处于 `CLOSED`、`FALSE_POSITIVE`、`AUTO_RECOVERED` 或 `EXPIRED`
- **THEN** 该记录的状态与关闭时间 SHALL 保持不变

#### Scenario: 周期 12 小时时中午也关单

- **WHEN** 周期为 `12`，某报警在 `2026-09-21 08:00` 触发且仍为 `PENDING`，评估跨过 `12:00` 边界
- **THEN** 该记录 SHALL 变为 `EXPIRED`，`close_time` SHALL 为 `2026-09-21 12:00`

#### Scenario: 周期 48 小时时每次边界都关单

- **WHEN** 周期为 `48`，某报警在上一个 48 小时周期内触发且仍为 `PENDING`
- **THEN** 该记录 SHALL 在跨过下一个边界时变为 `EXPIRED`

#### Scenario: 不写处置轨迹

- **WHEN** 系统因跨重置边界关闭了一批报警
- **THEN** `gis_warning_process_record` SHALL NOT 新增对应记录

#### Scenario: 重复执行不产生副作用

- **WHEN** 同一重置周期内连续多轮执行评估
- **THEN** 第一轮之后的清扫 SHALL 不再关闭任何记录，结果保持一致

#### Scenario: 设备停报后遗留的报警同样被关闭

- **WHEN** 某设备已停止上报、其后不再被评估到，其名下存在上一周期未闭环的报警
- **THEN** 该报警 SHALL 在下次清扫时被关闭（关闭以时间为判据，不依赖该设备被评估到）

### Requirement: 周期配置的边界与兼容

未配置 `reset_interval_hours` 或配置无法解析时，系统 SHALL 回落到出厂默认 `24`。
周期为 `24` 时的行为 SHALL 等价于「按自然日重置」。系统 SHALL NOT 因本能力改变
设备异常静默窗口、水位异常跨指标对齐、阈值派生与恢复判定等既有语义。

#### Scenario: 默认按自然日重置

- **WHEN** 使用出厂默认 `24`
- **THEN** 跨越自然日 SHALL 触发一次重置

#### Scenario: 配置无法解析时保守回落

- **WHEN** 参数值被写成无法解析为整数的内容
- **THEN** 系统 SHALL 回落到 `24`，SHALL NOT 因解析失败而跳过重置或中断评估

#### Scenario: 既有判定语义不受影响

- **WHEN** 在同一个重置周期内评估一段采样点
- **THEN** 设备异常静默窗口、水位异常跨指标对齐、恢复判定 SHALL 与变更前逐条一致
