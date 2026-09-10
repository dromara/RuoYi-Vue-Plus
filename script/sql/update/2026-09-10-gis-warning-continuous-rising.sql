-- GIS 预警规则新增"连续上升"条件类型（CONTINUOUS_RISING）。
-- 语义：设备在 duration_minutes 时间窗口内（如 120 分钟 = 2 小时）指标数据逐点不下降，
--       且窗口末值减首值 ≥ rise_value（最小总升幅）时发起预警；
--       threshold_value 为可选叠加条件，配置时要求窗口末值同时大于该绝对阈值。
-- 规则字段口径：
--   duration_minutes 时间窗口分钟数（必填，> 0）；
--   rise_value       最小总升幅（必填，> 0）；
--   threshold_value  绝对阈值（选填，不填则纯趋势判断）。

-- 1. gis_warning_rule 新增最小总升幅列
alter table gis_warning_rule
    add column rise_value double null comment '最小总升幅，连续上升窗口末值减首值需达到该值' after duration_minutes;

-- 2. 条件类型字典新增"连续上升"
insert into sys_dict_data values(1762520000000000430, 9, '连续上升', 'CONTINUOUS_RISING', 'gis_warning_condition_type', '', 'danger', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '连续上升');
