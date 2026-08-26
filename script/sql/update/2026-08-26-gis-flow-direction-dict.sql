-- ----------------------------
-- GIS 管网/拓扑边流向描述字典：1=顺，0=逆
-- 适用数据库：MySQL 8
-- ----------------------------

insert into sys_dict_type
    (dict_id, dict_name, dict_type, create_dept, create_by, create_time, remark)
select 1762510000000000055, 'GIS管网流向描述', 'gis_pipeline_flow_direction',
       1761000000000000103, 1761100000000000001, sysdate(), 'GIS管网流向描述：1=顺，0=逆'
where not exists (select 1 from sys_dict_type where dict_type = 'gis_pipeline_flow_direction');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000601, 1, '顺', '1', 'gis_pipeline_flow_direction', '', 'success', 'Y',
       1761000000000000103, 1761100000000000001, sysdate(), '顺流向'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_flow_direction' and dict_value = '1');

insert into sys_dict_data
    (dict_code, dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default,
     create_dept, create_by, create_time, remark)
select 1762520000000000602, 2, '逆', '0', 'gis_pipeline_flow_direction', '', 'default', 'N',
       1761000000000000103, 1761100000000000001, sysdate(), '逆流向'
where not exists (select 1 from sys_dict_data where dict_type = 'gis_pipeline_flow_direction' and dict_value = '0');
