-- ----------------------------
-- 水质报警规则改名：统一为「【级别】+ 指标 + 类型」形态
-- 适用数据库：MySQL 8
--
-- 背景：规则名会作为 gis_warning_record.warning_title 的取值直接写入预警记录
--     （见 GisWaterQualityWarningServiceImpl#buildRecord 取 rule.getRuleName()），
--     是运维在报警列表里唯一能看到的区分信息。原命名「指标 + 类型」把级别信息
--     藏在名称末尾或不体现，同一指标下的一/二/三级报警无法一眼分出优先级，
--     因此改为级别前置。
--
-- 改名映射（只动 rule_name，其余字段一律不变）：
--     wq_water_level_abnormal        水位异常报警           → 水位较低
--     wq_cod_device_abnormal         COD设备异常报警        → 【重视】COD设备健康情况
--     wq_conductivity_device_abnormal电导率设备异常报警      → 【重视】电导率设备健康情况
--     wq_cod_severe_exceed           COD三级严重超标报警     → 【三级风险】COD超标
--     wq_conductivity_severe_exceed  电导率三级严重超标报警  → 【三级风险】电导率超标
--     wq_cod_level2_breach           COD二级破阈报警        → 【二级风险】COD破阈
--     wq_conductivity_level2_breach  电导率二级破阈报警      → 【二级风险】电导率破阈
--     wq_cod_rising_risk             COD持续上涨风险报警     → 【一级风险】COD持续上涨
--     wq_conductivity_rising_risk    电导率持续上涨风险报警  → 【一级风险】电导率持续上涨
--
-- ⚠️ 水位异常规则改名为「水位较低」后**不带指标前缀**，与其余规则不同：
--     它同时判定 COD 与电导率（COD<=0.1 且电导率=0 同一时刻成立），
--     冠以任一指标名都会误导现场只看一个指标。引擎按 state_key 识别它，与名称无关。
--
-- ⚠️ 「设备异常」类改称「设备健康情况」并冠【重视】而非【N级风险】：
--     它表达的是检测设备本身不可信，不是水质超标，级别语义与破阈类不同。
--
-- ⚠️ 刻意不改的 4 条（均处于停用状态，enabled/status 不全为 0）：
--     wq_cod_direct_breach / wq_conductivity_direct_breach（超阈值报警）
--     cod_continuous_rising / conductivity_continuous_rising（连续上升预警，旧引擎）
--     保持原名，避免在停用规则上引入无收益的变更。
--
-- ⚠️ 该改名**不回填历史预警记录**：gis_warning_record.warning_title 是写入时的快照，
--     历史记录保留旧名以如实反映当时触发的规则。需要一致时另行处理。
--
-- 幂等：按 rule_code 关联映射表更新，且仅更新 rule_name 与目标值不同的行。
--     连跑多遍结果一致，也不会覆盖运维后续手工改的名称（相同即跳过）。
-- ----------------------------

set @rule_by = 1761100000000000001;

update gis_warning_rule r
join (
              select 'wq_water_level_abnormal'         as rule_code, '水位较低'                 as rule_name
    union all select 'wq_cod_device_abnormal'          , '【重视】COD设备健康情况'
    union all select 'wq_conductivity_device_abnormal' , '【重视】电导率设备健康情况'
    union all select 'wq_cod_severe_exceed'            , '【三级风险】COD超标'
    union all select 'wq_conductivity_severe_exceed'   , '【三级风险】电导率超标'
    union all select 'wq_cod_level2_breach'            , '【二级风险】COD破阈'
    union all select 'wq_conductivity_level2_breach'   , '【二级风险】电导率破阈'
    union all select 'wq_cod_rising_risk'              , '【一级风险】COD持续上涨'
    union all select 'wq_conductivity_rising_risk'     , '【一级风险】电导率持续上涨'
) m on m.rule_code = r.rule_code
set r.rule_name   = m.rule_name,
    r.update_by   = @rule_by,
    r.update_time = sysdate()
where r.rule_name <> m.rule_name;

-- 核对：应返回 9 行，且每行 rule_name 与上表一致
select rule_id, rule_code, rule_name, warning_level, metric_code
from gis_warning_rule
where rule_code in (
    'wq_water_level_abnormal', 'wq_cod_device_abnormal', 'wq_conductivity_device_abnormal',
    'wq_cod_severe_exceed', 'wq_conductivity_severe_exceed',
    'wq_cod_level2_breach', 'wq_conductivity_level2_breach',
    'wq_cod_rising_risk', 'wq_conductivity_rising_risk')
order by rule_code;
