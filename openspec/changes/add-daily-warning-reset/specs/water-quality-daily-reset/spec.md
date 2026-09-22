## ADDED Requirements

### Requirement: 每日重置时刻的参数化

系统 SHALL 提供一个全局作用域的算法口径参数 `daily_reset_time`，取值类型为 `TIME`，值为
`HH:mm` 格式的当日时刻，出厂默认 `00:00`。该参数 SHALL 与既有算法口径参数同样由
`gis_water_quality_warning_param` 表承载并经内存缓存生效，改值后 SHALL 在缓存刷新后即时生效，
SHALL NOT 需要重启服务。

参数表的值类型枚举 SHALL 扩展出 `TIME`；写入校验 SHALL 按值类型分别进行——`TIME` 校验 `HH:mm`
格式与 `00:00`–`23:59` 范围，SHALL NOT 套用数值参数「必须大于 0」的校验（`00:00` 是合法取值）。

#### Scenario: 读取到配置的重置时刻

- **WHEN** 参数 `daily_reset_time` 的值为 `00:00`
- **THEN** 引擎 SHALL 以每日 `00:00` 作为重置时刻

#### Scenario: 未配置时回落到默认值

- **WHEN** 参数表中不存在 `daily_reset_time` 行
- **THEN** 引擎 SHALL 回落到出厂默认 `00:00`，SHALL NOT 抛异常或跳过重置

#### Scenario: 改值后即时生效

- **WHEN** 运维把 `daily_reset_time` 由 `00:00` 改为 `08:00`
- **THEN** 缓存刷新后的评估 SHALL 以 `08:00` 作为重置时刻，SHALL NOT 需要重启服务

#### Scenario: 拒绝非法的时间取值

- **WHEN** 写入 `24:00`、`8:0`、`08：00`（全角冒号）或非时间文本
- **THEN** 系统 SHALL 拒绝写入并给出参数值不合法的错误

### Requirement: 重置周期的跨越判定

系统 SHALL 按参数 `daily_reset_time` 把时间轴切分为连续的重置周期，每个周期的起点为该时刻。
判定 SHALL 以「同一状态行上次评估的采样点」与「本次评估的采样点」为输入：
两点落入不同的重置周期时，SHALL 认定跨过了一次重置。

判定 SHALL 在状态机推进之前逐点进行，SHALL NOT 依赖独立的定时任务——定时任务在服务停机期间
会永久漏掉那次重置，且无法在历史数据重放时复现。同一批采样点重复评估 SHALL 得到相同的跨越判定。

#### Scenario: 同一周期内不触发重置

- **WHEN** 重置时刻为 `00:00`，同一状态行上次评估点为 `23:00`、本次为 `23:45`
- **THEN** 系统 SHALL NOT 认定跨过重置，累计计数 SHALL 照常累加

#### Scenario: 跨过重置时刻触发重置

- **WHEN** 重置时刻为 `00:00`，同一状态行上次评估点为 `23:45`、本次为 `00:15`
- **THEN** 系统 SHALL 认定跨过了一次重置

#### Scenario: 采样点恰好落在重置时刻

- **WHEN** 重置时刻为 `00:00`，上次评估点为 `23:45`、本次评估点为 `00:00`
- **THEN** `00:00` SHALL 归属新的重置周期，系统 SHALL 认定跨过了一次重置

#### Scenario: 跨过多个重置周期

- **WHEN** 上次评估点为 3 天前的 `23:45`、本次为今天的 `00:15`
- **THEN** 系统 SHALL 认定跨过了重置（跨越次数不影响结果，计数一律清零）

#### Scenario: 自定义重置时刻

- **WHEN** 重置时刻为 `08:00`，上次评估点为当日 `07:45`、本次为当日 `08:15`
- **THEN** 系统 SHALL 认定跨过了一次重置

#### Scenario: 重放同一批点结果一致

- **WHEN** 对同一段跨重置时刻的采样点重复执行评估
- **THEN** 每次 SHALL 得到相同的跨越判定，SHALL NOT 因重放而多报或漏报

### Requirement: 跨重置时刻时累计计数清零

认定跨过一次重置时，该设备该指标下**全部**水质规则的状态行 SHALL 被重置：确认计数、恢复计数、
上涨计数清零，阶段回到 `NORMAL`，未闭环指针清空。

该次重置 SHALL 同时断开连续段：跨重置时刻的两个采样点 SHALL NOT 被视为同一连续段，
SHALL NOT 参与同一次窗口判定。

#### Scenario: 累计计数清零

- **WHEN** 持续上涨风险已累计 3 次上涨，下一个采样点跨过了重置时刻
- **THEN** 该点 SHALL 不计入前一次的累计，上涨计数 SHALL 从零重新开始

#### Scenario: 截断语义使报警推迟

- **WHEN** 重置时刻为 `00:00`，前一周期已累计 3 次上涨，新周期的第一个点继续上涨
- **THEN** 系统 SHALL NOT 因「累计 4 次」而触发报警，SHALL 重新累计至满足确认点数才触发

#### Scenario: 跨重置时刻的两点不构成连续段

- **WHEN** 上次评估点为 `23:45`、本次为 `00:15`，间隔 30 分钟且重置时刻为 `00:00`
- **THEN** 两点 SHALL NOT 被视为同一连续段

#### Scenario: 单点即报的规则不受计数清零影响

- **WHEN** 某指标在新周期的第一个点即满足水位异常、设备异常或三级严重超标的判据
- **THEN** 系统 SHALL 照常判定并报出该类报警（这些规则不依赖累计计数）

#### Scenario: 未发生跨越时不重置

- **WHEN** 上一轮评估与本次评估落在同一个重置周期内
- **THEN** 全部状态行的计数 SHALL 保持不变

### Requirement: 跨重置时刻关闭未闭环报警

认定跨过一次重置时，系统 SHALL 关闭该重置周期开始之前产生、且仍处于未闭环状态的预警记录。
关闭范围 SHALL 为预警类型 `WATER_QUALITY` 且处置状态属于未闭环集合
`('PENDING','PROCESSING','PROCESSED')` 的记录；**终态记录 SHALL NOT 被覆盖**——
`CLOSED`、`FALSE_POSITIVE`、`AUTO_RECOVERED` 三类 SHALL 保持原状态。

关闭 SHALL 以时间为判据（`trigger_time` 早于本次重置时刻），SHALL NOT 依赖状态行的未闭环指针，
使设备停报后遗留的未闭环报警同样被关闭。

该关闭动作 SHALL 幂等，且 SHALL 在每轮评估开始时执行至多一次全局清扫。关闭时
`close_time` SHALL 取被跨越的那个重置时刻，SHALL NOT 取当前时刻。

该关闭 SHALL NOT 写入处置轨迹 `gis_warning_process_record`——它是系统行为，
写进去会与人工处置无法区分。

#### Scenario: 关闭上一周期未闭环的报警

- **WHEN** 某报警在 `2026-09-20 17:15` 触发且仍为 `PENDING`，评估在 `2026-09-21` 跨过重置时刻
- **THEN** 该记录 SHALL 变为 `CLOSED`，`close_time` SHALL 为 `2026-09-21 00:00`

#### Scenario: 处理中与已处置一并关闭

- **WHEN** 上一周期的报警状态为 `PROCESSING` 或 `PROCESSED`
- **THEN** 该记录 SHALL 一并变为 `CLOSED`

#### Scenario: 终态记录不被覆盖

- **WHEN** 上一周期的报警已处于 `CLOSED`、`FALSE_POSITIVE` 或 `AUTO_RECOVERED`
- **THEN** 该记录的状态与关闭时间 SHALL 保持不变

#### Scenario: 不写处置轨迹

- **WHEN** 系统因跨重置时刻关闭了一批报警
- **THEN** `gis_warning_process_record` SHALL NOT 新增对应记录

#### Scenario: 重复执行不产生副作用

- **WHEN** 同一重置周期内连续多轮执行评估
- **THEN** 第一轮之后的清扫 SHALL 不再关闭任何记录，结果保持一致

#### Scenario: 设备停报后遗留的报警同样被关闭

- **WHEN** 某设备已停止上报、其后不再被评估到，其名下存在上一周期未闭环的报警
- **THEN** 该报警 SHALL 在下次清扫时被关闭（关闭以时间为判据，不依赖该设备被评估到）

### Requirement: 重置时刻的边界与兼容

未配置 `daily_reset_time` 或配置无法解析时，系统 SHALL 回落到出厂默认 `00:00`。
重置时刻为 `00:00` 时的行为 SHALL 等价于「按自然日重置」。系统 SHALL NOT 因本能力改变
设备异常静默窗口、水位异常跨指标对齐、阈值派生与恢复判定等既有语义。

#### Scenario: 默认按下自然日重置

- **WHEN** 使用出厂默认 `00:00`
- **THEN** 跨越自然日 SHALL 触发一次重置

#### Scenario: 配置无法解析时保守回落

- **WHEN** 参数值被写成无法解析为 `HH:mm` 的内容
- **THEN** 系统 SHALL 回落到 `00:00`，SHALL NOT 因解析失败而跳过重置或中断评估

#### Scenario: 既有判定语义不受影响

- **WHEN** 在同一个重置周期内评估一段采样点
- **THEN** 设备异常静默窗口、水位异常跨指标对齐、恢复判定 SHALL 与变更前逐条一致
