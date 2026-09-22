## 1. 测试约束（先行）

- [ ] 1.1 新增 `GisWaterQualityDailyResetSupportTest`（纯函数）：同周期不跨越、跨一次、恰好落在重置时刻（归属新周期）、跨多个周期、自定义重置时刻（`08:00`）、`00:00` 等价自然日、`previous` 为空时不跨、非法值回落 `00:00`（对应 spec「重置周期的跨越判定」「重置时刻的边界与兼容」全部 Scenario）
- [ ] 1.2 扩充状态机测试：跨周期时「计数一律清零 + 阶段回 NORMAL + 断开连续段」；未跨周期时逐字段不变；跨周期后「截断语义使报警推迟」用例（对应 spec「跨重置时刻时累计计数清零」）
- [ ] 1.3 新增 `GisWaterQualityDailyResetWiringPolicyTest`（源码契约）：评估链路确实调用了跨界判定、确实在推进状态机之前执行、确实调用了全局清扫；⚠️ 断言前必须剥注释（把调用语句注释掉正是要拦的场景）
- [ ] 1.4 扩充 `GisWarningRecordMapper` 的关闭方法契约测试：条件仅含 `WATER_QUALITY` + 未闭环三条 + `trigger_time <` 截止点；不写处置轨迹；`close_time` 取重置时刻（对应 spec「跨重置时刻关闭未闭环报警」）
- [ ] 1.5 扩充参数服务测试：`TIME` 类型接受 `00:00`、拒绝 `24:00`/`8:0`/全角冒号/非时间文本；`INT` 与 `DOUBLE` 的既有校验与格式化逐条不变（对应 spec「每日重置时刻的参数化」）
- [ ] 1.6 扩充 `GisCachePolicyTest`：算法参数缓存版本号为 `_v4`（新增参数键必须升版本号的既有惯例）
- [ ] 1.7 逐项做红检查：删掉跨界判定调用、把重置放在状态机推进之后、少清一个计数、清扫漏掉 `PROCESSING`/`PROCESSED`、清扫覆盖终态、`close_time` 用当前时刻、写处置轨迹、`TIME` 校验收宽、缓存版本号未升。共 9 处注入缺陷，全部应被对应断言拦下

## 2. 参数化（重置时刻）

- [ ] 2.1 `GisWaterQualityParamCacheService` 新增 `selectDailyResetTime()`（`LocalTime` 口径，同样 `@Cacheable`、同样在 `clearAll()` 时失效），按 `value_type = 'TIME'` 过滤解析，失败回落 `00:00` 并留 `warn` 日志；**不**接入 `GisWaterQualityAlgorithmParams` 的 `Map<String, Double>`（`00:00` 进入会因解析失败静默回落）
- [ ] 2.2 参数服务 `GisWaterQualityWarningParamServiceImpl`：`validate` 与 `formatDefault` 按 `value_type` 分派，新增 `TIME` 分支（`HH:mm` 格式 + `00:00`–`23:59` 范围，不套用「必须大于 0」）
- [ ] 2.3 `GisCacheNames.GIS_WATER_QUALITY_PARAM` 由 `_v3` 升到 `_v4`
- [ ] 2.4 初始化脚本：`gis_water_quality_warning_param` 追加 1 行（`metric_code = '*'`、`param_key = daily_reset_time`、`param_name = '每日重置时刻'`、`param_value = '00:00'`、`value_type = 'TIME'`），带 `where not exists` 判重；脚本内注释写明「文本 `HH:mm`」「非法值回落 `00:00`」「默认即按自然日重置」
- [ ] 2.5 同步 `GisWaterQualityWarningSqlPolicyTest` 的脚本 insert 条数断言（当前 29 → 30）

## 3. 核心判定

- [ ] 3.1 新增 `service/support/GisWaterQualityDailyResetSupport`（纯函数）：`isResetCrossed(previousTime, currentTime, resetTime)` 与 `cutoffBeforeReset(currentTime, resetTime)`，用「重置周期归属比较」实现，无 Spring 依赖、重复调用结果一致
- [ ] 3.2 `GisWaterQualityWarningServiceImpl#advancePoint`：状态机推进之前判跨界，命中则清零该指标全部状态行计数、阶段回 `NORMAL`、清空 `open_warning_id`、并把本次视为断段（`sameSegment = false`）
- [ ] 3.3 `GisWaterQualityWarningServiceImpl#evaluateOnce`：每轮开始执行一次全局清扫（不按设备重复）
- [ ] 3.4 `GisWarningRecordMapper` 新增按时间关闭未闭环记录的默认方法：条件为 `warning_type = 'WATER_QUALITY'` + 未闭环三条 + `trigger_time <` 截止点，写入 `CLOSED` + `close_time = 重置时刻`；**不**写 `gis_warning_process_record`、**不**走 `transition`

## 4. 前端

- [ ] 4.1 算法参数页 `paramValue` 按 `valueType` 分支渲染：`TIME` 用时间选择器（`TimePicker`，格式 `HH:mm`），其余沿用文本输入
- [ ] 4.2 前端 schema 测试补 `TIME` → 时间选择器的契约断言，并做红绿校验
- [ ] 4.3 `vue-tsc --noEmit --skipLibCheck` 与 `vitest run --dom`：比对既有报错/失败基线，新增文件 0 报错、无新增失败

## 5. 验证

- [ ] 5.1 目标测试：`GisWaterQualityDailyResetSupportTest`、`GisWaterQualityDailyResetWiringPolicyTest`、参数服务测试、状态机测试、Mapper 契约测试、`GisCachePolicyTest` 全部通过
- [ ] 5.2 `ruoyi-gis` 模块全量回归（`-Dmaven.test.skip=false`）：比对既有失败基线（当前为 1154 项 / 7 失败 + 1 错误），确认失败清单逐项一致、无新增
- [ ] 5.3 dev 库执行初始化脚本：确认新增 1 行、取值 `00:00`；**连续执行两遍，总数不变**（幂等确认）
- [ ] 5.4 运行期验证（模拟设备回放跨重置时刻的数据）：①跨周期处计数清零、②上一周期未闭环记录被关闭且 `close_time` 为重置时刻、③`gis_warning_process_record` 无新增、④同周期内重跑不再关闭任何记录
- [ ] 5.5 逆向验证：把 `daily_reset_time` 改成业务上不敏感的时刻（如 `08:00`），确认重置随之位移，验证参数即时生效
- [ ] 5.6 `openspec validate add-daily-warning-reset --strict` 与 `openspec validate --all --strict` 通过；双仓库 `git diff --check` 无空白问题

## 6. 文档与收尾

- [ ] 6.1 回填本文件勾选状态，并如实记录与计划的偏差
- [ ] 6.2 按规范登记 `docs/superpowers/GIS-DESIGN-CHANGES.md`（新增 GIS-CHANGE 编号）
- [ ] 6.3 更新 `docs/superpowers/gis-phase3/README.md` 台账（任务状态与验证记录）
- [ ] 6.4 若运行期发现新的集成陷阱，追加到 `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`（四段式：现象/根因/解决方案/相关文件）
- [ ] 6.5 交代运维口径：默认 `00:00` 即按自然日重置；参数改动即时生效；跨天关闭不写人工处置轨迹；`close_time` 落在重置时刻可辨识
