## Why

水质报警引擎现有的设备异常处置**只作用于单点**：`GisWaterQualityGateSupport#blockedByDeviceAbnormal`
在「本点被判为设备异常」时挡住三级严重超标、二级破阈、超阈值三条数值比较类规则。但现场的实际形态是
「仪表坏了以后连续若干个采样周期都在报脏数」，只挡单点挡不住这一串。用 2026-09-16 模拟设备
（`0032006999 / 全椒河道1号点位-模拟`）一次性触发全部启用规则时的实测时间线可以直接看到这个缺口：

| 触发时刻 | 报警 | 与设备异常触发点的间隔 |
|---|---|---|
| 2026-09-16 03:00 | COD 设备异常报警 | — |
| 2026-09-16 03:00 | 电导率设备异常报警 | — |
| 2026-09-16 03:15 | COD 三级严重超标报警 | **15 分钟** |
| 2026-09-16 03:15 | 电导率三级严重超标报警 | **15 分钟** |

两条三级报警都落在设备异常触发后的**下一个采样点**上（采集间隔 `collect_interval = 600` 秒，
`gis_device_collect_task` 共 49 个任务全部是 10 分钟）。现实中仪表不会在 10 分钟内修好，
这两条报警对运维而言是纯粹的噪声：它既不能说明水质恶化，也无法据此定位故障。

由此把处置从「一点」扩展为「一段」：**判为设备异常的时刻起算，窗口内的数据一律视为因设备异常而无效，
不参与该指标的其余报警判定**；同时给出一个不牺牲时效的出口——窗口内只要上报数据恢复到日常上界，
就立刻解除限制。窗口长度按 10 分钟采样折算为 3 个采样点。

## What Changes

**一、新增「设备异常静默窗口」**

- 判为设备异常的时刻起算一个窗口（默认 30 分钟，含触发点自身），窗口内的数据在该指标上
  视为因设备异常而无效：除设备异常自身与水位异常外，其余规则（三级严重超标、持续上涨风险、
  二级破阈、超阈值）一律不参与判定。
- 窗口内出现「数值合格、未被判为设备异常、且不超过日常上界 `U_normal`」的点，即刻解除静默，
  **该点自身**及其后的数据正常参与预警。
- 窗口锚点固定在首次触发点上：窗口生效期间后续的设备异常点**不**把锚点往后挪；
  但窗口到期时若该点仍被判为设备异常，则视为一次新的触发、从该点再开一个窗口。
- 无法取得 `U_normal` 时（冷启动尚无派生阈值）不提前解除，静默按窗口自然到期结束。

**二、窗口长度落参数表，不写死在代码里**

- 新增算法口径参数 `device_abnormal_silence_minutes`（全局作用域，`INT`，出厂默认 `30`），
  与既有 21 个口径参数同样走 `gis_water_quality_warning_param` 表 + 内存缓存，
  改值不重启即生效；置 `0` 表示关闭窗口，只保留原有的点位级门。
- 写入校验新增跨字段检查：静默窗口不得超过评估上下文窗口
  （`GisWaterQualityWarningConstants.EVALUATION_CONTEXT_MINUTES = 240` 分钟）。

**三、新增第四道互斥门**

- `GisWaterQualityGateSupport` 新增 `blockedByDeviceSilence(conditionType, silenced)`，
  并把它并入统一入口 `blocked(...)`（签名加 `silenced` 参数，**不保留旧重载**——
  保留会让新增调用点静默绕过这道门）。
- 门控优先级变为 **水位异常 > 设备异常 > 设备异常静默窗口 > 阈值缺失**。
- 豁免清单刻意写成「不挡水位异常、不挡设备异常自身」两种，其余默认落在静默范围内，
  将来新增规则不会因为漏配而绕过去。

**四、已知行为变化（相对既有语义）**

- **持续上涨风险在静默期内不再参与判定**。既有点位级的设备异常门刻意放过它
  （理由：趋势信号与单点读数形态无关）；但静默期数据的语义是「设备未修好，先别报」，
  一路贴底后回升形成的假趋势恰恰最容易被误报成上涨风险。这是本变更对既有语义的
  唯一一处收窄，由 `GisWaterQualityGateSupportTest` 同时钉住两侧（点位级仍放过、窗口内挡住）。
- 静默期内被挡住的规则沿用既有点位级门的计数语义：**确认与恢复计数一并清零，但不自动闭环**——
  静默期的数据不可信，不能当作恢复证据。

## Capabilities

### New Capabilities

- `water-quality-warning-evaluation`：水质报警判定新增「设备异常静默窗口」——触发认定、
  窗口边界与续期、提前解除判据、判定范围与豁免、参数化与边界约束。

### Modified Capabilities

无。本仓库 `openspec/specs/` 基线目录尚不存在（只有 `changes/`），因此即便动到了共享的门控类与
参数表，也按先例不声明 Modified；改动的共享面逐条写在 `## Impact` 与「已知行为变化」小节里。

## Impact

- 后端（`ruoyi-modules/ruoyi-gis`，包 `org.dromara.gis`）：
  - 新增 `service/support/GisWaterQualityDeviceSilenceSupport`（静默时刻推导，纯函数）
  - 改 `service/support/GisWaterQualityGateSupport`（新增第四道门，`blocked` 签名加参数）
  - 改 `service/impl/GisWaterQualityWarningServiceImpl`（`evaluateMetric` 推导、`advancePoint`
    与 `resolveGround` 透传静默标志）
  - 改 `domain/param/GisWaterQualityAlgorithmParams`（新增键与默认值、accessor）
  - 改 `service/impl/GisWaterQualityWarningParamServiceImpl`（新增跨字段校验）
  - 改 `constant/GisCacheNames`（算法参数缓存 `_v2` → `_v3`）
- 数据库：`gis_water_quality_warning_param` 追加 1 行（`param_id = 2089535733654783022`，
  `metric_code = '*'`，`param_key = device_abnormal_silence_minutes`，`param_value = '30'`）。
  无建表、无加列、无数据迁移。
- 字典：无。
- 配置：无（窗口长度走参数表，不走 yml）。
- 定时任务：无改动（调度周期、游标推进、状态机均不变；静默是判定链内部的一道门）。
- 前端（`nanda-gis-web`）：**零改动**——算法参数页由表数据驱动，无硬编码参数键。
- 数据量：单个设备单指标每轮新增至多 `EVALUATION_MAX_POINTS`（5000）次设备异常判据求值，
  每次 8 点窗口，实测上下文窗口内通常不超过 30 个点，开销可忽略。
