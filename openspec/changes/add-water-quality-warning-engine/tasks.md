> 勾选状态全部留空：本变更尚未开始实施。

## 1. 测试约束（先行）

- [ ] 1.1 新增 `GisWaterQualityStatSupportTest`：85% 众数区间的 `k = ceil(0.85n)` 向上取整、最小宽度窗口选择、**并列最小宽度取起始下标最小者**（重复调用结果一致）、中位数、`MAD`、`σ = 1.4826 × MAD`、`P95` 最近秩法（不插值）
- [ ] 1.2 新增 `GisWaterQualityThresholdCalculatorTest`：COD 的样本集为 `0.1 < x <= U_abnormal` 且 `T2 = median + 3σ`；电导率的样本集为 `L_mode <= x <= U_mode` 且 `T2 = min(P95, median + 3σ, U_normal)`；`ε = max(容差下限, 0.05W)` 中下限与比例两种分支各一例；`U_abnormal = 2 × U_normal`；COD 的 `T2` 落在 `0.1 < T2 < 499` 之外时不产出；样本不足时返回不足状态
- [ ] 1.3 新增 `GisWaterQualityPointDedupTest`：同 (设备, 指标, 采样时刻) 多条时保留最后写入的一条、不同时刻不被合并、序列顺序稳定
- [ ] 1.4 新增 `GisWaterQualityValiditySupportTest`：COD 的 `<0` / `>=499` / `<=0.1` / `0.1<x<499` 四种分支；电导率的 `<0` / `=0` / `>0` 三种分支
- [ ] 1.5 新增 `GisWaterQualityDeviceAbnormalTest`：4 条判据各一例（8 点贴底率 75% 的边界值、8 点完全相同且非贴底、超过异常上界、尖峰判据含邻点差异条件），并断言「只报对应指标」与「不进入水质报警」
- [ ] 1.6 新增 `GisWaterQualitySegmentSupportTest`：Δt 为 5 / 25 分钟（含端点）同段、为 4 / 26 分钟断段、断段后窗口不成立
- [ ] 1.7 新增 `GisWaterQualityStateMachineTest`：持续上涨累计到 4 次触发、中途下降重置、跨断段不成立、恢复需连续 2 次不再上涨；二级破阈需前置上涨风险且 4 点达标、未形成上涨风险时不报二级、恢复需连续 4 点低于 `T2`；超阈值 3 点触发、已被其他报警覆盖时不重复报、恢复需连续 4 点低于 `T2`；三级立即触发且不累计
- [ ] 1.8 新增 `GisWaterQualityWarningEvaluatorTest`：判定流水线的**互斥门**语义——同时满足水位异常与设备异常时只出一条水位异常；设备异常命中后不进入水质报警；冷启动无阈值时不产生依赖阈值的报警但水位异常/设备异常/COD 三级照常；重复评估同一批采样点不产生重复报警；序列末尾缺后继点时跳过该点且下一轮补判
- [ ] 1.9 新增 `GisWaterQualityWarningNamePolicyTest`：11 条种子规则的名称符合「指标 + 级别 + 报警类型」口径，且同一指标不同级别的名称互不相同
- [ ] 1.10 新增 `GisWaterQualityWarningSeedSqlPolicyTest`：守住五点——凭据/密钥不出现、全部判重新增且不 delete 业务表、规则条数为 11 条且 `confirm_points`/`recover_points` 与 §4 总表一致、新增条件类型取值都有字典条目、既有两条 `CONTINUOUS_RISING` 规则被置为停用
- [ ] 1.11 新增 `GisWaterQualityAutoRecoverTest`：恢复时只更新状态/关闭时间/备注、**不写** `gis_warning_process_record`、自动恢复后的记录不计入未闭环统计、恢复后再次达标可重新开单
- [ ] 1.12 扩展 `GisWarningRuleVoPolicyTest`（或等价契约测试）：`confirm_points` / `recover_points` / `threshold_multiplier` 为 `NULL` 时引擎取规则文档默认值而非抛异常
- [ ] 1.13 确认新增测试类均打 `@Tag("local")` + `@Tag("dev")`，并放在 `src/test/java/org/dromara/gis/` 下与既有 `*PolicyTest` / Service 单测的目录约定一致

## 2. 数据模型与种子数据

- [ ] 2.1 新增 `gis_water_quality_threshold`：唯一键 `(device_id, metric_code)`；字段含 `window_start` / `window_end` / `sample_count` / `calc_time` / `next_calc_time` / `calc_status` / `lower_mode` / `upper_mode` / `epsilon` / `upper_normal` / `upper_abnormal` / `median_value` / `mad_value` / `sigma_value` / `p95_value` / `t2` / `remark`，统一带 `del_flag char(1) default '0'`
- [ ] 2.2 新增 `gis_water_quality_warning_state`：唯一键 `(device_id, metric_code, state_key)`；字段含 `state` / `rise_count` / `confirm_count` / `recover_count` / `flat_count` / `last_point_time` / `segment_start_time` / `last_value` / `last_eval_time` / `open_warning_id` / `remark`，统一带 `del_flag`
- [ ] 2.3 扩展 `gis_warning_rule`：新增 `confirm_points int` / `recover_points int` / `threshold_multiplier double`，并对既有行置 `NULL`（引擎按默认值兜底）
- [ ] 2.4 新增幂等增量脚本 `script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql`：全部判重走 `information_schema` + `prepare/execute`，张建表段自带兜底（⚠️ `gis_warning_rule` / `gis_warning_record` 的建表**不在** `script/sql/` 中，不能假设基础脚本可重放）
- [ ] 2.5 脚本内新增字典取值：`gis_warning_condition_type` 补 6 条（`WATER_LEVEL_ABNORMAL` / `DEVICE_VALUE_ABNORMAL` / `SEVERE_EXCEED` / `LEVEL2_BREACH` / `RISING_RISK` / `DIRECT_BREACH`）、`gis_warning_status` 补 1 条自动恢复终态；字典重插前清同名取值（既有脚本惯例），`sys_dict_data` **无 `del_flag`**，不要照搬业务表过滤条件
- [ ] 2.6 脚本内把既有 `cod_continuous_rising` / `conductivity_continuous_rising` 置为停用（`enabled='1'`，该表语义**反向**：`0`=启用），并在注释中写明原因与「新引擎接管」的关系；**不删除**这两条规则
- [ ] 2.7 种子 11 条水质报警规则，按规则文档 §4 总表逐行落库：水位异常、COD/电导率设备异常、COD/电导率三级严重超标、COD/电导率二级破阈、COD/电导率持续上涨风险、COD/电导率超阈值报警；`rule_scope=METRIC_DATA`、`metric_code` 为 `COD`/`CONDUCTIVITY`、`warning_type=WATER_QUALITY`、等级按总表（`LEVEL_1`/`LEVEL_2`/`LEVEL_3`）
- [ ] 2.8 `confirm_points` / `recover_points` 按总表填：水位异常/设备异常/三级=1；超阈值=3 确认、4 恢复；二级破阈=4 确认、4 恢复；持续上涨=5 确认、2 恢复
- [ ] 2.9 `threshold_value` 仅 COD 三级填 `40`；`threshold_multiplier` 仅电导率三级填 `1.3`；其余规则两列留空（阈值由派生表提供）
- [ ] 2.10 规则名按「指标 + 级别 + 报警类型」口径命名（如 `COD三级严重超标报警`、`电导率二级破阈报警`），`rule_code` 用稳定 slug
- [ ] 2.11 确认 11 条规则中 `metric_code` 只使用 `COD` 与 `CONDUCTIVITY`，且这两个编码在 `gis_device_metric_config` 中真实存在（COD 覆盖 55 台、CONDUCTIVITY 覆盖 11 台）
- [ ] 2.12 脚本执行两遍验证幂等（第二遍无新增、无报错），并确认重跑不覆盖运维后续手工调整的规则启停

## 3. 统计工具与阈值派生

- [ ] 3.1 新增纯函数统计工具（中位数、MAD、σ、最近秩法分位数、最小宽度众数区间），不引入新依赖，全部用 JDK 集合实现；每个函数独立可测
- [ ] 3.2 新增 `GisWaterQualityThresholdCalculator`：按指标选择样本集与公式，产出 `L_mode` / `U_mode` / `ε` / `U_normal` / `U_abnormal` / `T2` 及全部中间量
- [ ] 3.3 算法常数固化为具名 `static final`（`0.85` / `1.4826` / `3` / `0.05` / `2` / `8` / `0.75` / `0.3` / `3` / `5` / `25` / `0.1` / `499` / `1.0` / `MIN_THRESHOLD_SAMPLE_COUNT=20`），**不进配置、不进数据库**
- [ ] 3.4 新增阈值读取服务：按设备 + 指标取当前有效阈值；无记录或 `calc_status != OK` 时返回「无可用阈值」，供判定链在阈值步骤终止
- [ ] 3.5 新增阈值重算服务：扫描「无记录」或 `next_calc_time <= now()` 的 (设备, 指标) → 从 TDengine 读前 30 天窗口 → 计算 → 落库（`calc_time` = 本次、`next_calc_time` = 本次 + 30 天）
- [ ] 3.6 阈值重算的 TDengine 读取**必须经 `GisTdengineMonitorDataHistoryStore`**（`@DS("tdengine")` + `@Transactional(NOT_SUPPORTED)` 已在 store 上声明），**不得**注入 `GisMonitorDataHistoryTaosMapper`，否则 `GisTdengineMapperAccessPolicyTest` 失败且在事务内会静默把 SQL 发给 MySQL
- [ ] 3.7 若既有 store 方法不足以支撑 30 天窗口全量读取，优先**扩展 store 的既有方法签名**；如确需新增查询方法或调整 `GisMonitorDataHistoryTaosMapper.xml` 的 where / order 片段，**必须同步更新 `GisTdengineSqlPolicyTest`**，且排序片段不得追加次级键
- [ ] 3.8 阈值派生时先做去重与有效值过滤，再统计；无效值与超量程值不进入样本（COD 的样本集已用 `0.1 < x <= U_abnormal` 表达，电导率的样本集用 `L_mode <= x <= U_mode` 表达）
- [ ] 3.9 样本不足时不产出阈值，落 `calc_status=INSUFFICIENT` 与 `sample_count`，并保证判定链在该设备该指标上跳过所有依赖阈值的报警

## 4. 数据质量前置与状态机

- [ ] 4.1 新增采样点去重（按设备 + 指标 + 采样时刻保留 `history_id` 最大者），实现为独立纯函数而非藏在 SQL 里
- [ ] 4.2 新增时间连续性判定：`5 <= Δt <= 25` 分钟为同段，否则断段并记空窗；断段边界由 `last_point_time` 与 `segment_start_time` 维护
- [ ] 4.3 新增有效值判定（COD 与电导率各自分支），区分无效 / 超量程 / 贴底 / 可参与，并让「无效」与「超量程」直接导向设备异常
- [ ] 4.4 新增设备异常判定：4 条判据全部实现，其中尖峰判据需 `x_{t-1}` 与 `x_{t+1}`（由已加载的有序序列提供）；命中后**终止**该指标本点后续水质报警判定
- [ ] 4.5 新增状态表读写服务：按 `(device_id, metric_code, state_key)` upsert，`state_key` 取条件类型取值；「水位异常」的 `state_key=WATER_LEVEL_ABNORMAL` 且 `metric_code` 固定为 `COD`
- [ ] 4.6 `open_warning_id` 在开单时写入、自动恢复时清空；恢复时**按 ID 精确定位**要闭环的记录，不靠「设备 + 指标 + 规则」模糊查询
- [ ] 4.7 状态读取与写入使用唯一键做并发保护：先 upsert 状态再据状态产出报警，且 `open_warning_id` 非空时不重复开单

## 5. 判定引擎

- [ ] 5.1 新增 `GisWaterQualityWarningEvaluator`，实现规则文档 §1 的顺序：去重 → 时间连续性 → 有效值 → **水位异常** → **设备异常** → 阈值取值 → 三级 → 连续 4 次上涨 → 二级破阈 → 超阈值
- [ ] 5.2 严格实现「互斥门」语义：水位异常命中即终止本轮（覆盖设备异常与其他水质报警）；设备异常命中即只报对应指标的设备异常并终止该指标的水质报警判定；无可用阈值时在阈值步骤终止
- [ ] 5.3 实现水位异常：同一轮内把 COD 与电导率的点按 `collectTime` 建索引后逐点对齐判定，默认精确相等；容忍窗口读配置 `gis.water-quality-warning.water-level-align-tolerance-seconds`（默认 0）
- [ ] 5.4 实现三级报警：COD 用绝对阈值 40（读 `threshold_value`）、电导率用 `1.3 × T2`（读 `threshold_multiplier` 与派生 `T2`），当前点立即触发、不累计；两指标分别判断
- [ ] 5.5 实现持续上涨风险：连续 4 次上涨（共 5 点合格且同段、不设最小涨幅），确认点数与恢复点数从规则表读（`NULL` 时取默认 5 / 2）
- [ ] 5.6 实现二级破阈：需先处于上涨风险阶段且 4 个连续点满足阈值窗口；未形成上涨风险时不报二级
- [ ] 5.7 实现超阈值报警：未形成上涨风险但直接连续 3 点满足阈值窗口；已被该指标其他报警覆盖时不重复报
- [ ] 5.8 实现阈值窗口成立条件：窗口内全部点合格、非设备异常、同一连续段，且均不小于 `T2`
- [ ] 5.9 报警产出复用 `gis_warning_record` 与 `GisNotificationLog`，字段填充对齐既有 `createWarning` 的口径（含 `rule_id` / `device_id` / `metric_code` / `metric_value` / `trigger_time` / `warning_level` / `warning_type`）
- [ ] 5.10 报警标题取规则表的 `rule_name`，按「指标 + 级别 + 报警类型」呈现，不新增命名逻辑
- [ ] 5.11 阈值描述（`threshold_desc`）与内容模板（`content_template`）渲染复用 `GisWarningContentTemplateRenderer`，并补充派生阈值相关变量

## 6. 自动恢复

- [ ] 6.1 `GisWarningStatusEnum` 新增自动恢复终态取值，同步 `gis_warning_status` 字典
- [ ] 6.2 实现自动恢复：恢复条件满足时把预警记录流转到该终态并写 `close_time`，**只更新** `warning_status` / `close_time` / `remark`
- [ ] 6.3 自动恢复**不写** `gis_warning_process_record`（`CLOSED` 是人工处置动作的结果，混用会让处置轨迹失真）
- [ ] 6.4 确认新终态天然排除在既有「未闭环」判定之外：`GisWarningRecordMapper` 的未闭环集合是硬编码的 `('PENDING','PROCESSING','PROCESSED')`，新终态不在其中，**不需要修改任何既有查询**
- [ ] 6.5 确认 `countUnhandled`（`('PENDING','PROCESSING')`）不再计入自动恢复的记录，符合业务直觉
- [ ] 6.6 确认既有 `GisWarningRecordServiceImpl` 的 `CLOSED` 联动分支不会被自动流转意外触发（不修改该类）

## 7. 调度与配置

- [ ] 7.1 新增 `GisWaterQualityThresholdScheduler`：`@Scheduled(fixedDelayString="${gis.water-quality-warning.threshold-refresh-fixed-delay:86400000}")` + `@ConditionalOnProperty` 开关，范式对齐 `GisDeviceHealthStatusScheduler`
- [ ] 7.2 新增 `GisWaterQualityWarningScheduler`：`@Scheduled(fixedDelayString="${gis.water-quality-warning.scan-interval:300000}")` + `@ConditionalOnProperty` 开关
- [ ] 7.3 评估按**增量**执行：对每个 (设备, 指标) 只加载上次评估时间（含回看余量）之后的点，逐点推进状态机，提交后回写 `last_eval_time`；序列末尾缺少后继点的点本轮跳过，下一轮补判
- [ ] 7.4 候选设备集合先在 MySQL 解析 `device_code`，再到 TDengine 用 `in (...)` 走标签剪枝（TDengine 与 MySQL **不能关联**）
- [ ] 7.5 `application-dev.yml` / `application-prod.yml` 的 `gis.water-quality-warning` 下新增：`threshold-refresh-enabled`（默认 `false`）、`threshold-refresh-fixed-delay`（默认 `86400000`）、`evaluation-enabled`（默认 `false`）、`scan-interval`（默认 `300000`）、`water-level-align-tolerance-seconds`（默认 `0`）
- [ ] 7.6 确认两个开关默认关闭，便于按迁移顺序分段启用；⚠️ `@ConditionalOnProperty` 是**启动期**条件，改 yml 必须重启才生效
- [ ] 7.7 确认**不修改** `GisMonitorDataWriteServiceImpl` 与 `GisWarningEvaluateServiceImpl` 的既有逻辑（写时链路保持不变）

## 8. 前端

- [ ] 8.1 规则管理页 `views/gisControl/warning-rule/index.vue`：新增 `confirmPoints` / `recoverPoints` / `thresholdMultiplier` 三个表单字段，并按条件类型联动显隐（倍数型阈值只在电导率三级出现、点数只在窗口型规则出现）
- [ ] 8.2 `views/gisControl/_shared/options.ts` 补充新条件类型的选项来源说明；确认选项由字典驱动而非硬编码
- [ ] 8.3 规则管理页对新增条件类型加说明文案，写清 `RISING_RISK` 与既有 `CONTINUOUS_RISING` 的差异，以及新增取值仅供新引擎使用
- [ ] 8.4 预警记录页展示与筛选自动恢复终态（字典驱动，新增取值自动出现在下拉框）
- [ ] 8.5 新增阈值核查页（只读）：按设备 × 指标展示当前有效阈值、`L_mode` / `U_mode` / `U_normal` / `U_abnormal` / `T2`、样本数与计算窗口，并把 `INSUFFICIENT` 明显标记
- [ ] 8.6 阈值核查页按既有 `*-search.vue` + `defineExpose({ getValues, resetFields })` + `useTableQuery` 范式实现列表；导出走 `useBlobExport(api)` 且文件名前端拼
- [ ] 8.7 时间串一律用 `yyyy-MM-dd HH:mm:ss` 格式化，**禁止 `new Date(x).toISOString()`**（UTC 偏移 8 小时）
- [ ] 8.8 若涉及大屏面板，⛔ 不触碰 `largeScreen/content/main/tables/index.tsx` 的 `flyToPoint` 禁改区

## 9. 验证

- [ ] 9.1 跑 `ruoyi-gis` 测试：`mvn -o -pl ruoyi-modules/ruoyi-gis -am test -Dmaven.test.skip=false -Pdev`。**注意**：既有基线为约 969 项 / **7 失败 + 1 错误**（`GisDeptParkFieldPolicyTest`×2、`GisMqttCommentPolicyTest`、`GisPipelineExcelImportPolicyTest`×2、`GisRelationObjectVoPolicyTest`、`GisControlReplyRuleEvaluatorTest`、`GisPhase3ControllerPolicyTest`），判断回归应比对清单而非要求全绿
- [ ] 9.2 特别确认 `GisTdengineSqlPolicyTest` 与 `GisTdengineMapperAccessPolicyTest` 未因新增 TDengine 读取而失败（前者断言 SQL 渲染字面量，如 `device_code in ( ? , ? )` 带空格；后者守住 TDengine Mapper 只允许 store/service 两处引用）
- [ ] 9.3 dev 执行增量脚本两遍，确认幂等（第二遍无新增、无报错）
- [ ] 9.4 **刷新字典缓存**（`DELETE /system/dict/type/refreshCache`）并前端整页刷新，确认新增的 6 个条件类型与 1 个状态在界面可选（⚠️ Redis `sys_dict` 是永不过期的 hash，且前端另有 pinia `useDictStore`）
- [ ] 9.5 开启阈值刷新开关，在阈值核查页确认 66 个 (设备, 指标) 组合（COD 55 + 电导率 11）陆续算出阈值；对 `INSUFFICIENT` 的逐条确认样本量
- [ ] 9.6 用 TDengine 直连交叉验证 1–2 个设备的阈值：`curl -u 'root:muniu@2022' -d "select ..." http://192.168.1.171:6041/rest/sql`（⚠️ 必须用 `-d`，`--data-urlencode` 会编码坏 SQL），人工复算 `L_mode` / `U_mode` / `T2` 与库内一致
- [ ] 9.7 开启评估开关，观察至少 3 个扫描周期：`gis_water_quality_warning_state` 出现状态行、`gis_warning_record` 出现新规则产出的记录、同一批点重复评估不产生重复记录
- [ ] 9.8 验证互斥门：构造 COD 与电导率同时贴底的时刻，确认只报出一条水位异常（不并出设备异常或超阈值）
- [ ] 9.9 验证自动恢复：构造满足恢复条件的序列，确认记录被流转到新终态且 `gis_warning_process_record` 中**没有**对应记录
- [ ] 9.10 验证既有预警行为不受影响：现有 `GT` / `LT` / `OUT_OF_RANGE` 规则照常命中；确认两条 `CONTINUOUS_RISING` 规则已停用
- [ ] 9.11 前端 `npx vue-tsc --noEmit --skipLibCheck`（比对 **210** 项既有报错基线，新增文件 0 报错）与 `npx vitest run --dom`（比对 **469 通过 / 3 失败** 基线）
- [ ] 9.12 运行 `openspec validate add-water-quality-warning-engine --strict` 与两个仓库的 `git diff --check`
- [ ] 9.13 回填本文件勾选状态，并如实记录与计划的偏差（含 Open Questions 的最终结论）

## 10. 运维交接

- [ ] 10.1 记录算法常数清单与取值依据，说明其**不可配置**的理由（算法定义而非运营可调项）
- [ ] 10.2 交接阈值核查页的用法：如何看当前阈值、如何判断 `INSUFFICIENT`、样本不足时的预期行为（保守不报警）
- [ ] 10.3 交代待甲方确认的口径：采集间隔 10 分钟 vs 15 分钟、规则文档 §3.7 与 §4 总表的冲突（以总表为准）、冷启动最小样本量 20、`P95` 的最近秩法口径、阈值刷新周期的起算点
- [ ] 10.4 交代历史报警不回算的现状与后续补算的评估入口
- [ ] 10.5 多实例部署时的并发保护待办：当前依赖状态表唯一键（单实例安全），多实例需补分布式锁或把评估收敛到单节点
