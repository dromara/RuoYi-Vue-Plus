# 任务：报警提示窗（风险预警提示窗）

> 勾选沿用 `[x]` / `[ ]`。测试先行：先按 spec 的 Scenario 写断言，再改实现。
> 勾选状态：**后端已实施完成**（2026-10-10），偏差见文末「实施偏差记录」。

## 1. 测试约束（先行）

- [x] 1.1 新增 `GisWarningPopupStateMachineTest`：级别 + 条件类型入窗白名单（一/二/三级入，水位/设备健康不入）、
      开窗、同级刷新、升二级不推送、升三级补推一次、回落保留最高级、确认与确认幂等、确认后新轮重推、跨重置刷新（对应 spec 全部 Scenario）
- [x] 1.2 推送口径断言并入 1.1（开窗推送一次、升二级不追加推送、升三级补推一次且同轮至多一次、确认后新轮重新推送），未单独建文件
- [x] 1.3 新增 `GisWarningPopupSqlPolicyTest`：建表 `create table if not exists`、insert 全部判重、枚举取值字典齐全、
      实体字段与建表列对应、权限码与控制器一致、`gis.sql` 与增量脚本同步、电导率三级定值 1000
- [x] 1.4 新增 `GisWarningPopupWiringPolicyTest`：源码契约锁定「入窗报警驱动提示窗」与「跨重置边界刷新提示窗」两处接线，守住删掉调用后单测仍全绿的盲区

## 2. 数据模型与枚举

- [x] 2.1 新增枚举 `GisWarningPopupStatusEnum`（`ACTIVE` / `CONFIRMED` / `EXPIRED`，中文注释）
- [x] 2.2 新增枚举 `GisWarningPointStatusEnum`（`NONE` + 三级 × 未确认/已确认，中文注释）
- [x] 2.3 新增 `gis_warning_popup` 表 DDL 与增量脚本（表/字段中文注释；**不设 `del_flag` 列**，删除走物理 DELETE）
- [x] 2.4 新增领域模型 `GisWarningPopup`、`GisWarningPopupBo`、`GisWarningPopupVo`、`GisWarningPopupMapper`、`GisWarningPopupMetric`
- [ ] 2.5 `gis_warning_record` 增加可空 `popup_id` —— **本期不做**：提示窗自持聚合态，明细仍由预警记录承担，避免扩大改动面（见偏差记录）

## 3. 聚合状态机（纯函数）

- [x] 3.1 `GisWarningPopupStateMachine`：`onRiskAlarm`（OPEN/ESCALATE/REFRESH）、`onConfirm`、`onResetBoundary`
- [x] 3.2 入窗白名单为「级别 ∈ LEVEL_1/2/3 且 条件类型 ∈ {SEVERE_EXCEED, LEVEL2_BREACH, RISING_RISK}」；
      最高级别推进只依赖 `warning_level`

## 4. 服务与接口

- [x] 4.1 `IGisWarningPopupService` + `GisWarningPopupServiceImpl`：`onRiskAlarm` / `confirm` / `expireBefore` / `listActive` / `queryPageList` / `queryById`
- [x] 4.2 `GisWarningPopupController`：`GET /gis/warning-popup/active`、`/list`、`/{popupId}`、`POST /gis/warning-popup/confirm/{popupId}`，带权限码
- [x] 4.3 推送写入 `gis_notification_log`（`biz_type='WARNING_POPUP'`），开窗与升三级各一条

## 5. 引擎接入

- [x] 5.1 `GisWaterQualityWarningServiceImpl#createWarning` 产出记录后，入窗报警调用提示窗服务（且不再逐条写通知）
- [x] 5.2 `expireWarningsOfPreviousPeriod` 跨重置边界时调用 `warningPopupService.expireBefore(cutoff)`
- [x] 5.3 三级阈值 `severeThreshold` 改为「优先取 `threshold_value` 定值，否则 `threshold_multiplier × T2`」；电导率三级定值 1000

## 6. 种子与增量脚本

- [x] 6.1 新增 `script/sql/update/2026-10-10-gis-warning-popup-window.sql`：建表、2 组字典、3 条菜单权限、电导率三级定值 1000
- [x] 6.2 同步 `script/sql/gis.sql`（新增表 DDL、字典、菜单权限）；本变更全部为 GIS 专属，`system_ext.sql` 无需改动

## 7. 验证

- [x] 7.1 新增 3 个测试类（状态机 13 / SQL 契约 7 / 接线契约 3）全部通过（JDK 25）；`ruoyi-gis` 全量 1246 项，失败清单与改动前基线一致
- [x] 7.2 `openspec validate add-warning-popup-window --strict` 通过；主代码编译通过；`git diff --check` 通过
- [x] 7.3 更新 `docs/superpowers/GIS-DESIGN-CHANGES.md`（GIS-CHANGE-0201）、`gis-phase3/README.md` 台账、`SKILL.md` 当前进度、`GIS-INTEGRATION-PITFALLS.md`

## 8. 前端提示窗列表（2026-10-12 追加）

- [x] 8.1 新增 API 模块 `src/api/gis/warning-popup`（model.d.ts + index.ts）：list / active / info / confirm
- [x] 8.2 新增字典 `GIS_WARNING_POPUP_STATUS`、`GIS_WARNING_POINT_STATUS` 与对应 options
- [x] 8.3 新增后台页 `src/views/gisControl/warning-popup/index.vue`（VXE 列表 + 详情 + 业务确认）与 `warning-popup-search.vue`
- [x] 8.4 新增菜单：监测预警组下、紧跟「预警记录」的 C 型菜单「提示窗列表」（`gisControl/warning-popup/index`），同组后续菜单顺延
- [x] 8.5 新增契约测试 `warning-popup-schema.test.ts`（7 项）并对 `GisWarningPopupSqlPolicyTest` 增加菜单页断言

## 9. 提示窗关联预警记录（2026-10-12 追加）

- [x] 9.1 `gis_warning_popup` 新增 `trigger_warning_id`（本轮开窗记录）与 `latest_warning_id`（最近来源记录），增量脚本与 `gis.sql` 同步，并加 `trigger_warning_id` 索引
- [x] 9.2 状态机开窗写入两者、升级/刷新只改写 `latest_warning_id`；`onRiskAlarm` 增加 `warningId` 入参，引擎在产出记录后透传 `record.getWarningId()`
- [x] 9.3 VO 增加 `triggerWarningId/Code/Title` 与 `latestWarningId/Code`，读取时按ID批量回填编号与标题（不冗余快照）
- [x] 9.4 前端列表新增「触发预警记录」列，详情补充触发预警编号/标题与最近关联预警编号
- [x] 9.5 新增 `GisWarningPopupStateMachineTest#popupLinksToTriggeringWarningRecord` 与前端 schema 断言

## 10. 通过提示窗查询本轮触发过的预警（2026-10-12 追加，中间表方案）

- [x] 10.1 新增中间表 `gis_warning_popup_record`（`popup_id` / `warning_id` / `link_type` / `trigger_time`，
      唯一键 `(popup_id, warning_id)`，`popup_id`、`warning_id` 各建索引），增量脚本与 `gis.sql` 同步；
      **不在 `gis_warning_record` 上加 `popup_id` 反向链接列**，并用守卫式 `drop column`/`drop index`
      清理早期中间版本可能已落库的那一列与索引
- [x] 10.2 新增 `GisWarningPopupRecord`、`GisWarningPopupRecordMapper`、`GisWarningPopupRecordVo`、`GisWarningPopupLinkTypeEnum`
- [x] 10.3 `onRiskAlarm` 在开窗/升级/刷新后写入关联行（先 `exists` 去重，唯一键兜底）
- [x] 10.4 新增 `IGisWarningPopupService#listWarnings` 与 `GET /gis/warning-popup/{popupId}/warnings`
      （权限 `gis:warningPopup:query`），按触发顺序返回并带关联类型
- [x] 10.5 前端新增 `warningPopupWarnings`，详情弹窗新增「本轮触发过的预警记录」表格
- [x] 10.6 `GisWarningPopupSqlPolicyTest` 增加中间表断言，并断言预警记录表无 `popup_id` 反向链接列

## 11. 同级持续刷新提示窗（2026-10-12 追加）

- [x] 11.1 `GisWarningPopupStateMachine#onRefresh`：仅刷新活动窗的最后更新时间与指标明细，不推送、不改最近来源
- [x] 11.2 无活动窗时直接忽略（不重开本轮），满足需求 §5.5「确认后必须重新满足条件才能开下一轮」
- [x] 11.3 `IGisWarningPopupService#onRiskRefresh` + 实现；引擎挂在 `applyDecision` 的 `FIRING` 分支
- [x] 11.4 新增状态机用例 4 条（持续刷新不推送 / 确认后不重开 / 无活动窗忽略 / 非入窗忽略）与接线契约断言

## 12. 已建表环境的后加列补齐（2026-10-12 追加，缺陷修复）

- [x] 12.1 增量脚本新增守卫式加列：`trigger_warning_id`、`latest_warning_id`（先查 `information_schema.columns`）
- [x] 12.2 同步守卫式补建索引 `idx_gis_warning_popup_trigger_warning`（查 `information_schema.statistics`）
- [x] 12.3 `GisWarningPopupSqlPolicyTest#laterPopupColumnsAreAddedGuardedForExistingTables` 钉住「每个后加列都要有守卫式补列」

## 13. 提示窗列表默认排序（2026-10-22 追加）

- [x] 13.1 新增 `GisWarningPopupQueryOrderPolicyTest`，先锁定“活动优先 + 当前等级降序 + 稳定分页”的 SQL 契约
- [x] 13.2 `GisWarningPopupServiceImpl#buildQueryWrapper` 改为服务端排序：活动优先，`LEVEL_3 > LEVEL_2 > LEVEL_1`，同级按最近更新时间与主键倒序
- [x] 13.3 补充 OpenSpec 规格、设计、任务记录和 `GIS-DESIGN-CHANGES`/三期台账

## 实施偏差记录

1. **2.5 未做（后续按中间表方案落地）**：不给 `gis_warning_record` 加 `popup_id` 反向链接列。
   本轮全量关联改由中间表 `gis_warning_popup_record` 承载（见第 10 节），既避免改动既有核心表，
   又能显式表达「一轮提示窗 1:N 多条预警记录」。
2. **1.2 合并**：推送口径的断言并入 `GisWarningPopupStateMachineTest`，未单列 `GisWarningPopupPushPolicyTest`。
3. **1.4 改为源码契约**：`GisWarningPopupWiringPolicyTest` 用源码静态断言守住「引擎调用提示窗」，
   而不是起真库的行为测试；理由是编排层的调用缺失对纯函数单测不可见，静态契约是仓库既有做法。
4. **追加 电导率三级定值**：需求 §1 的「超标改为定值 1000」已随本次一并落地（规则脚本 + 判定优先级 + 内容文案）。
5. **同级持续刷新已补齐**：需求 §3「同级别持续只刷新最后更新时间」此前未实现（引擎 `FIRING`
   阶段不产新记录，提示窗收不到通知），2026-10-12 通过独立的 `onRefresh` 入口补齐（见第 11 节）。

6. **前端随后补齐**：初版经需求方确认不做前端；2026-10-12 追加「提示窗列表」后台页面（见第 8 节），大屏/地图上的点位着色仍不在范围。
