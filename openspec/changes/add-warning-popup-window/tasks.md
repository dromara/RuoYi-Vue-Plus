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

## 实施偏差记录

1. **2.5 未做**：`gis_warning_record.popup_id` 不新增。提示窗一行即一个点位的活动轮次，报警明细仍在
   `gis_warning_record`，需要追溯时按 `device_id + trigger_time` 关联即可；新增列会牵动记录写入与既有测试，
   收益不足以覆盖改动面。
2. **1.2 合并**：推送口径的断言并入 `GisWarningPopupStateMachineTest`，未单列 `GisWarningPopupPushPolicyTest`。
3. **1.4 改为源码契约**：`GisWarningPopupWiringPolicyTest` 用源码静态断言守住「引擎调用提示窗」，
   而不是起真库的行为测试；理由是编排层的调用缺失对纯函数单测不可见，静态契约是仓库既有做法。
4. **追加 电导率三级定值**：需求 §1 的「超标改为定值 1000」已随本次一并落地（规则脚本 + 判定优先级 + 内容文案）。
5. **前端随后补齐**：初版经需求方确认不做前端；2026-10-12 追加「提示窗列表」后台页面（见第 8 节），大屏/地图上的点位着色仍不在范围。
