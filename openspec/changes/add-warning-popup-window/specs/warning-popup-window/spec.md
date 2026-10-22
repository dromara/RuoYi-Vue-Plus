# 报警提示窗

## ADDED Requirements

### Requirement: 一个点位一个活动提示窗

系统 SHALL 按监测设备（点位）聚合一/二/三级风险报警为一个提示窗。同一设备同一时刻 SHALL 至多存在
一个处于活动状态的提示窗。同一提示窗内 COD 与电导率 SHALL 分别显示判定指标，SHALL NOT 各自占窗、
SHALL NOT 分别占用推送次数。

#### Scenario: COD 与电导率合并进同一窗

- **WHEN** 同一设备先触发 COD 一级风险，随后触发电导率一级风险
- **THEN** 系统 SHALL 只有一个活动提示窗，且窗内 SHALL 同时体现 COD 与电导率两个判定指标

#### Scenario: 同设备不重复开窗

- **WHEN** 某设备已存在活动提示窗，其后同设备再次触发一/二/三级风险
- **THEN** 系统 SHALL NOT 新增第二个活动提示窗

### Requirement: 入窗级别白名单

系统 SHALL 只把**同时满足**「预警级别为 `LEVEL_1` / `LEVEL_2` / `LEVEL_3`」与
「条件类型为 `SEVERE_EXCEED` / `LEVEL2_BREACH` / `RISING_RISK`」的报警并入提示窗。
`WATER_LEVEL_ABNORMAL`（水位较低）与 `DEVICE_VALUE_ABNORMAL`（设备健康状况，含需求表的
「重视 / 留意」）报警 SHALL NOT 并入提示窗，只 SHALL 在预警历史记录中留存——
它们的规则 `warning_level` 同样是 `LEVEL_1`，因此判据 SHALL NOT 只看级别。

#### Scenario: 水位较低不入窗

- **WHEN** 某点位触发一条 `WATER_LEVEL_ABNORMAL` 报警
- **THEN** 系统 SHALL NOT 开启或刷新该点位的提示窗

#### Scenario: 设备健康状况不入窗

- **WHEN** 某点位触发一条 `DEVICE_VALUE_ABNORMAL` 报警
- **THEN** 系统 SHALL NOT 开启或刷新该点位的提示窗

#### Scenario: 三级风险入窗

- **WHEN** 某点位触发一条 `LEVEL_3` 的 `SEVERE_EXCEED` 报警
- **THEN** 系统 SHALL 开启或刷新该点位的提示窗

### Requirement: 轮次与级别升级

系统 SHALL 在点位无活动窗时以首次一/二/三级风险触发开启新的一轮，轮次自增。
轮内风险升级时 SHALL 刷新原提示窗中的报警级别、报警名称、判定指标与最后更新时间，
SHALL NOT 新建第二个提示窗。轮内风险回落时 SHALL 保留本轮的**最高级别**。

#### Scenario: 首次触发开一轮

- **WHEN** 某点位当前无活动提示窗，首次触发一级风险
- **THEN** 系统 SHALL 新建一个活动提示窗，`round_no` 为上一轮加一，当前级别为一级

#### Scenario: 一级持续只刷新时间

- **WHEN** 活动窗已为一级风险，其后仍触发一级风险
- **THEN** 系统 SHALL 只刷新最后更新时间，级别保持一级

#### Scenario: 升级刷新为更高一级

- **WHEN** 活动窗当前为一级风险，其后触发二级风险
- **THEN** 系统 SHALL 把窗口级别刷新为二级，并刷新报警名称、判定指标与最后更新时间

#### Scenario: 升级为三级风险

- **WHEN** 活动窗当前为二级风险，其后触发三级风险
- **THEN** 系统 SHALL 把窗口级别刷新为三级

#### Scenario: 短时回落保留最高级

- **WHEN** 本轮最高级别已达二级，其后只触发一级风险
- **THEN** 窗口当前级别 SHALL 保持二级，最后更新时间 SHALL 刷新

### Requirement: 开窗与升级至三级推送

系统 SHALL 在**本轮首次开窗**时产生一次推送，写入通知日志。
本轮风险升级到**三级**时，系统 SHALL 追加一次推送；升到二级、同级持续与风险回落 SHALL 只刷新提示窗内容，
SHALL NOT 追加推送。业务人员确认后再触发风险进入新的一轮时，SHALL 重新推送一次。

#### Scenario: 开窗推送一次

- **WHEN** 某点位无活动窗并首次触发一级风险
- **THEN** 系统 SHALL 产生一次推送并将窗口推送次数置为一

#### Scenario: 升二级不追加推送

- **WHEN** 活动窗已推送过一次，其后升级为二级风险
- **THEN** 系统 SHALL NOT 追加新的推送

#### Scenario: 升三级补推一次

- **WHEN** 活动窗已推送过一次，其后升级为三级风险
- **THEN** 系统 SHALL 追加一次推送，窗口推送次数 SHALL 加一

#### Scenario: 同轮三级只补推一次

- **WHEN** 本轮已达三级并补推过一次，其后仍触发三级风险
- **THEN** 系统 SHALL NOT 再次追加推送

#### Scenario: 确认后新轮重新推送

- **WHEN** 某窗口被业务人员确认后，该点位再次触发一级风险
- **THEN** 系统 SHALL 开启新的一轮并重新推送一次

### Requirement: 业务人员确认

业务人员 SHALL 能够确认一个活动提示窗。确认后系统 SHALL 把窗口置为已确认终态，记录确认人与确认时间，
并刷新点位状态为当前确认级别；确认 SHALL NOT 产生推送。确认 SHALL 幂等。

#### Scenario: 确认关闭本轮

- **WHEN** 业务人员确认一个活动提示窗
- **THEN** 该窗口 SHALL 变为已确认状态，且 SHALL 记录确认人与确认时间

#### Scenario: 确认不推送

- **WHEN** 业务人员确认一个活动提示窗
- **THEN** 系统 SHALL NOT 产生新的推送

#### Scenario: 条件仍在也不立即重推三级

- **WHEN** 确认时三级风险的触发条件仍然存在
- **THEN** 点位状态 SHALL 保留为当前确认级别，系统 SHALL NOT 立即重复推送三级报警

#### Scenario: 重复确认幂等

- **WHEN** 对同一提示窗重复确认
- **THEN** 窗口状态与确认人、确认时间 SHALL 保持不变

### Requirement: 24 小时刷新

系统 SHALL 按既有口径参数 `reset_interval_hours`（默认 24 小时）对提示窗进行周期刷新。
跨过重置边界时，系统 SHALL 把活动提示窗置为已过期终态并刷新点位状态，SHALL NOT 产生推送。

#### Scenario: 跨重置边界刷新活动窗

- **WHEN** 某活动提示窗跨过重置边界且尚未被确认
- **THEN** 该窗口 SHALL 变为已过期终态，点位状态 SHALL 被刷新

#### Scenario: 周期刷新不推送

- **WHEN** 系统因跨重置边界刷新了一个活动提示窗
- **THEN** 系统 SHALL NOT 产生新的推送

#### Scenario: 刷新后重新从一级开始

- **WHEN** 某窗口因 24 小时刷新结束，其后点位再次触发一级风险
- **THEN** 系统 SHALL 开启新的一轮提示窗

### Requirement: 点位状态

系统 SHALL 在提示窗上维护点位状态，形如「当前级别 + 是否已确认」，供地图与大屏按点位消费。
确认后点位状态 SHALL 保留在当前确认级别，直到下一轮风险再次触发。

#### Scenario: 活动窗点位状态为未确认

- **WHEN** 某点位存在活动提示窗且当前为二级风险
- **THEN** 点位状态 SHALL 为「二级风险，未确认」

#### Scenario: 确认后保留确认级别

- **WHEN** 业务人员确认了当前为二级风险的提示窗
- **THEN** 点位状态 SHALL 保持为「二级风险，已确认」

#### Scenario: 新轮改写点位状态

- **WHEN** 已确认的点位再次触发一级风险并开启新轮
- **THEN** 点位状态 SHALL 改写为「一级风险，未确认」

### Requirement: 电导率三级阈值改为定值

系统 SHALL 把电导率三级超标（`SEVERE_EXCEED`）的阈值改为固定定值 1000。
判定时 SHALL 优先使用规则表配置的 `threshold_value`，仅在未配置定值时才回落为 `threshold_multiplier × T2`。

#### Scenario: 电导率按定值判定

- **WHEN** 电导率三级规则的 `threshold_value` 配置为 1000
- **THEN** 系统 SHALL 在电导率大于 1000 时判定为三级超标，SHALL NOT 再依赖 T2 倍数

#### Scenario: 无定值时兼容旧口径

- **WHEN** 某三级规则未配置 `threshold_value` 且配置了 `threshold_multiplier`
- **THEN** 系统 SHALL 回落为 `threshold_multiplier × T2` 判定

### Requirement: 提示窗关联触发预警记录

系统 SHALL 在提示窗上记录本轮触发它的预警记录：`trigger_warning_id` 为本轮**开窗**的那条记录，
`latest_warning_id` 为本轮**最近一次**触发或升级的来源记录。

系统 SHALL 另用中间表 `gis_warning_popup_record` 承载提示窗与本轮全部预警记录的关联，
该表 SHALL 含 `popup_id`、`warning_id`、关联类型与触发时刻，并以 `(popup_id, warning_id)` 唯一。
系统 SHALL 提供按提示窗查询本轮全部触发记录的接口，结果 SHALL 按触发顺序返回。
系统 SHALL NOT 在预警记录表上新增指向提示窗的列。

#### Scenario: 开窗时记录触发记录

- **WHEN** 某点位当前无活动窗，并因某条预警记录首次开窗
- **THEN** 该提示窗的 `trigger_warning_id` 与 `latest_warning_id` SHALL 均指向这条记录，
  且中间表 SHALL 写入一条关联类型为「触发」的记录

#### Scenario: 升级或刷新更新最近来源并追加关联

- **WHEN** 活动窗因另一条预警记录升级或刷新
- **THEN** `trigger_warning_id` SHALL 保持为开窗那条，`latest_warning_id` SHALL 更新为该条记录，
  且中间表 SHALL 追加一条关联类型为「升级」或「刷新」的记录

#### Scenario: 同一记录不重复关联

- **WHEN** 同一条预警记录在同一提示窗下再次到达
- **THEN** 中间表 SHALL NOT 新增重复的 `(popup_id, warning_id)` 行

#### Scenario: 按提示窗查询本轮全部触发记录

- **WHEN** 按提示窗ID查询本轮触发记录
- **THEN** 系统 SHALL 返回本轮关联的全部预警记录，并 SHALL 按触发顺序排列，
  每条 SHALL 带有关联类型（触发 / 升级 / 刷新）

#### Scenario: 预警记录表不加反向链接列

- **WHEN** 检查预警记录表结构
- **THEN** 其中 SHALL NOT 出现指向提示窗的列

#### Scenario: 查询回填记录编号与标题

- **WHEN** 查询提示窗列表或详情
- **THEN** 响应 SHALL 包含触发预警记录的编号与标题

### Requirement: 同级持续只刷新最后更新时间

在同一轮报警内，当风险条件持续成立但引擎**未产出新的预警记录**时，系统 SHALL 刷新活动提示窗的
最后更新时间与指标明细，SHALL NOT 追加推送、SHALL NOT 改写最近关联预警记录。

当前没有活动提示窗时（已被业务人员确认或已跨周期刷新），系统 SHALL NOT 因条件持续而重新开启本轮，
SHALL NOT 刷新任何提示窗。

#### Scenario: 同级持续刷新时间且不推送

- **WHEN** 活动窗当前为一级风险，其后采样点仍满足一级风险条件但没有产生新的预警记录
- **THEN** 该活动窗的最后更新时间 SHALL 推进到当前采样时刻，推送次数 SHALL 保持不变

#### Scenario: 持续不改写最近来源

- **WHEN** 同级风险持续且未产生新的预警记录
- **THEN** 活动窗的最近关联预警记录 SHALL 保持不变

#### Scenario: 确认后持续不重开本轮

- **WHEN** 某窗口已被业务人员确认，而风险条件仍然成立
- **THEN** 系统 SHALL NOT 重新开启本轮，也 SHALL NOT 刷新该已终态的窗口

#### Scenario: 跨周期刷新后持续不复活

- **WHEN** 某窗口已因跨重置周期变为已过期，而风险条件仍然成立
- **THEN** 系统 SHALL NOT 刷新该窗口

### Requirement: 已建表环境的后加列必须能被补齐

对已经建立过 `gis_warning_popup` 的环境，系统 SHALL 提供守卫式加列语句，使后续版本新增的列
（`trigger_warning_id`、`latest_warning_id` 及其索引）能被补上；系统 SHALL NOT 仅依赖
`create table if not exists`。该补列动作 SHALL 幂等，在全新安装且列已存在时 SHALL 为无操作。

#### Scenario: 旧库升级后补齐新列

- **WHEN** 某环境的 `gis_warning_popup` 由早前版本建立且不含 `trigger_warning_id`/`latest_warning_id`，随后执行本变更脚本
- **THEN** 这两列 SHALL 被新增，相关索引 SHALL 被建立

#### Scenario: 全新安装不受影响

- **WHEN** 在全新环境执行本变更脚本
- **THEN** 建表语句已包含这两列，补列语句 SHALL 判定为已存在并跳过

#### Scenario: 重复执行不报错

- **WHEN** 在同一环境重复执行本变更脚本
- **THEN** 系统 SHALL NOT 因列或索引已存在而报错

### Requirement: 提示窗列表默认排序

系统 SHALL 为提示窗分页列表提供稳定的默认排序：活动中的提示窗 SHALL 优先于终态提示窗；
同一状态组内 SHALL 按当前报警等级从高到低排列（`LEVEL_3` > `LEVEL_2` > `LEVEL_1`）；
等级相同时 SHALL 按最后更新时间倒序、提示窗主键倒序排列。排序 SHALL 在服务端分页查询中完成，
SHALL NOT 只对前端当前页数据排序。

#### Scenario: 活动提示窗优先

- **WHEN** 列表中同时存在活动、已确认和已过期提示窗
- **THEN** 所有活动提示窗 SHALL 显示在终态提示窗之前

#### Scenario: 同级状态按当前等级降序

- **WHEN** 多个提示窗同为活动状态且当前等级分别为 `LEVEL_1`、`LEVEL_2`、`LEVEL_3`
- **THEN** 顺序 SHALL 为 `LEVEL_3`、`LEVEL_2`、`LEVEL_1`

#### Scenario: 同等级分页顺序稳定

- **WHEN** 多个提示窗状态相同、当前等级相同且最后更新时间也相同
- **THEN** 系统 SHALL 按提示窗主键倒序，保证翻页结果稳定
