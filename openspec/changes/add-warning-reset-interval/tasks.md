## 1. 测试约束（先行）

- [ ] 1.1 新增 `GisWarningResetPeriodSupportTest`（纯函数）：周期 24 / 12 / 48 / 5 / 1 的边界序列；同周期不跨越、跨一次、恰好落在边界（归属新周期）、跨多个周期；48 小时按固定基准日展开（实测边界为 `2026-09-22`、`2026-09-24`、`2026-09-26`）；`previous` 为空时不跨越；周期为 `24` 时等价自然日（对应 spec「重置边界的计算口径」「重置周期的跨越判定」「周期配置的边界与兼容」全部 Scenario）
- [ ] 1.2 扩充状态机测试：跨周期时「计数一律清零 + 阶段回 NORMAL + 断开连续段」；未跨周期时逐字段不变；跨周期后「截断语义使报警推迟」用例（对应 spec「跨重置边界时累计计数清零」）
- [ ] 1.3 新增 `GisWarningResetIntervalWiringPolicyTest`（源码契约）：评估链路确实调用了跨界判定、确实在推进状态机之前执行、确实调用了全局清扫；⚠️ 断言前必须剥注释（把调用语句注释掉正是要拦的场景）
- [ ] 1.4 扩充 `GisWarningRecordMapper` 的关闭方法契约测试：条件仅含 `WATER_QUALITY` + 未闭环三条 + `trigger_time <` 截止边界；写入 `EXPIRED` + `close_time` 取边界时刻；不写处置轨迹；不覆盖既有终态（对应 spec「跨重置边界时关闭未闭环报警」）
- [ ] 1.5 新增 `GisWarningExpiredStatusPolicyTest`：`GisWarningStatusEnum` 含 `EXPIRED`；未闭环白名单未被改动、`EXPIRED` 天然落在集合外；字典脚本含该取值且带判重；**且 `closeWarning` 与 `refreshOpenWarning` 均存在「记录已终态则跳过写入」的校验分支**（对应 spec「新增「已过期」终态」全部 Scenario + design D7）
- [ ] 1.6 扩充参数服务测试：`reset_interval_hours` 接受 `1`/`24`/`48`；拒绝 `0`/`-6`/`1.5`；`INT` 与 `DOUBLE` 的既有校验与格式化逐条不变（对应 spec「重置周期的参数化」）
- [ ] 1.7 扩充 `GisCachePolicyTest`：算法参数缓存版本号为 `_v4`（新增参数键必须升版本号的既有惯例）
- [ ] 1.8 逐项做红检查：删掉跨界判定调用、把重置放在状态机推进之后、少清一个计数、清扫漏掉 `PROCESSING`/`PROCESSED`、清扫覆盖终态、`close_time` 用当前时刻、写处置轨迹、基准日改成「参数生效日」导致边界漂移、缓存版本号未升。把关闭状态写成 `CLOSED`（应为 `EXPIRED`）、去掉 `closeWarning` 的终态校验（应能把 `EXPIRED` 改回 `AUTO_RECOVERED`）、去掉 `refreshOpenWarning` 的终态校验（应能刷新已过期记录的计数）、漏插字典取值。共 14 处注入缺陷，全部应被对应断言拦下

## 2. 参数化（重置周期）

- [ ] 2.1 `GisWaterQualityAlgorithmParams` 新增键 `reset_interval_hours`、默认值 `24`、accessor `resetIntervalHours()`；**不**扩展 `value_type` 枚举、**不**新增读取路径（正整数天然走既有数值链路）
- [ ] 2.2 `GisCacheNames.GIS_WATER_QUALITY_PARAM` 由 `_v3` 升到 `_v4`
- [ ] 2.3 初始化脚本：两条 insert **追加到既有引擎脚本** `script/sql/update/2026-09-15-gis-water-quality-warning-engine.sql`（与 `device_abnormal_silence_minutes` 当时的落点一致）——①`gis_water_quality_warning_param` 追加 1 行（`metric_code = '*'`、`param_key = reset_interval_hours`、`param_name = '重置周期（小时）'`、`param_value = '24'`、`value_type = 'INT'`，**追加在全局组末尾**以免既有 `param_id` 重编号）；②`sys_dict_data` 追加 `gis_warning_status` 的 `EXPIRED`/「已过期」（`dict_sort = 7`）。两条均带 `where not exists` 判重；注释写明「单位小时」「锚定 00:00 的等间隔网格」「48 及以上按固定基准日 `2026-01-01` 展开」「非 24 的因数或倍数时重置时刻会逐周期轮转」「`EXPIRED` 是周期重置专用终态、不写处置轨迹」
- [ ] 2.4 同步 `GisWaterQualityWarningSqlPolicyTest`：脚本 insert 条数断言由 **29 → 31**（7 条字典 + 22 条参数 → 8 条字典 + 23 条参数）；并为 `EXPIRED` 补一条「终态必须有字典条目」的用例（照 `autoRecoveredStatusHasADictionaryEntry` 的写法）

## 3. 核心判定

- [ ] 3.1 新增 `service/support/GisWarningResetPeriodSupport`（纯函数）：`isResetCrossed(previousTime, currentTime, intervalHours)` 与 `cutoffBeforeReset(currentTime, intervalHours)`，用「周期序号比较」实现（基准日常量 `2026-01-01 00:00`），无 Spring 依赖、重复调用结果一致。**不得引入 cron 解析**——边界必须由采样点纯函数算出，才能保证重放可复现与停机不丢重置（见 design D1）
- [ ] 3.2 `GisWaterQualityWarningServiceImpl#advancePoint`：状态机推进之前判跨界，命中则清零该指标全部状态行计数、阶段回 `NORMAL`、清空 `open_warning_id`、并把本次视为断段（`sameSegment = false`）
- [ ] 3.3 `GisWaterQualityWarningServiceImpl#evaluateOnce`：每轮开始执行一次全局清扫（不按设备重复）
- [ ] 3.4 `GisWarningStatusEnum` 新增 `EXPIRED("EXPIRED", "已过期")` 终态枚举值（Javadoc 写明「周期重置专用终态、系统时间行为、不写处置轨迹」）
- [ ] 3.5 `GisWarningRecordMapper` 新增按时间关闭未闭环记录的默认方法：条件为 `warning_type = 'WATER_QUALITY'` + 未闭环三条 + `trigger_time <` 截止边界，写入 `EXPIRED` + `close_time = 边界时刻`；**不**写 `gis_warning_process_record`、**不**走 `transition`、**不**覆盖既有终态
- [ ] 3.6 终态防御：`closeWarning`（自动恢复）与 `refreshOpenWarning`（滚动刷新）在写库前校验记录当前状态是否仍属未闭环集合，记录已是 `EXPIRED` 或其他终态时跳过写入并清空状态行指针（见 design D7——终态不可变不能只依赖上游清空指针这一前提）

## 4. 验证

- [ ] 4.1 目标测试：`GisWarningResetPeriodSupportTest`、`GisWarningResetIntervalWiringPolicyTest`、`GisWarningExpiredStatusPolicyTest`、参数服务测试、状态机测试、Mapper 契约测试、`GisCachePolicyTest` 全部通过
- [ ] 4.2 `ruoyi-gis` 模块全量回归（`-Dmaven.test.skip=false`）：比对既有失败基线（当前为 1154 项 / 7 失败 + 1 错误），确认失败清单逐项一致、无新增
- [ ] 4.3 dev 库执行初始化脚本：确认新增 1 行、取值 `24`；**连续执行两遍，总数不变**（幂等确认）
- [ ] 4.4 运行期验证（模拟设备回放跨边界的数据）：①跨周期处计数清零、②上一周期未闭环记录被置为 `EXPIRED` 且 `close_time` 为边界时刻、③`gis_warning_process_record` 无新增、④同周期内重跑不再关闭任何记录、⑤列表与搜索下拉能正确显示「已过期」、⑥已过期记录不再被后续评估改动
- [ ] 4.5 逆向验证：把 `reset_interval_hours` 改成 `12`，确认一天两次重置且中午那次同样关单；再改成 `48`，确认边界落在实测的隔日 `00:00`，验证参数即时生效与跨天周期的边界正确性
- [ ] 4.6 `openspec validate add-warning-reset-interval --strict` 与 `openspec validate --all --strict` 通过；`git diff --check` 无空白问题

## 5. 文档与收尾

- [ ] 5.1 回填本文件勾选状态，并如实记录与计划的偏差
- [ ] 5.2 按规范登记 `docs/superpowers/GIS-DESIGN-CHANGES.md`（新增 GIS-CHANGE 编号）
- [ ] 5.3 更新 `docs/superpowers/gis-phase3/README.md` 台账（任务状态与验证记录）
- [ ] 5.4 若运行期发现新的集成陷阱，追加到 `docs/superpowers/GIS-INTEGRATION-PITFALLS.md`（四段式：现象/根因/解决方案/相关文件）
- [ ] 5.5 交代运维口径：默认 `24`（每日 `00:00`）；`12` 为一天两次；`48` 为隔日（按固定基准日）；周期越小未闭环报警被关闭越频繁；参数改动即时生效；跨周期关闭产生「已过期」状态（区别于人工关闭「已关闭」与引擎「自动恢复」），不写人工处置轨迹
