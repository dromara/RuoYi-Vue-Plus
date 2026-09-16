# 任务：水质报警规则改名（级别前置）

> 变更：`rename-water-quality-warning-rules`
> 依据：规则名直接作为 `gis_warning_record.warning_title` 落入报警列表——
> 列表里既不展示规则编码也不展示条件类型，标题是运维区分触发源的唯一信息。

## 1. 命名方案

- [x] 1.1 确认 9 条生效规则的「原名 → 新名」映射
- [x] 1.2 与需求方确认 `电导率三级严重超标报警` 的新名是「【三级风险】电导率超标」
      （原始需求描述此处写作 `COD`，确认为笔误）
- [x] 1.3 确认 4 条停用规则（`wq_cod_direct_breach`、`wq_conductivity_direct_breach`、
      `cod_continuous_rising`、`conductivity_continuous_rising`）本次不改名

## 2. 脚本

- [x] 2.1 种子脚本 `2026-09-15-gis-water-quality-warning-rules.sql` 同步 9 处新名称
      （逐处 `assert count == 1` 后替换，避免同文件并发编辑互相覆盖）
- [x] 2.2 新增幂等改名脚本 `2026-09-16-rename-water-quality-warning-rules.sql`：
      `update ... join` 映射表 + `where r.rule_name <> m.rule_name`
- [x] 2.3 dev 库连跑两遍，第 2 遍无变更（幂等），9 条规则名与映射表一致

## 3. 测试

- [x] 3.1 `GisWaterQualityWarningNamePolicyTest` 命名规范重写：由「指标前缀 + 类型词」
      改为「前缀 = 告警级别」，用例由 **4 项增至 8 项**
- [x] 3.2 新增 `everyConditionTypeIsEitherPrefixedOrExplicitlyExempt`：
     新条件类型若既无前缀也不在豁免清单则直接失败，防止命名规范被绕过
- [x] 3.3 新增 `renameScriptAgreesWithSeedScript`：改名脚本与种子脚本对同一条规则给出的名称逐条一致
- [x] 3.4 新增 `legacyNamedRulesKeepOldForm`：停用规则仍为「指标 + 类型」且不含 `【`
- [x] 3.5 `GisWaterQualityWarningSeedSqlPolicyTest` 期望规则名同步 9 处
- [x] 3.6 红检查：把改名脚本里 `【三级风险】COD超标` 注入为 `【三级风险】COD超标杆` 后，
      用例失败并精确报出 `规则 wq_cod_severe_exceed 的名称在种子脚本与改名脚本之间不一致`；
      脚本已还原并 `diff` 校验内容一致

## 4. 测试数据重建

- [x] 4.1 清 Redis 规则缓存——引擎经 `GisWarningRuleCacheService.selectEnabledMetricRules` 读规则，
      缓存名 `gis:warning_rule_v2#10m#5m#1000`，而 `clearAll()` 只在 `GisWarningRuleServiceImpl`
      的增删改路径上触发；直接改 SQL 不会触发，实测删除 `*warning_rule_v2*` 共 6 个 key
- [x] 4.2 备份并清理模拟设备 `0032006999` 的 11 条预警记录与 12 行引擎状态
      （备份留存 `/tmp/nanda-rename/backup_record_before_rename.tsv`）
- [x] 4.3 清空 `last_eval_time` 使引擎按 `initial-lookback-minutes`(1440) 整条重跑
      （**只删记录不清游标不会重建**——增量评估不回看已过的点）
- [x] 4.4 调度轮次 `15:57:42` 以新名称重建 **11 条**记录，旧名残留 **0**
- [x] 4.5 对照结论：重建记录的触发规则、触发时间、`trigger_count` 与改名前**逐条一致**
      → 改名未触碰任何判定路径

## 5. 回归

- [x] 5.1 改动前基线（`git stash -u` 后跑）：**1138 项 / 7 失败 + 1 错误**
- [x] 5.2 改动后全量：**1142 项 / 7 失败 + 1 错误**（+4 即 3.1 中新增的 4 个用例）
- [x] 5.3 失败清单与基线逐类一致且无新增：`GisControlReplyRuleEvaluatorTest`、
      `GisDeptParkFieldPolicyTest`、`GisMqttCommentPolicyTest`、`GisPhase3ControllerPolicyTest`、
      `GisPipelineExcelImportPolicyTest`、`GisRelationObjectVoPolicyTest`

## 6. 文档

- [x] 6.1 `openspec validate rename-water-quality-warning-rules --strict` 通过
- [x] 6.2 项目记忆：补规则名对照表、「改名脚本 ↔ 种子脚本一致性」纳入静态交叉校验清单

## 偏差记录

| # | 计划外 | 原因 | 处置 |
|---|---|---|---|
| 1 | 需求描述里 `电导率三级严重超标报警` 的新名写作 `COD` | 与其余 8 条映射的对称性不符，判为笔误 | 与需求方确认后按「【三级风险】电导率超标」写入；若照字面写会导致 COD 与电导率两条三级规则重名 |
| 2 | 既有 `GisWaterQualityWarningNamePolicyTest` 的 4 项断言全部失效 | 该测试守的是旧规范「指标前缀 + 类型词」，与新命名「前缀 = 级别」直接冲突（如 `【三级风险】COD超标` 不以 `COD` 开头、不含「三级严重超标」） | 按新规范重写该测试，并把「前缀与 `warning_level` 一致」做成显式断言 |
| 3 | 需手工清 Redis 规则缓存 | 引擎经 `GisWarningRuleCacheService` 读规则且 TTL 10 分钟，`clearAll()` 只在服务层增删改时触发 | 用 RESP 直连删除 `*warning_rule_v2*` 的 6 个 key，再触发重建 |
| 4 | 发现改名脚本与种子脚本存在漂移风险 | 两者是同一命名规范的两个载体，任一侧漏改只在运行期看报警列表时暴露 | 新增 `renameScriptAgreesWithSeedScript` 静态对齐，并做红检查确认其有效 |
| 5 | 未回填历史预警记录 | `warning_title` 是写入时快照，改掉等于篡改历史证据 | 按需求方选择只重建模拟设备记录；全库 338 条历史记录保留原名 |
