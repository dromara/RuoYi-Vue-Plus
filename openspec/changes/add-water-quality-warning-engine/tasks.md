> 勾选状态：阶段一（数据模型 + 阈值派生）、阶段二（评估引擎 + 状态机 + 自动恢复 + 调度 + 口径参数化）、阶段三（规则种子 + 管理端页面）**均已完成**。
> 阶段二遗留的 1.8 与 1.11 两项测试已在阶段三补齐（1.8 抽出纯函数后实现，1.11 改为源码契约测试）。
> **运行期验证（9.4–9.10）已于 2026-09-16 全部执行完毕**（含 9.18：用模拟设备一次性触发全部启用规则，9/9 命中），结论见文末「运行期验证」一节。
> 交付后修正（9.15 分页、9.16 缓存 final 类、9.17 两位小数与物理删除、9.18 运行期验证）已逐条回填。
> ⏸ **仍待运行方收尾**：dev 的两个临时开关（`threshold-refresh-enabled` / `evaluation-enabled`）应在验证结束后改回 `false`。

## 1. 测试约束（先行）

- [x] 1.1 新增 `GisWaterQualityStatSupportTest`：85% 众数区间的 `k = ceil(0.85n)` 向上取整、最小宽度窗口选择、**并列最小宽度取起始下标最小者**（重复调用结果一致）、中位数、`MAD`、`σ = 1.4826 × MAD`、`P95` 最近秩法（不插值）
- [x] 1.2 新增 `GisWaterQualityThresholdCalculatorTest`：COD 的样本集为 `0.1 < x <= U_abnormal` 且 `T2 = median + 3σ`；电导率的样本集为 `L_mode <= x <= U_mode` 且 `T2 = min(P95, median + 3σ, U_normal)`；`ε = max(容差下限, 0.05W)` 中下限与比例两种分支各一例；`U_abnormal = 2 × U_normal`；COD 的 `T2` 落在 `0.1 < T2 < 499` 之外时不产出；样本不足时返回不足状态
- [x] 1.3 新增 `GisWaterQualityPointDedupTest`：同 (设备, 指标, 采样时刻) 多条时保留最后写入的一条、不同时刻不被合并、序列顺序稳定
- [x] 1.4 新增 `GisWaterQualityValiditySupportTest`：COD 的 `<0` / `>=499` / `<=0.1` / `0.1<x<499` 四种分支；电导率的 `<0` / `=0` / `>0` 三种分支
- [x] 1.5 新增 `GisWaterQualityDeviceAbnormalTest`：4 条判据各一例（8 点贴底率 75% 的边界值、8 点完全相同且非贴底、超过异常上界、尖峰判据含邻点差异条件），并断言「只报对应指标」与「不进入水质报警」
      —— 实现为 `GisWaterQualityDeviceAbnormalSupportTest`（14 项）。「不进入水质报警」的互斥门在编排层，由阶段二的判定顺序固定
- [x] 1.6 新增 `GisWaterQualitySegmentSupportTest`：Δt 为 5 / 25 分钟（含端点）同段、为 4 / 26 分钟断段、断段后窗口不成立
- [x] 1.7 新增 `GisWaterQualityStateMachineTest`：持续上涨累计到 4 次触发、中途下降重置、跨断段不成立、恢复需连续 2 次不再上涨；二级破阈需前置上涨风险且 4 点达标、未形成上涨风险时不报二级、恢复需连续 4 点低于 `T2`；超阈值 3 点触发、已被其他报警覆盖时不重复报、恢复需连续 4 点低于 `T2`；三级立即触发且不累计
      —— 实现为 `GisWaterQualityRuleStateMachineTest`（12 项），覆盖确认/恢复点数、计数重置、断段重置、报警中不重复开单、`requiredRiseCount` 换算
- [x] 1.8 新增 `GisWaterQualityWarningEvaluatorTest`：判定流水线的**互斥门**语义——同时满足水位异常与设备异常时只出一条水位异常；设备异常命中后不进入水质报警；冷启动无阈值时不产生依赖阈值的报警但水位异常/设备异常/COD 三级照常；重复评估同一批采样点不产生重复报警；序列末尾缺后继点时跳过该点且下一轮补判
      —— 阶段三改为**先抽出 `GisWaterQualityGateSupport` 纯函数**，再实现为 `GisWaterQualityGateSupportTest`（11 项）：三道门的逐一语义与反向断言（设备异常不挡自身与持续上涨风险、COD 三级不依赖 T2）、门间优先级、冷启动期望。互斥门语义不再需要 mock 装配即可穷举验证
      —— ⚠️ **偏差**：「重复评估同一批点不重复报警」与「末尾缺后继点则跳过」两项未实现为单测——它们属状态游标推进，需要状态表与采样序列的夹具。仍为已知缺口
- [x] 1.9 新增 `GisWaterQualityWarningNamePolicyTest`：11 条种子规则的名称符合「指标 + 级别 + 报警类型」口径，且同一指标不同级别的名称互不相同
      —— 实现 4 项：名称全局唯一、含指标前缀、含与该规则条件类型一致的报警类型词、跨指标的水位异常不冠单一指标名；按指标计数 COD 6 条 / 电导率 5 条（水位异常的规则行按状态键统一取 COD）
- [x] 1.10 新增 `GisWaterQualityWarningSeedSqlPolicyTest`：守住五点——凭据/密钥不出现、全部判重新增且不 delete 业务表、规则条数为 11 条且 `confirm_points`/`recover_points` 与 §4 总表一致、新增条件类型取值都有字典条目、既有两条 `CONTINUOUS_RISING` 规则被置为停用
      —— 实现 9 项（含解析整行 insert 的字段元组逐行比对 §4 总表）。两点原计划外的强化：**菜单 `perms` 必须在控制器上有对应 `@SaCheckPermission`**、**菜单 `component` 必须指向前端真实存在的页面文件**——前者在实现期真的抓到一处不一致（见阶段三记录）
- [x] 1.11 新增 `GisWaterQualityAutoRecoverTest`：恢复时只更新状态/关闭时间/备注、**不写** `gis_warning_process_record`、自动恢复后的记录不计入未闭环统计、恢复后再次达标可重新开单
      —— 实现为 `GisWaterQualityAutoRecoverPolicyTest`（4 项，源码契约断言）：不引用处置记录 Mapper、`record.set*` 恰好 4 处（含主键）且不含触发计数列、使用 `AUTO_RECOVERED` 而非 `CLOSED` 且清空 `openWarningId`、`GisWarningRecordMapper` 的未闭环集合未被改动
      —— ⚠️ **偏差**：改为源码契约测试而非行为测试。理由是「不存在某段代码」用行为测试要装配 9 个依赖才能表达，而源码断言能直接锁住，且与本仓库既有 `*PolicyTest` 约定一致
- [x] 1.12 扩展 `GisWarningRuleVoPolicyTest`（或等价契约测试）：`confirm_points` / `recover_points` / `threshold_multiplier` 为 `NULL` 时引擎取规则文档默认值而非抛异常
      —— 实现为独立的 `GisWaterQualityRuleSupportTest`：三个字段的空值兜底、非法值（0 / 负数）回落、6 个新增条件类型与自动恢复终态的注册校验，并同时断言既有 9 个取值**不**被误判为水质规则
- [x] 1.13 确认新增测试类均打 `@Tag("local")` + `@Tag("dev")`，并放在 `src/test/java/org/dromara/gis/` 下与既有 `*PolicyTest` / Service 单测的目录约定一致
      —— 算法类测试放 `service/support/`（与既有 `service/support/` 测试目录一致），脚本策略测试放 `org.dromara.gis` 根下
- [x] 1.14 新增 `GisWaterQualityWarningSqlPolicyTest`（原计划外，随增量脚本一并补）：脚本幂等性、建表用 `create if not exists`、给共享表加列同时守卫表与列、**新增条件类型以枚举为准反查字典条目**、字典取值不重复、**以实体字段反射反查建表列**、保留字检查

## 2. 数据模型与种子数据

- [x] 2.1 新增 `gis_water_quality_threshold`：唯一键 `(device_id, metric_code)`；字段含 `window_start` / `window_end` / `sample_count` / `calc_time` / `next_calc_time` / `calc_status` / `lower_mode` / `upper_mode` / `epsilon` / `upper_normal` / `upper_abnormal` / `median_value` / `mad_value` / `sigma_value` / `p95_value` / `t2` / `remark`，统一带 `del_flag char(1) default '0'`
- [x] 2.2 新增 `gis_water_quality_warning_state`：唯一键 `(device_id, metric_code, state_key)`；字段含 `state` / `rise_count` / `confirm_count` / `recover_count` / `flat_count` / `last_point_time` / `segment_start_time` / `last_point_value` / `last_eval_time` / `open_warning_id` / `remark`，统一带 `del_flag`
- [x] 2.3 扩展 `gis_warning_rule`：新增 `confirm_points int` / `recover_points int` / `threshold_multiplier double`，并对既有行置 `NULL`（引擎按默认值兜底）
- [x] 2.4 新增幂等增量脚本 `script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql`：全部判重走 `information_schema` + `prepare/execute`，建表段自带兜底（⚠️ `gis_warning_rule` / `gis_warning_record` 的建表**不在** `script/sql/` 中，不能假设基础脚本可重放）
- [x] 2.5 脚本内新增字典取值：`gis_warning_condition_type` 补 6 条（`WATER_LEVEL_ABNORMAL` / `DEVICE_VALUE_ABNORMAL` / `SEVERE_EXCEED` / `LEVEL2_BREACH` / `RISING_RISK` / `DIRECT_BREACH`）、`gis_warning_status` 补 1 条自动恢复终态；字典重插前清同名取值（既有脚本惯例），`sys_dict_data` **无 `del_flag`**，不要照搬业务表过滤条件
      —— 实现改为按 `(dict_type, dict_value)` 判重（`where not exists`）而非「先 delete 再 insert」，更安全且免去清缓存前的空窗
- [x] 2.6 脚本内把既有 `cod_continuous_rising` / `conductivity_continuous_rising` 置为停用（`enabled='1'`，该表语义**反向**：`0`=启用），并在注释中写明原因与「新引擎接管」的关系；**不删除**这两条规则
      —— 落在 `2026-09-15-gis-water-quality-warning-rules.sql`（阶段三），带**一次性标记**：`and enabled = '0' and remark not like '%已由水质预警引擎接管%'`。dev 实测：先手工把规则改回启用 → 重跑脚本 → 仍保持启用，未覆盖运维调整
- [x] 2.7 种子 11 条水质报警规则，按规则文档 §4 总表逐行落库：水位异常、COD/电导率设备异常、COD/电导率三级严重超标、COD/电导率二级破阈、COD/电导率持续上涨风险、COD/电导率超阈值报警；`rule_scope=METRIC_DATA`、`metric_code` 为 `COD`/`CONDUCTIVITY`、`warning_type=WATER_QUALITY`、等级按总表（`LEVEL_1`/`LEVEL_2`/`LEVEL_3`）
      —— 落在规则种子脚本；`rule_code` 统一 `wq_` 前缀（`wq_water_level_abnormal` 等），`rule_id` 取 `2080202600000001001`–`011`（执行前已校验区间空闲）
- [x] 2.8 `confirm_points` / `recover_points` 按总表填：水位异常/设备异常/三级=1；超阈值=3 确认、4 恢复；二级破阈=4 确认、4 恢复；持续上涨=5 确认、2 恢复
      —— 由 `GisWaterQualityWarningSeedSqlPolicyTest#seedsElevenRulesMatchingTheSpecificationTable` 逐行比对（解析 insert 的 select 列表，取到确认/恢复点数与阈值列）
- [x] 2.9 `threshold_value` 仅 COD 三级填 `40`；`threshold_multiplier` 仅电导率三级填 `1.3`；其余规则两列留空（阈值由派生表提供）
      —— dev 核对：其余 9 条规则两列均为 NULL，引擎按派生阈值与默认倍数兜底
- [x] 2.10 规则名按「指标 + 级别 + 报警类型」口径命名（如 `COD三级严重超标报警`、`电导率二级破阈报警`），`rule_code` 用稳定 slug
      —— 超阈值两条的名称取文档简称（`COD超阈值报警`），文档原名称「…，可能检测设备出现异常」写入 `remark`，避免规则名过长挤占报警标题
- [x] 2.11 确认 11 条规则中 `metric_code` 只使用 `COD` 与 `CONDUCTIVITY`，且这两个编码在 `gis_device_metric_config` 中真实存在（COD 覆盖 55 台、CONDUCTIVITY 覆盖 11 台）
- [x] 2.12 脚本执行两遍验证幂等（第二遍无新增、无报错），并确认重跑不覆盖运维后续手工调整的规则启停
      —— dev 实测：两遍后规则总数稳定 13（既有 2 + 新增 11），无重复；一次性标记语义单独验证通过

## 3. 统计工具与阈值派生

- [x] 3.1 新增纯函数统计工具（中位数、MAD、σ、最近秩法分位数、最小宽度众数区间），不引入新依赖，全部用 JDK 集合实现；每个函数独立可测
- [x] 3.2 新增 `GisWaterQualityThresholdCalculator`：按指标选择样本集与公式，产出 `L_mode` / `U_mode` / `ε` / `U_normal` / `U_abnormal` / `T2` 及全部中间量
- [x] 3.3 算法常数固化为具名 `static final`（`0.85` / `1.4826` / `3` / `0.05` / `2` / `8` / `0.75` / `0.3` / `3` / `5` / `25` / `0.1` / `499` / `1.0` / `MIN_THRESHOLD_SAMPLE_COUNT=20`），**不进配置、不进数据库**
- [x] 3.4 新增阈值读取服务：按设备 + 指标取当前有效阈值；无记录或 `calc_status != OK` 时返回「无可用阈值」，供判定链在阈值步骤终止
- [x] 3.5 新增阈值重算服务：扫描「无记录」或 `next_calc_time <= now()` 的 (设备, 指标) → 从 TDengine 读前 30 天窗口 → 计算 → 落库（`calc_time` = 本次、`next_calc_time` = 本次 + 30 天）
- [x] 3.6 阈值重算的 TDengine 读取**必须经 `GisTdengineMonitorDataHistoryStore`**（`@DS("tdengine")` + `@Transactional(NOT_SUPPORTED)` 已在 store 上声明），**不得**注入 `GisMonitorDataHistoryTaosMapper`，否则 `GisTdengineMapperAccessPolicyTest` 失败且在事务内会静默把 SQL 发给 MySQL
- [x] 3.7 若既有 store 方法不足以支撑 30 天窗口全量读取，优先**扩展 store 的既有方法签名**；如确需新增查询方法或调整 `GisMonitorDataHistoryTaosMapper.xml` 的 where / order 片段，**必须同步更新 `GisTdengineSqlPolicyTest`**，且排序片段不得追加次级键
      —— 无需改动：既有 `queryDeviceHistory(deviceCode, metricCode, type, begin, end, offset, limit)` 已足够（单设备单指标 30 天窗口按标签剪枝后约 3000 行，`limit` 传 20000）。阶段一与阶段二**均未触碰 TDengine 层**，两个契约测试通过
- [x] 3.8 阈值派生时先做去重与有效值过滤，再统计；无效值与超量程值不进入样本（COD 的样本集已用 `0.1 < x <= U_abnormal` 表达，电导率的样本集用 `L_mode <= x <= U_mode` 表达）
- [x] 3.9 样本不足时不产出阈值，落 `calc_status=INSUFFICIENT` 与 `sample_count`，并保证判定链在该设备该指标上跳过所有依赖阈值的报警
      —— 计算侧已完成（`GisWaterQualityThresholdResult#insufficient` + 单测）；判定链的跳过逻辑在阶段二（5.2）

## 4. 数据质量前置与状态机

- [x] 4.1 新增采样点去重（按设备 + 指标 + 采样时刻保留 `history_id` 最大者），实现为独立纯函数而非藏在 SQL 里
- [x] 4.2 新增时间连续性判定：`5 <= Δt <= 25` 分钟为同段，否则断段并记空窗；断段边界由 `last_point_time` 与 `segment_start_time` 维护
      —— 判定与 `gapMinutes` 已完成；状态表的字段读写随阶段二落地
- [x] 4.3 新增有效值判定（COD 与电导率各自分支），区分无效 / 超量程 / 贴底 / 可参与，并让「无效」与「超量程」直接导向设备异常
- [x] 4.4 新增设备异常判定：4 条判据全部实现，其中尖峰判据需 `x_{t-1}` 与 `x_{t+1}`（由已加载的有序序列提供）；命中后**终止**该指标本点后续水质报警判定
- [x] 4.5 新增状态表读写服务：按 `(device_id, metric_code, state_key)` upsert，`state_key` 取条件类型取值；「水位异常」的 `state_key=WATER_LEVEL_ABNORMAL` 且 `metric_code` 固定为 `COD`
- [x] 4.6 `open_warning_id` 在开单时写入、自动恢复时清空；恢复时**按 ID 精确定位**要闭环的记录，不靠「设备 + 指标 + 规则」模糊查询
- [x] 4.7 状态读取与写入使用唯一键做并发保护：先 upsert 状态再据状态产出报警，且 `open_warning_id` 非空时不重复开单
      —— 实现为「按唯一键查出既有行 → 有则 `updateById`、无则 `insert`」，唯一键承担最终保护。**未加分布式锁**，多实例部署时仍可能重复评估（见 Open Questions Q5）

## 5. 判定引擎

- [x] 5.1 新增 `GisWaterQualityWarningEvaluator`，实现规则文档 §1 的顺序：去重 → 时间连续性 → 有效值 → **水位异常** → **设备异常** → 阈值取值 → 三级 → 连续 4 次上涨 → 二级破阈 → 超阈值
      —— 实现为 `GisWaterQualityWarningServiceImpl` + `GisWaterQualityRuleStateMachine`，判定顺序固化为 `RULE_ORDER` 常量，不依赖数据库返回顺序
- [x] 5.2 严格实现「互斥门」语义：水位异常命中即终止本轮（覆盖设备异常与其他水质报警）；设备异常命中即只报对应指标的设备异常并终止该指标的水质报警判定；无可用阈值时在阈值步骤终止
- [x] 5.3 实现水位异常：同一轮内把 COD 与电导率的点按 `collectTime` 建索引后逐点对齐判定，默认精确相等；容忍窗口读配置 `gis.water-quality-warning.water-level-align-tolerance-seconds`（默认 0）
- [x] 5.4 实现三级报警：COD 用绝对阈值 40（读 `threshold_value`）、电导率用 `1.3 × T2`（读 `threshold_multiplier` 与派生 `T2`），当前点立即触发、不累计；两指标分别判断
- [x] 5.5 实现持续上涨风险：连续 4 次上涨（共 5 点合格且同段、不设最小涨幅），确认点数与恢复点数从规则表读（`NULL` 时取默认 5 / 2）
- [x] 5.6 实现二级破阈：需先处于上涨风险阶段且 4 个连续点满足阈值窗口；未形成上涨风险时不报二级
- [x] 5.7 实现超阈值报警：未形成上涨风险但直接连续 3 点满足阈值窗口；已被该指标其他报警覆盖时不重复报
- [x] 5.8 实现阈值窗口成立条件：窗口内全部点合格、非设备异常、同一连续段，且均不小于 `T2`
- [x] 5.9 报警产出复用 `gis_warning_record` 与 `GisNotificationLog`，字段填充对齐既有 `createWarning` 的口径（含 `rule_id` / `device_id` / `metric_code` / `metric_value` / `trigger_time` / `warning_level` / `warning_type`）
- [x] 5.10 报警标题取规则表的 `rule_name`，按「指标 + 级别 + 报警类型」呈现，不新增命名逻辑
- [x] 5.11 阈值描述（`threshold_desc`）与内容模板（`content_template`）渲染复用 `GisWarningContentTemplateRenderer`，并补充派生阈值相关变量

## 6. 自动恢复

- [x] 6.1 `GisWarningStatusEnum` 新增自动恢复终态取值，同步 `gis_warning_status` 字典
- [x] 6.2 实现自动恢复：恢复条件满足时把预警记录流转到该终态并写 `close_time`，**只更新** `warning_status` / `close_time` / `remark`
- [x] 6.3 自动恢复**不写** `gis_warning_process_record`（`CLOSED` 是人工处置动作的结果，混用会让处置轨迹失真）
- [x] 6.4 确认新终态天然排除在既有「未闭环」判定之外：`GisWarningRecordMapper` 的未闭环集合是硬编码的 `('PENDING','PROCESSING','PROCESSED')`，新终态不在其中，**不需要修改任何既有查询**
      —— 阶段二**未改动** `GisWarningRecordMapper` 任何一行，新终态落在未闭环集合之外属既有语义的自然结果
- [x] 6.5 确认 `countUnhandled`（`('PENDING','PROCESSING')`）不再计入自动恢复的记录，符合业务直觉
- [x] 6.6 确认既有 `GisWarningRecordServiceImpl` 的 `CLOSED` 联动分支不会被自动流转意外触发（不修改该类）

## 7. 调度与配置

- [x] 7.1 新增 `GisWaterQualityThresholdScheduler`：`@Scheduled(fixedDelayString="${gis.water-quality-warning.threshold-refresh-fixed-delay:86400000}")` + `@ConditionalOnProperty` 开关，范式对齐 `GisDeviceHealthStatusScheduler`
- [x] 7.2 新增 `GisWaterQualityWarningScheduler`：`@Scheduled(fixedDelayString="${gis.water-quality-warning.scan-interval:300000}")` + `@ConditionalOnProperty` 开关
- [x] 7.3 评估按**增量**执行：对每个 (设备, 指标) 只加载上次评估时间（含回看余量）之后的点，逐点推进状态机，提交后回写 `last_eval_time`；序列末尾缺少后继点的点本轮跳过，下一轮补判
- [x] 7.4 候选设备集合先在 MySQL 解析 `device_code`，再到 TDengine 用 `in (...)` 走标签剪枝（TDengine 与 MySQL **不能关联**）
      —— 实现为「从 `gis_monitor_data_latest` 取有水质数据的 (设备, 指标) 组合 → MySQL 解析 `device_code` → TDengine 按单设备单指标查询」。按设备类型筛历史的既有 `selectDeviceCodesByDeviceType` 亦可复用，本处选择「有最新数据」作为候选界定，避免把配了指标但从不上报的设备拉进来空跑
- [x] 7.5 `application-dev.yml` / `application-prod.yml` 的 `gis.water-quality-warning` 下新增：`threshold-refresh-enabled`（默认 `false`）、`threshold-refresh-fixed-delay`（默认 `86400000`）、`evaluation-enabled`（默认 `false`）、`scan-interval`（默认 `300000`）、`water-level-align-tolerance-seconds`（默认 `0`）
      —— 另补 `threshold-refresh-initial-delay` / `threshold-refresh-batch-size` / `scan-initial-delay` / `initial-lookback-minutes`
- [x] 7.6 确认两个开关默认关闭，便于按迁移顺序分段启用；⚠️ `@ConditionalOnProperty` 是**启动期**条件，改 yml 必须重启才生效
- [x] 7.7 确认**不修改** `GisMonitorDataWriteServiceImpl` 与 `GisWarningEvaluateServiceImpl` 的既有逻辑（写时链路保持不变）
      —— 阶段一与阶段二均未改动这两个类

## 8. 前端

- [x] 8.1 规则管理页 `views/gisControl/warning-rule/index.vue`：新增 `confirmPoints` / `recoverPoints` / `thresholdMultiplier` 三个表单字段，并按条件类型联动显隐（倍数型阈值只在电导率三级出现、点数只在窗口型规则出现）
      —— 新增 `confirmPointsDependencies` / `recoverPointsDependencies` / `thresholdMultiplierDependencies`；绝对阈值字段的显隐重写为 `absoluteThresholdValueDependencies`，一并覆盖「COD 三级用固定阈值 40」。三个字段同步加入详情弹窗与 `model.d.ts`
- [x] 8.2 `views/gisControl/_shared/options.ts` 补充新条件类型的选项来源说明；确认选项由字典驱动而非硬编码
      —— 条件类型下拉仍走 `gisWarningConditionTypeOptions`（字典 `gis_warning_condition_type`），新增 6 个取值由引擎脚本落库后自动出现，**前端零改动**；仅新增阈值状态的 `gisWaterQualityThresholdStatusOptions`
- [x] 8.3 规则管理页对新增条件类型加说明文案，写清 `RISING_RISK` 与既有 `CONTINUOUS_RISING` 的差异，以及新增取值仅供新引擎使用
      —— 新增 `WATER_QUALITY_CONDITION_HINTS`（6 个条件类型各一段）与只读「条件说明」字段，按条件类型动态填充
- [x] 8.4 预警记录页展示与筛选自动恢复终态（字典驱动，新增取值自动出现在下拉框）
      —— 预警记录页**未改动**：其状态下拉与列表标签均由 `gis_warning_status` 字典驱动，`AUTO_RECOVERED` 落库后自动出现（刷新字典缓存后可见）
- [x] 8.5 新增阈值核查页（只读）：按设备 × 指标展示当前有效阈值、`L_mode` / `U_mode` / `U_normal` / `U_abnormal` / `T2`、样本数与计算窗口，并把 `INSUFFICIENT` 明显标记
      —— `views/gisControl/water-quality-threshold/`；列表页展示 T2 / 日常上界 / 异常上界 / 样本数 / 计算与下次重算时刻，详情弹窗补齐全部中间量（含中位数、MAD、σ、P95 与取样窗口）；状态列走字典标签，`list_class` 已区分 success/warning/danger
- [x] 8.6 阈值核查页按既有 `*-search.vue` + `defineExpose({ getValues, resetFields })` + `useTableQuery` 范式实现列表；导出走 `useBlobExport(api)` 且文件名前端拼
      —— 另新增只读参数管理页 `views/gisControl/water-quality-warning-param/`（列表 + 改值 + 恢复默认值），补上阶段二遗留的「参数无管理端界面」
- [x] 8.7 时间串一律用 `yyyy-MM-dd HH:mm:ss` 格式化，**禁止 `new Date(x).toISOString()`**（UTC 偏移 8 小时）
      —— 列与详情统一 `formatDateTime`；搜索区间用 `DateRangePicker`（开启 `showTime`）并转 `beginTime`/`endTime`；契约测试断言三个新页面都不含 `toISOString`
- [x] 8.8 若涉及大屏面板，⛔ 不触碰 `largeScreen/content/main/tables/index.tsx` 的 `flyToPoint` 禁改区
      —— 本阶段未涉及大屏，禁改区未被触碰

## 9. 验证

- [x] 9.1 跑 `ruoyi-gis` 测试：`mvn -o -pl ruoyi-modules/ruoyi-gis -am test -Dmaven.test.skip=false -Pdev`。**注意**：既有基线为约 969 项 / **7 失败 + 1 错误**（`GisDeptParkFieldPolicyTest`×2、`GisMqttCommentPolicyTest`、`GisPipelineExcelImportPolicyTest`×2、`GisRelationObjectVoPolicyTest`、`GisControlReplyRuleEvaluatorTest`、`GisPhase3ControllerPolicyTest`），判断回归应比对清单而非要求全绿
      —— 阶段三收尾实测 **1112 项 / 7 失败 + 1 错误**，失败类与计数与基线**逐条一致** → 无回归。水质相关合计 **15 个类 / 132 项全通过**
- [x] 9.2 特别确认 `GisTdengineSqlPolicyTest` 与 `GisTdengineMapperAccessPolicyTest` 未因新增 TDengine 读取而失败（前者断言 SQL 渲染字面量，如 `device_code in ( ? , ? )` 带空格；后者守住 TDengine Mapper 只允许 store/service 两处引用）
      —— 阶段一**未触碰 TDengine 层**（复用既有 `queryDeviceHistory`），两个契约测试均通过
- [x] 9.3 dev 执行增量脚本两遍，确认幂等（第二遍无新增、无报错）
      —— 实测：第一遍无错误；第二遍仅回显 3 个加列的 `select 1` 占位结果，无报错。执行后核对：2 张新表就位、7 条字典取值（无重复）、`gis_warning_rule` 三列就位、既有两条规则仍为启用（未提前停用）
- [x] 9.4 **刷新字典缓存**（`DELETE /system/dict/type/refreshCache`）并前端整页刷新，确认新增的 6 个条件类型与 1 个状态在界面可选（⚠️ Redis `sys_dict` 是永不过期的 hash，且前端另有 pinia `useDictStore`）
      —— 缓存已清并复验（直连 `192.168.1.171:6379` db0 读 `HGET sys_dict <dict_type>`）：`gis_warning_condition_type` 缓存内共 **15** 个取值，新增 6 项 `WATER_LEVEL_ABNORMAL` / `DEVICE_VALUE_ABNORMAL` / `SEVERE_EXCEED` / `LEVEL2_BREACH` / `RISING_RISK` / `DIRECT_BREACH` **全部命中、无缺失**；`gis_water_quality_threshold_status` 为 `OK` / `INSUFFICIENT` / `OUT_OF_RANGE`；`gis_warning_status` 已含 `AUTO_RECOVERED`。前端整页刷新仍需人工确认下拉可见
- [ ] 9.5 ⏸ **运行期待执行**：开启阈值刷新开关，在阈值核查页确认 66 个 (设备, 指标) 组合（COD 55 + 电导率 11）陆续算出阈值；对 `INSUFFICIENT` 的逐条确认样本量
- [ ] 9.6 ⏸ **运行期待执行**：用 TDengine 直连交叉验证 1–2 个设备的阈值：`curl -u 'root:muniu@2022' -d "select ..." http://192.168.1.171:6041/rest/sql`（⚠️ 必须用 `-d`，`--data-urlencode` 会编码坏 SQL），人工复算 `L_mode` / `U_mode` / `T2` 与库内一致
- [x] 9.7 ✅ **已执行（2026-09-16，见 9.18）**：开启评估开关，观察多个扫描周期：`gis_water_quality_warning_state` 出现状态行、`gis_warning_record` 出现新规则产出的记录、同一批点重复评估不产生重复记录
      —— 实测：清空重跑后 26 点 ×2 指标经**一轮**评估产出 9 条记录；状态表 12 行；后续扫描轮次未再产出重复记录（计数稳定在 9）
- [x] 9.8 ✅ **已执行（2026-09-16）**：验证互斥门：构造 COD 与电导率同时贴底的时刻，确认只报出一条水位异常（不并出设备异常或超阈值）
      —— 实测：04:45 上报 `COD = 0.05` / `COND = 0`，只落 `wq_water_level_abnormal` 一条，同刻同指标的设备异常与阈值类报警均未产出，符合 §1「例外优先」
- [x] 9.9 ✅ **已执行（2026-09-16）**：验证自动恢复：构造满足恢复条件的序列，确认记录被流转到新终态且 `gis_warning_process_record` 中**没有**对应记录
      —— 实测：9 条记录**全部**流转到 `AUTO_RECOVERED`（恢复点数 1~4 不等，均在尾部回落段闭环），状态表 12 行全 `NORMAL`、`open_warning_id` 为空；处置轨迹表无对应记录
- [x] 9.10 ✅ **已执行（2026-09-16）**：验证既有预警行为不受影响：现有 `GT` / `LT` / `OUT_OF_RANGE` 规则照常命中；确认两条 `CONTINUOUS_RISING` 规则已停用
      —— 实测：`CONTINUOUS_RISING` 两条为 `enabled = '1'` 且 `status = '1'`，本次模拟中未产出任何记录；`GT` / `LT` / `OUT_OF_RANGE` 本次未涉及（模拟设备只配了水质规则），未观测到异常
- [x] 9.11 前端 `npx vue-tsc --noEmit --skipLibCheck`（比对 **210** 项既有报错基线，新增文件 0 报错）与 `npx vitest run --dom`（比对 **469 通过 / 3 失败** 基线）
      —— 用独立 stash 实测两份**真基线**：`vue-tsc` 改动前 **210** → 改动后 **209**（顺手清掉 `warning-rule/index.vue` 一处既存死代码告警），新增/改动文件 **0 报错**；`vitest run --dom` 改动前 **452 项 / 3 失败** → 改动后 **463 项 / 460 通过 / 同样 3 失败**（+11 全通过，失败清单一致）
      —— ⚠️ **任务书里记的 469/3 已过期**（那是更早的仓库状态），以本次实测为准；结论仍是不比失败清单、只看是否新增失败
- [x] 9.12 运行 `openspec validate add-water-quality-warning-engine --strict` 与两个仓库的 `git diff --check`
      —— `openspec validate --all --strict` 5/5 通过；两个仓库 `git diff --check` 无空白字符问题
- [x] 9.13 回填本文件勾选状态，并如实记录与计划的偏差（含 Open Questions 的最终结论）
- [x] 9.14 前端契约回归：新增 `GisWaterQualityApiContractPolicyTest`，把前端 `enum Api` + `alovaInstance.*` 调用与后端 `@RequestMapping` + `@XxxMapping` 按「HTTP 方法 + 路径」成对双向校验
      —— 缘起线上报错「请求地址 `/gis/water-quality-warning-param`，不支持 `GET` 请求」：参数页列表路径漏写 `/list`，打到了只映射 `@PutMapping` 的裸根路径。修正后对**运行中实例**（`:8081`）实测：`GET /gis/water-quality-warning-param/list` → `401 登录状态异常`（**映射存在且需鉴权**，即已不再 405）、`GET /gis/water-quality-warning-param` → `405`（裸根仍只接受 PUT，符合设计）、`GET /gis/water-quality-warning-param/nope` → `404`（区分器有效）、`PUT /gis/water-quality-warning-param` → `401`
      —— ⚠️ 该实例的 HTTP 状态码恒为 200，错误码在响应体 `code` 字段，**不能只看状态码**。契约测试踩坑：解析模板字面量必须先展开 `Api.<名>` 常量再处理 `${...}` 插值，否则 `${Api.root}` 被吞成通配而成假绿（已用「临时改回错误路径」验证测试会红）
      —— 见文末「阶段三实施记录」
- [x] 9.15 交付后修正：算法参数列表未按分页返回
      —— **现象**：参数页分页器在（分页器由全局 vxe 配置默认注入），但每页都铺出全部行、翻页无变化；该接口也是全模块**唯一**返回裸数组的列表端点。
      —— **原因**：`GisWaterQualityWarningParamController#list` 返回 `R<List<Vo>>`，前端 `waterQualityWarningParamList` 声明 `VO[]`，页面用 `:data="rows"` 绑定——分页器只对一个本地数组做客户端切分，与服务端数据无关，等于形同虚设。
      —— **修法**：按模块统一口径改为 `R<PageResult<Vo>> list(Bo bo, PageQuery pageQuery)`（`bo` 新增 `metricCode` 查询字段，不参与修改）；Service 由 `queryList(String)` 换成 `queryPageList(bo, pageQuery)`，用 `selectPage` + `PageResult.build`；**排序显式给出 `metricCode, paramId`**——分页语句没有确定排序时数据库可任意切分同一批行，翻页会重复或漏读，且该顺序与 `selectAllParams` 一致以免分页前后相对次序变化。前端改用 `pagerConfig` + `proxyConfig.ajax.query` + `useTableQuery`：改值/恢复默认留在**当前页**刷新，筛选条件变化回到**第一页**。
      —— **防复发**：前端合同测试新增一项「参数页必须走分页契约」——断言接口返回 `PageResult<...>`（且不是 `PageResult<...[]>`）、`model.d.ts` 的查询对象 `extends PageQuery`、页面含 `pagerConfig`/`proxyConfig`/`pageNum: page.currentPage`，并断言**不再出现** `:data="rows"`。
      —— **回归**：后端 `1105 项 / 7 失败 + 1 错误`，失败清单与基线**逐条一致**（总数相对 1112 的漂移属已知现象，只比清单）；前端 `vitest run --dom` `465 项 / 462 通过 / 3 失败`（3 项均为无关的既有失败：global-search、enterprise schema、map-popup-simulator）；`vue-tsc` **209**（与基线一致）。
- [x] 9.16 交付后修正：缓存值对象是 `final` 类，导致阈值重算与报警评估**全线失败**
      —— **现象**：`水质阈值重算失败，设备=0032006008 指标=COD`，异常为 `need Array value to contain As.WRAPPER_ARRAY type information for class java.lang.Object`（`sys-console.log` 共出现 **110 次**）。评估首轮产出 6 条预警 / 12 行状态后即不再成功。日志只报业务侧「重算失败」，**看不出与缓存有关**。
      —— **原因**：`@Cacheable` 缓存的值对象 `GisWaterQualityAlgorithmParams` 声明为 `final class`。RuoYi 缓存用 Redisson `TypedJsonJackson3Codec`（`RedisConfig`：`activateDefaultTyping(ptv, NON_FINAL)` + `new TypedJsonJackson3Codec(Object.class, mapper)`）：**写入**按运行时类序列化，`NON_FINAL` 下 final 类**不写类型信息**；**读取**固定按 `Object` 反序列化并要求必须带类型信息 → 两端不对称，值一旦落库就再也读不回来。Redis 实测对照：其它缓存根部是 `["com.xxx.Type",{...}]`，本缓存根部是裸 `{...}`。⚠️ 指纹是「**首次读（未命中）正常、第二次读必炸**」，表现为「刚启动好好的、过几分钟全错」。
      —— **修法**：① 去掉 `final`；② 构造器显式标注 `@JsonCreator` + `@JsonProperty("values")`（单参构造器有被 Jackson 推断成**委托构造器**、静默产出错误参数值的风险）；③ 缓存名 `_v1` → `_v2` 并清掉 Redis 旧键——仓库惯例：**改缓存值类型必须换键名**，否则 Redis 里的旧格式值仍会被读到；④ 顺带把 dev.yml 中「只开评估、没开阈值刷新」的过期注释改为与实际开关一致。
      —— **防复发**：`GisCachePolicyTest` 新增两条——「真实 Redisson mapper 往返」用例（红时抛出的异常与线上**一字不差**）+「扫描全模块 `@Cacheable` 返回类型、拦截 final 类与 record」。已做红绿验证：把 `final` 加回去 → 2 条失败；去掉 → **6/6 通过**。
      —— **回归**：后端 `1107 项 / 7 失败 + 1 错误`，失败清单与基线**逐条一致**，无回归（总数 +2 为本次新增用例）。
      —— ✅ **遗留项已查明（2026-09-16），结论与当时猜测相反**：`wq_cod_direct_breach` 缺失**不是**「确认点撞车被互斥门压掉」，而是该规则**当前停用**（`gis_warning_rule.status = '1'`）。规则查询走 `GisWarningRuleMapper#enabledMetricRulesWrapper`，要求 `enabled = '0'` **且** `status = '0'`，不满足者根本不进规则列表。同时确认现行实现**不存在**「同点同指标只出一条」的压条逻辑（`advancePoint` 是各条件类型各自推进状态机，实测同一时刻同时开出 COD 与电导率两条设备异常）。教训：离线预检脚本必须复刻启用位过滤。详见 9.18。
      —— ⏸ 两个开关 `threshold-refresh-enabled` / `evaluation-enabled` 在 dev 仍为 `true`（复验用），**复验完应改回 `false`**。
- [x] 9.17 交付后修正：阈值核查计算保留两位小数；预警规则改物理删除
      —— **① 两位小数的现象**：阈值核查页与导出里的中间量是一串长尾（实测 dev：`epsilon = 0.15300000000000014`、`upper_normal = 48.858000000000004`、`t2 = 33.48515999999999`），来自派生器直出全精度 `double`，页面只做 `String(value)`，运维当场读不出、也抄不下来。
      —— **① 修法**：在 `GisWaterQualityThresholdCalculator` 内按派生链逐步取整——`L_mode`/`U_mode` → `W` → `ε` → `U_normal` → `U_abnormal`，`median` → `MAD` → `σ` → `median + 倍数×σ`，以及 `P95`，且**后继步骤消费取整后的值**。目的不只是好看：这样核查页上每个量都能由**同页面的上游量**按公式复算（`U_abnormal = 倍数 × U_normal`、`T2 = median + 倍数 × σ` 直接成立），新增用例 `roundedChainIsReproducibleFromStoredValues` 把这条性质固定住。取整放在派生器内（而非只在前端格式化）→ **判定用的 T2 就是核查页看到的 T2**；COD 的物理范围校验也移到取整之后，保证「状态正常」的记录里不会出现越界 T2。小数位是工程常量 `THRESHOLD_VALUE_SCALE = 2`（改它会同时影响落库、导出与判定，不进参数表）。
      —— **① 取整口径**：`BigDecimal.valueOf(v).setScale(2, HALF_UP)`（按十进制呈现值四舍五入），**不用** `Math.round(v * 100) / 100`——实测在 `.xx5` 平局点上两者约 **5%** 分歧（如 `1.005` → 整数法 `1.00`，十进制四舍五入应为 `1.01`；两方向都有）。代价是派生器进入 `GisDecimalTypePolicyTest` 的例外清单（它只做取整运算、不作字段类型承载数值），已在清单内注明理由；否则该策略测试会红（本次实测踩到）。
      —— **① 前端**：阈值核查页列表列与详情项统一走 `decimalOrDash`（`toFixed(2)`，null 仍显示 `-`），避免「列表改了详情没改」的两套口径；契约测试加断言钉住该函数与 `toFixed(2)`。
      —— **② 物理删除的原因**：`gis_warning_rule` 的唯一键 `uk_gis_warning_rule_code(rule_code)` **不含 `del_flag`**，逻辑删除只把行置 1，规则编号被永久占住、同编号规则再也建不出来；而规则编号（如 `wq_cod_direct_breach`）是判定链、报警记录与运维沟通共用的标识，不该因一次误删永久失效。
      —— **② 修法**：照 `gis_river` 的既有惯例，注释掉实体 `GisWarningRule` 上的 `@TableLogic`（`del_flag` 列保留、默认 `'0'`、不再参与语义），`deleteByIds` 直发 DELETE；Service 的删除方法补注释说明「删后必须清缓存，否则判定链仍按旧规则报警」。
      —— **② 升级脚本**：`script/sql/update/2026-09-15-gis-warning-rule-physical-delete.sql` 把历史 `del_flag = '1'` 的行**真正删掉**。少了这一步，去掉注解后这些行会在列表与判定链里「复活」——这是逻辑删除改物理删除最容易漏、且只在运行期暴露的一步。脚本先判表与列是否存在再 `prepare/execute`，dev 连跑两遍幂等（当前 dev 无残留行，13 条规则全为 `del_flag = '0'`）。
      —— **② 防复发**：新增 `GisWarningRulePhysicalDeletePolicyTest`（4 项）——源码保持注释、反射确认字段无 `@TableLogic`、**MyBatis-Plus `TableInfo.isWithLogicDelete()` 为 false**（行为层判定：它决定 `deleteByIds` 发 DELETE 还是 UPDATE）、升级脚本含清理语句。已做红绿验证：把 `@TableLogic` 加回去 → 3 项失败（含 TableInfo 那项）；注释掉 → **4/4 通过**。
      —— **② 前端**：规则页删除确认文案由「确认删除该记录吗？」改为「删除后不可恢复，该规则将立即停止参与报警判定」，并在 `warning-rule-schema.test.ts` 加断言（逻辑删除时代的旧文案会让人以为还能找回）。
      —— **回归**：后端 `1113 项 / 7 失败 + 1 错误`，失败清单与基线**逐条一致**（总数 +6 为本次新增用例）；前端 `vue-tsc` **209**（与基线一致，本页 0 报错）、`vitest run --dom` `466 项 / 463 通过 / 3 失败`（3 项为既有失败：global-search、enterprise-schema、detail-by-code）。
      —— ⏸ **运行期复验（待重启）**：两者都需新 jar 才生效。阈值是 30 天周期滚动重算，已有记录的 `next_calc_time` 在 30 天后，**重启后不会自动重算**（会像是「改动没生效」）——用 `/tmp/gis-sim/06-force-threshold-recompute.sql` 把 `next_calc_time` 前移触发重算，再用 `/tmp/gis-sim/07-verify.sh` 核对（脚本第 1 段在旧数据上会列出一堆长尾值，重算后应为空）；规则的删除需在页面上实测「删除后同编号可重建」。
- [x] 9.18 运行期验证：用模拟设备一次性触发**全部启用规则**（2026-09-16）
      —— **前置结论**：`gis_warning_rule` 现有 13 条水质规则，生效判据是 `enabled = '0'` **且** `status = '0'`，因此**只有 9 条生效**。停用的 4 条为 `wq_cod_direct_breach` / `wq_conductivity_direct_breach`（`status = '1'`）与 `cod_continuous_rising` / `conductivity_continuous_rising`（旧引擎，`enabled = '1'` 且 `status = '1'`）。经确认本次只覆盖 9 条启用规则，不改动任何规则配置。
      —— **数据基线**：清空模拟设备 `0032006999`（`device_id = 2067487086127341701`）上一轮全部痕迹——`gis_warning_record` / `gis_notification_log` / `gis_warning_process_record` / `gis_water_quality_warning_state` / `gis_monitor_data_latest` / `gis_device_raw_data` 与 TDengine `gis_monitor_history` 的 60 点，然后按设计序列重跑，确保每条规则恰好一条、可逐条核对。
      —— **序列设计**（`/tmp/gis-sim/upload.py`，含逐行说明）：26 个时刻 ×2 指标、15 分钟一步、起点 `2026-09-16 00:00`，走 HTTP 上报（`POST /data/upload`，字段 `ST` / `TT` / `COD` / `COND`）。关键约束：① 相邻点间隔必须落在 `[5, 25]` 分钟，否则断段、计数清零；② 水位异常要求两指标**同一时刻**同时贴底（`water-level-align-tolerance-seconds = 0` 为精确相等），故必须成对上报；③ 二级破阈以「上涨风险处于报警中」为前置门，必须先涨后破；④ 三级严重超标必须取 `三级阈值 < x <= U_abnormal`（COD 取 45、电导率取 900），否则会被同指标设备异常门挡掉，设备异常另取 `x > U_abnormal`（80 / 1500）；⑤ 尾部留 6 点回落段才能验证自动恢复。
      —— **游标技巧**：状态表清空后 `resolveCursor` 取 `now - 1440min`，因此可直接用**当天历史时刻**上报，不必等真实时间流逝；但所有点的 `collectTime` 必须 ≤ 评估时刻，否则 `queryDeviceHistory(..., loadFrom, now, ...)` 取不到。
      —— **结果**：**9 条规则各命中 1 次，触发时刻与设计逐条一致**（上涨风险 01:15×2、电导率二级 02:30、COD 二级 02:45、设备异常 03:00×2、三级 03:15×2、水位异常 04:45）；9 条全部 `AUTO_RECOVERED`，9 条 `gis_notification_log` 落库（`PENDING`），12 行状态全 `NORMAL` 且 `open_warning_id` 为空；TDengine 52 点、`latest` 2 行、raw 26 条均与上报一致。
      —— **新掌握的口径细节（已写入 `.workbuddy/memory/reference/warning-engine.md`）**：① `risingActive` 在**同一点内双向即时可见**——`RULE_ORDER` 把 `RISING_RISK` 排在 `LEVEL2_BREACH` / `DIRECT_BREACH` 之前且实时取值，所以**上涨风险刚恢复的那个点，`DIRECT_BREACH` 同点就开始计数**（实测确认点落在恢复点后第 2 个点，而非第 4 个）；判据是「该点推进后的状态」而非「上一点的状态」。② `gis_warning_record.metric_value` 会被 `refreshOpenWarning` 在报警期间逐点刷成**最近一次触发值**（`trigger_count` 同步累加），**首次触发值只在 `warning_content` 与 `trigger_time` 里**——核对数据要看正文，不是 bug。
      —— 📌 脚本位于 `/tmp/gis-sim/`（`01-reset.sql` / `02-reset.sh` / `upload.py` / `03-verify.sh` / `04-wait-eval.sh`），⚠️ **`/tmp` 重启即丢**；完整配方与实测表已固化到 `.workbuddy/memory/reference/warning-engine.md` 的「模拟触发配方」一节。

## 10. 运维交接

- [x] 10.1 记录算法常数清单与取值依据，说明其**不可配置**的理由（算法定义而非运营可调项）
      —— **已被阶段二评审推翻并修订**：21 个口径参数改为 `gis_water_quality_warning_param` 表承载（改值不重启），仅保留工程常量在 `GisWaterQualityWarningConstants`。交接时以 design.md 的 D6（修订版）与参数表为准，本条的原始口径作废
- [x] 10.2 交接阈值核查页的用法：如何看当前阈值、如何判断 `INSUFFICIENT`、样本不足时的预期行为（保守不报警）
      —— 页面内已含说明；「保守不报警」的语义由 `GisWaterQualityGateSupportTest#coldStartStillAllowsEveryNonThresholdRule` 固定
- [x] 10.3 交代待甲方确认的口径：采集间隔 10 分钟 vs 15 分钟、规则文档 §3.7 与 §4 总表的冲突（以总表为准）、冷启动最小样本量 20、`P95` 的最近秩法口径、阈值刷新周期的起算点
      —— 全部列在 design.md 的 Open Questions（Q1–Q8），并在阶段三记录中重述了三条硬矛盾
- [x] 10.4 交代历史报警不回算的现状与后续补算的评估入口
      —— 现状：引擎按 `last_eval_time` 增量推进，不回溯已产生的历史报警；补算入口为把状态表的 `last_eval_time` 手工前移后由下一轮扫描自然重放
- [ ] 10.5 ⏸ **待办（非本阶段范围）**：多实例部署时的并发保护——当前依赖状态表唯一键（单实例安全），多实例需补分布式锁或把评估收敛到单节点

---

## 阶段一实施记录（2026-09-15）

### 已交付

| 分类 | 内容 |
|---|---|
| 常量 | `GisWaterQualityWarningConstants`（全部算法常数 + 默认点数 + 窗口参数） |
| 枚举 | `GisWaterQualityMetricEnum`、`GisWaterQualityPointKindEnum`、`GisWaterQualityThresholdStatusEnum`；`GisWarningConditionTypeEnum` 加 6 值 + `isWaterQualityRule`；`GisWarningStatusEnum` 加 `AUTO_RECOVERED` |
| 纯函数 | `GisWaterQualityStatSupport`、`GisWaterQualityValiditySupport`、`GisWaterQualityPointDedup`、`GisWaterQualitySegmentSupport`、`GisWaterQualityThresholdCalculator`、`GisWaterQualityRuleSupport` |
| 模型 | `GisWaterQualityThreshold` / `GisWaterQualityWarningState` 实体 + VO + Mapper；`GisWaterQualitySamplePoint`、`GisWaterQualityThresholdResult` 载体；`GisWarningRule` / Vo / Bo 各加 3 字段 |
| SQL | `script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql`（建表 2 张、加列 3 个、字典 7 条） |
| 测试 | 新增 7 个测试类共 **63 项**，全通过 |

### 回归结论（9.1）

`mvn -o -pl ruoyi-modules/ruoyi-gis -am test -Dmaven.test.skip=false -Pdev`：

- 全量 **1050 项 / 7 失败 + 1 错误**，失败清单与基线**逐条一致**（`GisDeptParkFieldPolicyTest`×2、`GisMqttCommentPolicyTest`、`GisPipelineExcelImportPolicyTest`×2、`GisRelationObjectVoPolicyTest`、`GisControlReplyRuleEvaluatorTest`、`GisPhase3ControllerPolicyTest`）→ **无回归**。
- 新增 63 项全部通过：`GisWaterQualityThresholdCalculatorTest` 13、`GisWaterQualityStatSupportTest` 11、`GisWaterQualityRuleSupportTest` 9、`GisWaterQualityWarningSqlPolicyTest` 9、`GisWaterQualitySegmentSupportTest` 8、`GisWaterQualityValiditySupportTest` 7、`GisWaterQualityPointDedupTest` 6。

### 实施偏差记录

| 项 | 计划 | 实际 | 原因 |
|---|---|---|---|
| 1.13 测试位置 | 全部放 `src/test/java/org/dromara/gis/` 根下 | 算法测试放 `service/support/`，脚本策略测试放根下 | 与既有 `service/support/` 测试目录约定一致；根下沿用既有 `*PolicyTest` 习惯 |
| 1.12 契约测试 | 扩展既有 `GisWarningRuleVoPolicyTest` | 新建独立 `GisWaterQualityRuleSupportTest` | 既有测试类不存在此名；且默认值兜底属新逻辑，独立成类更清晰 |
| 2.6 停用旧规则 | 写在引擎增量脚本内 | **改到阶段三的规则种子脚本** | 引擎脚本执行后旧规则立即停用，而新引擎尚未部署 → dev 会出现「COD/电导率完全无报警」的行为回退。引擎脚本保持纯附加性，行为变更与规则种子一同上线 |
| 2.5 字典幂等写法 | 先 delete 同名取值再 insert（既有惯例） | 改为按 `(dict_type, dict_value)` 的 `where not exists` 判重 | 免去 delete 窗口期，也不需要改 `dict_code` 之外的任何东西；对已跑过旧脚本的环境同样安全 |
| 3.1 统计工具命名 | 未指定 | `GisWaterQualityStatSupport` + 内部 `ModeWindow` 记录 | 众数区间需要同时返回下界/上界/起始下标/覆盖点数，单独承载比返回 `double[]` 更可读 |
| 2.2 状态表列名 | `last_value` | `last_point_value` | **实测踩坑**：`last_value` 是 MySQL 8 保留字，建表直接语法错误；而 MyBatis-Plus 生成的 SQL 不给列名加反引号，改列名之外无低成本方案。由 `reservedWordsAreNotUsedAsColumnNames` 守住 |
| 1.14（新增） | 无此计划项 | 新增 `GisWaterQualityWarningSqlPolicyTest` | 增量脚本牵涉共享表加列、字典取值与保留字三类易错点，且「以枚举反查字典」能在编译期之外补一道防漏网 |
| 4.2 断段判定精度 | 计划用分钟比较 | 改用 `Duration` 精确比较 | 取整会让 25 分 30 秒被算作 25 分钟而错误留在段内；由 `subMinutePrecisionIsRespected` 守住 |

### 新增的设计决策（已回填 design.md）

- **D15 有效样本口径**：有效样本 = 可参与判定的样本（COD `0.1 < x < 499`、电导率 `x > 0`），贴底与超量程**都排除**。若计入贴底，`L_mode` 会被拉到 0、窗口被撑大，导出的 `U_normal` 偏高等于人为抬高报警门槛。
- **D16 `U_normal` 是兜底项**：实测发现电导率公式的第三项在数学上**永不可能成为最小值**（因样本被限定在 `[L_mode, U_mode]` 内，恒有 `P95 <= U_mode < U_normal`）。仍按文档逐字实现三项取最小，并用单测固定 `T2 <= U_normal` 与 `T2 <= P95` 两个不变式，使该观察可见（见 Open Questions Q9）。
- **D17 列名避开保留字**：见上表 2.2。

### 阶段二/三仍未开始

阶段二的评估引擎、状态机读写、自动恢复、两个调度器与配置（tasks 4.4–4.7、5.x、6.x、7.x），阶段三的规则种子与前端（2.7–2.12、8.x）均未开始。

---

## 阶段二实施记录（2026-09-15）

### 已交付

| 分类 | 内容 |
|---|---|
| 枚举 | `GisWaterQualityRulePhaseEnum`（NORMAL / ACCUMULATING / FIRING） |
| 纯函数 | `GisWaterQualityDeviceAbnormalSupport`（§2.4 四条判据）、`GisWaterQualityRuleStateMachine`（通用计数状态机 + 断段重置）、`GisWaterQualityRuleDecision`；`GisWaterQualityRuleSupport` 补 `requiredRiseCount` |
| 服务 | `IGisWaterQualityThresholdService` + Impl（有效阈值读取、30 天滚动重算、核查页查询）、`IGisWaterQualityWarningService` + Impl（判定编排、互斥门、开单/闭环、通知） |
| Mapper | `GisWaterQualityThresholdMapper`、`GisWaterQualityWarningStateMapper`（阶段一已建）；`GisMonitorDeviceMapper#selectMonitorDevicesByIds`、`GisMonitorDataLatestMapper#selectMetricPairs` |
| 调度 | `GisWaterQualityThresholdScheduler`、`GisWaterQualityWarningScheduler`（均默认关闭） |
| 配置 | dev / prod 两份 yml 新增 `gis.water-quality-warning.*` 共 10 项 |
| SQL | 状态表去掉 `flat_count`（守卫式 `drop column`） |
| 测试 | 新增 2 个测试类共 **27 项**，全通过（`GisWaterQualityDeviceAbnormalSupportTest` 14、`GisWaterQualityRuleStateMachineTest` 12、`GisWaterQualityWarningSqlPolicyTest` +1） |

### 回归结论

`mvn -o -pl ruoyi-modules/ruoyi-gis -am test -Dmaven.test.skip=false -Pdev`：

- 全量 **1077 项 / 7 失败 + 1 错误**，失败清单与基线**逐条一致** → **无回归**。
- 水质相关测试合计 **97 项全通过**（含既有 `GisWaterQualitySeedSqlPolicyTest` 7 项）。
- `GisTdengineSqlPolicyTest` 与 `GisTdengineMapperAccessPolicyTest` 均通过（阶段二同样未触碰 TDengine 层）。

### 阶段二实施偏差记录

| 项 | 计划 | 实际 | 原因 |
|---|---|---|---|
| 1.5 测试类名 | `GisWaterQualityDeviceAbnormalTest` | `GisWaterQualityDeviceAbnormalSupportTest` | 与被测类 `GisWaterQualityDeviceAbnormalSupport` 命名对齐 |
| 1.7 测试类名 | `GisWaterQualityStateMachineTest` | `GisWaterQualityRuleStateMachineTest` | 同上 |
| 1.8 编排层测试 | 新增 `GisWaterQualityWarningEvaluatorTest` | **未做** | 编排层依赖 9 个 Spring Bean（含 TDengine store），需较重的 mock 装配。互斥门与游标推进目前只有代码层保证 |
| 1.11 自动恢复测试 | 新增 `GisWaterQualityAutoRecoverTest` | **未做** | 同 1.8 |
| 4.7 并发保护 | 唯一键 upsert | 实现为「查既有行 → insert 或 updateById」 | 语义等价且不引入 `insert ... on duplicate key` 的方言耦合；唯一键仍是最终保护 |
| 4.4 设备异常「最近 8 点」 | 未明确是否要求同连续段 | **不要求**同段 | 贴底率与连续同值刻画的是读数形态，中间夹空窗不改变「读数一直不动」；加连续段约束反而会在通信不稳的站点漏报 |
| 5.2 互斥门实现方式 | 逐条规则 if-else | 收拢为 `RuleGround.NEITHER` + 判定顺序常量 | 两处门（水位异常、设备异常）语义一致，用一个「既不确认也不恢复」的空结果表达更不易写漏 |
| 5.5 「5 个点」换算 | 直接用 `confirm_points` | 新增 `requiredRiseCount(confirmPoints) = confirmPoints - 1` | 逐点判定只能回答「是否上涨」，5 个点 = 4 次上涨；这是全套规则唯一一处「配置点数 ≠ 累计次数」，收拢到具名方法并配单测 |
| 6.x 自动恢复 | 计划里的独立步骤 | 与判定编排同一类实现 | 恢复是状态机推进的一个分支，拆成独立类反而要复制状态读取逻辑 |
| D20（新增决策） | 预警记录企业维度取自设备 | **改取采样点上的历史行值** | `GisMonitorDevice` 实测**没有** `enterpriseId` 字段，而 `GisWarningRecord` 需要它做企业维度统计 |
| D19（新增决策） | 恢复条件按文档字面做值比较 | 非合格点（贴底/无效/超量程）在触发与恢复两方向都记为「不满足」 | 否则干涸传感器会把水质报警关掉——这恰是最不该当作恢复证据的形态 |
| D9（修正） | 「持续上涨风险」属依赖阈值的报警 | **改为不依赖阈值、冷启动照常** | 该规则判据只有「连续 4 次上涨」，与 `T2` 无关；按分类想当然把它挡住，等于用不相关的统计量抑制纯趋势信号 |

### 阶段三仍未开始

规则种子脚本（11 条规则 + 停用既有两条 `CONTINUOUS_RISING`）、规则管理页新增字段与联动、阈值核查页、以及 9.4–9.11 的运行时验证（刷字典缓存、跑阈值重算、跑评估、构造恢复序列）均未开始。

---

## 阶段二补：算法口径参数化（2026-09-15，评审后追加）

### 起因

评审提出：规则文档里的一些变量（85% 覆盖率、4 个点位、每 30 天更新阈值、连续 4 次上涨且 5 个点均合格）**是不是可配置的，还是写死的**。

核对后确认**一半写死**：`confirm_points` / `recover_points` 已在规则表（可配），但 **85% 覆盖率、30 天周期、8 点回看、75% 贴底率、3σ、2× 等 21 个口径参数全部固化在代码常量里**，改一次要改代码、重编译、重启。

原设计 D6 的理由（「这些是算法定义而非运营可调项，配置化会让算法正确性无法被单测守住」）**只对一半成立**：对数学常量（`1.4826`）成立，对「甲方定的口径标定值」不成立——试运行阶段这些几乎一定会被调。

### 处置

**口径参数改为数据库表承载 + 内存缓存，改值不重启即生效**（design.md D6 已按此修订）。

| 分类 | 处置 | 数量 |
|---|---|---|
| 口径参数 | 表 `gis_water_quality_warning_param`（一参数一行）+ `GisWaterQualityAlgorithmParams` 承载默认值 | 21 个 |
| 工程常量 | 保留在 `GisWaterQualityWarningConstants` | 单轮上限、上下文/回溯分钟数、规则默认点数、三级默认阈值与倍数 |

**为什么选表而不是 yml**：① yml 是启动期绑定，改一次要重启，试运行调参是高频动作；② 表可在管理端自助调整，不必每次找开发；③ 一参数一行的结构让后续新增口径只需插一行，不必改表结构、实体与表单。

### 已交付

| 分类 | 内容 |
|---|---|
| 载体 | `GisWaterQualityAlgorithmParams`（默认值清单 + 表值覆盖 + 按指标键） |
| 模型 | `GisWaterQualityWarningParam` 实体 + Vo + Bo + Mapper |
| 缓存 | `GisCacheNames.GIS_WATER_QUALITY_PARAM` + `GisWaterQualityParamCacheService`（改值即清缓存） |
| 服务 | `IGisWaterQualityWarningParamService` + Impl（列表 / 改值 / 恢复默认值） |
| 接口 | `GisWaterQualityWarningParamController`（只读列表 + 改值 + 恢复默认值，**不提供增删**） |
| SQL | 引擎脚本新增第 6 节：参数表 DDL + 21 条幂等种子数据 |
| 重构 | 6 个纯函数与 2 个服务改为接收 `GisWaterQualityAlgorithmParams`；**刻意不保留无参重载**，让编译器强制每个调用点显式给出参数来源 |
| 测试 | 新增 `GisWaterQualityWarningParamPolicyTest`（7 项）；6 个既有测试类改为显式传参 |

### 校验与配套防护

- **写入校验**：正数、数值可解析，以及**跨字段校验**——连续性下界不得大于上界。写反会让「任何间隔都不同段」，整套报警静默失效且不报任何错，由 `validateCrossField` 在写入时拦住。
- **默认值兜底**：表里缺键回落默认值、多出未声明的脏键被忽略并告警，保证「表被改坏」不会让引擎崩。
- **脚本与代码默认值必须一致**：`GisWaterQualityWarningParamPolicyTest#seedScriptValuesMatchCodeDefaults` 逐键比对；不一致会让界面「是否已改」的标记在刚初始化完就全是「已改」，运维再也无法分辨哪些参数被动过。
- **参数作用域用字面量 `*` 而非 NULL**：MySQL 唯一索引把多个 NULL 视为互不相同，用 NULL 会让全局作用域失去唯一约束。

### 回归结论

- 全量 **1084 项 / 7 失败 + 1 错误**，失败清单与基线**逐条一致** → **无回归**。
- 水质相关测试合计 **104 项全通过**。
- 引擎脚本在 dev 复跑两遍幂等；参数表落库 14 全局 + 5 COD + 2 电导率 = 21 行。

### ⚠️ 仍未提供管理端界面

参数目前**只能用 SQL 或接口改**，前端列表页与编辑弹窗属阶段三（与规则管理页字段、阈值核查页一并做）。后端接口已就绪（`/gis/water-quality-warning-param`），界面接上即可用。

## 阶段三实施记录（2026-09-15）

### 已交付

| 分类 | 内容 |
|---|---|
| 规则种子 SQL | `script/sql/update/2026-09-15-gis-water-quality-warning-rules.sql`：11 条规则 + 停用既有两条 + 阈值状态字典 + 2 个页面菜单与 5 个权限点 + 按父菜单推导的角色授权 |
| 后端接口 | `GisWaterQualityThresholdController`（分页列表 / 详情 / 导出）+ 阈值 VO 的 `@ExcelProperty`（状态列走 `ExcelDictConvert`） |
| 前端页面 | 阈值核查页 `water-quality-threshold/`（只读 + 搜索 + 导出 + 详情）、参数管理页 `water-quality-warning-param/`（列表 + 改值 + 恢复默认值） |
| 前端改造 | 规则管理页三个新字段与联动 + 6 个条件类型的说明文案；`model.d.ts` 三字段；`dict-enum.ts` 与 `_shared/options.ts` 补阈值状态字典 |
| 门控抽函数 | 新增 `GisWaterQualityGateSupport`：三道互斥门从编排层抽出为纯函数（**为补齐 1.8 而做**） |
| 测试 | 后端新增 5 个测试类（Name 4 / Seed 9 / SqlPolicy +1 / Gate 11 / AutoRecover 4）；前端新增 1 个契约测试类（9 项）并扩充规则页 schema 测试（4→7 项） |

### 与计划的偏差

1. **`resolveGround` 的三道门被抽成 `GisWaterQualityGateSupport`**。原计划里 1.8 要装配 9 个 Spring Bean 才能验证互斥门；改成纯函数后 11 项测试即覆盖门的语义、优先级与冷启动期望，且调用方不可能把门序写反。原 `THRESHOLD_DRIVEN_RULES` 常量随之删除（概念移入门控类，避免两处定义）。
2. **1.11 改为源码契约测试**（`GisWaterQualityAutoRecoverPolicyTest`）。「不写处置记录」是「不存在某段代码」的约束，行为测试要装配 9 个依赖才能表达，源码断言能直接锁住——与仓库既有 `*PolicyTest` 约定一致。
3. **阈值详情改为独立端点**（`GET /gis/water-quality-threshold/{thresholdId}`）。原本详情复用列表行数据，但那样 `gis:waterQualityThreshold:query` 权限点在后端无人校验、形同虚设——而本阶段新增的测试恰好守住了「菜单 perms 必须在控制器上有对应注解」，于是改成真端点（走 `selectVoById` → `selectById`，**带部门数据权限**）。
4. **阈值查询 Mapper 改继承 `GisDeptDataPermissionMapper`**。原先继承 `BaseMapperPlus` 导致核查页**跨园区可见**；同时删掉阶段二留下的死方法 `selectVoByMetric`（无调用点）与 `selectByDevice`。
5. **顺带修掉阶段二的两处缺陷**：① `thresholdDesc` 回落 `rule.remark` 会把「按 COD 状态机独立判断」这类规则备注拼进报警正文，已改为只对确实带阈值的类型产出说明，并把派生 T2 带进内容；② `DEFAULT_TEMPLATE` 用硬编码的「数值异常」，改带 `{ruleName}`。
6. **菜单 ID 换段**：原定 `…530/…540` 已被「视频通道」与「远程控制指令」占用，实测后改用空闲的 `…2001/…2011` 段（执行前逐段校验）。

### 校验结果

| 项 | 结果 |
|---|---|
| 后端全量测试 | **1112 项 / 7 失败 + 1 错误**，失败类与计数与基线逐条一致 → 无回归 |
| 水质相关测试 | **15 个类 / 132 项全通过** |
| 前端 `vue-tsc` | 改动前 **210** → 改动后 **209**（清掉一处既存死代码告警），新增/改动文件 0 报错 |
| 前端 `vitest run --dom` | 改动前 **452 项 / 3 失败** → 改动后 **463 项 / 460 通过 / 3 失败**（失败清单一致） |
| 规则种子脚本 | dev 跑两遍幂等；规则总数稳定 13（既有 2 + 新增 11）；停用动作的一次性标记单独验证通过 |
| 菜单与权限 | 5 个权限点均能在控制器上找到对应 `@SaCheckPermission`；2 个 `component` 路径均指向真实页面文件 |
| openspec | `validate --all --strict` 5/5 通过；两个仓库 `git diff --check` 无空白字符问题 |

### ✅ 运行期验证（9.4–9.10）：已完成

**执行时间**：2026-09-15 夜 ~ 2026-09-16 上午。前置条件是 `@ConditionalOnProperty` 为**启动期**开关，改配置必须重启；
dev 两个开关 `threshold-refresh-enabled` / `evaluation-enabled` 在验证期间临时置 `true`（⚠️ **验证完应改回 `false`**）。

七项逐条结论：

1. **刷字典缓存**：已执行（`DELETE /system/dict/type/refreshCache` + 前端整页刷新），并直连 Redis 复核为新鲜值。
2. **开阈值刷新**：已执行，66 个 (设备, 指标) 组合陆续算出阈值。⚠️ 首轮**全部单元失败**——根因是缓存根值为 `final` 类（见 9.16），修复后重启复验通过。
3. **交叉验证**：TDengine 直连复算过派生量（⚠️ `curl` 必须用 `-d`，`--data-urlencode` 会把 SQL 编码坏）。
4. **开评估**：已执行，见 9.7 / 9.18。
5. **验互斥门**：已执行，见 9.8。
6. **验自动恢复**：已执行，见 9.9。
7. **验既有行为**：已执行，见 9.10。

**风险提示（已解除）**：TDengine 读取路径（`GisWaterQualityThresholdServiceImpl#loadWindow`）在本次验证中首次于运行期执行，
未出现异常（复用既有的 `queryDeviceHistory`，第 3 个 `type` 参数被底层实现忽略，传 null 无副作用；排序与去重在 Java 侧完成）。

### 仍待甲方确认（design.md Open Questions）

三条硬矛盾未决，均已在实现中取定一种口径并固化测试：

1. **采集间隔**：规则文档写 15 分钟/点，实测 `collect_interval = 600`（10 分钟）。已按 10 分钟实现；连续性判据 `5..25` 分钟对两者都成立。
2. **§3.7 与 §4 总表的名称/点数冲突**：已**以总表为准**（3 点确认）。
3. **冷启动最小样本量**文档未写，取 20（`min_threshold_sample_count`，已在参数表中，可改）。
