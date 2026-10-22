# 设计：报警提示窗（风险预警提示窗）

## 背景

需求文档《风险预警提示窗》在既有《水质报警规则》之上追加了一组**跨规则的聚合与确认口径**。
它不改一/二/三级各自的判定算法（那部分已由 `add-water-quality-warning-engine` 落地），
而是规定「多个级别、多个指标的报警，如何在一个点位上合并成一个可升级、可确认、可刷新的提示窗」。

## 术语与数据来源

| 文档用语 | 平台实体 |
|---|---|
| 点位 | 监测设备 `gis_monitor_device`（`device_id`） |
| 报警级别 / 名称 | 预警规则 `gis_warning_rule.warning_level` / `rule_name` |
| 判定指标 | 指标编码 `COD` / `CONDUCTIVITY` |
| 报警（本条） | 预警记录 `gis_warning_record` |
| 推送 | 通知日志 `gis_notification_log`（`biz_type='WARNING_POPUP'`） |
| 提示窗 | 新增实体 `gis_warning_popup` |

## 级别与条件的对应关系

| 文档级别 | 文档报警名称 | 条件类型 `condition_type` | 是否入窗 |
|---|---|---|---|
| 直接过滤 | 水位较低 | `WATER_LEVEL_ABNORMAL` | 否（历史） |
| 重视 / 留意 | COD / 电导率设备健康状况 | `DEVICE_VALUE_ABNORMAL` | 否（历史） |
| 三级风险 | COD 超标 / 电导率超标 | `SEVERE_EXCEED` | 是 |
| 二级风险 | COD 突破阈值 / 电导率突破阈值 | `LEVEL2_BREACH` | 是 |
| 一级风险 | COD 持续上涨 / 电导率持续上涨 | `RISING_RISK` | 是 |
| —（文档未列） | 超阈值报警 | `DIRECT_BREACH` | 否（当前停用） |

级别由**规则自身的 `warning_level`**（`LEVEL_1`/`LEVEL_2`/`LEVEL_3`）决定，**不由 `condition_type` 硬编码**，
这样规则改名、加规则都不需要改聚合逻辑；入窗白名单只按级别过滤。

## 提示窗模型

一张提示窗 = 一个点位的一轮报警。字段（`gis_warning_popup`）：

- 标识：`popup_id`、`popup_code`、`device_id`、`device_code`、`device_name`、`dept_id`、`enterprise_id`
- 轮次：`round_no`（同点位自增，从 1 开始）
- 关联预警记录：`trigger_warning_id`（本轮开窗的那条）、`latest_warning_id`（最近来源）；本轮全量关联另存中间表 `gis_warning_popup_record`
- 窗口内容：`warning_level`（当前级别）、`max_level`（本轮最高级别）、`warning_name`（当前报警名称）、
  `metric_codes`（本轮涉及指标，逗号分隔）、`metric_details`（各指标明细 JSON）
- 时间线：`first_trigger_time`（本轮首次触发）、`latest_update_time`（最后更新时间）
- 推送：`push_count`、`last_push_time`
- 确认：`confirmed`（0/1）、`confirm_user_id`、`confirm_time`
- 点位状态：`point_status`（当前级别 + 确认态）
- 窗口状态：`popup_status`（`ACTIVE` / `CONFIRMED` / `EXPIRED`）
- 审计：`remark`、`del_flag` 及 `BaseEntity` 审计列

## 决策

### D1 一个点位一个活动提示窗

需求 §2 写「只保留一个或者两个」，§6 明确「一级、二级、三级统一使用一个点位提示窗」、
「COD、电导率在同一提示窗内分别显示判定指标」。**两者取 §6 的更强约束**：一个点位同一时刻
至多一个 `ACTIVE` 提示窗；`COD` 与 `CONDUCTIVITY` 合并进 `metric_codes` / `metric_details`，
不各自占窗、不各自计数。§2 的「两个」按「窗内最多两个指标」理解。

### D2 只有一/二/三级风险入窗（级别 + 条件类型双重过滤）

文档 §1 的「报警级别」与规则的 `warning_level` 并不一一对应：`水位较低`（`WATER_LEVEL_ABNORMAL`）
与 `设备健康状况`（`DEVICE_VALUE_ABNORMAL`）的规则 **`warning_level` 同样是 `LEVEL_1`**，
但按 §6 口径它们只在预警历史留存、不入窗。因此入窗判据必须是
**级别 ∈ {LEVEL_1, LEVEL_2, LEVEL_3} 且条件类型 ∈ {`SEVERE_EXCEED`, `LEVEL2_BREACH`, `RISING_RISK`}**。

之所以仍然保留「按级别」这一半：级别决定窗口显示与点位状态，若把级别写死在 `condition_type` 里，
后续调整规则级别就要同步改聚合逻辑。

### D3 轮次从「无活动窗时的首次触发」开始

- 该点位当前无 `ACTIVE` 窗 → 以本次报警开启新轮，`round_no = 上一轮 + 1`，`popup_status=ACTIVE`。
- 已有 `ACTIVE` 窗 → 不新增窗，只按 D4 刷新。
- 确认 / 24 小时刷新 → 本轮结束；此后风险再次触发（含条件一直存在、被确认后再次评估到）
  重新开启下一轮。

### D4 升级只刷新，保留本轮最高级别

- 新报警级别 > 本轮 `max_level` → 升级：刷新 `warning_level` / `warning_name`，合并 `metric_details`，
  推进 `max_level` 与 `latest_update_time`。
- 新报警级别 ≤ 本轮 `max_level` → 只刷新 `latest_update_time` 与对应指标明细，**保留最高级别**。
  （对应文档「风险等级短时回落 → 保留本轮最高级别」「同级别持续 → 仅刷新最后更新时间」。）
- `max_level` 只升不降，直到本轮结束。

### D5 推送策略：开窗推一次 + 升级到三级补推一次

需求文档对「是否新增推送」有三处口径，其中两处一致、一处不同：

- §3 状态流：首次一级触发推送 1 次，升二级不推送，**升三级推送**。
- §4 操作表（「是否新增推送」列）：开窗不推送，升二级推送，**升三级推送**。
- §5 确认规则：未确认前同一轮只产生一次推送，连续升级只在原推送内容上刷新级别、不追加推送。

本变更以 §3 与 §4 的**共同点**为准：**本轮首次开窗推送一次；升级到三级风险补推一次**。
升到二级、同级持续与风险回落只刷新、不追加推送；确认后再触发新轮再推送一次。

- 为什么升二级不推：升二级三处里 §3 与 §5 说不推、§4 说推，取多数。
- 为什么开窗要推：§3 与 §5 都要求本轮至少有一次推送，§4 的「开窗不推」单独成立没有意义
  （否则一个只到一级的轮次永远不会推送）。
- 为什么是「补推一次」而非「每次三级都推」：本轮 `maxLevel` 只升不降，升级到三级的 `ESCALATE`
  在同一轮内至多发生一次，天然保证最多补推一次。

推送判定集中在 `GisWarningPopupStateMachine` 返回的 `push` 里，若后续裁定改成「升二级也补推」，
只需把判据从「升到三级」放宽为「发生升级」。

### D6 确认规则

业务人员确认活动窗：`popup_status=CONFIRMED`、`confirmed=1`、记录 `confirm_user_id`/`confirm_time`、
刷新 `point_status` 为「当前确认级别」，**不新增推送**。确认是幂等的：重复确认不改变终态。

### D7 24 小时刷新复用 `reset_interval_hours`

需求 §3「整个提示窗状态 24 小时进行一次刷新」复用既有口径参数 `reset_interval_hours`
（默认 24，锚定每日 `00:00`），与既有预警记录的 `EXPIRED` 清扫同源。跨重置边界时：
把活动窗置 `popup_status=EXPIRED`、刷新 `point_status`、**不推送**。
按点判定（`GisWarningResetPeriodSupport.isResetCrossed`），不做「到点跑定时任务」，保证可重放、不怕停机。

### D8 点位状态

`point_status` 取值形如 `LEVEL_2_UNCONFIRMED` / `LEVEL_2_CONFIRMED`，供地图/大屏直接消费。
语义：

- 活动窗内 → 当前级别 + 未确认；
- 确认后 → 当前确认级别 + 已确认（即使触发条件仍存在，也不回退、不立即重复推送三级）；
- 24 小时刷新 / 本轮结束后新轮触发 → 改写为新轮级别 + 未确认。

### D9 电导率三级改为定值 1000

`SEVERE_EXCEED` 对电导率当前固定取 `threshold_multiplier × T2`。按需求表改为**定值 1000**：
规则表写 `threshold_value=1000`、`threshold_multiplier=null`；判定侧改为
**有 `threshold_value` 时优先取定值，否则再回落倍数×T2**（同时兼容 COD 的定值口径）。

### D10 物理删除（不做逻辑删除）

`gis_warning_popup` **不设 `del_flag` 列、实体不使用 `@TableLogic`**，删除一律走物理 `DELETE`。
理由：它是本次新建、尚未上线的表，没有历史逻辑删除数据需要清理；而提示窗是一行即一个点位的活动轮次、
无业务追溯价值，逻辑删除只会带来「删了还在列表里」的静默陷阱，且 `popup_id` 为自增代理键、
不占用业务唯一键，物理删除没有副作用。该约定由 `GisWarningPopupPhysicalDeletePolicyTest` 从
「源码无注解/无字段 → 反射无字段 → MyBatis-Plus `TableInfo` 不启用逻辑删除 → 两份建表脚本无该列」四层钉住。

### D11 提示窗与预警记录的关联：窗上两个指针 + 中间表存本轮全量

需求要能回答两件事：(a)「本次是哪一条预警记录触发的」；(b)「本轮触发过哪些预警记录」。

- **(a) 指针列**：提示窗上存 `trigger_warning_id`（本轮**开窗**那条，开窗写入后本轮不再改写）与
  `latest_warning_id`（本轮**最近一次**触发/升级的来源，每次 `onRiskAlarm` 改写）。
  列表页直接取用、零额外查询。
- **(b) 中间表**：`gis_warning_popup_record`（`popup_id` + `warning_id` + `link_type` + `trigger_time`，
  唯一键 `(popup_id, warning_id)`）承载本轮**全量**关联；`link_type` 取
  `TRIGGER`/`ESCALATE`/`REFRESH`（见 `GisWarningPopupLinkTypeEnum`），`trigger_time` 保证按触发顺序展示。
  查询入口：`GET /gis/warning-popup/{popupId}/warnings`。

**为什么不给 `gis_warning_record` 加 `popup_id`**：预警记录是既有核心表，加列会波及所有写入路径；
且「一条记录属于哪个窗」是 1:1、「一个窗被哪些记录触发」是 1:N，两种语义挤在一列上，
「本轮全量」就只能靠 `popup_id + 时间范围` 去猜。中间表把 1:N 显式建模，并且不动核心表。

编号与标题**不在提示窗表里冗余快照**，而是读取时按 ID 批量回填（`enrichWarning`），
避免记录改名/换号后提示窗列表与预警记录不一致。

### D12 同级持续刷新：独立的 `onRefresh` 入口

需求 §3 要求「同级别持续，只刷新最后更新时间」。但引擎在报警成立后进入 `FIRING` 阶段，
**不再产出新的预警记录**（`GisWaterQualityRuleStateMachine` 只在 `NORMAL/ACCUMULATING` 时 fire），
所以 `onRiskAlarm` 根本不会被调用，提示窗的时间会永远停在开窗那一刻。

因此新增一条**只刷新、不开窗**的独立入口：

- `GisWarningPopupStateMachine#onRefresh(active, metrics, alarm)`：仅当存在 `ACTIVE` 窗时
  推进 `latest_update_time` 与指标明细；**不推送、不改 `push_count`、不改 `latest_warning_id`**
  （没有新记录产生，「最近来源」不应被同一条记录反复改写）。
- 当前无活动窗（业务人员已确认，或已跨周期刷新为 `EXPIRED`）时**直接忽略**。
  这是硬约束：需求 §5.5 规定「本轮确认结束后，风险必须重新满足触发条件，才能开启下一轮」，
  「条件仍在持续」不构成重新开轮的证据——若这里顺手开窗，确认后就会被持续条件立刻拉回活动态。
- 引擎侧挂在 `applyDecision` 的 `FIRING` 分支（紧邻既有的 `refreshOpenWarning` 记录刷新），
  由 `GisWarningPopupWiringPolicyTest` 做源码契约锁定。

**为什么不做成「把 `onRiskAlarm` 放宽到同级也调用」**：`onRiskAlarm` 在无活动窗时会开新轮，
与「确认后必须重新满足条件」冲突；两个入口的差别（是否允许开窗）正是语义本身，不能合并。

### D13 已建表环境的后加列必须守卫式补列

`create table if not exists` 只在**表不存在**时生效。提示窗表在更早的版本就已建立（当时没有
`trigger_warning_id` / `latest_warning_id` / 关联表），因此在这些库上重跑脚本会整句跳过建表，
**新列永远补不上**，运行期报 `Unknown column`——而全新安装的环境一切正常，问题只在存量环境暴露。

约定：**提示窗表此后每新增一列，都要在该脚本里单独写一段守卫式加列**（先查
`information_schema.columns`，不存在才 `alter table ... add column`），涉及索引的再补一段
`information_schema.statistics` 判定。本次已为 `trigger_warning_id`、`latest_warning_id` 及
`idx_gis_warning_popup_trigger_warning` 补齐；关联表用 `create table if not exists` 新建，不受影响。
由 `GisWarningPopupSqlPolicyTest#laterPopupColumnsAreAddedGuardedForExistingTables` 钉住。

### D14 提示窗列表默认排序：活动优先 + 当前等级降序

提示窗列表是服务端分页，默认排序必须下沉到 `buildQueryWrapper`。仅在 VXE 前端对当前页排序，
会让“活动优先、级别高优先”只在该页成立，翻页后顺序重新混乱。

排序口径：

1. `popup_status = 'ACTIVE'` 在前，其余终态在后；
2. 同组按**当前报警级别**降序：`LEVEL_3` > `LEVEL_2` > `LEVEL_1`。这里的“高级别”与既有
   `GisWarningPopupStateMachine#levelRank` 一致，三级是最高级；
3. 等级相同按 `latest_update_time DESC, popup_id DESC`，保证分页结果确定。

刻意不使用 `max_level`：本轮最高级别用于追溯历史峰值，默认处置优先级应看当前仍有效的
`warning_level`。该口径由 `GisWarningPopupQueryOrderPolicyTest` 锁定。

## 风险与权衡

- **不建独立「轮次明细」表**：提示窗只保留一个 `ACTIVE` 行、结束后置终态行；每轮触发的报警明细
  仍在 `gis_warning_record`，需要追溯时按 `device_id + trigger_time` 关联，避免再引一张关系表。
- **推送口径以文档 §5 为准**：这是本变更唯一「文档自相矛盾」的取舍点，已单独标注 D5。
- **入窗按级别白名单**：后续若新增一个三级 `condition_type`，会自动入窗，符合「按级别」的语义预期。
- **不改一/二/三级判定算法**：本变更只做聚合、确认、刷新，判定仍由既有引擎负责，回归面可控。
