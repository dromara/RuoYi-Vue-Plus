# 水质报警规则改名：级别前置命名

## Why

规则名会作为 `gis_warning_record.warning_title` 的取值直接写入预警记录
（`GisWaterQualityWarningServiceImpl` 与 `GisWarningEvaluateServiceImpl` 均取 `rule.getRuleName()`），
是运维在报警列表里唯一能看到的区分信息——列表里既不展示规则编码，也不展示条件类型。

原命名是「指标 + 类型」形态（如 `COD三级严重超标报警`），有三个问题：

1. **级别不前置**：同一指标下的一/二/三级报警，级别词埋在名称中段（「三级严重超标」）
   或完全不体现（「二级破阈」里的「二」藏在中间），扫读报警列表时分不出该先处理哪条。
2. **设备异常与水质超标混同**：`COD设备异常报警` 表达的是**检测设备本身不可信**，
   不是水质超标，但命名上与水质疑似同类，现场容易误判成「水质出问题了」。
3. **水位规则名称有歧义**：`水位异常报警` 同时判定 COD 与电导率（两者同时贴底才成立），
   混在其余「指标 + 类型」规则里时，现场会以为它只针对某一个指标。

## What Changes

把 9 条生效规则的 `rule_name` 改为以级别/注意级别前置的形态：

| rule_code | 原名 | 新名 |
|---|---|---|
| `wq_water_level_abnormal` | 水位异常报警 | 水位较低 |
| `wq_cod_device_abnormal` | COD设备异常报警 | 【重视】COD设备健康情况 |
| `wq_conductivity_device_abnormal` | 电导率设备异常报警 | 【重视】电导率设备健康情况 |
| `wq_cod_severe_exceed` | COD三级严重超标报警 | 【三级风险】COD超标 |
| `wq_conductivity_severe_exceed` | 电导率三级严重超标报警 | 【三级风险】电导率超标 |
| `wq_cod_level2_breach` | COD二级破阈报警 | 【二级风险】COD破阈 |
| `wq_conductivity_level2_breach` | 电导率二级破阈报警 | 【二级风险】电导率破阈 |
| `wq_cod_rising_risk` | COD持续上涨风险报警 | 【一级风险】COD持续上涨 |
| `wq_conductivity_rising_risk` | 电导率持续上涨风险报警 | 【一级风险】电导率持续上涨 |

**刻意不改的 4 条**（均处于停用状态）：`wq_cod_direct_breach` / `wq_conductivity_direct_breach`
保持「指标 + 类型」形态；`cod_continuous_rising` / `conductivity_continuous_rising`
（旧引擎规则）也不在本次范围内。

## 交付物

- `script/sql/update/2026-09-15-gis-water-quality-warning-rules.sql`：种子脚本同步新名称
  （面向新装环境）。
- `script/sql/update/2026-09-16-rename-water-quality-warning-rules.sql`：**新增**幂等改名脚本
  （面向已落库环境）。
- `GisWaterQualityWarningNamePolicyTest`：命名规范从「指标前缀 + 类型词」重写为
  「前缀 = 告警级别」，并新增改名脚本与种子脚本的一致性校验。
- `GisWaterQualityWarningSeedSqlPolicyTest`：期望规则名同步。

## Impact

- **行为影响**：无。改名只影响 `warning_title` 的取值，不进入任何判定路径。
- **数据影响**：已落库的 `gis_warning_record.warning_title` 是写入时的快照，
  历史记录**不回填**（见 design D5）。
- **缓存影响**：引擎通过 `GisWarningRuleCacheService`（缓存名 `gis:warning_rule_v2#10m#5m#1000`）
  读取规则，直接改 SQL 后需清该缓存，否则最长 10 分钟内引擎仍读旧名称。
- **前端影响**：无。规则名是动态取库渲染的，前端无硬编码。
