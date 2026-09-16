# 水质报警规则命名规范

## ADDED Requirements

### Requirement: 规则名以级别或注意级别前置

系统 SHALL 让每条水质报警规则的 `rule_name` 采用「【级别】+ 指标 + 类型」形态，
使运维仅凭 `gis_warning_record.warning_title` 即可判断触发指标与处置优先级。

具体约束：

- 带风险级别的规则，名称 SHALL 以与自身 `warning_level` 一致的前缀开头：
  `LEVEL_3` → `【三级风险】`、`LEVEL_2` → `【二级风险】`、`LEVEL_1` → `【一级风险】`。
- 设备异常类规则 SHALL 以 `【重视】` 开头，而不是风险级别前缀。
- 除跨指标规则外，名称 SHALL 包含指标展示名（`COD` 或 `电导率`）。
- 名称 SHALL 全局唯一。

#### Scenario: 级别前缀与告警级别一致

- **WHEN** 一条规则的 `warning_level` 为 `LEVEL_3`
- **THEN** 其 `rule_name` 以 `【三级风险】` 开头

#### Scenario: 二级与一级规则同样前置级别

- **WHEN** 一条规则的 `warning_level` 为 `LEVEL_2` 或 `LEVEL_1`
- **THEN** 其 `rule_name` 分别以 `【二级风险】` 或 `【一级风险】` 开头

#### Scenario: 设备异常用【重视】而非风险前缀

- **WHEN** 规则的 `condition_type` 为 `DEVICE_VALUE_ABNORMAL`
- **THEN** 其 `rule_name` 以 `【重视】` 开头，因为该规则表达检测设备本身不可信，而非水质超标

#### Scenario: 名称带指标名

- **WHEN** 规则不是跨指标的 `wq_water_level_abnormal`
- **THEN** 其 `rule_name` 包含该规则 `metric_code` 对应的展示名（`COD` 或 `电导率`）

#### Scenario: 名称全局唯一

- **WHEN** 列出全部 11 条水质报警规则的 `rule_name`
- **THEN** 不存在两条规则共用同一名称

#### Scenario: 跨指标规则不带单一指标名

- **WHEN** 规则是同时判定 COD 与电导率（两者同时贴底）的 `wq_water_level_abnormal`
- **THEN** 其 `rule_name` 为 `水位较低`，且不包含 `COD` 或 `电导率`

#### Scenario: 停用规则不纳入本次命名规范

- **WHEN** 规则是停用中的 `wq_cod_direct_breach` 或 `wq_conductivity_direct_breach`
- **THEN** 其名称保持「指标 + 类型」形态且不含级别前缀

### Requirement: 种子脚本与改名脚本的规则名保持一致

系统 SHALL 保证规则种子脚本与规则改名脚本对同一条规则给出相同的名称，
使新装环境与已落库环境的命名不发生偏差。

#### Scenario: 两侧名称逐条相同

- **WHEN** 比对种子脚本 `2026-09-15-gis-water-quality-warning-rules.sql` 与
  改名脚本 `2026-09-16-rename-water-quality-warning-rules.sql` 中的规则名
- **THEN** 改名脚本覆盖的每条规则在两侧的名称完全相同

#### Scenario: 改名脚本不包含停用规则

- **WHEN** 解析改名脚本的映射表
- **THEN** 其中不包含停用中的超阈值规则编码

### Requirement: 规则改名不改变报警判定行为

系统 SHALL 保证规则改名只影响报警标题，不改变任何规则的触发、确认、恢复与互斥门判定。

#### Scenario: 同一份数据在新旧名称下产出相同的触发集

- **WHEN** 用同一份模拟设备数据在新旧规则名下各重跑一次评估
- **THEN** 产出的预警记录在触发规则、触发时间、`trigger_count` 上逐条一致，仅 `warning_title` 不同

#### Scenario: 历史预警记录保留写入时的名称

- **WHEN** 规则改名后查询改名之前已写入的 `gis_warning_record`
- **THEN** 其 `warning_title` 仍是写入时的名称，不被回填为新名称
