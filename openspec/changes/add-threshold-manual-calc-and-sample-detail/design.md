## Context

阈值核查页当前展示 `gis_water_quality_threshold` 的当前有效记录，由 `GisWaterQualityThresholdScheduler` 按 30 天滚动窗口自动重算：`refreshDueThresholds` → `refreshOne` → `GisWaterQualityThresholdCalculator.calculate`。计算窗口固定为「计算时刻前 `threshold_sample_window_days` 天」，不接受外部指定的日期范围。

有效样本口径目前由 `GisWaterQualityValiditySupport.isParticipable` 单点判定：COD 在 `(0.1, 499)` 区间可参与，电导率 `> 0` 可参与。该判定同时被预警评估链路（设备异常、水位异常门）复用，**不能**直接改成新的业务剔除口径，否则会改变预警评估语义。

阈值主表按 `(device_id, metric_code)` 唯一，重算即覆盖，不保留历史版本；因此「本次参与计算的有效样本」只有随计算一并落库才能事后查看。

## Goals / Non-Goals

**Goals:**

- 支持用户传入日期范围对指定设备/指标手动复算阈值，并落库为当前有效阈值。
- 自动计算与手动计算共用同一套剔除口径：COD 低于 0.1、电导率低于 100 的样本不纳入阈值统计。
- 记录每次计算窗口内的候选采样点及其参与标记与剔除原因，支持按阈值查看有效样本。
- 区分阈值记录的计算方式（自动/手动），并在前端可见。
- 保持自动计算既有 30 天窗口与冻结周期语义不变。

**Non-Goals:**

- 不改变预警评估链路中「有效值/设备异常/贴底率」的既有判定语义。
- 不引入阈值历史版本快照（仍按 `(device_id, metric_code)` 覆盖当前值）。
- 不改变自动计算的触发周期、扫描频率与 `next_calc_time` 冻结规则。
- 不做跨设备批量任务的异步编排/进度轮询（先同步执行并返回摘要）。

## Decisions

### 决策一：剔除下界参数化，独立于预警评估的有效值判定

新增按指标参数键 `threshold_exclude_lower_bound`，默认 COD `0.1`、电导率 `100`，并入 `GisWaterQualityAlgorithmParams` 的默认值清单与数据库参数表。剔除判定只在**阈值计算**入口生效：`GisWaterQualityThresholdCalculator` 在 `isParticipable` 之外再判 `value < thresholdExcludeLowerBound(metricCode)` 则剔除。

- 理由：`GisWaterQualityValiditySupport` 被预警评估链路复用，直接改会污染设备异常/贴底语义；参数化则与现有算法口径体系一致，试运行可调且不需要发版。
- 备选：把剔除下界硬编码为常量。否决——与项目「算法口径数据库承载 + 内存缓存」的既有方向冲突。
- 边界：COD 恰好等于 0.1 的样本按「低于 0.1 才剔除」保留为候选；是否最终参与仍受既有 `isParticipable`（COD ≤ 0.1 判贴底）约束，因此 COD 实际参与下限仍为 `> 0.1`，与现行一致；电导率的 `[0, 100)` 区间在本次变更后新增剔除。

### 决策二：样本明细随计算结果一起产出并落库

`GisWaterQualityThresholdResult` 新增 `List<GisWaterQualitySampleDetail>`：窗口内每个候选采样点记录采样时间、采样值、是否参与、剔除原因（`INVALID` / `OVER_RANGE` / `BELOW_EXCLUDE` / `BOTTOM` / `OUT_OF_MODE_RANGE` / `ABOVE_UPPER_ABNORMAL` / `null`）。落库写入新表 `gis_water_quality_threshold_sample`，关联 `threshold_id`。

- 理由：样本明细是「计算结果的一部分」，由纯函数返回比在 Service 里二次推断更可靠，也便于单测覆盖。
- 备选一：只记录参与计算的样本。否决——无法解释「为什么某些点没算」，异常值剔除的可核查性不足。
- 备选二：单独建历史表保存每次计算结果。否决——超出本次需求，阈值本身不保留历史，明细随当前阈值覆盖即可。

### 决策三：手动计算复用自动计算的同一条计算与落库链路

提取统一的 `calculateAndPersist(device, metric, windowStart, windowEnd, calcMode)`：自动路径传入 `now - windowDays` 与 `now`；手动路径传入用户日期范围。落库时写入 `calc_mode`，`calc_time` 取执行时刻，`next_calc_time = calcTime + threshold_refresh_period_days`。

- 理由：口径只有一处实现，避免自动与手动两条链路口径漂移。
- 备选：手动计算只返回结果不落库。否决——需求要求「本次参与计算的有效样本」可按阈值查看，不落库就没有可查看的阈值记录。

### 决策四：手动计算入参范围与容量限制（上限走算法参数表）

请求体包含 `deviceIds`（可空，空表示全部候选设备）、`metricCode`（可空，空表示两个指标）、`beginTime` / `endTime`（必填）。服务端校验 `beginTime < endTime`、跨度不超过参数上限、单次设备数不超过上限，超限返回业务异常。

- 理由：全量设备同步计算可能读取十万点量级 TDengine 数据，需要显式上限防止接口超时。
- 上限来源：新增全局算法参数 `manual_calc_max_devices`（默认 100）与 `manual_calc_max_window_days`（默认 365），与其它算法口径一样由 `gis_water_quality_warning_param` 承载、内存缓存读取。**不使用 `application.yml` 的 `@Value` 配置**——试运行阶段这两个值很可能被调，放进算法参数页改后即生效、不需要重启，也与项目「算法口径数据库承载」的既有方向一致。

### 决策五：明细查询走独立只读接口

新增 `GET /gis/water-quality-threshold/{thresholdId}/samples` 分页查询，按部门数据权限先校验 `thresholdId` 可见，再按 `participable` 过滤。前端详情弹窗提供「仅看有效样本 / 查看全部候选点」切换。

- 理由：明细量可达数千行，必须分页；权限必须与阈值记录一致，不能通过明细接口绕过部门数据权限。

## Risks / Trade-offs

- [电导率剔除口径变化导致存量阈值在下次重算时跳变] → 属于预期业务收紧；通过参数可调，且明细表可回溯本次参与样本，便于运维解释差异。
- [手动计算覆盖自动计算的当前阈值，可能打乱 30 天冻结节奏] → 手动计算后推进 `next_calc_time`，并记录 `calc_mode=MANUAL`，列表可见；运维可再次手动计算修正。
- [样本明细写入放大数据库压力] → 明细按当前阈值覆盖（先删后插），不保留历史；单次行数受窗口采样点上限约束。
- [大日期范围手动计算耗时] → 服务端限制跨度与设备数，超限拒绝并提示缩小范围。
- [明细接口可能绕过数据权限] → 复查阈值可见性后再查明细，明细查询继承阈值的部门权限校验。

## Migration Plan

1. 执行幂等增量脚本：新增 `gis_water_quality_threshold_sample` 表、`gis_water_quality_threshold` 新增 `calc_mode` 列（守卫式判重，`information_schema` 检查后再执行）。
2. 新增算法参数键默认值（脚本插入或依赖代码默认值兜底）。
3. 部署后端与前端；存量阈值记录 `calc_mode` 为空时按「自动」展示。
4. 回滚策略：新增列与新增表均可保留不影响旧逻辑；前端隐藏手动计算入口即可回退功能。

## Open Questions

- 手动计算的容量上限已参数化为算法参数 `manual_calc_max_devices`（默认 100）与 `manual_calc_max_window_days`（默认 365），运维可在算法参数页动态调整；默认取值是否合适仍可在试运行中按实际数据量复核。
- 手动计算的审计留痕当前复用控制器 `@Log` 操作日志（`BusinessType.UPDATE`），不新增审计表。
