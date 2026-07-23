-- GIS预警规则统一规则范围和内容模板

alter table gis_warning_rule
    add column rule_scope varchar(32) not null default 'METRIC_DATA' comment '规则范围' after rule_name,
    add column content_template varchar(1000) null comment '预警内容模板' after enabled;

alter table gis_warning_rule drop index idx_gis_warning_rule_metric;

alter table gis_warning_rule
    add key idx_gis_warning_rule_metric (rule_scope, metric_code),
    add key idx_gis_warning_rule_scope_condition (rule_scope, condition_type);

alter table gis_warning_record
    add column warning_content varchar(1000) null comment '预警内容' after warning_title;

delete from sys_dict_type where dict_type = 'gis_warning_rule_scope';
insert into sys_dict_type values(1762510000000000051, 'GIS预警规则范围', 'gis_warning_rule_scope', 1761000000000000103, 1761100000000000001, sysdate(), null, null, 'GIS预警规则范围');

delete from sys_dict_data where dict_type = 'gis_warning_rule_scope';
insert into sys_dict_data values(1762520000000000409, 1, '指标数据', 'METRIC_DATA', 'gis_warning_rule_scope', '', 'primary', 'Y', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '指标数据');
insert into sys_dict_data values(1762520000000000410, 2, '设备状态', 'DEVICE_STATUS', 'gis_warning_rule_scope', '', 'warning', 'N', 1761000000000000103, 1761100000000000001, sysdate(), null, null, '设备状态');
