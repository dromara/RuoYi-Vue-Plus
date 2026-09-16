-- ----------------------------
-- 水质报警规则引擎：规则种子数据、菜单权限与派生状态字典
-- 适用数据库：MySQL 8
--
-- 设计见 openspec/changes/add-water-quality-warning-engine/
--
-- ⚠️ 本脚本是**行为变更**，必须与引擎代码一同上线：
--    它会停用既有的 cod_continuous_rising / conductivity_continuous_rising。
--    若在引擎部署前单独执行，dev/线上会在窗口期内完全没有 COD / 电导率报警。
--    对应的纯附加性脚本（建表、加列、加字典取值）是
--    2026-09-15-gis-water-quality-warning-engine.sql，那份可以先跑。
--
-- 脚本可重复执行：
--   · 11 条规则按 rule_code 判重（where not exists）
--   · 停用动作带「一次性标记」，重跑不会覆盖运维后续手工恢复的启停状态
--   · 字典、菜单、菜单授权均按业务键判重
--
-- ⚠️ 本脚本**不假设** gis_warning_rule 一定存在（该表的建表语句不在 script/sql/ 中）。
--    表缺失时 insert 会直接报 Unknown table 并中断——这是刻意的：
--    静默跳过会让「脚本跑成功但规则没落库」极难察觉。
--
-- ⚠️ 反向语义：gis_warning_rule.enabled 与 status 都是 0=启用、1=停用。
--    两条既有规则当前 enabled='0'、status='0'，即处于启用状态。
--
-- ⚠️ 执行后必须刷新字典缓存（DELETE /system/dict/type/refreshCache）并前端整页刷新，
--    否则新增的 gis_water_quality_threshold_status 在界面上不可见。
--
-- ⚠️ 菜单授权只授给「已拥有父菜单 1762500000000000500（监测预警）」的角色。
--    这样新页面的可见性自动与既有「预警规则 / 预警记录」保持一致，
--    不需要在脚本里硬编码角色清单——硬编码会在角色调整后失效。

set @schema_name = database();

-- 种子数据的创建部门与创建人，与既有 GIS 字典/菜单保持一致
set @seed_dept = 1761000000000000103;
set @seed_by = 1761100000000000001;
-- 既有预警规则的创建部门/创建人（与规则同级的业务数据）
set @rule_dept = 1761000000000000101;
set @rule_by = 1761100000000000001;
-- 监测预警菜单组
set @warning_group_menu = 1762500000000000500;

-- ----------------------------
-- 1. 停用既有的「连续上升」规则
--
--    规则文档总表把「持续上涨风险」定义为独立的一级报警，由新引擎的状态机按
--    「连续 4 次上涨 + 5 点合格 + 同一连续段」判定；既有的 CONTINUOUS_RISING
--    是「N 分钟内总升幅达标」，语义与点数口径都不同，同时启用会对同一事件重复出报。
--
--    刻意**不删除**：保留规则行与其历史预警记录的关联，便于回溯旧报警的判定依据。
--
--    一次性标记：只有 remark 里还没有接管说明时才执行，因此
--    ① 重跑不会重复写 remark；
--    ② 运维若手工把规则改回启用，重跑脚本不会再次把它停用。
-- ----------------------------
update gis_warning_rule
set enabled     = '1',
    status      = '1',
    remark      = '已由水质预警引擎接管：规则文档要求「持续上涨风险」按状态机判定（连续 4 次上涨 / 5 点合格 / 同一连续段），与本规则的「N 分钟内总升幅达标」口径不同，同时启用会对同一事件重复出报，故停用。见 add-water-quality-warning-engine。',
    update_by   = @seed_by,
    update_time = sysdate()
where rule_code in ('cod_continuous_rising', 'conductivity_continuous_rising')
  and enabled = '0'
  and (remark is null or remark not like '%已由水质预警引擎接管%');

-- ----------------------------
-- 2. 种子 11 条水质报警规则
--
--    逐行对应《水质报警规则》§4 总表：
--      水位异常 ×1、设备异常 ×2、三级严重超标 ×2、二级破阈 ×2、
--      持续上涨风险 ×2、超阈值报警 ×2
--
--    字段口径：
--      · rule_scope = METRIC_DATA，warning_type = WATER_QUALITY
--      · 水位异常是跨指标判定，但规则行与状态键都需要一个 metric_code，
--        统一取 COD（该判定的左值指标）；引擎按 state_key = WATER_LEVEL_ABNORMAL 识别
--      · threshold_value 只有 COD 三级用固定值 40
--      · threshold_multiplier 只有电导率三级用 1.3（乘派生 T2）
--      · confirm_points / recover_points 严格照总表填写，不依赖引擎默认值
--      · content_template 只用引擎确实注入的变量：
--        ruleName / warningLevel / deviceName / deviceCode / metricName / metricCode /
--        metricValue / triggerTime / reason / thresholdDesc / t2
-- ----------------------------

-- 2.1 水位异常（一级，跨指标）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001001, 'wq_water_level_abnormal', '水位较低', 'METRIC_DATA', 'COD', 'WATER_LEVEL_ABNORMAL',
       null, null, 1, 1,
       'LEVEL_1', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}出现水位异常（COD 与电导率同时贴底），监测值：{metricValue}',
       '触发：COD<=0.1 且电导率=0 在同一时刻同时成立。恢复：任一指标不再贴底。本规则是互斥门——命中时其他水质报警不参与判定，且优先于设备异常。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_water_level_abnormal'
);

-- 2.2 COD 设备异常（一级）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001002, 'wq_cod_device_abnormal', '【重视】COD设备健康情况', 'METRIC_DATA', 'COD', 'DEVICE_VALUE_ABNORMAL',
       null, null, 1, 1,
       'LEVEL_1', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}判定为检测设备异常，监测值：{metricValue}',
       '触发：满足规则文档 §2.4 任一判据（最近 8 点贴底率不低于 75%、最近 8 点数值完全相同且非贴底、当前值超过异常上界 U_abnormal、孤立尖峰）。恢复：不再满足设备异常条件。命中后本指标不进入水质报警判定。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_cod_device_abnormal'
);

-- 2.3 电导率设备异常（一级）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001003, 'wq_conductivity_device_abnormal', '【重视】电导率设备健康情况', 'METRIC_DATA', 'CONDUCTIVITY', 'DEVICE_VALUE_ABNORMAL',
       null, null, 1, 1,
       'LEVEL_1', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}判定为检测设备异常，监测值：{metricValue}',
       '触发：满足规则文档 §2.4 任一判据。恢复：不再满足设备异常条件。命中后本指标不进入水质报警判定。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_conductivity_device_abnormal'
);

-- 2.4 COD 三级严重超标（三级，固定阈值 40）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001004, 'wq_cod_severe_exceed', '【三级风险】COD超标', 'METRIC_DATA', 'COD', 'SEVERE_EXCEED',
       40, null, 1, 1,
       'LEVEL_3', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}三级严重超标，监测值：{metricValue}{thresholdDesc}',
       '触发：COD>40，当前点立即报警、不累计点数。恢复：COD<=40。本规则不依赖派生阈值。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_cod_severe_exceed'
);

-- 2.5 电导率三级严重超标（三级，倍数阈值 1.3×T2）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001005, 'wq_conductivity_severe_exceed', '【三级风险】电导率超标', 'METRIC_DATA', 'CONDUCTIVITY', 'SEVERE_EXCEED',
       null, 1.3, 1, 1,
       'LEVEL_3', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}三级严重超标，监测值：{metricValue}{thresholdDesc}',
       '触发：电导率>1.3×T2，当前点立即报警、不累计点数。恢复：电导率<=1.3×T2。T2 由派生阈值表提供，尚无可用阈值时本规则不参与判定。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_conductivity_severe_exceed'
);

-- 2.6 COD 二级破阈（二级，4 点确认 / 4 点恢复）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001006, 'wq_cod_level2_breach', '【二级风险】COD破阈', 'METRIC_DATA', 'COD', 'LEVEL2_BREACH',
       null, null, 4, 4,
       'LEVEL_2', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}在持续上涨风险下突破二级阈值，监测值：{metricValue}{thresholdDesc}',
       '触发：先形成 COD 持续上涨风险，且连续 4 点满足阈值窗口（每点均合格、非设备异常、位于同一连续段、且 x>=T2）。未形成上涨风险时不报。恢复：连续 4 点低于 T2。按 COD 状态机独立判断。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_cod_level2_breach'
);

-- 2.7 电导率二级破阈（二级）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001007, 'wq_conductivity_level2_breach', '【二级风险】电导率破阈', 'METRIC_DATA', 'CONDUCTIVITY', 'LEVEL2_BREACH',
       null, null, 4, 4,
       'LEVEL_2', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}在持续上涨风险下突破二级阈值，监测值：{metricValue}{thresholdDesc}',
       '触发：先形成电导率持续上涨风险，且连续 4 点满足阈值窗口。未形成上涨风险时不报。恢复：连续 4 点低于 T2。按电导率状态机独立判断。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_conductivity_level2_breach'
);

-- 2.8 COD 持续上涨风险（一级，5 点确认 / 2 点恢复）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001008, 'wq_cod_rising_risk', '【一级风险】COD持续上涨', 'METRIC_DATA', 'COD', 'RISING_RISK',
       null, null, 5, 2,
       'LEVEL_1', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}连续 4 次上涨，已形成持续上涨风险，监测值：{metricValue}',
       '触发：连续 4 次上涨（累计 5 个点均合格、且位于同一连续段），不设最小涨幅。恢复：连续 2 次不再上涨。本规则不依赖派生阈值，冷启动期间照常生效。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_cod_rising_risk'
);

-- 2.9 电导率持续上涨风险（一级）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001009, 'wq_conductivity_rising_risk', '【一级风险】电导率持续上涨', 'METRIC_DATA', 'CONDUCTIVITY', 'RISING_RISK',
       null, null, 5, 2,
       'LEVEL_1', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}连续 4 次上涨，已形成持续上涨风险，监测值：{metricValue}',
       '触发：连续 4 次上涨（累计 5 个点均合格、且位于同一连续段），不设最小涨幅。恢复：连续 2 次不再上涨。本规则不依赖派生阈值，冷启动期间照常生效。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_conductivity_rising_risk'
);

-- 2.10 COD 超阈值报警（一级，3 点确认 / 4 点恢复）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001010, 'wq_cod_direct_breach', 'COD超阈值报警', 'METRIC_DATA', 'COD', 'DIRECT_BREACH',
       null, null, 3, 4,
       'LEVEL_1', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}直接连续 3 点达到阈值窗口，可能存在检测设备异常，监测值：{metricValue}{thresholdDesc}',
       '规则文档原名称「COD超阈值报警，可能检测设备出现异常」。触发：未先形成 COD 持续上涨风险，但直接连续 3 点满足阈值窗口（x>=T2）。已被 COD 其他报警覆盖时不重复报。恢复：连续 4 点低于 T2。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_cod_direct_breach'
);

-- 2.11 电导率超阈值报警（一级）
insert into gis_warning_rule
    (rule_id, rule_code, rule_name, rule_scope, metric_code, condition_type,
     threshold_value, threshold_multiplier, confirm_points, recover_points,
     warning_level, warning_type, enabled, status, content_template, remark,
     create_dept, create_by, create_time)
select 2080202600000001011, 'wq_conductivity_direct_breach', '电导率超阈值报警', 'METRIC_DATA', 'CONDUCTIVITY', 'DIRECT_BREACH',
       null, null, 3, 4,
       'LEVEL_1', 'WATER_QUALITY', '0', '0',
       '{deviceName}({deviceCode})【{metricName}】于{triggerTime}直接连续 3 点达到阈值窗口，可能存在检测设备异常，监测值：{metricValue}{thresholdDesc}',
       '规则文档原名称「电导率超阈值报警，可能检测设备出现异常」。触发：未先形成电导率持续上涨风险，但直接连续 3 点满足阈值窗口（x>=T2）。已被电导率其他报警覆盖时不重复报。恢复：连续 4 点低于 T2。',
       @rule_dept, @rule_by, sysdate()
from dual where not exists (
    select 1 from gis_warning_rule where rule_code = 'wq_conductivity_direct_breach'
);

-- ----------------------------
-- 3. 阈值派生状态字典
--
--    阈值核查页要按派生状态筛选并高亮「未产出」的行，因此需要字典而非硬编码。
--    三个取值与 GisWaterQualityThresholdStatusEnum 一一对应。
-- ----------------------------
insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000152, 'GIS水质阈值派生状态', 'gis_water_quality_threshold_status',
       @seed_dept, @seed_by, sysdate(), 'GIS水质自适应阈值的派生结果状态'
from dual where not exists (
    select 1 from sys_dict_type where dict_type = 'gis_water_quality_threshold_status'
);

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782008, 1, '已产出', 'OK', 'gis_water_quality_threshold_status', '', 'success', 'Y',
       @seed_dept, @seed_by, sysdate(), '阈值可用，判定链正常参与'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_water_quality_threshold_status' and dict_value = 'OK'
);

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782009, 2, '样本不足', 'INSUFFICIENT', 'gis_water_quality_threshold_status', '', 'warning', 'N',
       @seed_dept, @seed_by, sysdate(), '窗口内有效样本不足，保守不产出阈值，依赖阈值的报警全部不参与'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_water_quality_threshold_status' and dict_value = 'INSUFFICIENT'
);

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 2089535733654782010, 3, '超出物理范围', 'OUT_OF_RANGE', 'gis_water_quality_threshold_status', '', 'danger', 'N',
       @seed_dept, @seed_by, sysdate(), '派生阈值落在物理量程之外，不产出，需核查数据质量'
from dual where not exists (
    select 1 from sys_dict_data where dict_type = 'gis_water_quality_threshold_status' and dict_value = 'OUT_OF_RANGE'
);

-- ----------------------------
-- 4. 菜单与权限点
--
--    挂在既有「监测预警」菜单组下，排在预警规则、预警记录之后。
--    ⚠️ component 路径必须与前端文件位置一致：src/views/gisControl/<dir>/index
-- ----------------------------
insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000002001, '阈值核查', @warning_group_menu, 3, 'water-quality-threshold',
       'gisControl/water-quality-threshold/index', '',
       'N', 'Y', 'C', '0', '0', 'gis:waterQualityThreshold:list', 'mdi:chart-bell-curve',
       @seed_dept, @seed_by, sysdate(), '水质自适应阈值核查（只读）'
from dual where not exists (
    select 1 from sys_menu where perms = 'gis:waterQualityThreshold:list'
);

insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000002002, '阈值核查查询', 1762500000000002001, 1, '', '', '',
       'N', 'Y', 'F', '0', '0', 'gis:waterQualityThreshold:query', '#',
       @seed_dept, @seed_by, sysdate(), ''
from dual where not exists (
    select 1 from sys_menu where perms = 'gis:waterQualityThreshold:query'
);

insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000002003, '阈值核查导出', 1762500000000002001, 2, '', '', '',
       'N', 'Y', 'F', '0', '0', 'gis:waterQualityThreshold:export', '#',
       @seed_dept, @seed_by, sysdate(), ''
from dual where not exists (
    select 1 from sys_menu where perms = 'gis:waterQualityThreshold:export'
);

insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000002011, '算法参数', @warning_group_menu, 4, 'water-quality-warning-param',
       'gisControl/water-quality-warning-param/index', '',
       'N', 'Y', 'C', '0', '0', 'gis:waterQualityWarningParam:list', 'mdi:tune-variant',
       @seed_dept, @seed_by, sysdate(), '水质报警算法口径参数'
from dual where not exists (
    select 1 from sys_menu where perms = 'gis:waterQualityWarningParam:list'
);

insert into sys_menu
    (menu_id, menu_name, parent_id, order_num, path, component, query_param,
     is_frame, is_cache, menu_type, visible, status, perms, icon,
     create_dept, create_by, create_time, remark)
select 1762500000000002012, '算法参数修改', 1762500000000002011, 1, '', '', '',
       'N', 'Y', 'F', '0', '0', 'gis:waterQualityWarningParam:edit', '#',
       @seed_dept, @seed_by, sysdate(), ''
from dual where not exists (
    select 1 from sys_menu where perms = 'gis:waterQualityWarningParam:edit'
);

-- 4.1 授权给已拥有「监测预警」菜单组的角色
insert into sys_role_menu (role_id, menu_id)
select distinct rm.role_id, m.menu_id
from sys_role_menu rm
         join sys_menu m
              on m.menu_id in (1762500000000002001, 1762500000000002002, 1762500000000002003,
                               1762500000000002011, 1762500000000002012)
where rm.menu_id = @warning_group_menu
  and not exists (
    select 1 from sys_role_menu x where x.role_id = rm.role_id and x.menu_id = m.menu_id
);
