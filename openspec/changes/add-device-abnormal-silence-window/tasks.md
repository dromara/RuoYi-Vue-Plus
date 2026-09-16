> 勾选状态：本变更**已实施完成**（2026-09-16），逐条回填如下；偏差见文末「实施偏差记录」。

## 1. 测试约束（先行）

- [x] 1.1 新增 `GisWaterQualityDeviceSilenceSupportTest`：窗口含触发点、右端点起不再静默、
  窗口内再次设备异常不延长锚点、到期仍异常开新窗口、到期不再异常则不再静默（对应「设备异常静默窗口的建立」全部 Scenario）
- [x] 1.2 同上的「提前解除」用例：数据回到日常上界即解除（解除点自身不被静默）、贴底值不构成证据、
  无效值与超量程值不构成证据、同值型设备异常不构成证据、无 `U_normal` 时不提前解除
- [x] 1.3 同上的「范围与豁免」用例：仅在纯函数层面覆盖「只挡同指标」；窗口内持续上涨被挡住与
  「点位级门仍放过」两侧同时断言
- [x] 1.4 扩充 `GisWaterQualityGateSupportTest`：第四道门挡住同指标其余四类、放过设备异常自身与水位异常、
  窗口外不生效、`blocked(...)` 组合入口的语义变化
- [x] 1.5 新增 `GisWaterQualityDeviceSilenceWiringPolicyTest`（源码契约）：编排层确实推导静默集合、
  透传到门控、豁免清单只含水位异常与设备异常自身、写入校验拦超限取值。
  ⚠️ 断言前必须剥注释——把调用语句注释掉正是要拦的场景，朴素 `contains` 会假绿
- [x] 1.6 扩充 `GisWaterQualityWarningParamPolicyTest`：条数断言 21 → 22、
  静默窗口默认值 30 且小于评估上下文窗口
- [x] 1.7 同步 `GisWaterQualityWarningSqlPolicyTest` 的脚本 insert 条数断言 28 → 29
- [x] 1.8 逐项做红检查：无提前解除、到期边界写错（右开变右闭）、第四道门未接入 `blocked`、
  参数默认值漂移、脚本缺参数行、贴底守卫被删、豁免清单写错、编排层去掉推导调用。
  共 8 处注入缺陷，全部被对应断言拦下

## 2. 判定逻辑

- [x] 2.1 新增 `GisWaterQualityDeviceSilenceSupport`：一次性扫过全部已加载点推导静默时刻集合，
  纯函数、无 Spring 依赖、重复调用结果一致
- [x] 2.2 `GisWaterQualityGateSupport` 新增 `blockedByDeviceSilence`，豁免清单写「不挡谁」；
  `blocked(...)` 签名加 `silenced` 参数并**删除旧重载**（保留会让调用点静默绕过）
- [x] 2.3 `GisWaterQualityWarningServiceImpl#evaluateMetric` 推导静默集合，
  `advancePoint` 求值 `silenced`、`resolveGround` 透传进门控
- [x] 2.4 被挡规则统一返回 `RuleGround.NEITHER`（计数清零、不自动闭环），与既有点位级门语义一致

## 3. 参数化

- [x] 3.1 `GisWaterQualityAlgorithmParams` 新增键 `device_abnormal_silence_minutes`、
  默认值 30、accessor（置 0 表示关闭窗口）
- [x] 3.2 初始化脚本追加参数行（`param_id = 2089535733654783022`，全局作用域，`INT`，`'30'`，
  带 `where not exists` 判重），追加在全局组末尾以避免重编号
- [x] 3.3 `GisWaterQualityWarningParamServiceImpl#validateCrossField` 新增校验：
  静默窗口不得超过 `EVALUATION_CONTEXT_MINUTES`
- [x] 3.4 `GisCacheNames.GIS_WATER_QUALITY_PARAM` 由 `_v2` 升到 `_v3`
  （旧缓存对象不含新键，读出来会被当成 0 = 窗口关闭），同步 `GisCachePolicyTest`

## 4. 验证

- [x] 4.1 目标测试：`GisWaterQualityDeviceSilenceSupportTest` 10 项、
  `GisWaterQualityGateSupportTest` 15 项、`GisWaterQualityParamPolicyTest` 8 项、
  `GisWaterQualityDeviceSilenceWiringPolicyTest` 5 项、`GisWaterQualityWarningSqlPolicyTest` 10 项、
  `GisCachePolicyTest` 6 项 —— 全部通过
- [x] 4.2 `ruoyi-gis` 模块全量回归（`-Dmaven.test.skip=false`）：**1147 项 / 7 失败 + 1 错误**，
  失败类为 `GisControlReplyRuleEvaluatorTest`、`GisDeptParkFieldPolicyTest`、
  `GisMqttCommentPolicyTest`、`GisPhase3ControllerPolicyTest`、`GisPipelineExcelImportPolicyTest`、
  `GisRelationObjectVoPolicyTest` —— **与既有失败基线逐类逐项一致，无新增**
- [x] 4.3 dev 库执行初始化脚本：参数总数 21 → 22，新行取值 `30`；**连续执行两遍，总数仍为 22**（幂等确认）
- [x] 4.4 `openspec validate add-device-abnormal-silence-window --strict` 与
  `openspec validate --all --strict` 通过；`git add -N` 后 `git diff --check` 无空白问题
- [ ] 4.5 运行期验证（需重启后端）：用模拟设备复演设备异常场景，确认窗口内的三级报警被压掉、
  窗口外的报警不受影响、数据回到日常上界后立刻恢复判定。⏸ 待运行方重启后端后执行

## 5. 运维交接

- [x] 5.1 参数备注里写明「不得超过评估上下文窗口」，参数页即改即生效、置 0 关闭窗口
- [x] 5.2 上线顺序：代码与默认值 → 初始化脚本（幂等，跑两遍）→ 重启后端。
  回滚只需把参数改成 0，无需回滚代码
- [ ] 5.3 前端无需改动，无需刷新字典缓存

## 实施偏差记录

| 项 | 计划 | 实际 | 原因 |
|---|---|---|---|
| 1.4 | 门控测试只补窗口内挡住的范围 | 另加一项同时断言「点位级门仍放过持续上涨」与「窗口内挡住」 | 本变更对既有语义的唯一收窄就在这一条上，两侧一起钉住才能防住「顺手把点位级门改掉」 |
| 3.2 | 参数行插在设备异常两个参数之后 | 追加到全局组末尾（`param_id = …022`） | `param_id` 是主键，插在中间需要重编号，会与既有环境的行冲突；参数页按 `(metricCode, paramId)` 排序，位置不影响语义 |
| 3.4 | 计划外 | 缓存名 `_v2` → `_v3` | 缓存的是整个参数对象，旧对象不含新键 → 取值回落 0 → 窗口被当成关闭且不报错。与仓库既有 `_v1`→`_v2` 做法一致，并由此确立「新增参数键必须升缓存版本号」的规则 |
| 1.5 | 计划外 | 新增 `GisWaterQualityDeviceSilenceWiringPolicyTest` | 编排层没接上时全部单测仍全绿、功能空转，属「只在运行期暴露」的契约，按仓库惯例用源码契约测试守住 |
| 1.7 | 计划外 | 同步 `GisWaterQualityWarningSqlPolicyTest` 的 insert 条数断言 | 该断言把脚本 insert 总数写死为 28（7 字典 + 21 参数），追加参数行后为 29。**这是本次回归中唯一被新改动打红的既有测试**，首轮全量回归时发现并当场修正 |
